package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.InsightUtil;
import com.nick22985.forensics.api.util.OreUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InsightUtilTest {
	private static final OreKinds KINDS = new OreKinds(List.of(new OreKind("diamond", 1, Set.of("minecraft:diamond_ore"))));
	private static final Duration GAP = Duration.ofMinutes(5);

	private static Edit edit(long second, String block, int x, int y, int z) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, "steve", Action.DESTROYED, BlockId.of(block), null, new BlockPos(x, y, z), "world", "test", null);
	}

	private static List<Edit> straightTunnel(long start, int fromX, int length) {
		List<Edit> edits = new ArrayList<>();
		for (int i = 0; i < length; i++) {
			edits.add(edit(start + i * 2L, "minecraft:stone", fromX + i, 10, 0));
		}
		return edits;
	}

	@Test
	void beelineTunnelLooksSuspicious() {
		List<Edit> edits = new ArrayList<>(straightTunnel(0, 0, 20));
		edits.add(edit(41, "minecraft:diamond_ore", 20, 10, 0));
		edits.addAll(straightTunnel(3600, 100, 20));
		edits.add(edit(3641, "minecraft:diamond_ore", 120, 10, 0));
		List<Deposit> deposits = OreUtil.group(edits, KINDS);
		Insight insight = InsightUtil.insight("Steve", edits, deposits, GAP);
		assertEquals(2, insight.deposits());
		assertEquals(40, insight.tunnelBlocks());
		assertEquals(1.0, insight.straightness(), 1e-9);
		assertEquals(1.0, insight.beeline(), 1e-9);
		assertTrue(insight.suspicious());
		assertEquals(2D / 60D, insight.hours(), 1e-9);
		assertEquals(60D, insight.depositsPerHour(), 1e-9);
		assertEquals("100%", InsightUtil.percent(insight.beeline()));
	}

	@Test
	void wanderingTunnelIsNot() {
		List<Edit> edits = new ArrayList<>();
		int[][] path = {{0, 0}, {1, 0}, {1, 1}, {0, 1}, {0, 2}, {1, 2}, {1, 3}, {0, 3}, {0, 4}, {1, 4}};
		for (int i = 0; i < path.length; i++) {
			edits.add(edit(i, "minecraft:stone", path[i][0], 10, path[i][1]));
		}
		edits.add(edit(20, "minecraft:diamond_ore", 0, 10, -3));
		Insight insight = InsightUtil.insight("steve", edits, OreUtil.group(edits, KINDS), GAP);
		assertTrue(insight.straightness() < 0.5);
		assertTrue(insight.beeline() < 0.5);
		assertFalse(insight.suspicious());
	}

	@Test
	void splitsRunsOnGapsAndJumps() {
		List<Edit> edits = new ArrayList<>(straightTunnel(0, 0, 3));
		edits.addAll(straightTunnel(1000, 0, 3));
		edits.addAll(straightTunnel(1010, 50, 3));
		assertEquals(3, InsightUtil.runs(edits, GAP).size());
		assertEquals(Insight.UNKNOWN, InsightUtil.straightness(InsightUtil.runs(edits, GAP)));
	}

	@Test
	void unknownWithoutData() {
		Insight insight = InsightUtil.insight("nobody", List.of(), List.of(), GAP);
		assertEquals(0, insight.deposits());
		assertEquals(Insight.UNKNOWN, insight.depositsPerHour());
		assertEquals("?", InsightUtil.rate(insight.depositsPerHour()));
		assertEquals("?", InsightUtil.percent(insight.beeline()));
		assertFalse(insight.suspicious());
	}
}
