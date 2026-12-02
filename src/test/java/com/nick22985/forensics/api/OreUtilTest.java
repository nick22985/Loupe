package com.nick22985.forensics.api;

import com.nick22985.forensics.api.source.SumRow;
import com.nick22985.forensics.api.util.OreUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreUtilTest {
	private static final OreKind DIAMOND = new OreKind("diamond", 1, Set.of("minecraft:diamond_ore", "minecraft:deepslate_diamond_ore"));
	private static final OreKind IRON = new OreKind("iron", 4, Set.of("minecraft:iron_ore"));
	private static final OreKinds KINDS = new OreKinds(List.of(DIAMOND, IRON));

	private static Edit edit(long second, String block, int x, int y, int z) {
		return edit(second, "steve", Action.DESTROYED, block, x, y, z);
	}

	private static Edit edit(long second, String player, Action action, String block, int x, int y, int z) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, player, action, BlockId.of(block), null, new BlockPos(x, y, z), "world", "test", null);
	}

	@Test
	void groupsDiagonalNeighbours() {
		List<Deposit> deposits = OreUtil.group(List.of(
			edit(1, "minecraft:diamond_ore", 0, 10, 0),
			edit(2, "minecraft:deepslate_diamond_ore", 1, 11, 1),
			edit(3, "minecraft:diamond_ore", 3, 10, 0)), KINDS);
		assertEquals(2, deposits.size());
		int sizes = deposits.get(0).size() * deposits.get(1).size();
		assertEquals(2, sizes);
	}

	@Test
	void mergesWhenABlockBridgesTwoGroups() {
		List<Deposit> deposits = OreUtil.group(List.of(
			edit(1, "minecraft:diamond_ore", 0, 10, 0),
			edit(2, "minecraft:diamond_ore", 2, 10, 0),
			edit(3, "minecraft:diamond_ore", 1, 10, 0)), KINDS);
		assertEquals(1, deposits.size());
		assertEquals(3, deposits.get(0).size());
		assertEquals(Instant.ofEpochSecond(1), deposits.get(0).first());
		assertEquals(Instant.ofEpochSecond(3), deposits.get(0).last());
	}

	@Test
	void keepsTouchingKindsApart() {
		List<Deposit> deposits = OreUtil.group(List.of(
			edit(1, "minecraft:diamond_ore", 0, 10, 0),
			edit(2, "minecraft:iron_ore", 1, 10, 0)), KINDS);
		assertEquals(2, deposits.size());
	}

	@Test
	void ignoresPlacedOreAndStone() {
		List<Deposit> deposits = OreUtil.group(List.of(
			edit(1, "steve", Action.CREATED, "minecraft:diamond_ore", 0, 10, 0),
			edit(2, "minecraft:stone", 5, 10, 0)), KINDS);
		assertTrue(deposits.isEmpty());
	}

	@Test
	void labelsTheTopBlock() {
		List<Deposit> deposits = OreUtil.group(List.of(
			edit(1, "minecraft:diamond_ore", 0, 10, 0),
			edit(2, "minecraft:diamond_ore", 0, 11, 0)), KINDS);
		assertEquals(12.5, deposits.get(0).label().y());
		assertEquals(0.5, deposits.get(0).label().x());
	}

	@Test
	void numbersByImportanceThenTime() {
		List<Deposit> grouped = OreUtil.group(List.of(
			edit(1, "minecraft:iron_ore", 0, 10, 0),
			edit(2, "minecraft:diamond_ore", 10, 10, 0),
			edit(3, "minecraft:diamond_ore", 20, 10, 0)), KINDS);
		List<Deposit> important = OreUtil.number(grouped, OreOrder.IMPORTANCE);
		assertEquals("diamond", important.get(0).kind().id());
		assertEquals(1, important.get(0).number());
		assertEquals(Instant.ofEpochSecond(2), important.get(0).first());
		assertEquals("iron", important.get(2).kind().id());
		List<Deposit> timed = OreUtil.number(grouped, OreOrder.TIME);
		assertEquals("iron", timed.get(0).kind().id());
		assertEquals(3, timed.get(2).number());
	}

	@Test
	void splitsPeriodsOnTheGap() {
		List<Edit> edits = new ArrayList<>();
		long[] times = {0, 60, 120, 1000, 1060, 1120, 1180, 5000};
		for (int i = 0; i < times.length; i++) {
			edits.add(edit(times[i], "minecraft:diamond_ore", i * 10, 10, 0));
		}
		List<Deposit> deposits = OreUtil.group(edits, KINDS);
		List<RatioPeriod> periods = OreUtil.periods(deposits, Duration.ofMinutes(7), 3);
		assertEquals(2, periods.size());
		assertEquals(3, periods.get(0).deposits().size());
		assertEquals(Instant.ofEpochSecond(1000), periods.get(1).from());
		assertEquals(Instant.ofEpochSecond(1180), periods.get(1).to());
		assertEquals(4, periods.get(1).deposits().size());
	}

	@Test
	void picksDepositsMinedByThePlayer() {
		List<Deposit> deposits = OreUtil.group(List.of(
			edit(1, "Steve", Action.DESTROYED, "minecraft:diamond_ore", 0, 10, 0),
			edit(2, "alex", Action.DESTROYED, "minecraft:diamond_ore", 10, 10, 0),
			edit(3, "steve", Action.DESTROYED, "minecraft:iron_ore", 20, 10, 0)), KINDS);
		List<Deposit> mined = OreUtil.mined(deposits, "steve", List.of("minecraft:diamond_ore"));
		assertEquals(1, mined.size());
		assertEquals(Instant.ofEpochSecond(1), mined.get(0).first());
	}

	@Test
	void talliesHostAndOre() {
		RatioTally tally = OreUtil.tally(List.of(
			new SumRow(BlockId.of("minecraft:stone"), 0, 300, "sum"),
			new SumRow(BlockId.of("minecraft:deepslate"), 5, 100, "sum"),
			new SumRow(BlockId.of("minecraft:diamond_ore"), 0, 8, "sum"),
			new SumRow(BlockId.of("minecraft:dirt"), 0, 50, "sum")),
			List.of("minecraft:stone", "minecraft:deepslate"), List.of("minecraft:diamond_ore"));
		assertEquals(400, tally.host());
		assertEquals(8, tally.ore());
		assertEquals(50, tally.ratio());
		assertEquals(0, RatioTally.EMPTY.ratio());
	}
}
