# Packet Tools

Part of [Loupe](../README.md).

Packet Tools shows what your client and the server are saying to each other. It's handy when you're debugging a plugin or a server.

| Command | Does |
| --- | --- |
| `/packets` | Opens the packet logger. It lists every packet in and out with its fields, bundles included. You can fold repeats into one row, and hide noisy types on the Types tab (they still get counted) |
| `/channels` | Opens the channel viewer. It shows plugin messages both ways as text or hex, and which channels the server and the client use |
| `/channels list` | Prints both sides' channels in chat |

Hover a container's title to see its sync id and revision. Click the title to copy it as JSON. Under Controls → Packet Tools you can bind keys to open the logger and the viewer.
