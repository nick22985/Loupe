# Loupe

A handful of client-side Fabric mods for poking around inside Minecraft. One edits NBT, one reads block logs, one draws WorldEdit selections, one watches network traffic, one times resource pack loads and one builds dialogs. They all ship in one jar, along with the small base library they share, nick22985 Lib.

| Mod | What it's for |
| --- | --- |
| [NBT Editor](docs/nbt-editor.md) | Editing the NBT of items, blocks, entities, your player, command storage, game rules and NBT files. Comes with a client-side chest and a head database. It can also list every custom model in your resource packs and give you any of them as an item in creative |
| [Forensics](docs/forensics.md) | Reading LogBlock and CoreProtect lookups from chat and showing who changed what, in the world |
| [Builder](docs/builder.md) | Seeing your WorldEdit selection, even on old servers behind ViaVersion, running a pasted list of commands, and showing barriers, fullbright, a fixed time and zoom |
| [Packet Tools](docs/packet-tools.md) | Watching plugin channels and packets, and checking a container's sync id |
| [Pack Tools](docs/pack-tools.md) | Timing resource pack loads and finding the packs and textures that make them slow or eat memory |
| [Designer](docs/designer.md) | Building Java dialogs and Bedrock forms with a live preview, then copying out the JSON |

Each mod's page has its commands, keys and settings.

## Install

Download `loupe-<version>.jar` from the Releases page. Drop it in your `mods` folder along with [Fabric API](https://modrinth.com/mod/fabric-api). You need Fabric Loader 0.18 or newer. [Mod Menu](https://modrinth.com/mod/modmenu) is nice to have but optional.

It's the same jar on every Minecraft version. Inside is a build of every mod for each version, and Fabric loads the one that matches your game. If you have the separate jars from 1.0.0-alpha.2 or earlier, delete them when you install it. Every mod is built for 1.17.1, 1.18.2, 1.19.2, 1.19.3, 1.19.4, 1.20.1, 1.20.2, 1.20.4, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4.

## Switching between tools

Each tool screen has a row of tabs along the top. Depending on which mods you have, that's NBT Editor, Heads, Models, Packets, Channels, Packs, Forensics and Designer, with Settings at the end. Click one to jump straight to it. Tabs that don't fit on a narrow window go under More at the right end. If the editor has unsaved changes, it asks before leaving. The NBT Editor tab is greyed out when you aren't holding an item or looking at a block or entity, since there'd be nothing to edit.

From chat, `/tools` reopens whatever you used last and `/tools <tool>` opens a specific one.

## Settings

Every mod's settings live in one place. Open them with `/loupe`, from the Settings tab on any tool screen, or from Mod Menu. The search box at the top finds a setting in any tab. Each module with settings gets its own tab.

Every feature is a module, and the Modules tab turns any of them off.

Settings are saved in `config/nick22985lib/config.json`.

## Credits

- [mega12345mega](https://github.com/mega12345mega/NBT-Editor) wrote the original NBT Editor. This one's features are based on it.
- [Nebulajinxed](https://github.com/nebulajinxed/nbt-editor-port) ported it to newer versions, including the first 26.x support.
- Forensics is based on [Watson](https://github.com/totemo/watson), a client mod for LogBlock and CoreProtect.
- The heads in the head database come from [minecraft-heads.com](https://minecraft-heads.com/).

## License

MIT. See [LICENSE](LICENSE).
