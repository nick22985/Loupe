package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.FlowUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
class FlowUtilTest {
	private static final BlockPos CHEST = new BlockPos(0, 64, 0);
	private static final BlockPos BARREL = new BlockPos(10, 64, 0);
	private static final BlockPos HOPPER = new BlockPos(20, 64, 0);

	private static Edit edit(long minute, String player, Action action, String block, BlockPos pos) {
		return new Edit(Instant.ofEpochSecond(minute * 60), TimePrecision.EXACT, player, action, BlockId.of("minecraft:" + block), null, pos, "world", "test", "x1");
	}

	@Test
	void followsItemsFromOneContainerToAnother() {
		List<ItemFlow> flows = FlowUtil.flows(List.of(
			edit(0, "Steve", Action.REMOVED, "paper", CHEST),
			edit(1, "Steve", Action.ADDED, "paper", BARREL),
			edit(2, "Steve", Action.REMOVED, "paper", CHEST),
			edit(3, "steve", Action.ADDED, "paper", BARREL),
			edit(3, "Alex", Action.ADDED, "paper", HOPPER),
			edit(4, "Steve", Action.ADDED, "diamond", HOPPER),
			edit(30, "Steve", Action.ADDED, "paper", HOPPER)), FlowUtil.WINDOW);
		assertEquals(List.of(new ItemFlow("steve", CHEST, BARREL, 2)), flows);
	}

	@Test
	void keepsCustomItemsApart() {
		Edit taken = edit(0, "Steve", Action.REMOVED, "netherite_boots", CHEST).withItem(new EditItem("MYTHICAL FISHING BOOTS", List.of()));
		Edit plain = edit(1, "Steve", Action.ADDED, "netherite_boots", BARREL);
		Edit named = plain.withItem(new EditItem("MYTHICAL FISHING BOOTS", List.of())).at(HOPPER, "world");
		assertEquals(List.of(new ItemFlow("Steve", CHEST, HOPPER, 1)), FlowUtil.flows(List.of(taken, plain, named), FlowUtil.WINDOW));
	}

	@Test
	void followsTheSameItemById() {
		Edit first = edit(0, "Steve", Action.REMOVED, "netherite_boots", CHEST).withItem(new EditItem("MYTHICAL FISHING BOOTS", List.of("ID: #101")));
		Edit second = edit(1, "Steve", Action.REMOVED, "netherite_boots", HOPPER).withItem(new EditItem("MYTHICAL FISHING BOOTS", List.of("ID: #202")));
		Edit put = edit(2, "Steve", Action.ADDED, "netherite_boots", BARREL).withItem(new EditItem("MYTHICAL FISHING BOOTS", List.of("ID: #101")));
		assertEquals(List.of(new ItemFlow("Steve", CHEST, BARREL, 1)), FlowUtil.flows(List.of(first, second, put), FlowUtil.WINDOW));
	}
}
