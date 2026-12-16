package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.CsvUtil;
import com.nick22985.forensics.api.util.LegacyEditsUtil;
import com.nick22985.forensics.api.util.SessionFileUtil;
import com.nick22985.lib.platform.BlockPos;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class SessionFileUtilTest {
	private static final Instant TIME = Instant.parse("2026-12-02T03:15:30Z");

	@Test
	void roundTripsWithEscaping() throws Exception {
		Edit plain = new Edit(TIME, TimePrecision.EXACT, "Steve", Action.DESTROYED, BlockId.of("minecraft:diamond_ore"), null, new BlockPos(104, 12, -330), "world", "logblock", null);
		Edit odd = new Edit(TIME.plusSeconds(11), TimePrecision.RELATIVE, "We|rd\\Name", Action.REPLACED, BlockId.unresolved("glowing_thing"), BlockId.of("minecraft:air"), new BlockPos(-1, -64, 0), "world_nether", "coreprotect", "x|y\nz");
		Annotation note = new Annotation(new BlockPos(104, 12, -330), "world", TIME, "&cstart | of\\ tunnel\nline two");
		Map<String, String> header = new LinkedHashMap<>();
		header.put(SessionData.SERVER, "play.example.net");
		header.put(SessionData.ZONE, "Europe/London");
		StringWriter out = new StringWriter();
		SessionFileUtil.write(out, header, List.of(plain, odd), List.of(note));
		String text = out.toString();
		assertTrue(text.startsWith("# forensics-session 2\n# server play.example.net\n# zone Europe/London\n"));
		assertTrue(text.contains("E|2026-12-02T03:15:30Z|exact|Steve|D|minecraft:diamond_ore||104|12|-330|world|logblock|\n"));
		assertTrue(text.contains("|?glowing_thing|"));
		assertEquals(6, text.split("\n").length);
		SessionData data = SessionFileUtil.read(new StringReader(text));
		assertEquals(List.of(), data.warnings());
		assertEquals("play.example.net", data.server());
		assertEquals("Europe/London", data.header().get(SessionData.ZONE));
		assertEquals(List.of(plain, odd), data.edits());
		assertEquals(List.of(note), data.annotations());
		assertFalse(data.edits().get(1).block().resolved());
	}

	@Test
	void roundTripsItems() throws Exception {
		Edit boots = new Edit(TIME, TimePrecision.RELATIVE, "summ_r", Action.REMOVED, BlockId.of("minecraft:netherite_boots"), null, new BlockPos(5138, 133, -1394), "earth", "coreprotect", "x1",
			new EditItem("MYTHICAL | BOOTS", List.of("Lure III", "ID: #42")));
		Edit lore = boots.withItem(new EditItem(null, List.of("Only lore")));
		StringWriter out = new StringWriter();
		SessionFileUtil.write(out, Map.of(), List.of(boots, lore), List.of());
		SessionData data = SessionFileUtil.read(new StringReader(out.toString()));
		assertEquals(List.of(), data.warnings());
		assertEquals(List.of(boots, lore), data.edits());
	}

	@Test
	void skipsUnknownAndBrokenRecords() throws Exception {
		String text = "# forensics-session 2\nX|future|record\nE|not-a-time|exact|Steve|D|minecraft:stone||1|2|3|world|x|\nE|2026-12-02T03:15:30Z|exact|Steve|Q|minecraft:stone||1|2|3|world|x|\nE|2026-12-02T03:15:30Z|minute|Steve|C|minecraft:stone||1|2|3|world|x|\n";
		SessionData data = SessionFileUtil.read(new StringReader(text));
		assertEquals(1, data.edits().size());
		assertEquals(TimePrecision.MINUTE, data.edits().get(0).precision());
		assertEquals(3, data.warnings().size());
		assertTrue(data.warnings().get(0).contains("unknown record X"));
	}

	@Test
	void importsLegacyPlayeredits() throws Exception {
		String text = "2026-07-01|14:05:09|Steve|d|diamond_ore|104|12|-330|world\n"
			+ "2026-07-01|14:05:12|Steve|c|stationary_water|104|11|-330|world_nether\n"
			+ "broken line\n"
			+ "#104|12|-330|world|&cstart|of tunnel\n";
		BlockNames names = new BlockNames(id -> id.equals("minecraft:diamond_ore") || id.equals("minecraft:water"), Map.of("stationary_water", "water"));
		Instant imported = Instant.parse("2026-12-02T00:00:00Z");
		SessionData data = LegacyEditsUtil.read(new StringReader(text), ZoneId.of("Europe/London"), names::resolve, imported);
		assertEquals(2, data.edits().size());
		assertEquals(1, data.warnings().size());
		Edit first = data.edits().get(0);
		assertEquals(Instant.parse("2026-07-01T13:05:09Z"), first.time());
		assertEquals(Action.DESTROYED, first.action());
		assertEquals(BlockId.of("minecraft:diamond_ore"), first.block());
		assertEquals(new BlockPos(104, 12, -330), first.pos());
		assertEquals(LegacyEditsUtil.SOURCE, first.source());
		assertNull(first.replacedBy());
		assertEquals(Action.CREATED, data.edits().get(1).action());
		assertEquals("world_nether", data.edits().get(1).world());
		assertEquals(BlockId.of("minecraft:water"), data.edits().get(1).block());
		Annotation note = data.annotations().get(0);
		assertEquals("&cstart|of tunnel", note.text());
		assertEquals(imported, note.created());
		assertEquals("Europe/London", data.header().get(SessionData.ZONE));
	}

	@Test
	void exportsCsv() throws Exception {
		Edit edit = new Edit(TIME, TimePrecision.EXACT, "Steve", Action.REPLACED, BlockId.of("minecraft:stone"), BlockId.of("minecraft:air"), new BlockPos(1, 2, 3), "world", "coreprotect", "said \"hi\", twice");
		StringWriter out = new StringWriter();
		CsvUtil.write(out, List.of(edit));
		String[] lines = out.toString().split("\r\n");
		assertEquals(CsvUtil.HEADER, lines[0]);
		assertEquals("2026-12-02T03:15:30Z,exact,Steve,replaced,minecraft:stone,minecraft:air,1,2,3,world,coreprotect,\"said \"\"hi\"\", twice\"", lines[1]);
	}
}
