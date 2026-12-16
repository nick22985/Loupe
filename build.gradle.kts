import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.Properties

plugins {
	id("dev.kikugie.loom-back-compat")
}

val modId = sc.properties["mod.id"]
val modVersion = sc.properties["mod.version"]

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = modId

val requiredJava: JavaVersion = when {
	sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
	sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
	sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
	else -> JavaVersion.VERSION_16
}

val gameTests = sc.current.parsed >= "1.21.4"

val modsDir = rootProject.file("src/main/mods")

val langDir = rootProject.file("src/main/lang")

fun readProperties(file: File): Properties = Properties().apply { file.reader(Charsets.UTF_8).use { load(it) } }

val modGroups = modsDir.listFiles { file -> file.resolve("mod.properties").exists() }.orEmpty().map { it.name }.sorted()

val groupModules = modGroups.associateWith { group ->
	readProperties(modsDir.resolve("$group/mod.properties")).let { props ->
		props.stringPropertyNames().filter { it.startsWith("module.") }.sorted().associate { it.removePrefix("module.") to props.getProperty(it) }
	}
}

val moduleGroups = groupModules.flatMap { (group, modules) -> modules.keys.map { it to group } }.toMap()

val groupClasses = modGroups.map { "com/nick22985/$it/**" }

val kernelOut = layout.buildDirectory.dir("generated/kernel")

repositories {
	exclusiveContent {
		forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
		filter { includeGroup("maven.modrinth") }
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${sc.current.version}")
	loomx.applyMojangMappings()

	modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
	modImplementation("maven.modrinth:modmenu:${sc.properties["deps.modmenu"]}")
	sc.properties.getOrNull("deps.nbtac")?.let { modImplementation("maven.modrinth:nbt-autocomplete:$it") }

	testImplementation(platform("org.junit:junit-bom:5.11.4"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")

	for (group in modGroups) {
		runtimeOnly(files(kernelOut.map { it.dir("mods/$group") }).builtBy("generateKernelResources"))
	}
}

loom {
	fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json")
	accessWidenerPath = sc.process(rootProject.file("src/main/resources/$modId.accesswidener"), "build/processed.accesswidener")
}

if (gameTests) {
	fabricApi {
		configureTests {
			createSourceSet = true
			modId = "${sc.properties["mod.id"]}-gametest"
			enableGameTests = false
			enableClientGameTests = true
			eula = true
		}
	}

	configurations.named("gametestRuntimeClasspath") {
		exclude(group = "maven.modrinth", module = "nbt-autocomplete")
	}

	tasks.withType<JavaExec>().matching { it.name == "runClientGameTest" }.configureEach {
		classpath = classpath.filter { !it.name.startsWith("nbt-autocomplete") }
		systemProperty("fabric.client.gametest.disableNetworkSynchronizer", "true")
	}
}

if (!gameTests) {
	val main = sourceSets.main.get()
	val smoke = sourceSets.create("smoke") {
		compileClasspath += main.compileClasspath + main.output
		runtimeClasspath = output + main.runtimeClasspath.minus(main.output).minus(files(modGroups.map { group -> kernelOut.map { it.dir("mods/$group") } }))
	}

	val smokeMods = layout.projectDirectory.dir("build/run/smoke/mods")
	val installSmokeMod by tasks.registering(Sync::class) {
		from(modGroups.map { group -> tasks.named<Jar>("${group}ModJar").flatMap { it.archiveFile } })
		into(smokeMods)
	}

	loom {
		mods {
			register("$modId-smoke") { sourceSet(smoke) }
		}
		runs {
			register("smoke") {
				client()
				source(smoke)
				runDir = "build/run/smoke"
			}
		}
	}

	tasks.named("runSmoke") { dependsOn(installSmokeMod) }
}

java {
	withSourcesJar()
	sourceCompatibility = requiredJava
	targetCompatibility = requiredJava
}

fun langKey(key: String, moduleId: String?): String = when {
	key.startsWith("key.") -> key
	moduleId != null -> "${moduleGroups.getValue(moduleId)}.$moduleId.$key"
	key.substringBefore('.') in moduleGroups -> "${moduleGroups.getValue(key.substringBefore('.'))}.$key"
	else -> "$modId.$key"
}

fun langOwner(full: String): String = if (full.startsWith("key.")) full.removePrefix("key.").removePrefix("category.").substringBefore('.') else full.substringBefore('.')

@Suppress("UNCHECKED_CAST")
fun readLang(file: File): Map<String, Any?> = JsonSlurper().parse(file, "UTF-8") as Map<String, Any?>

@Suppress("UNCHECKED_CAST")
fun inlineAtlasSprites(assets: File) {
	val atlases = assets.listFiles().orEmpty().map { it.resolve("atlases") }.filter { it.isDirectory }
	val renames = atlases.flatMap { it.listFiles().orEmpty().toList() }
		.flatMap { (JsonSlurper().parse(it, "UTF-8") as Map<String, Any?>)["sources"] as List<Map<String, Any?>> }
		.filter { it["sprite"] != null }
		.associate { "\"${it["sprite"]}\"" to "\"${it["resource"]}\"" }
	atlases.forEach { it.deleteRecursively() }
	assets.walk().filter { it.isFile && it.extension == "json" && it.parentFile.path.contains("/models/") }.forEach { model ->
		model.writeText(renames.entries.fold(model.readText()) { text, (sprite, resource) -> text.replace(sprite, resource) })
	}
}

fun groupManifest(group: String, nested: String?): String {
	val props = readProperties(modsDir.resolve("$group/mod.properties"))
	val json = linkedMapOf<String, Any?>(
		"schemaVersion" to 1,
		"id" to group,
		"version" to project.version.toString(),
		"name" to props.getProperty("name", group),
		"description" to props.getProperty("description", ""),
		"authors" to listOf("nick22985")
	)
	props.getProperty("contributors")?.let { list -> json["contributors"] = list.split(',').map { it.trim() } }
	json["contact"] = mapOf("sources" to "https://github.com/nick22985/NBT-Editor")
	json["license"] = "MIT"
	if (modsDir.resolve("$group/icon.png").exists()) {
		json["icon"] = "assets/$group/icon.png"
	}
	json["environment"] = "*"
	json["entrypoints"] = mapOf("modmenu" to listOf("com.nick22985.lib.fabric.compat.ModMenuEntry"))
	if (nested != null) {
		json["jars"] = listOf(mapOf("file" to "META-INF/jars/$nested"))
	}
	json["depends"] = mapOf(modId to ">=$modVersion", "minecraft" to sc.properties["mod.mc_compat"])
	val suggests = props.stringPropertyNames().filter { it.startsWith("suggests.") }.sorted().associate { it.removePrefix("suggests.") to props.getProperty(it) }
	if (suggests.isNotEmpty()) {
		json["suggests"] = suggests
	}
	return JsonOutput.prettyPrint(JsonOutput.toJson(json)) + "\n"
}

val generateKernelResources by tasks.registering {
	val englishFiles = moduleGroups.map { (moduleId, group) -> moduleId to langDir.resolve("$group/$moduleId.json") } + (null to langDir.resolve("$modId.json"))
	val translationDir = rootProject.file("lang")
	val nested = loomx.modJar.flatMap { it.archiveFileName }
	inputs.files(modGroups.map { modsDir.resolve("$it/mod.properties") })
	inputs.files(modGroups.map { group -> fileTree(modsDir.resolve("$group/resources")) })
	inputs.files(englishFiles.map { it.second }.filter { it.exists() })
	inputs.dir(translationDir).optional()
	inputs.property("version", project.version.toString())
	inputs.property("nested", nested)
	val atlasSources = sc.current.parsed >= "1.19.3"
	inputs.property("atlasSources", atlasSources)
	outputs.dir(kernelOut)
	doLast {
		val out = kernelOut.get().asFile
		out.deleteRecursively()
		val roots = (modGroups.associateWith { out.resolve("mods/$it") } + (modId to out.resolve("lib"))).toMutableMap()
		for (group in modGroups) {
			val root = roots.getValue(group)
			root.resolve("$modId/modules.index").apply { parentFile.mkdirs() }.writeText(groupModules.getValue(group).values.joinToString("") { "$group $it\n" })
			root.resolve("fabric.mod.json").writeText(groupManifest(group, null), Charsets.UTF_8)
			out.resolve("release/$group/fabric.mod.json").apply { parentFile.mkdirs() }.writeText(groupManifest(group, nested.get()), Charsets.UTF_8)
			val icon = modsDir.resolve("$group/icon.png")
			if (icon.exists()) {
				icon.copyTo(root.resolve("assets/$group/icon.png"))
			}
			val resources = modsDir.resolve("$group/resources")
			if (resources.isDirectory) {
				resources.copyRecursively(root)
				if (!atlasSources) {
					inlineAtlasSprites(root.resolve("assets"))
				}
			}
		}
		val english = sortedMapOf<String, Any?>()
		for ((moduleId, file) in englishFiles.filter { it.second.exists() }) {
			for ((key, value) in readLang(file)) {
				val full = langKey(key, moduleId)
				if (english.put(full, value) != null) {
					throw GradleException("Translation key $full is defined twice (${file.relativeTo(rootDir)})")
				}
			}
		}
		val locales = sortedMapOf<String, Map<String, Any?>>("en_us" to english)
		val credits = StringBuilder()
		translationDir.listFiles { f -> f.name.endsWith(".json") }?.sortedBy { it.name }?.forEach { file ->
			val entries = readLang(file)
			val translators = (entries["@translators"] as? List<*>).orEmpty().map { it.toString() }
			if (translators.isNotEmpty()) {
				credits.append("${entries["@language"]}: ${translators.joinToString(", ")}\n")
			}
			locales[file.nameWithoutExtension] = entries.filterKeys { !it.startsWith("@") }.mapKeysTo(sortedMapOf<String, Any?>()) { langKey(it.key, null) }
		}
		for ((locale, entries) in locales) {
			for ((owner, owned) in entries.entries.groupBy { langOwner(it.key) }) {
				val root = roots[owner] ?: throw GradleException("Translation key ${owned.first().key} belongs to unknown mod $owner")
				val target = root.resolve("assets/$owner/lang/$locale.json")
				target.parentFile.mkdirs()
				target.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(owned.associateTo(sortedMapOf<String, Any?>()) { it.key to it.value })), Charsets.UTF_8)
			}
		}
		roots.getValue(modId).resolve("$modId/translators.txt").apply { parentFile.mkdirs() }.writeText(credits.toString(), Charsets.UTF_8)
	}
}

sourceSets.main {
	resources.srcDir(generateKernelResources.map { kernelOut.get().dir("lib") })
}

tasks {
	withType<JavaCompile>().configureEach {
		options.release = requiredJava.majorVersion.toInt()
		options.encoding = "UTF-8"
		options.compilerArgs.addAll(listOf("-Xmaxerrs", "10000"))
	}

	processResources {
		val props = mapOf(
			"version" to project.version.toString(),
			"mod_id" to modId,
			"mod_name" to sc.properties["mod.name"],
			"minecraft" to sc.properties["mod.mc_compat"],
			"fabric_api" to if (sc.current.parsed >= "26.1") "fabric-api" else "fabric",
			"java" to requiredJava.majorVersion
		)
		inputs.properties(props)

		filesMatching("fabric.mod.json") { expand(props) }
		val clientMixins = buildList {
			add("AbstractContainerScreenAccessor")
			add("ScreenFilesDropMixin")
			add("ContainerScreenClickMixin")
			if (sc.current.parsed >= "1.21.8") add("SlotHighlightMixin")
			add("ChatScreenAccessor")
			add("ChatScreenInputMixin")
			add("ConnectionMixin")
			add("ConnectScreenMixin")
			add("OptionsAccessor")
			add("ResourceReloadMixin")
			add("SimpleReloadInstanceMixin")
			add("MinecraftFrameMixin")
			add("BlockStateRevealMixin")
			add("EntityInvisibleRevealMixin")
			add("LightmapGammaMixin")
			if (sc.current.parsed >= "26.1") add("DayTimeMixin")
			else {
				add("ClientLevelDataTimeMixin")
				add("ClientLevelTimeMixin")
			}
			add("FovZoomMixin")
			if (sc.current.parsed < "26.1") add("ChunkLayerRevealMixin")
			if (sc.current.parsed >= "1.19.3") add("SpriteLoaderMixin")
			else {
				add("TextureAtlasStitchMixin")
				add("AtlasPreparationsAccessor")
			}
			if (sc.current.parsed >= "1.20.5") add("CustomPayloadCodecMixin")
			else if (sc.current.parsed >= "1.20.2") add("CustomPayloadPacketMixin")
			if (sc.current.parsed >= "1.21.4") add("PickBlockMixin")
			if (sc.current.parsed >= "1.21.6") add("DialogCaptureMixin")
			if (sc.current.parsed < "1.19") add("GuiChatMixin")
			else if (sc.current.parsed < "1.19.3") add("ChatListenerMixin")
		}
		val commonMixins = buildList {
			add("AbstractContainerMenuMixin")
			add("SlotMixin")
			if (sc.current.parsed < "1.20.5") add("BundleItemAddMixin")
			if (sc.current.parsed < "1.21.2") add("BundleItemMixin")
			if (sc.current.parsed >= "1.20.5" && sc.current.parsed < "1.21.2") add("BundleContentsMutableMixin")
			if (sc.current.parsed >= "1.21.2") add("BundleContentsMixin")
		}
		val mixinProps = mapOf(
			"java" to "JAVA_${minOf(requiredJava.majorVersion.toInt(), 21)}",
			"common_mixins" to commonMixins.joinToString(", ") { "\"$it\"" },
			"client_mixins" to clientMixins.joinToString(", ") { "\"$it\"" }
		)
		inputs.properties(mixinProps)
		filesMatching("*.mixins.json") { expand(mixinProps) }
	}

	named<Jar>("jar") {
		exclude(groupClasses)
	}

	named<Jar>("sourcesJar") {
		exclude(groupClasses)
	}

	named<Test>("test") {
		useJUnitPlatform()
		testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
	}

	named("check") {
		dependsOn(":checkStructure")
	}

	withType<Jar>().matching { !it.name.endsWith("ModJar") }.configureEach {
		inputs.property("mod_id", modId)
		from(rootProject.file("LICENSE")) { rename { "${it}_$modId" } }
	}

	val groupJars = modGroups.map { group ->
		register<Jar>("${group}ModJar") {
			this.group = "build"
			description = "Builds the $group mod jar with $modId nested inside"
			archiveBaseName = group
			archiveVersion = project.version.toString()
			destinationDirectory = layout.buildDirectory.dir("libs")
			dependsOn(generateKernelResources)
			from(sourceSets.main.get().output.classesDirs) { include("com/nick22985/$group/**") }
			from(kernelOut.map { it.dir("mods/$group") }) { exclude("fabric.mod.json") }
			from(kernelOut.map { it.dir("release/$group") })
			into("META-INF/jars") { from(loomx.modJar.flatMap { it.archiveFile }) }
			from(rootProject.file("LICENSE")) { rename { "${it}_$group" } }
		}
	}

	val bundledJars = modGroups.map { group ->
		register<Jar>("${group}BundledModJar") {
			this.group = "build"
			description = "Builds the $group mod jar without $modId inside, for the loupe jar"
			archiveBaseName = group
			archiveVersion = project.version.toString()
			destinationDirectory = layout.buildDirectory.dir("bundled")
			dependsOn(generateKernelResources)
			from(sourceSets.main.get().output.classesDirs) { include("com/nick22985/$group/**") }
			from(kernelOut.map { it.dir("mods/$group") })
			from(rootProject.file("LICENSE")) { rename { "${it}_$group" } }
		}
	}

	named("build") { dependsOn(groupJars) }

	val collectBundled = register<Sync>("collectBundled") {
		group = "build"
		description = "Copies $modId and the mod jars without it to build/bundle/{mod version}/{game version}/ for the loupe jar"
		from(loomx.modJar.flatMap { it.archiveFile })
		from(bundledJars.map { jar -> jar.flatMap { it.archiveFile } })
		into(rootProject.layout.buildDirectory.dir("bundle/${sc.properties["mod.version"]}/${sc.current.version}"))
	}

	register<Copy>("buildAndCollect") {
		group = "build"
		description = "Builds the mod jars and copies them to build/libs/{mod version}/"
		dependsOn(collectBundled)
		from(loomx.modJar.flatMap { it.archiveFile })
		from(groupJars.map { jar -> jar.flatMap { it.archiveFile } })
		into(rootProject.layout.buildDirectory.dir("libs/${sc.properties["mod.version"]}"))
	}
}
