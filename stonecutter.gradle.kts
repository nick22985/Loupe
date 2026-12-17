plugins {
	id("dev.kikugie.stonecutter")
}

stonecutter active "26.3"

stonecutter parameters {
	constants["nbtac"] = properties.getOrNull("deps.nbtac") != null

	replacements {
		string(current.parsed >= "1.21.11") {
			replace("ResourceLocation", "Identifier")
			replace(".location()", ".identifier()")
			replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
		}

		string(current.parsed < "1.20.2") {
			replace("net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket", "net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket")
			replace("net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket", "net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket")
		}

		string(current.parsed >= "1.20.5") {
			replace("isSameItemSameTags(", "isSameItemSameComponents(")
		}

		string(current.parsed >= "26.1") {
			replace("accessWidener v2 named", "accessWidener v2 official")
		}

		regex(current.parsed >= "1.21.2") {
			replace("\\b(BuiltInRegistries\\.[A-Z_]+)\\.get\\(" to "$1.getValue(", "(?<=\\bBuiltInRegistries\\.[A-Z_]{1,64})\\.getValue\\(" to ".get(")
		}

		regex(current.parsed >= "26.1") {
			replace("\\bGuiGraphics\\b" to "GuiGraphicsExtractor", "\\bGuiGraphicsExtractor\\b" to "GuiGraphics")
			replace("\\bClickType\\b" to "ContainerInput", "\\bContainerInput\\b" to "ClickType")
		}

		regex(current.parsed >= "26.2") {
			replace("\\b((?:Block)?EntityType)\\.([A-Z][A-Z0-9_]*)\\b" to "$1s.$2", "\\b((?:Block)?EntityType)s\\.([A-Z][A-Z0-9_]*)\\b" to "$1.$2")
		}

		regex(current.parsed >= "1.19.3") {
			replace("import net\\.minecraft\\.core\\.Registry;(?=\\R//builtin)" to "import net.minecraft.core.registries.BuiltInRegistries;", "import net\\.minecraft\\.core\\.registries\\.BuiltInRegistries;" to "import net.minecraft.core.Registry;")
			replace("import net\\.minecraft\\.core\\.Registry;(?=\\R//keys)" to "import net.minecraft.core.registries.Registries;", "import net\\.minecraft\\.core\\.registries\\.Registries;" to "import net.minecraft.core.Registry;")
			replace("\\bRegistry\\.([A-Z_]+)\\b(?<!_REGISTRY)" to "BuiltInRegistries.$1", "\\bBuiltInRegistries\\.([A-Z_]+)\\b" to "Registry.$1")
			replace("\\bRegistry\\.([A-Z_]+)_REGISTRY\\b" to "Registries.$1", "\\bRegistries\\.([A-Z_]+)\\b" to "Registry.$1_REGISTRY")
		}

		string(current.parsed >= "26.3") {
			replace(".scancode()", ".keycode()")
			replace("InputConstants.Type.KEYSYM", "InputConstants.Type.KEYBOARD")
			replace("RegistryDataLoader.WORLDGEN_REGISTRIES", "RegistryDataLoader.WORLD_REGISTRIES")
			replace("com/mojang/blaze3d/pipeline/RenderPipeline", "com/mojang/renderpearl/api/pipeline/RenderPipeline")
		}
	}
}

tasks.register<Exec>("checkStructure") {
	group = "verification"
	description = "Fails on nested or anonymous types, static method imports outside tests and imports across mods or modules"
	commandLine("python3", rootProject.file("tools/check-structure.py").absolutePath, rootProject.projectDir.absolutePath)
}

tasks.register<Exec>("checkLang") {
	group = "verification"
	description = "Fails on unknown keys, broken placeholders or bad metadata in translations, prints each language's coverage and writes build/lang/en_us.json"
	commandLine("python3", rootProject.file("tools/check-lang.py").absolutePath, rootProject.projectDir.absolutePath)
}

val loupeVersion = Regex("^mod\\.version\\s*=\\s*\"(.+)\"", RegexOption.MULTILINE).find(file("stonecutter.properties.toml").readText())!!.groupValues[1]
val bundleParts = layout.buildDirectory.dir("bundle/$loupeVersion")
val bundleManifest = layout.buildDirectory.file("generated/bundle/fabric.mod.json")
val bundleJars = layout.buildDirectory.dir("generated/bundle/jars")
val minSharedBytes = 256 * 1024

fun compareGameVersions(a: String, b: String): Int {
	val left = a.split('.').map { it.toIntOrNull() ?: 0 }
	val right = b.split('.').map { it.toIntOrNull() ?: 0 }
	return (0 until maxOf(left.size, right.size)).map { left.getOrElse(it) { 0 }.compareTo(right.getOrElse(it) { 0 }) }.firstOrNull { it != 0 } ?: 0
}

fun readJar(jar: File): LinkedHashMap<String, Pair<Long, ByteArray>> {
	val entries = linkedMapOf<String, Pair<Long, ByteArray>>()
	java.util.zip.ZipFile(jar).use { zip ->
		zip.entries().asSequence().forEach { entry -> entries[entry.name] = entry.time to zip.getInputStream(entry).use { it.readBytes() } }
	}
	return entries
}

fun writeJar(jar: File, entries: List<Triple<String, Long, ByteArray>>) {
	java.util.zip.ZipOutputStream(jar.outputStream().buffered()).use { out ->
		out.setLevel(java.util.zip.Deflater.BEST_COMPRESSION)
		for ((name, time, bytes) in entries) {
			out.putNextEntry(java.util.zip.ZipEntry(name).apply { this.time = time })
			out.write(bytes)
			out.closeEntry()
		}
	}
}

@Suppress("UNCHECKED_CAST")
fun readJson(bytes: ByteArray): Map<String, Any?> = groovy.json.JsonSlurper().parse(bytes, "UTF-8") as Map<String, Any?>

fun contentKey(name: String, bytes: ByteArray): String {
	val masked = if (name.endsWith(".class") && bytes.size >= 8) bytes.copyOf().also { it.fill(0, 4, 8) } else bytes
	return java.security.MessageDigest.getInstance("SHA-256").digest(masked).joinToString("") { "%02x".format(it) }
}

fun classVersion(bytes: ByteArray): Int = if (bytes.size >= 8) (bytes[6].toInt() and 0xff shl 8) or (bytes[7].toInt() and 0xff) else 0

val shareBundleFiles by tasks.registering {
	group = "build"
	description = "Moves classes and translations that several versions in build/bundle/{mod version}/ have in common into shared jars"
	mustRunAfter(subprojects.map { "${it.path}:collectBundled" })
	inputs.files(bundleParts.map { it.asFileTree })
	inputs.property("version", loupeVersion)
	inputs.property("minSharedBytes", minSharedBytes)
	outputs.dir(bundleJars)
	doLast {
		val names = bundleParts.get().asFile.walk().filter { it.isFile && it.extension == "jar" }.map { it.name }.toList()
		if (names.isEmpty()) {
			throw GradleException("No jars in ${bundleParts.get().asFile}. Run buildAndCollect for the versions to bundle first")
		}
		names.groupBy { it }.filterValues { it.size > 1 }.keys.firstOrNull()?.let { throw GradleException("$it is in ${bundleParts.get().asFile} twice") }
		val out = bundleJars.get().asFile.apply { deleteRecursively(); mkdirs() }
		val versions = bundleParts.get().asFile.listFiles { dir -> dir.isDirectory }.orEmpty().map { it.name }.sortedWith(::compareGameVersions)
		val jars = versions.associateWith { version ->
			bundleParts.get().asFile.resolve(version).listFiles { file -> file.extension == "jar" }.orEmpty().sortedBy { it.name }.associate { it.name to readJar(it) }
		}
		val compat = versions.associateWith { version ->
			jars.getValue(version).values.mapNotNull { entries -> entries["fabric.mod.json"]?.let { (readJson(it.second)["depends"] as? Map<*, *>)?.get("minecraft") } }.firstOrNull()
				?: throw GradleException("No jar for $version in ${bundleParts.get().asFile} names a minecraft dependency")
		}
		val lang = Regex("assets/[^/]+/lang/[^/]+\\.json")
		val copies = linkedMapOf<Pair<String, String>, MutableList<String>>()
		for (version in versions) {
			for (entries in jars.getValue(version).values) {
				val mixinPackages = entries.filterKeys { !it.contains('/') && it.endsWith(".mixins.json") }.values.mapNotNull { (readJson(it.second)["package"] as? String)?.replace('.', '/')?.plus('/') }
				for ((name, entry) in entries) {
					val shareable = name.endsWith(".class") && mixinPackages.none { name.startsWith(it) } || lang.matches(name)
					if (shareable) {
						copies.getOrPut(name to contentKey(name, entry.second)) { mutableListOf() }.add(version)
					}
				}
			}
		}
		val sizeOf = { name: String, version: String -> jars.getValue(version).values.firstNotNullOf { it[name] }.second.size }
		val sets = copies.filterValues { it.size > 1 && it.distinct().size == it.size }.entries.groupBy({ it.value.toList() }, { it.key.first })
			.filter { (set, names) -> names.sumOf { sizeOf(it, set.first()) } * (set.size - 1) >= minSharedBytes }
			.entries.sortedWith(compareByDescending<Map.Entry<List<String>, List<String>>> { it.key.size }.thenBy { versions.indexOf(it.key.first()) })
		val moved = versions.associateWith { mutableSetOf<String>() }
		sets.forEachIndexed { index, (set, names) ->
			val id = "loupe_shared_${index + 1}"
			val manifest = linkedMapOf<String, Any?>(
				"schemaVersion" to 1,
				"id" to id,
				"version" to loupeVersion,
				"name" to "Loupe shared files ${index + 1}",
				"description" to "Classes and translations that Loupe's builds for ${set.joinToString(", ")} have in common.",
				"authors" to listOf("nick22985"),
				"license" to "MIT",
				"environment" to "*"
			)
			if (set.size < versions.size) {
				manifest["depends"] = mapOf("minecraft" to set.flatMap { version -> compat.getValue(version).let { if (it is List<*>) it else listOf(it) } })
			}
			manifest["custom"] = mapOf("modmenu" to mapOf("badges" to listOf("library"), "parent" to "loupe"))
			val entries = mutableListOf(Triple("fabric.mod.json", 0L, (groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(manifest)) + "\n").toByteArray(Charsets.UTF_8)))
			for (name in names.sorted()) {
				val (time, bytes) = set.map { version -> jars.getValue(version).values.firstNotNullOf { it[name] } }.minBy { if (name.endsWith(".class")) classVersion(it.second) else 0 }
				entries.add(Triple(name, time, bytes))
				set.forEach { moved.getValue(it).add(name) }
			}
			writeJar(out.resolve("loupe-shared-${index + 1}-$loupeVersion.jar"), entries)
		}
		for (version in versions) {
			for ((jarName, entries) in jars.getValue(version)) {
				writeJar(out.resolve(jarName), entries.filterKeys { it !in moved.getValue(version) }.map { (name, entry) -> Triple(name, entry.first, entry.second) })
			}
		}
	}
}

val generateBundleManifest by tasks.registering {
	val modNames = file("src/main/mods").listFiles { dir -> dir.resolve("mod.properties").exists() }.orEmpty().sortedBy { it.name }.map { dir ->
		java.util.Properties().apply { dir.resolve("mod.properties").reader(Charsets.UTF_8).use { load(it) } }.getProperty("name", dir.name)
	}
	dependsOn(shareBundleFiles)
	inputs.files(bundleJars)
	inputs.property("version", loupeVersion)
	inputs.property("mods", modNames)
	outputs.file(bundleManifest)
	doLast {
		val jars = bundleJars.get().asFile.listFiles { file -> file.extension == "jar" }.orEmpty().map { it.name }.sorted()
		val json = linkedMapOf<String, Any?>(
			"schemaVersion" to 1,
			"id" to "loupe",
			"version" to loupeVersion,
			"name" to "Loupe",
			"description" to "${modNames.dropLast(1).joinToString(", ")} and ${modNames.last()} for every supported Minecraft version in one jar. Fabric loads the build that matches your game.",
			"authors" to listOf("nick22985"),
			"contact" to mapOf("sources" to "https://github.com/nick22985/NBT-Editor"),
			"license" to "MIT",
			"icon" to "assets/loupe/icon.png",
			"environment" to "*",
			"jars" to jars.map { mapOf("file" to "META-INF/jars/$it") },
			"depends" to mapOf("fabricloader" to ">=0.18.0")
		)
		bundleManifest.get().asFile.apply { parentFile.mkdirs() }.writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(json)) + "\n", Charsets.UTF_8)
	}
}

tasks.register<Jar>("bundleJar") {
	group = "build"
	description = "Packs every version's jars from build/bundle/{mod version}/ into out/loupe-{mod version}.jar"
	dependsOn(generateBundleManifest)
	archiveFileName = "loupe-$loupeVersion.jar"
	destinationDirectory = layout.projectDirectory.dir("out")
	from(bundleManifest)
	from(file("src/main/resources/assets/nick22985lib/icon.png")) { into("assets/loupe") }
	from(file("LICENSE")) { rename { "${it}_loupe" } }
	from(bundleJars) { into("META-INF/jars") }
}
