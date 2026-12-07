# NBT Editor

Part of [Loupe](../README.md).

I wrote this from scratch to cover everything [mega12345mega's NBT Editor](https://github.com/mega12345mega/NBT-Editor) does. It isn't affiliated with the original, so please report bugs here and not to them.

## Editing

Hold an item, or look at a block or entity, and run `/nbt`. The first tab is the raw NBT tree. The others are friendlier editors for display, enchantments, attributes, tooltip, potions, armor, mobs, signs, books, block states and a few more. The panel on the right shows the selected tag and a live tooltip preview.

| Key | Action |
| --- | --- |
| ↑ ↓, Page Up, Page Down, Home, End | Move the selection (hold Shift to select a range) |
| Ctrl + A | Select everything |
| ← → | Fold or unfold the selection |
| Shift + ← → | Fold or unfold everything under the selection |
| Enter | Edit the selected value |
| Ctrl + E | Edit as text |
| Ctrl + R or F2 | Rename |
| Ctrl + D | Duplicate |
| Ctrl + C, X, V | Copy, cut and paste as SNBT |
| Ctrl + N or Insert | Add an entry |
| Delete or Backspace | Remove |
| Ctrl + F | Search |
| Ctrl + Z, Ctrl + Y | Undo and redo |
| Ctrl + S | Save |

On macOS, use Cmd instead of Ctrl. In edit as text, Ctrl + F opens find and replace, and it takes regular expressions too. With [NBT Autocomplete](https://modrinth.com/mod/nbt-autocomplete) installed, value fields suggest keys and values as you type.

Next to custom model data and item model, the Display tab has Browse buttons. They show every model as an item you can search through. Custom model data previews leave the item model off, because on 1.21.2 and newer an item model hides custom model data.

Names, lore, signs and books use a text format with colors, gradients and click events. `/get help textformat` and `/get help gradient` explain how it works. The Sign tab can also copy the whole sign as JSON.

### On servers

If the server runs the mod too, block, entity, player and storage edits go through the mod's own channel. The server decides who's allowed by permission level, which you set under Server bridge in `/loupe`.

If it doesn't and you're an operator, the mod makes the same edits with vanilla commands like `/data`, `/setblock`, `/item`, `/summon` and `/gamerule`, and reads the server's replies. That needs the `sendCommandFeedback` game rule on, or the commands time out. It sends them a few at a time so the spam filter doesn't kick you. You can turn this off under Vanilla Commands.

Vanilla commands can't do everything. They can only change another player's inventory, not the rest of their data, and they can't edit blocks in a dimension you're not in.

If the server's copy of the mod is too old or too new to talk to yours, a toast tells you which side to update and the mod falls back to vanilla commands.

One vanilla quirk worth knowing. Removing a tag from a block or entity doesn't always stick ([MC-128225](https://bugs.mojang.com/browse/MC-128225)). Turn on Recreate blocks and entities and saving replaces the block or respawns the entity instead. On a vanilla server that only works for blocks.

With no mod on the server and no op, you can still edit items in creative, use the client chest and edit files.

## Commands

`/nbt help`, `/get help` and `/factory help` list everything, and clicking a line fills it in. A few commands have longer help, like `/nbt help open` and `/nbt help clientchest`.

| Command | Does |
| --- | --- |
| `/nbt` | Edits the held item, or the block or entity you're looking at |
| `/nbt slot <slot>`, `/nbt offhand` | Edits an inventory slot or your off hand |
| `/nbt block <x y z>`, `/nbt self`, `/nbt storage <id>`, `/nbt gamerules` | Edits a block, your player, a command storage or the game rules |
| `/nbt new <item>` | Puts a new item in your empty hand and edits it |
| `/nbt file [path]` | Opens the file browser (`.nbt`, `.snbt`, `.dat`, `.mca`, `.schem`, `.litematic`) |
| `/nbt import` | Opens the import screen. You can also drop files onto an inventory |
| `/nbt export [file\|json\|cmd\|cmdblock\|get\|item]` | Exports what you're holding or looking at |
| `/factory <tab>` | Opens an editor tab, or changes the held item directly with `name`, `lore`, `amount`, `damage`, `model`, `color`, `glint`, `repaircost`, `unbreakable`, `maxstacksize`, `max`, `randomuuid`, `signature`, `unbindskull`, `sign` and more |
| `/factory lore [list]` | Lists the held item's lore with buttons to add, edit and remove lines |
| `/factory attributes newuuids` | Gives the held item's attribute modifiers new ids |
| `/factory book new\|make_writable` | Puts a new written book in your hand, or turns the held one back into a book and quill |
| `/factory randomuuid add\|remove` | Adds or removes a random UUID on the held item |
| `/get item\|snbt\|preset\|skull\|potion\|soup\|block\|entity` | Gives you items |
| `/get hdb [search]` | Opens the head database. `tagsearch <tag>` searches tags, `update` downloads it again |
| `/get hdb all <category> [search <text>]` | Gives you a shulker box of heads, nesting boxes when there are more than 27 |
| `/get models [search]` | Shows every custom model in your resource packs. In creative, click or drag one to take it. Frames opens a viewer for an animated texture, where you can play it or step through it a frame at a time. A corner mark flags a model whose texture is big (512×512 pixels or more), the same image as another texture, or missing. Show lists only those, Sort by texture memory puts the heaviest first, and the side panel lists each texture with its size. A texture counts as a duplicate when another texture in the same pack has the same file contents. These are the same rules Pack Tools uses for big and duplicate files. Compare shows the matching files side by side with their pack, size and the models that use them |
| `/get lostitem` | Opens your lost items |
| `/get credits` | Shows who made the mod |
| `/open [echest]` | Opens the container you're holding or looking at, or your ender chest |
| `/clientchest [page]` | Opens the client chest |

Under Controls → NBT Editor there are keybinds to open the editor on the hovered or held item, copy the hovered item's NBT, and copy the hovered item to the client chest.

## In your inventory

Small buttons down the left side of your inventory switch to the client chest (the barrel) and your ender chest. To hide them, set Inventory tabs → Tab position to Hidden in the settings. The ender chest needs the mod on the server, or op on a vanilla one.

| Key | Action |
| --- | --- |
| Space | Edit the hovered item |
| Shift + Space | Open the hovered item's factory |
| Ctrl + Space | Open the hovered item as a container |
| Delete | Delete the hovered item |
| Ctrl + Click | In creative, apply the enchanted book on your cursor to the clicked item |

If you'd rather have these keys listed at the bottom of item tooltips, turn on Key hints in the settings. You can also turn the keys off entirely.

In the file browser, right-click a file to delete it. Image imports take a width, a height or both. Give only one and the other follows the aspect ratio.

## Good to know

Client chest pages, lost items and exports go in `nbteditor/` in your game folder.

Long chat input, under Commands in the settings, lets you type past the 256 character chat limit. NBT Editor commands get the full text, and you get a warning when a message to the server would be cut off.
