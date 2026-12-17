# Development

You'll need Java 25. The build uses [Stonecutter](https://stonecutter.kikugie.dev/) to compile the same code for every Minecraft version.

```
./gradlew :26.3:build                         # one version plus its unit tests, jars in versions/26.3/build/libs/
./gradlew :26.3:buildAndCollect               # the same, copied to build/libs/<mod version>/
./gradlew buildAndCollect bundleJar           # every version, plus out/loupe-<mod version>.jar with all of them
./gradlew checkStructure checkLang :26.3:test # structure and translation checks plus unit tests
./gradlew :26.3:runClientGameTest             # client gametests, 1.21.4 and later
./gradlew :1.17.1:runSmoke                    # smoke run of the built jar, before 1.21.4
tools/install-labymod.sh                      # builds 26.3 and copies loupe-<mod version>.jar into LabyMod's Fabric mods folder
tools/uninstall-labymod.sh                    # takes them out again, no build
```

Gradle project paths are just the Minecraft versions, like `:26.3` or `:1.17.1`.

The gametests and the smoke run open a real game window. On a machine without a display, wrap them in `xvfb-run`.

Fabric's client gametest API only exists from 1.21.4, so older versions get a smoke run instead. It loads the built jar, opens the settings, creates a world, opens every editor tab and runs the main commands. Then it closes the game and leaves `PASS` or `FAIL` for each step in `versions/<version>/build/run/smoke/smoke-result.txt`, with screenshots in `screenshots/` beside it.

`tools/install-labymod.sh` builds the version, packs `out/loupe-<mod version>.jar` and installs only that. First it moves any older Loupe jars, separate mod jars included, out of the mods folder into `nbteditor-backup` next to it, so Fabric doesn't load two of the same mod. Set `MC_VERSION` to install a different version and `MODS_DIR` to point at another folder.

If a build breaks the game, `tools/uninstall-labymod.sh` moves every Loupe jar out of the mods folder into `nbteditor-backup`. It doesn't build anything, so it's quick, and it reads the same `MC_VERSION` and `MODS_DIR`. Other mods stay where they are.

## Layout

The repo builds the lib and six mods, all with the same version number.

| | mod id | package | jar |
|---|---|---|---|
| nick22985 Lib | `nick22985lib` | `com.nick22985.lib` | `nick22985lib-<version>+<mc>.jar` |
| NBT Editor | `nbteditor` | `com.nick22985.nbteditor` | `nbteditor-<version>+<mc>.jar`, with the lib inside |
| Forensics | `forensics` | `com.nick22985.forensics` | `forensics-<version>+<mc>.jar`, with the lib inside |
| Builder | `builder` | `com.nick22985.builder` | `builder-<version>+<mc>.jar`, with the lib inside |
| Packet Tools | `packettools` | `com.nick22985.packettools` | `packettools-<version>+<mc>.jar`, with the lib inside |
| Pack Tools | `packtools` | `com.nick22985.packtools` | `packtools-<version>+<mc>.jar`, with the lib inside |
| Designer | `designer` | `com.nick22985.designer` | `designer-<version>+<mc>.jar`, with the lib inside |
| Loupe | `loupe` | none | `loupe-<version>.jar`, with the lib and every mod for every Minecraft version inside |

Everything is in one source tree, built once per Minecraft version.

```
src/main/java/com/nick22985/lib/          nick22985 Lib: NBT and text models, SNBT, binary NBT and region files, item
                                          fields per version, the UI toolkit, the module system and the platform API.
                                          No Minecraft classes.
src/main/java/com/nick22985/lib/fabric/   the lib's Minecraft side: the platform API in Fabric, and every mixin.
                                          The only code with Stonecutter //? blocks.
src/main/java/com/nick22985/nbteditor/    NBT Editor: api/ (what its modules share), one package per module,
                                          tabs/<id>/ for the editor tabs
src/main/java/com/nick22985/forensics/    Forensics: api/ (what its modules share), one package per module
src/main/java/com/nick22985/builder/      Builder: building helpers, starting with the WorldEdit CUI
src/main/java/com/nick22985/packettools/  Packet Tools: channel viewer, packet logger and container info
src/main/java/com/nick22985/packtools/    Pack Tools: resource reload timings and pack scans
src/main/java/com/nick22985/designer/     Designer: Java dialog and Bedrock form editor
src/main/resources/                       the lib's fabric.mod.json, mixins, access widener and assets
src/main/lang/                            English, one file per module
src/main/mods/<mod>/                      mod.properties and icon.png for each mod built on the lib
src/test/, src/gametest/, src/smoke/      unit tests, client gametests and the smoke run
versions/<mc>/                            per-version build output and run folders
lang/                                     translations, one file per language
tools/                                    the structure and translation checks and the LabyMod install script
```

A mod is a folder in `src/main/mods/` with a `mod.properties` file. That file has the mod's name, description, contributors, suggested mods and one `module.<id>=<class>` line per module. Each module owns the package its class is in. The mod's classes (`com/nick22985/<mod>/**`) go into its jar. Its modules use the mod id as their translation prefix and keep their files in a folder of that name in the game folder.

`checkStructure` runs with every build and keeps the mods apart, the way separate projects would.

- Only `com.nick22985.lib.fabric` may touch Minecraft, Mojang, Fabric or any other library. The rest of the lib and every module use only `java.*` and the lib, so they're the same on every Minecraft version. Where the data differs between versions, like where an item's name lives on 1.17 versus 1.21.5, the lib holds that as plain data, checks it at runtime and unit tests it.
- The lib can't use any mod.
- A module can use the lib, its own mod's `api` package and its own package. That's it. No mod can reach into another, so Forensics can't use NBT Editor and NBT Editor can't use Forensics.

## Modules and addons

A module is a class that implements `com.nick22985.lib.module.Module`. Through the `ModuleContext` it's handed, it registers its commands, editor tabs, targets, settings, hooks and network handlers. The build finds the built-in modules from the `module.<id>` lines in each `mod.properties`.

Other mods can add their own modules. Depend on `nick22985lib` and add a `nick22985lib:module` entrypoint to your `fabric.mod.json`. Your translation keys and data folder use your own mod id.

```json
"entrypoints": {
  "nick22985lib:module": ["com.example.MyModule"]
}
```

## Releasing

1. Set `mod.version` in `stonecutter.properties.toml`. Every mod shares it.
2. Add a section for that version to `CHANGELOG.md`.
3. Push the tag `v<version>`.

The release workflow builds every version and publishes a GitHub release with `loupe-<version>.jar` and that changelog section. The separate mod jars aren't released. When a release has the loupe jar, the updater swaps every installed Loupe jar for it, so separate jars become one. Updaters from 1.0.0-alpha.2 and earlier only look for separate jars, so those players have to download it by hand once.

`loupe-<version>.jar` is built last from every version's jars. `collectBundled`, which `buildAndCollect` also runs, copies the lib and slim copies of the mod jars, without the lib inside, to `build/bundle/<mod version>/<mc>/`, and `bundleJar` nests everything there in one jar at `out/loupe-<mod version>.jar`. Fabric loads nested jars only when their dependencies fit, so only the build for the running Minecraft version loads. Before nesting, `shareBundleFiles` moves classes and translations that several versions have byte for byte in common (ignoring the class file version) out of their jars into `loupe_shared_<n>` jars, each depending on the Minecraft versions it serves, which cuts the jar from about 60 MB to 12 MB. Mixin classes stay where they are, and a group of versions only gets a shared jar when it saves at least 256 KB. Run `bundleJar` after `collectBundled` or `buildAndCollect` for every version you want in it; it bundles whatever is in that folder.
