# Builder

Part of [Loupe](../README.md).

Builder draws your WorldEdit selection in the world. It handles cuboids, polygons, ellipsoids, cylinders and polyhedrons, with an optional grid and a faint copy you can see through walls.

Some servers never send CUI data, like 1.8 servers behind ViaVersion. On those, Builder follows WorldEdit's chat messages instead. After commands that move or resize the selection, it can quietly run `//size` to get the new bounds.

| Command | Does |
| --- | --- |
| `/cui` | Tells you where the selection comes from and what shape it is |
| `/cui toggle` | Shows or hides the selection |
| `/cui clear` | Clears the drawn selection. Your selection on the server stays |
| `/cui sync` | Asks the server for your selection with `//size` |
