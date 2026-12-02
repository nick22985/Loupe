package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.ReportUtil;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class ReportUtilTest {
	private static Edit edit(long second, String player, Action action, String block) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, player, action, BlockId.of(block), null, new BlockPos((int) second, 12, 0), "world", "test", null);
	}

	@Test
	void markdownCoversPlayersOresNotesAndTimeline() {
		Edit ore = edit(60, "Steve", Action.DESTROYED, "minecraft:diamond_ore");
		List<Edit> edits = List.of(edit(120, "Alex|Two", Action.CREATED, "minecraft:stone"), ore, edit(0, "Steve", Action.DESTROYED, "minecraft:stone"));
		Deposit deposit = new Deposit(new OreKind("diamond", 1, Set.of("minecraft:diamond_ore")), List.of(ore), ore.time(), ore.time(), List.of("Steve"), new Position(60, 12, 0), 1);
		List<Annotation> notes = List.of(new Annotation(new BlockPos(1, 2, 3), "world", Instant.EPOCH, "tunnel\nstarts here"));
		Report report = new Report("case", "play.example.net", "minecraft:overworld", ZoneId.of("UTC"), Instant.ofEpochSecond(3600), edits, List.of(deposit), notes, "screenshot.png");
		String md = ReportUtil.markdown(report);
		assertTrue(md.startsWith("# Forensics report: case\n"));
		assertTrue(md.contains("| Edits | 3 |"));
		assertTrue(md.contains("| Span | 2m 0s |"));
		assertTrue(md.contains("![Screenshot](screenshot.png)"));
		assertTrue(md.contains("| Steve | 2 | 2 | 0 | 0 | 1 | 1970-01-01 00:00:00 | 1970-01-01 00:01:00 |"));
		assertTrue(md.contains("| Alex\\|Two | 1 | 0 | 1 | 0 | 0 |"));
		assertTrue(md.contains("| 1 | diamond | 1 | 60 12 0 | 1970-01-01 00:01:00 | Steve |"));
		assertTrue(md.contains("| 1 2 3 | tunnel starts here |"));
		assertTrue(md.indexOf("| 1970-01-01 00:00:00 | Steve | destroyed | stone | 0 12 0 |") < md.indexOf("| 1970-01-01 00:02:00 | Alex\\|Two | created | stone | 120 12 0 |"));
	}

	@Test
	void emptyReportSkipsSections() {
		String md = ReportUtil.markdown(new Report("empty", "s", "d", ZoneId.of("UTC"), Instant.EPOCH, List.of(), List.of(), List.of(), null));
		assertFalse(md.contains("## Players"));
		assertFalse(md.contains("## Timeline"));
		assertFalse(md.contains("Screenshot"));
	}

	@Test
	void spansReadNaturally() {
		assertEquals("45s", ReportUtil.span(Duration.ofSeconds(45)));
		assertEquals("1h 30m", ReportUtil.span(Duration.ofMinutes(90)));
		assertEquals("3d 2h", ReportUtil.span(Duration.ofHours(74)));
	}
}
