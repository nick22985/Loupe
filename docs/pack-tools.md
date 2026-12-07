# Pack Tools

Part of [Loupe](../README.md).

A big server pack can freeze the game for seconds when you join, or run you out of memory. Pack Tools records every resource reload, so you can see where the time and memory went. That covers joining a server with a pack, F3+T and changing packs.

| Command | Does |
| --- | --- |
| `/packs` | Opens the Packs tab |
| `/packs reload` | Reloads resources, the same as F3+T |
| `/packs last` | Prints the last reload's time, longest frame, freeze time, peak heap and atlas memory in chat |

## Reading a reload

The list at the top keeps the last 30 reloads, newest first. Each row says where you were and which packs loaded, then the total time, the change from the reload before it, the longest frame, the peak heap and the memory the texture atlases take. Pick a row and the views below show that reload.

The Packs column tells a slow reload with a server pack apart from a quick one without it. It starts with the world or server you were on, then lists the server packs, the world pack and your own packs from the resource pack screen. Server packs all have the same title in game, so each one shows the first 8 characters of its pack id instead. Most servers send the same id for the same pack each time you join. Reloads recorded before this column existed don't know where you were, so they only show the pack types.


- Summary has where you were, the pack types, the total time, the longest frame, freezes, garbage collection, the heap before, after and at its peak, and the packs that were loaded, top first. A freeze is a frame that took over 250 ms. Each pack is marked server, world, local or built in, and packs that were added or removed since the last reload are marked too.
- Problems lists what stood out and what to try, then the details. See [Finding problems](#finding-problems).
- Stages has the time each part of the reload took, like models, atlases, fonts, sounds and shaders, split into loading and applying. Loading runs on worker threads and the times add up every thread, so a stage can take longer than the whole reload. Applying runs on the main thread, and that's the part that freezes the game. Stages under 1 ms are left out.
- Atlases has each texture atlas with its size, mip level, sprite count and memory. When one texture's size stops the atlas from keeping its full mipmaps, it names the textures that did it. A 24×24 texture on the blocks atlas cuts every block's mipmaps down to level 3, for example. Make its sides a multiple of 16 and they come back.
- Packs scans the server, world and local packs, but not vanilla or mod resources. Per pack it shows the file count and size, how many textures and pixels and the memory they decode to, models, item definitions, block states, sounds, and font files with their glyph counts. It ends with the ten biggest textures, which are usually what to shrink first.

Each number shows the change from the previous reload. It's red when it grew by more than 5% and green when it shrank by more than 5%. Hover a row that's cut off to read all of it.

## Finding problems

Problems starts with findings, each followed by a tip on what to change:

- the reload failed
- the peak heap reached 80% of the max heap
- the game froze
- garbage collection took a quarter of the reload or more
- an atlas lost mipmap levels
- an atlas 8192 px or more on a side, which older and integrated graphics cards may not hold. At 16384 it's marked red.
- warnings or errors in the log

Then, per scanned pack, the checks below. Each lists its worst ten files.

- JSON that doesn't parse, with the line, column and what the parser expected. The game skips these files.
- Missing files. A model, item definition, block state, atlas, font, particle, equipment file or `sounds.json` points at a texture, model or sound that no pack, mod or vanilla has. Each row names the first file that uses it and how many do.
- Paths the game won't load, like ones with capital letters or spaces. It logs a warning and ignores the file.
- Textures of 512×512 pixels or more. The rule counts pixels, so a long, thin animation strip isn't listed.
- Animated textures, with their frame count. The game keeps every frame in memory.
- Files stored more than once, like PNGs, sounds or shaders with the same bytes, and the space the extra copies take. The scan compares SHA-256 hashes of the file contents, the same check the model browser uses.
- JSON configs stored more than once, like models, item definitions, block states or fonts that say the same thing. Spacing and key order don't count, so a copy that was only reformatted still shows up.
- Unchanged copies of vanilla files. They do nothing and can be deleted.
- Files a pack higher in the list replaces, so this pack's copy never loads. `sounds.json`, language files, fonts and atlases don't count, because the game merges those.
- Textures in `textures/block` or `textures/item` that nothing points at. The game puts every file in those folders on the atlas, used or not, so they still cost memory.
- Junk the game never reads, like `.DS_Store`, `Thumbs.db`, `.psd` or `.bbmodel` projects, backups, zips, and `__MACOSX` or `.git` folders.
- PNGs bigger on disk than their decoded pixels, usually from embedded metadata or a bad export.
- Sounds of 256 KB or more without `"stream": true` in `sounds.json`, which the game loads fully into memory.
- Stereo sounds outside `sounds/music`. The game can only place mono sounds in the world, so a stereo one plays at full volume wherever you stand.
- Core shader overrides, which break easily between versions and with other mods.
- Atlas files that pull in a whole texture folder, with how many of the pack's textures that adds.

Below the findings:

- Freezes has when each one started, counted from the start of the reload, and how much of it was garbage collection.
- Hot spots shows where the main thread was while the game was frozen. Pack Tools samples its stack every 20 ms once a frame is 250 ms late. Each row names the first method outside the JDK, then the methods that called it, and the time spent there. On 1.21.x and older the names are intermediary, like `method_1234`.
- Garbage collection pauses lists the longest pauses with the collector and the cause. Only pauses that stop every thread count. ZGC and Shenandoah run most of a collection alongside the game, so their cycles aren't counted as pauses or towards the garbage collection time.
- Log has the warnings and errors logged during the reload, with the logger and how many times each came up. Broken JSON, missing models and missing textures show up here.

## Sharing a reload

Copy and Export each have two choices.

- As text gives the selected reload, every view one after another.
- For an AI agent gives a Markdown report you can paste into a chat with an AI and ask why the load is slow. It starts with a short request for help and your setup: Minecraft, Loupe and Java versions, OS, CPU cores, max heap, garbage collectors and your `-X` JVM flags. Flags that hold a file path are left out. Then it explains what each number means, lists the last reloads in a table, and ends with the selected reload in full, Problems included.

Export writes the report to `packtools/reload_<time>.txt` or `.md` in your game folder and opens it. The history, pack scans included, is saved in `packtools/history.json`, so it's still there after a restart.

To time the stages, Pack Tools turns on the game's own reload profiling, which also prints the time of each stage to the log at INFO level after every reload.
