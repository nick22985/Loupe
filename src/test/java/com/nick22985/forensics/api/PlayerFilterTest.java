package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class PlayerFilterTest {
	private static Edit edit(long second, String player) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, player, Action.CREATED, BlockId.of("minecraft:stone"), null, new BlockPos(0, 0, 0), "world", "test", null);
	}

	@Test
	void emptyFilterShowsEveryone() {
		assertTrue(new PlayerFilter().test(edit(1, "Steve")));
	}

	@Test
	void acceptedPlayersOnly() {
		PlayerFilter filter = new PlayerFilter();
		filter.accept("STEVE");
		assertTrue(filter.test(edit(1, "steve")));
		assertFalse(filter.test(edit(1, "Alex")));
		filter.clearAccepted();
		assertTrue(filter.test(edit(1, "Alex")));
	}

	@Test
	void hiddenPlayers() {
		PlayerFilter filter = new PlayerFilter();
		filter.hide("Alex");
		assertFalse(filter.test(edit(1, "alex")));
		assertTrue(filter.hidden("ALEX"));
		filter.show("alex");
		assertTrue(filter.test(edit(1, "Alex")));
	}

	@Test
	void timeWindowIsInclusive() {
		PlayerFilter filter = new PlayerFilter();
		long revision = filter.revision();
		filter.window(Instant.ofEpochSecond(10), Instant.ofEpochSecond(20));
		assertTrue(filter.revision() > revision);
		assertFalse(filter.test(edit(9, "a")));
		assertTrue(filter.test(edit(10, "a")));
		assertTrue(filter.test(edit(20, "a")));
		assertFalse(filter.test(edit(21, "a")));
		filter.clearWindow();
		assertTrue(filter.test(edit(21, "a")));
	}
}
