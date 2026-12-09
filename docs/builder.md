# Builder

Part of [Loupe](../README.md).

Builder draws your WorldEdit selection in the world, runs lists of commands for you, and shows barriers and other blocks you can't normally see. It handles cuboids, polygons, ellipsoids, cylinders and polyhedrons, with an optional grid and a faint copy you can see through walls.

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

## Vision

Press B to show barriers, light blocks and structure voids. Each block is drawn as a see-through box with the game's own item icon on every side: barriers are red with the no-entry sign, light blocks are yellow with the bulb and their light level, and structure voids are small cubes. Turning B on or off only redraws the parts of the world that have these blocks, so it doesn't stutter.

B also shows invisible things. Invisible mobs, players and armor stands show as see-through ghosts, the way spectators see them. Anything invisible within 64 blocks also gets its own item floating and spinning over it, like a dropped item: an armor stand gets an armor stand, a mob gets its spawn egg, an item frame gets an item frame and a player gets a head. Interaction entities have no model or item at all, so they get an eye of ender. Each kind can be turned off in the settings.

Fullbright lights the world as if it were day everywhere, without the night vision tint. A fixed time shows the sky at a time of day you pick while the server's time carries on. Only you see either. Holding Z zooms in, 4 times by default, with smooth camera on while you hold it. Fullbright has a key too, unbound to start with.

| Command | Does |
| --- | --- |
| `/vision` | Says what's on |
| `/vision reveal` | Shows or hides barriers, light blocks, structure voids and invisible things |
| `/vision fullbright` | Turns fullbright on or off |
| `/vision time <time>` | Fixes the time you see. Takes ticks or `sunrise`, `day`, `noon`, `sunset`, `night` or `midnight` |
| `/vision time reset` | Goes back to the server's time |
