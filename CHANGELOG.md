# Changelog

## 1.0.0-alpha.5

- The Loupe jar is about 12 MB instead of about 60 MB. Classes and translations that several Minecraft versions have in common are stored once, in shared jars that load only on the versions they serve.

## 1.0.0-alpha.4

- The update check no longer fails at startup with a ConcurrentModificationException. It read the list of mods while they were still loading.

## 1.0.0-alpha.3

- Loupe now comes as one jar, `loupe-1.0.0-alpha.3.jar`, with the lib and every mod for every Minecraft version inside. It's the only jar on the release, and it's the same jar on every version. The updater swaps the separate jars it finds for it. The updater in 1.0.0-alpha.2 only looks for separate jars, so download this one by hand once and delete the old jars.
- ModMenu opens the settings from the Loupe entry. On Minecraft 1.20.4 and later it also marks Loupe with an update badge when a newer release is out and links to its release page. The badge follows Loupe's own update settings, so turning off update checks or skipping a version hides it there too.
- Clicking a rewritten CoreProtect line after running the same lookup again selects the edit. Before, the line pointed at the new copy, which the store had merged away, so it said there was no stored edit.
- Playing singleplayer on Minecraft 1.20.1 and older no longer kicks you right after joining. Reading a mod packet's channel used up its data before the server got it.
- A failed update check or download says what kind of error it was when the error has no message, and writes the full error to the log.
- Every mod is built for Minecraft 26.4 in releases. 1.0.0-alpha.2 listed 26.4 but its release had no 26.4 jars.

## 1.0.0-alpha.2

- NBT Editor runs on nick22985 Lib, a shared base that also ships as its own jar. The NBT Editor jar carries the lib inside it, so it's one jar to install.
- New mod, Designer. It builds Java dialogs and Bedrock forms with a live preview. On 1.21.6 and newer it can open the dialog in the real dialog screen without sending anything to the server. A glyph composer places resource pack glyphs by mouse and writes the spacing. It has stretch pieces for chips and bars, a frame with left, centre and right anchors, layering, and reusable snippets, and it pads lines so the game doesn't add a blank line under the message. Dialogs a server shows you can be loaded back into the editor.
- Designer templates. Placeholders, repeats and conditions are filled from sample JSON data in the preview and the exports. The glyph composer can repeat or hide lines, hide single pieces, and grow borders down with wrapped text.
- Designer writes Paper plugin code for a dialog. Repeats become `for` loops, Show if becomes `if`, and placeholders read from records built from the sample data. Glyph layouts come with the font widths and a small layout class, so the plugin can lay out the art at runtime.
- The packet logger saves, opens and imports packet logs. It copies them as text or JSON and exports them as a text file to read later. `/packets save` and `/packets open` do the same from chat.
- Packet Tools has Connection watch. It logs every connection the client opens, including join requests, status pings, logins and disconnects, with the stack that opened each one. It warns in chat when a second login starts while one is still open. A Connections tab in `/tools` (or `/connections`) shows each event with its full stack trace, `/connections list` prints them in chat and `/connections open` opens the full log.
- New mod, Pack Tools, for resource pack load times. It records every reload with the time of each stage, freezes, garbage collection, heap use and atlas memory, and names the textures that cut an atlas's mipmaps. It also scans server and local packs for their texture, model, sound and font counts. A Problems view lists what stood out, each with a tip: freezes with where the main thread was stuck, garbage collection pauses, warnings and errors logged during the reload, and per-pack issues like oversized or animated textures, files and JSON configs stored more than once, PNGs bigger than their pixels, long sounds that don't stream, core shader overrides and atlases that pull in whole folders. Each reload is compared with the one before, and the history can be copied or exported, as text or as a Markdown report to paste into an AI chat.
- Pack Tools also finds broken JSON with the line and column, files a model or other config points at that don't exist, paths the game won't load, unchanged copies of vanilla files, files a higher pack hides, block and item textures nothing uses, junk like `.DS_Store` or `.psd` files, and stereo sounds, which the game can't place in the world.
- The model browser marks models whose textures are big, the same image as another texture, or missing, and its Show filter lists only those. It sorts by texture memory, and the side panel lists each texture with its size. Compare shows a duplicated texture next to the files in its pack with the same contents, with the models that use each one.
- Pack Tools notes where each reload happened, the world or server you were on, and which server, world and local packs it loaded. It shows that in a new Packs column, the summary and the AI report, so a slow reload with a server pack is easy to tell apart from a quick one without it. Garbage collection time now counts only the pauses that stop the game, since ZGC and Shenandoah do most of their work alongside it.
- The model browser has a Frames button for animated textures. It plays the animation, steps through it a frame at a time with the arrow keys, the scroll wheel or the strip of thumbnails, and shows each frame's sheet index and time from the `.mcmeta`.
- `/loupe` opens the settings, which are also the last tab along the top of every tool screen. It replaces `/nbt config`.
- NBT Editor's command aliases are gone: the short `/n`, `/g` and `/f` style names, the default `/nbteditor`, `/itemfactory`, `/chest`, `/storage` and `/sign`, and the setting for your own.
- The client chest, ender chest and inventory tabs are now small buttons down the left side of the inventory, out of the way of the recipe book.
- Builder has a Command Runner. Paste a list of commands into a script in `/runner` and it sends them one at a time with a delay you set, so the server doesn't kick you for spam. Scripts are saved as text files in `builder/scripts` and can be run from chat with `/runner run <script>`. `#` lines are skipped and `/runner stop` ends a run.
- Builder has Vision. B shows barriers, light blocks with their level and structure voids as tinted boxes, plus invisible mobs, players and armor stands as see-through ghosts. Z zooms. Fullbright and a fixed time of day only change what you see. `/vision` turns each on or off.
- Forensics can stop a lookup that's fetching pages from any tab with Stop lookup in the top bar, from chat with the [Stop] link, or with a new key. Pages that arrive after you stop no longer start it again. Fetch more pages can be turned off in the Lookup tab, with `/forensics autopage off` or from the [Turn off] link, and Continue then reads one page at a time. Leaving a server doesn't count as stopping, so a lookup right after joining another still fetches its pages.
- Clicking a mod command in chat, like the Forensics [tp] and pick links, works under LabyMod on Minecraft 1.20.5 and later. LabyMod sent those clicks straight to the server, which answered "Unknown or incomplete command".
- `/forensics off` and the Forensics on setting turn Forensics off until you turn it back on. Chat, highlights, triggers, the world and its keys are all left alone, lookups aren't sent, and a timeline replay puts the real blocks back. `/forensics on` turns it back on.
- A timeline replay, which a click on a Timeline row starts, can leave blocks alone with `/forensics timeline blocks off` or the Change blocks during a replay setting. The replayed blocks aren't really there, so they can't be broken. Turning it back on during a replay puts the blocks back as they were at that point. A replay left running when you switched sessions used to keep its blocks until you rejoined. It now puts the real ones back.
- `/forensics page <number>` jumps to a page of your last lookup and fetches on from there. Typing `/co page 300` yourself now fetches the pages after it too. Before, Forensics only followed a page you typed if it was below the page limit.
- Running a CoreProtect lookup again, or paging over results you already have, no longer adds the same edits twice. Its times are only "how long ago", so each run used to read them as slightly different times.
- Inspecting a block with CoreProtect after a lookup no longer adds its edits a second time. Inspect lines don't name the world, so they never matched the lookup's copies.
- Forensics reads the hover CoreProtect puts on items, so custom named items show by their name in chat, the Edits tab and the HUD, and the name is saved with the session. The Edits filter matches item names and lore, and `/forensics items` lists them and can show only one.
- CoreProtect lookups from the Lookup tab ask for Everything by default instead of only block changes, so container changes, dropped and picked up items, kills and clicks all go into the Edits tab.
- Trace, in the Edits panel or `/forensics trace`, follows an item from a container, drop or pickup line: it looks up every move of that item since then and shows only those, oldest first, so you can see which chest it ended up in. Shift-click marks a run of rows and ctrl-click marks single rows, so several items can be traced at once.
- An item list in the Edits tab keeps the items you're looking for: add rows to it, pick items from the session, remove them, show only them or trace them all at once. Listed items show in gold in the Edits table and get a gold outline and a tooltip line in any container you open, including your own inventory, the creative inventory and `/oi` and `/invsee` views. Items are matched by their ID and UUID first, and only by name when they have neither.
- A **#** toggle in the Edits tab shows only custom items with an ID or a UUID.
- `/forensics legend`, a [Key] link on the paging line and a **?** button in the Edits tab explain the symbols and colours on log lines, and hovering a line names its kind. Hovering a row in the Edits tab shows the item's name, lore and ID.
- The Edits tab can show only some kinds of edit, like kills or items picked up, and only one block, mob or custom item, picked from a list of what's in the session.
- The Items layer draws arrows from where a player took items to where they put them, so you can follow items between containers. Items with an `ID: #` line are matched by ID.
- A recent lookup in the Lookup tab has **More** next to **Again** when it stopped before its last page, which reads the next batch of pages.
- The Lookup tab says Forensics is off when you look someone up while it's off, instead of saying that lookup is already running.
- The timeline replays dropped and picked up items along with the blocks. Items still on the ground get a yellow box and a label, and a pickup draws a line back to the drop it took. `/forensics timeline items off` leaves them out.
- The timeline replay has keys out of the box: `]` steps forward, `[` steps back, and `\` plays or pauses. Holding a step key keeps stepping, so you can move through a replay without opening the screen.
- CoreProtect inspect lines that wait for a coordinates line could stay out of chat when none came, so some results never showed. They now show after a moment.
- Every mod now runs on Minecraft 26.4. NBT Autocomplete has no 26.4 build yet, so NBT Editor's value fields don't suggest keys there.

## 1.0.0-alpha.1

First release.
