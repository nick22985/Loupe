# Loupe

A handful of client-side Fabric mods for poking around inside Minecraft. One edits NBT, one reads block logs, one draws WorldEdit selections and one watches network traffic. Install whichever you want. They share a small base library, nick22985 Lib, which is already packed inside every jar.

| Mod | What it's for |
| --- | --- |
| [NBT Editor](docs/nbt-editor.md) | Editing the NBT of items, blocks, entities, your player, command storage, game rules and NBT files. Comes with a client-side chest, a head database and a model browser for your resource packs |
| [Forensics](docs/forensics.md) | Reading LogBlock and CoreProtect lookups from chat and showing who changed what, in the world |
| [Builder](docs/builder.md) | Seeing your WorldEdit selection, even on old servers behind ViaVersion |
| [Packet Tools](docs/packet-tools.md) | Watching plugin channels and packets, and checking a container's sync id |

Each mod's page has its commands, keys and settings.

## Install

Download the jars for your Minecraft version from the Releases page. Drop them in your `mods` folder along with [Fabric API](https://modrinth.com/mod/fabric-api). You need Fabric Loader 0.18 or newer. [Mod Menu](https://modrinth.com/mod/modmenu) is nice to have but optional.

You don't need a separate lib jar. Every mod is built for 1.17.1, 1.18.2, 1.19.2, 1.19.3, 1.19.4, 1.20.1, 1.20.2, 1.20.4, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2 and 26.3.

## Switching between tools

Each tool screen has a row of tabs along the top. Depending on which mods you have, that's NBT Editor, Heads, Models, Packets, Channels and Forensics. Click one to jump straight to it. If the editor has unsaved changes, it asks before leaving. The NBT Editor tab is greyed out when you aren't holding an item or looking at a block or entity, since there'd be nothing to edit.

From chat, `/tools` reopens whatever you used last and `/tools <tool>` opens a specific one.

## Settings

Every mod's settings live in one place. Open them with `/nbt config` or from Mod Menu. The search box at the top finds a setting in any tab. Each module with settings gets its own tab.

Every feature is a module, and the Modules tab turns any of them off.

Settings are saved in `config/nick22985lib/config.json`.

## Helping out

Bug reports and ideas go in the issues here. If you speak one of the languages NBT Editor is translated into, the machine translations could really use a check. [Translating](docs/translating.md) explains how, and your name ends up in `/get credits`.

To build it yourself or write your own module, see [Development](docs/development.md).

## Credits

- [mega12345mega](https://github.com/mega12345mega/NBT-Editor) wrote the original NBT Editor. This one's features are based on it.
- [Nebulajinxed](https://github.com/nebulajinxed/nbt-editor-port) ported it to newer versions, including the first 26.x support.
- Forensics is based on [Watson](https://github.com/totemo/watson), a client mod for LogBlock and CoreProtect.
- The heads in the head database come from [minecraft-heads.com](https://minecraft-heads.com/).

## License

MIT. See [LICENSE](LICENSE).
