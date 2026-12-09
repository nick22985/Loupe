# Builder

Part of [Loupe](../README.md).

Builder draws your WorldEdit selection in the world, and runs lists of commands for you. It handles cuboids, polygons, ellipsoids, cylinders and polyhedrons, with an optional grid and a faint copy you can see through walls.

Some servers never send CUI data, like 1.8 servers behind ViaVersion. On those, Builder follows WorldEdit's chat messages instead. After commands that move or resize the selection, it can quietly run `//size` to get the new bounds.

| Command | Does |
| --- | --- |
| `/cui` | Tells you where the selection comes from and what shape it is |
| `/cui toggle` | Shows or hides the selection |
| `/cui clear` | Clears the drawn selection. Your selection on the server stays |
| `/cui sync` | Asks the server for your selection with `//size` |

## Command Runner

`/runner`, `/tools runner` or the Runner tab along the top of any tool screen opens the Command Runner. Scripts are listed down the left. Paste a list of commands into one, one per line, like a batch of `/rg flag` lines, and Run sends them one at a time with a delay between each. The lines turn green as they go out. Blank lines and lines starting with `#` are skipped. The leading `/` is optional, and `//` WorldEdit commands work too.

Scripts save as you type. New, Rename and Delete manage them, and Folder opens `builder/scripts` in your game folder, where each script is a `.txt` file you can edit or share. Typing into an empty list starts a script called Script.

The delay is in ticks, 20 to a second, and starts at 20. Servers kick players who aren't op for sending more than about one command a second for a while, so lower it only if you're op or the list is short. A run carries on if you close the screen, and stops if you leave the world.

| Command | Does |
| --- | --- |
| `/runner` | Opens the Command Runner |
| `/runner run [script]` | Runs a saved script without opening the screen, or the last one you had open |
| `/runner stop` | Stops a run |
