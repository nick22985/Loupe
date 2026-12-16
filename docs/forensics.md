# Forensics

Part of [Loupe](../README.md).

This one is for moderators on servers running LogBlock or CoreProtect. Run a lookup the way you always do. Forensics picks the results out of chat and draws them in the world as wireframes, with arrows showing the order each player broke things in. It groups mined ores into deposits and works out stone to diamond ratios, which makes x-ray pretty obvious. There's also a timeline replay, area queries, an overhead map, saved sessions you can compare or share, and case file reports.

`/forensics screen` opens the main screen and `/forensics help` lists the commands. It only ever reads logs. It never rolls anything back.

## Pages

When a lookup has more than one page, Forensics asks for the next pages by itself, up to the page limit in the settings. A lookup you type in chat gets a line saying which pages it's fetching, with **[Stop]** and **[Turn off]** links.

- **Stop lookup** in the top bar of the screen stops the running lookup from any tab. The Lookup tab has the same as **Cancel**. `/forensics cancel` and the "Stop the running lookup" key, which has no key set at first, do it from the game. Pages that arrive after you stop don't start it again.
- **Fetch more pages** in the Lookup tab turns the automatic paging off or on. `/forensics autopage off` does the same from chat. With it off, a lookup from the screen stops after its first page and **Continue** reads one more page at a time.
- `/forensics page <number>` jumps to that page of your last lookup and fetches on from there, up to the page limit, so you can skip pages you don't need. Typing a page yourself, like `/co page 300`, does the same from the page after it.
- Running a lookup again, or reading pages that overlap, doesn't add the same edits twice. CoreProtect only says how long ago something happened, like `0.03/h ago`, so Forensics treats a line as one it already has when the player, action, block and spot match and the time is within a minute, or within a twentieth of its age for older edits. Inspecting a block you already looked up doesn't add its edits again either, even though inspect lines don't name the world. Container lines also have to move the same amount.
- **More**, next to **Again** on a recent lookup in the Lookup tab, reads the next batch of pages of that lookup, up to the page limit, when it stopped before its last page. It only shows on the lookup the server is still paging, since `/co page` always carries on from the last lookup.

## Reading log lines

Forensics rewrites each log line as time, player, symbol, block or item, then the coordinates. `/forensics legend`, **[Key]** on the line that says which pages are being fetched, or the **?** button next to the filters in the Edits tab explains them:

| Symbol | Means |
| --- | --- |
| `+` | placed a block |
| `-` | broke a block |
| `~` | replaced a block, shown as old>new |
| `x` | killed a mob or player |
| `*` | clicked or used a block |
| `>` | put items in a container |
| `<` | took items out of a container |
| `v` | dropped, threw or shot an item |
| `^` | picked up an item |

`~6h` before the player means about 6 hours ago, since CoreProtect only says how long ago. Each kind has its own colour unless Recolour by distance is on, which changes the colour when an edit is far from the one before instead. Hovering a line says what its symbol means, and the kinds list in the Edits tab shows the same symbols and colours.

## Items

CoreProtect puts a hover on the item in container and item lines when the item has a custom name, enchantments or lore. Forensics reads it, so custom items show by their name, like `MYTHICAL FISHING BOOTS x1`, in chat, the Edits tab, the HUD and the timeline. Hovering the name in chat shows the rest of the hover. The names are saved with the session.

- A lookup from the Lookup tab asks for **Everything** unless you tick other kinds. With CoreProtect that's block changes, containers, dropped and picked up items, kills and clicks, and all of them go into the session. Only chat, commands and logins stay in chat.
- The filter box in the Edits tab also matches item names and the lines under them, like enchantments or an `ID: #42` line.
- Next to the filter box, **All edits** picks which kinds of edit to show: placed, broken, replaced, kills, clicks, put in or taken from containers, dropped and picked up. **All blocks and items** opens a searchable list of every block, mob and custom item in the session with how many edits each has, and picking one shows only those. Both apply everywhere Forensics shows edits, like `/forensics items only`, and the list only offers what matches the kinds you picked.
- **Trace**, in the Edits panel when a line moves an item, follows that item: it asks for every container change, drop and pickup of the same material since then, by anyone (`a:container` and `a:item` with `i:`), and the Edits tab then shows only that item's moves, oldest first, so the last row is where it ended up. Items are matched by their `ID: #` line and by any UUID in their lore, and both have to agree when an item has both. Only items with neither are matched by name. Shift-click a row to mark every row from the last one you clicked down to it, or ctrl-click to mark one row at a time. Marked rows get a gold outline, and a plain click clears them. With several marked, the button becomes **Trace 2**, **Trace 3** and so on: it asks for all the marked items in one query each (`i:netherite_helmet,elytra`) and keeps the moves of any of them. `/forensics trace` does the same for the selected edit. Traced items go on the item list below.
- **Item list** (the **List** button next to the subject picker) holds the items you're looking for, say ten custom swords by their IDs. Put items on it with **Add to list** in the Edits panel (the selected row, or every marked row), or with **Add** in the list window, which offers every item in the session. Click an entry in the list window to remove it. **Only these** shows only edits of listed items, **Trace all** traces every listed item at once, and **Clear** empties the list. Listed items show in gold in the Edits table. Any container you open (a chest, your own inventory, an `/oi` or `/invsee` view) outlines them in gold, and their tooltip says they're on your list. The creative inventory is covered too.
- **#**, next to the List button, shows only custom items with an `ID: #` line or a UUID. The list window's **Add** respects it too. Clear it with **All edits**, **All blocks and items** and the time sliders.
- Hovering a row in the Edits tab shows its kind and the item's own hover: name, enchantments, lore and ID. The item line in the side panel has the same hover.
- `/forensics items` lists the custom items in the session with an [only] link. `/forensics items only <name>` shows only edits whose item matches it, everywhere Forensics shows edits, and `/forensics items clear` shows them all again.
- **Items** in the top bar, or `/forensics display flows`, draws arrows from where a player took items to where they put the same items within ten minutes, so you can see where things went. When both lines carry an `ID: #` line, the IDs have to match, so two items with the same name aren't mixed up. Taking from a chest or picking up counts as taking, and putting into a container or dropping counts as putting.

## Turning things off

- `/forensics off` turns Forensics off until you run `/forensics on`. The Forensics on setting does the same. While it's off, Forensics leaves chat alone: log lines aren't read, hidden or given [tp] links, and highlights and triggers stop. Nothing is drawn in the world, its keys do nothing, a running lookup stops, lookup commands refuse to run, and a timeline replay puts the real blocks back.
- `/forensics display outlines off` hides the block outlines and leaves the rest. `/forensics display off` hides everything Forensics draws in the world. The display key does the same as `/forensics display`.
- A timeline replay, which starts when you click a row in the Timeline tab, swaps blocks in the world on your screen only. Those blocks aren't really there, so you can't break them until the replay stops. Stop in the Timeline tab or `/forensics timeline stop` puts the real blocks back. `/forensics timeline blocks off` keeps the replay to outlines and leaves the blocks alone. `/forensics timeline blocks on` puts the replay's blocks back where it's up to. Dropped and picked up items are replayed too. An item still on the ground has a small yellow box and a label with its name and amount, and a pickup draws a dashed line back to the drop it took. Drops go after five minutes, like they do in the game. `/forensics timeline items off`, or the Show dropped and picked up items setting, leaves them out.

## Timeline keys

You don't need the screen open to move through a replay. `]` steps forward and `[` steps back, and holding either keeps stepping. `\` plays or pauses. A step key starts a replay of the current session if none is running. The keys can be changed in Controls, and `/forensics timeline step`, `back`, `seek` and `play` do the same from chat.
