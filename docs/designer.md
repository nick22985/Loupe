# Designer

Part of [Loupe](../README.md).

Designer is an editor for Java dialogs (1.21.6 and newer) and Bedrock forms (Geyser and Floodgate). You build the dialog or form in game, the preview redraws as you type, and you copy out the JSON when it looks right. Nothing goes to the server, so you don't need a plugin or operator rights to try one.

Open it with `/designer` or from the Designer tab.

## Building one

Pick Java or Bedrock at the top and give the design a name. For Java dialogs, a name like `myserver:welcome` sets the namespace and path of the datapack file. Without a namespace it goes under `custom`.

The list on the left holds the dialog or form itself, then everything in it. Select a row to edit it below the list, or click it in the preview. Add only offers what fits the current type. A notice has no inputs, and a simple form has buttons but no toggles. The arrows move a row within its group.

Java dialogs cover all five types: notice, confirmation, multi_action, server_links and dialog_list. You can add messages, items, text, checkbox, option and slider inputs, and buttons with any click action, the dynamic ones included. Text fields take colours and formatting the same way the NBT Editor does.

Bedrock forms cover simple forms, modal forms and custom forms. Simple forms have buttons with an optional image path or URL. Custom forms have labels, inputs, toggles, dropdowns, sliders and step sliders. Text uses `§` codes, like it does on Bedrock.

## Trying a dialog for real

On 1.21.6 and newer, Test in game opens the dialog in the real dialog screen. It's the game's own codec, so if the JSON is wrong you get the same error a server would. Buttons don't reach the server. A toast tells you what would have happened, like the command it would run or the custom action and its payload, and a button set to close takes you back to the editor.

Older versions still have the preview and every export. Only the real dialog screen is missing.

## Glyph composer

Messages built from resource pack glyphs, like icons, bars and framed art, are hard to write by hand. Every gap is a run of space glyphs you have to count out. The composer lets you place the glyphs with the mouse and writes the spacing for you.

Select a message or a button in a Java dialog and press Glyph composer. It reads the fonts from every loaded resource pack, with the top pack winning like it does in game. Server resource packs count too, so join the server first if its pack holds the art.

- The left side lists the custom glyphs in the chosen font. Search by code point (`E001`) or texture file. Hover a glyph to see its font, file, ascent and size.
- Click a glyph, then click the canvas to place it. Hold Shift to place several. You can also drag a glyph from the list onto the canvas.
- Drag pieces to move them. When the same image sits in several fonts at different ascents, the composer treats them as one glyph with several heights. Pieces snap to those heights and to message lines, and Up and Down step through them.
- Add text puts in plain text for labels and numbers. Give it a wrap width and it breaks onto more lines by itself.
- The panel on the right sets the position, colour, click action and hover text of the selected piece.
- Bring to front and Send to back change which pieces draw on top. A row of glyphs sent to the back works as a backdrop for the text and icons on the same line.

### Stretch pieces

Chips, progress bars, rules and card backgrounds are a left end, a middle that repeats, and a right end. Select a glyph and press Make stretch to turn it into the repeating middle. Then pick a glyph in the list and click Start or End to give it ends. Set a width, or leave it at 0 and type a label, and the piece sizes itself to the label plus the padding. Change the label later and the piece grows or shrinks with it.

### Frame and anchors

With nothing selected, the right panel has a frame width. Every line gets padded out to that width, so the whole message stays one column in the dialog. Each piece can then anchor to the frame's left edge, centre or right edge. An anchored piece keeps its distance from that edge when it changes width. A right-anchored chip stays flush right however long its label gets. Faint lines on the canvas mark the edges and the centre.

### Snippets

Select a piece and press Save line as snippet to keep every piece on that line. Snippets is in the footer and inserts one as a new line in any message or button label. They are saved as JSON in `designer/snippets/`, next to `designer/designs/`.

### Saved layouts

Apply also saves the pieces themselves next to the text: stretch pieces, anchors, wrap widths and the frame. Opening the composer again restores them as long as the text hasn't been changed somewhere else. If it has, the composer reads the glyphs back from the text instead.

Apply writes the message contents and sets the message width to fit. Gaps are filled with the fewest space glyphs that add up exactly, negative spaces included. It uses the font's own spaces first, then the font with the most spaces. You need at least one font with a `space` provider. Opening the composer on an existing message reads the glyphs back into place, so you can tweak a message the server sent.

The dashed box is the area the game gives the message. Art outside it overlaps whatever sits next to it, and if the message is first or last in the dialog body, the game cuts it off. The composer warns about this and a few other things in the bottom left: gaps your space glyphs can't hit exactly, a missing space font, and a width over 400. Hover the ⚠ count to read them.

It also checks for a quirk in how the game sizes messages. The game measures the widest line by where it ends. A line that steps back with negative spaces can reach further than that partway through, and the game counts that line twice, which leaves a blank line under the message. The composer warns when the message it opened has such lines. Apply writes negative spaces before positive ones and pads every line out to the furthest point any line reaches, so the message it writes never triggers this. The Designer preview copies the quirk, so a message pasted from elsewhere looks as tall there as it does in game.

## Templates

A server menu is often built fresh every time someone opens it: the player's name, a balance, one row per quest or news post. Templates let you design that kind of dialog with real-looking content. The Template data row at the top of the list turns them on and holds sample data as JSON, something like this:

```json
{
  "player": "Alex",
  "quests": [
    {"name": "Gather wood", "reward": "5 coins", "done": true},
    {"name": "Find a cave", "reward": "10 coins", "done": false}
  ]
}
```

With templates on, the preview, Test in game and every export fill in the sample data. Copy, then Designer file, keeps the template as you wrote it.

- `{player}` in any text, command or payload is replaced with the value. Dots reach nested values (`{stats.kills}`), list entries (`{quests.0.name}`) and list lengths (`{quests.size}`). `{guild|none}` uses `none` when the value is missing. A placeholder with no value and no fallback stays as it is, so typos show up in the preview.
- Every message, item, input and button gets Repeat for, Name each and Show if. Repeat for takes a list, and the part is copied once per entry. Inside it, `{quest.name}` reads the entry (call it whatever Name each says, `item` by default) and `{index}` counts from 1.
- Show if hides the part unless its condition holds. A bare path is true when the value is set and not `false`, `0` or empty. You can compare with `==`, `!=`, `>`, `<`, `>=` and `<=` against numbers or quoted text, negate with `!`, and join with `&&` and `||`. For example, `!quest.done`, `rank == "vip"` or `coins >= 100 && !muted`.

Selecting a row in the preview selects the part it came from, so clicking any repeated button selects the one template button.

### Templates in the composer

A glyph message is laid out line by line, so the composer has its own repeats. With templates on, the piece panel gets three more things:

- Show if, for a single piece. A "new" badge can show only on fresh posts, for example. When every piece on a line is hidden, the line goes too.
- Repeat or hide this line turns the piece's line into a section. Set From and To to cover several lines, then a list to repeat it for, or a condition. A bracket on the left of the canvas marks each section.
- Extend down wrapped lines is for borders and backgrounds. Text with a wrap width can take more lines once it's filled in. Pieces with this ticked are copied onto the extra lines, and the lines below move down to make room.

Anchors work after filling, so a right-anchored chip stays flush right whatever the name inside it turns out to be. Text pieces show their raw placeholders in the composer. The Designer preview shows the filled version.

Bedrock forms take placeholders and Repeat for in the same way, but there is no composer for them.

The sample data is only for designing. To fill in real data on a server, copy the dialog out as Paper plugin code.

### Paper code

Copy, then Paper plugin code, writes Java for Paper's dialog API (1.21.7 and newer) to `designer/exports/paper/<name>/` in your game folder. It copies the main class to the clipboard and opens the folder. Nothing runs on the server except the code you paste into your own plugin.

For `demo:quests` you get `QuestsDialogUtil` with one method, `create(QuestsData data)`, that returns a Paper `Dialog`.

- The sample data turns into records. `{"player": "Alex", "quests": [...]}` becomes `QuestsData(String player, List<Quest> quests)`, and each list entry gets its own record. `QuestsData.sample()` returns the sample data, so you can try the dialog before wiring up your own. Numbers that mix whole and decimal values become `double`. A value that is `null` in the sample becomes `Object`, so give it a real value in the sample if you want a better type.
- Repeat for becomes a `for` loop over the list, and Show if becomes an `if`. `!quest.done && coins >= 100` turns into `!quest.done() && data.coins() >= 100`.
- Placeholders read from the records. In commands and payloads the values get escaped for quotes and backslashes.
- Glyph messages that use templates come with four more files: `DialogGlyphLayout`, `DialogGlyphPiece`, `DialogGlyph` and `DialogFontUtil`. The generated code places the pieces, and the layout class works out the spacing when the plugin builds the dialog, the same way the composer does it. Text widths and space glyphs come from the resource packs you had loaded when you exported. Export again when the server pack changes.

Anything the code can't do the same way, like a placeholder with no sample value or an inline dialog in a show_dialog action, goes into `WARNINGS.txt` next to the code, and the toast tells you how many there are.

## Dialogs from the server

On 1.21.6 and newer, the game keeps every dialog a server shows you until you quit, including the ones behind the pause menu and quick actions key. File, then Dialogs from the server, lists them. Pick one to load it as a new design.

What you get is what the client got: the layout, text with its fonts and colours, glyph art, items with their components, inputs and buttons. Some things only exist on the server, so they can't come along.

- A button with a custom action keeps its id and payload, but what the server does with it isn't in the dialog.
- Placeholders such as player names or balances are already filled in. You get the dialog as you saw it.
- A flow where every click makes the server send a new dialog, like paging through a list, arrives as separate dialogs. Each page is its own entry.

## Getting it out

Copy offers different things per edition:

| Edition | Copy menu |
| --- | --- |
| Java | Dialog JSON, a `/dialog show @s` command with the dialog inline, a datapack file written to `designer/exports/data/<namespace>/dialog/<path>.json` in your game folder, or [Paper plugin code](#paper-code) |
| Bedrock | Form JSON, or Cumulus builder code to paste into a plugin |
| Both | The designer file, which keeps both editions so you can open it again later |

File has Save, Open saved, Import from clipboard and New design. Saved designs go to `designer/designs/`. Whatever you're working on is saved on its own, so closing the screen loses nothing. Import reads dialog JSON, a `/dialog show` command, form JSON or a designer file, so you can paste in something from a server and change it.
