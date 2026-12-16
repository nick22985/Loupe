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

val generateBundleManifest by tasks.registering {
	val modNames = file("src/main/mods").listFiles { dir -> dir.resolve("mod.properties").exists() }.orEmpty().sortedBy { it.name }.map { dir ->
		java.util.Properties().apply { dir.resolve("mod.properties").reader(Charsets.UTF_8).use { load(it) } }.getProperty("name", dir.name)
	}
	mustRunAfter(subprojects.map { "${it.path}:collectBundled" })
	inputs.files(bundleParts.map { it.asFileTree })
	inputs.property("version", loupeVersion)
	inputs.property("mods", modNames)
	outputs.file(bundleManifest)
	doLast {
		val jars = bundleParts.get().asFile.walk().filter { it.isFile && it.extension == "jar" }.map { it.name }.sorted().toList()
		if (jars.isEmpty()) {
			throw GradleException("No jars in ${bundleParts.get().asFile}. Run buildAndCollect for the versions to bundle first")
		}
		jars.groupBy { it }.filterValues { it.size > 1 }.keys.firstOrNull()?.let { throw GradleException("$it is in ${bundleParts.get().asFile} twice") }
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
	from(bundleParts) {
		include("**/*.jar")
		eachFile { relativePath = RelativePath(true, "META-INF", "jars", name) }
		includeEmptyDirs = false
	}
}
