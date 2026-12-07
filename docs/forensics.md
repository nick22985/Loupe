# Forensics

Part of [Loupe](../README.md).

This one is for moderators on servers running LogBlock or CoreProtect. Run a lookup the way you always do. Forensics picks the results out of chat and draws them in the world as wireframes, with arrows showing the order each player broke things in. It groups mined ores into deposits and works out stone to diamond ratios, which makes x-ray pretty obvious. There's also a timeline replay, area queries, an overhead map, saved sessions you can compare or share, and case file reports.

`/forensics screen` opens the main screen and `/forensics help` lists the commands. It only ever reads logs. It never rolls anything back.

## Pages

When a lookup has more than one page, Forensics asks for the next pages by itself, up to the page limit in the settings. A lookup you type in chat gets a line saying which pages it's fetching, with **[Stop]** and **[Turn off]** links.

- **Stop lookup** in the top bar of the screen stops the running lookup from any tab. The Lookup tab has the same as **Cancel**. `/forensics cancel` and the "Stop the running lookup" key, which has no key set at first, do it from the game. Pages that arrive after you stop don't start it again.
- **Fetch more pages** in the Lookup tab turns the automatic paging off or on. `/forensics autopage off` does the same from chat. With it off, a lookup from the screen stops after its first page and **Continue** reads one more page at a time.
