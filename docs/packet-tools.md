# Packet Tools

Part of [Loupe](../README.md).

Packet Tools shows what your client and the server are saying to each other. It's handy when you're debugging a plugin or a server.

| Command | Does |
| --- | --- |
| `/packets` | Opens the packet logger. It lists every packet in and out with its fields, bundles included. You can fold repeats into one row, and hide noisy types on the Types tab (they still get counted) |
| `/packets save [name]` | Saves the packet log to a file. Without a name it uses the server and the time |
| `/packets open <name>` | Opens a saved log in the packet logger |
| `/channels` | Opens the channel viewer. It shows plugin messages both ways as text or hex, and which channels the server and the client use |
| `/channels list` | Prints both sides' channels in chat |
| `/connections` | Opens the Connections tab, which is also in the `/tools` bar |
| `/connections list` | Lists the last connections the client opened in chat: join requests, status pings, logins, disconnects with their reason, and errors. Hover a line for the stack that opened it |
| `/connections open` | Opens `packettools/logs/connections.log`, which has every connection event with its full stack trace |

Hover a container's title to see its sync id and revision. Click the title to copy it as JSON. Under Controls → Packet Tools you can bind keys to open the logger and the viewer.

## Connection watch

Connection watch records every connection the client opens and which code opened it, so you can tell when something like another mod logs you in twice. If a login starts while another login is still open, or two joins start within 10 seconds, it warns you in chat (once you're in a world) and writes a `!!` line to `connections.log`. The "from" part of a line names the first class outside Minecraft, Fabric and Loupe in the stack, or a mod's mixin if there's no such class. The log file keeps going across sessions, and it moves to `connections.old.log` once it passes 4 MB.

The Connections tab lists the same events with their time, connection number, step, address and where they came from. Warned steps show in red. Click an event to see its thread, origin, any warning and the full stack trace. You can filter by step, address, mod or thread, copy the selected event (or every shown event if none is selected), open the log file, or clear the list.

## Saving packet logs

The logger keeps the last 2000 packets with their fields, so a long session pushes the early ones out. Save the log when you've caught what you need, and you can read it later or send it to someone else.

File in the packet logger has:

- Save log, which writes everything in the logger to `packettools/logs/<name>.json` in your game folder.
- Open saved log, which lists the saved logs, newest first.
- Import from clipboard, for a log someone pasted you.
- Copy shown packets as text or as JSON. With a packet selected these copy just that packet. Otherwise they copy every packet that passes the filter.
- Export as a text file, which writes the whole log as a `.txt` with one packet per line and its fields indented under it, then opens it.
- Open logs folder.

You can also drop a `.json` log onto the logger window.

A saved log opens in the same logger, so the filter, the In and Out toggles, grouped repeats and the Types tab all work on it. Hiding a type there only hides it from view. The header says Saved log while you're reading one. Recording carries on in the background, and Back to live returns to it.

The file is JSON with one packet per line, so grep works on it too:

```json
{"format":"loupe-packets","version":1,"saved":1765090808000,"server":"play.example.net","stats":{"minecraft:keep_alive":[12,12]},"packets":[
{"time":1765090801000,"dir":"in","name":"minecraft:system_chat","fields":[{"name":"content","value":"Hello"}]},
{"time":1765090802000,"dir":"out","name":"minecraft:chat_command","fields":[{"name":"command","value":"spawn"}]}
]}
```

`stats` holds the in and out count for every type, hidden ones included. A plain JSON array of packets also opens.
