package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class TimelineUtilTest {
	private static Edit edit(long second, Action action, BlockId block, BlockId replacedBy) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, "Steve", action, block, replacedBy, new BlockPos(0, 0, 0), "world", "test", null);
	}

	private static Edit item(long second, Action action, String id, int x) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, "Steve", action, BlockId.of(id), null, new BlockPos(x, 64, 0), "world", "test", "x1");
	}

	@Test
	void stepsKeepBlockChangesInTimeOrder() {
		Edit late = edit(5, Action.DESTROYED, BlockId.of("minecraft:stone"), null);
		Edit early = edit(1, Action.CREATED, BlockId.of("minecraft:dirt"), null);
		Edit lever = edit(3, Action.INTERACTED, BlockId.of("minecraft:lever"), null);
		assertEquals(List.of(early, late), TimelineUtil.steps(List.of(late, lever, early), true));
	}

	@Test
	void stepsIncludeDropsAndPickupsWhenAsked() {
		Edit placed = edit(1, Action.CREATED, BlockId.of("minecraft:dirt"), null);
		Edit dropped = item(2, Action.DROPPED, "minecraft:diamond", 0);
		Edit picked = item(3, Action.PICKED_UP, "minecraft:diamond", 0);
		Edit added = item(4, Action.ADDED, "minecraft:diamond", 0);
		assertEquals(List.of(placed, dropped, picked), TimelineUtil.steps(List.of(added, picked, dropped, placed), true));
		assertEquals(List.of(placed), TimelineUtil.steps(List.of(added, picked, dropped, placed), false));
		assertNull(TimelineUtil.before(dropped));
		assertNull(TimelineUtil.after(picked));
	}

	@Test
	void pickupsTakeTheNearestMatchingDrop() {
		Edit diamond = item(1, Action.DROPPED, "minecraft:diamond", 0);
		Edit dirt = item(2, Action.DROPPED, "minecraft:dirt", 1);
		Edit far = item(3, Action.DROPPED, "minecraft:diamond", 50);
		Edit picked = item(4, Action.PICKED_UP, "minecraft:diamond", 2);
		Edit stray = item(5, Action.PICKED_UP, "minecraft:emerald", 0);
		List<Edit> steps = List.of(diamond, dirt, far, picked, stray);
		assertEquals(List.of(diamond, dirt, far), TimelineUtil.onGround(steps, 3));
		assertEquals(List.of(dirt, far), TimelineUtil.onGround(steps, 4));
		assertEquals(List.of(dirt, far), TimelineUtil.onGround(steps, 5));
		assertEquals(diamond, TimelineUtil.pickedFrom(steps, 3));
		assertNull(TimelineUtil.pickedFrom(steps, 4));
		assertNull(TimelineUtil.pickedFrom(steps, 0));
	}

	@Test
	void droppedItemsDespawnAfterFiveMinutes() {
		Edit dropped = item(0, Action.DROPPED, "minecraft:diamond", 0);
		Edit later = item(301, Action.DROPPED, "minecraft:dirt", 0);
		Edit picked = item(302, Action.PICKED_UP, "minecraft:diamond", 0);
		List<Edit> steps = List.of(dropped, later, picked);
		assertEquals(List.of(later), TimelineUtil.onGround(steps, 2));
		assertNull(TimelineUtil.pickedFrom(steps, 2));
	}

	@Test
	void beforeAndAfterStates() {
		Edit placed = edit(1, Action.CREATED, BlockId.of("minecraft:dirt"), null);
		assertEquals(TimelineUtil.AIR, TimelineUtil.before(placed));
		assertEquals("minecraft:dirt", TimelineUtil.after(placed));
		assertTrue(TimelineUtil.placed(placed));
		Edit broken = edit(1, Action.DESTROYED, BlockId.of("minecraft:stone"), null);
		assertEquals("minecraft:stone", TimelineUtil.before(broken));
		assertEquals(TimelineUtil.AIR, TimelineUtil.after(broken));
		assertFalse(TimelineUtil.placed(broken));
		Edit replaced = edit(1, Action.REPLACED, BlockId.of("minecraft:stone"), BlockId.of("minecraft:glass"));
		assertEquals("minecraft:stone", TimelineUtil.before(replaced));
		assertEquals("minecraft:glass", TimelineUtil.after(replaced));
	}

	@Test
	void unresolvedBlocksAreSkipped() {
		assertNull(TimelineUtil.before(edit(1, Action.DESTROYED, BlockId.unresolved("Stone Thing"), null)));
		assertNull(TimelineUtil.after(edit(1, Action.REPLACED, BlockId.of("minecraft:stone"), BlockId.unresolved("Odd"))));
	}

	@Test
	void speedLabels() {
		assertEquals("×5", TimelineUtil.speedLabel(5));
		assertEquals("×0.5", TimelineUtil.speedLabel(0.5));
	}

	@Test
	void clampsIndex() {
		assertEquals(0, TimelineUtil.clamp(-3, 10));
		assertEquals(10, TimelineUtil.clamp(12, 10));
		assertEquals(4, TimelineUtil.clamp(4, 10));
	}
}
