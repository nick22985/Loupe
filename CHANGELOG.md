# Changelog

## 1.0.0-alpha.1

First release.

- NBT Editor runs on nick22985 Lib, a shared base that also ships as its own jar. The NBT Editor jar carries the lib inside it, so it's one jar to install.
- New mod, Designer. It builds Java dialogs and Bedrock forms with a live preview. On 1.21.6 and newer it can open the dialog in the real dialog screen without sending anything to the server. A glyph composer places resource pack glyphs by mouse and writes the spacing. It has stretch pieces for chips and bars, a frame with left, centre and right anchors, layering, and reusable snippets, and it pads lines so the game doesn't add a blank line under the message. Dialogs a server shows you can be loaded back into the editor.
- Designer templates. Placeholders, repeats and conditions are filled from sample JSON data in the preview and the exports. The glyph composer can repeat or hide lines, hide single pieces, and grow borders down with wrapped text.
- Designer writes Paper plugin code for a dialog. Repeats become `for` loops, Show if becomes `if`, and placeholders read from records built from the sample data. Glyph layouts come with the font widths and a small layout class, so the plugin can lay out the art at runtime.
- The packet logger saves, opens and imports packet logs. It copies them as text or JSON and exports them as a text file to read later. `/packets save` and `/packets open` do the same from chat.
- New mod, Pack Tools, for resource pack load times. It records every reload with the time of each stage, freezes, garbage collection, heap use and atlas memory, and names the textures that cut an atlas's mipmaps. It also scans server and local packs for their texture, model, sound and font counts. A Problems view lists what stood out, each with a tip: freezes with where the main thread was stuck, garbage collection pauses, warnings and errors logged during the reload, and per-pack issues like oversized or animated textures, files and JSON configs stored more than once, PNGs bigger than their pixels, long sounds that don't stream, core shader overrides and atlases that pull in whole folders. Each reload is compared with the one before, and the history can be copied or exported, as text or as a Markdown report to paste into an AI chat.
- The model browser has a Frames button for animated textures. It plays the animation, steps through it a frame at a time with the arrow keys, the scroll wheel or the strip of thumbnails, and shows each frame's sheet index and time from the `.mcmeta`.
- `/loupe` opens the settings, which are also the last tab along the top of every tool screen. It replaces `/nbt config`.
- NBT Editor's command aliases are gone: the short `/n`, `/g` and `/f` style names, the default `/nbteditor`, `/itemfactory`, `/chest`, `/storage` and `/sign`, and the setting for your own.
- The client chest, ender chest and inventory tabs are now small buttons down the left side of the inventory, out of the way of the recipe book.
- Forensics can stop a lookup that's fetching pages from any tab with Stop lookup in the top bar, from chat with the [Stop] link, or with a new key. Pages that arrive after you stop no longer start it again. Fetch more pages can be turned off in the Lookup tab, with `/forensics autopage off` or from the [Turn off] link, and Continue then reads one page at a time.
