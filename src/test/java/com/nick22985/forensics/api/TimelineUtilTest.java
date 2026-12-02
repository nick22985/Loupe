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

	@Test
	void stepsKeepBlockChangesInTimeOrder() {
		Edit late = edit(5, Action.DESTROYED, BlockId.of("minecraft:stone"), null);
		Edit early = edit(1, Action.CREATED, BlockId.of("minecraft:dirt"), null);
		Edit lever = edit(3, Action.INTERACTED, BlockId.of("minecraft:lever"), null);
		assertEquals(List.of(early, late), TimelineUtil.steps(List.of(late, lever, early)));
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
