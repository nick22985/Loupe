package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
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
class EditStoreTest {
	private static Edit edit(long second, String player, int x, int z) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, player, Action.DESTROYED, BlockId.of("minecraft:diamond_ore"), null, new BlockPos(x, 12, z), "world", "test", null);
	}

	@Test
	void dropsDuplicatesIgnoringPlayerCase() {
		EditStore store = new EditStore();
		assertTrue(store.add(edit(10, "Steve", 1, 1)));
		assertFalse(store.add(edit(10, "Steve", 1, 1)));
		assertFalse(store.add(edit(10, "steve", 1, 1)));
		assertTrue(store.add(edit(11, "Steve", 1, 1)));
		assertEquals(2, store.size());
		assertEquals(1, store.addAll(List.of(edit(10, "Steve", 1, 1), edit(12, "Steve", 1, 1))));
	}

	@Test
	void keepsEditsInTimeOrder() {
		EditStore store = new EditStore();
		store.add(edit(30, "a", 0, 0));
		store.add(edit(10, "a", 0, 0));
		store.add(edit(20, "b", 0, 0));
		store.add(edit(20, "c", 0, 0));
		List<Edit> edits = store.edits();
		for (int i = 1; i < edits.size(); i++) {
			assertFalse(edits.get(i).time().isBefore(edits.get(i - 1).time()));
		}
		assertEquals(10, edits.get(0).time().getEpochSecond());
		assertEquals(30, edits.get(3).time().getEpochSecond());
	}

	@Test
	void queriesByChunk() {
		EditStore store = new EditStore();
		store.add(edit(1, "a", 0, 0));
		store.add(edit(2, "a", 15, 15));
		store.add(edit(3, "a", 16, 0));
		store.add(edit(4, "a", -1, -1));
		store.add(edit(5, "a", 160, 160));
		assertEquals(2, store.chunk(0, 0).size());
		assertEquals(1, store.chunk(1, 0).size());
		assertEquals(1, store.chunk(-1, -1).size());
		assertEquals(0, store.chunk(5, 5).size());
		assertEquals(4, store.around(0, 0, 1).size());
		assertEquals(5, store.around(0, 0, 10).size());
		assertEquals(1, store.around(10, 10, 0).size());
	}

	@Test
	void removesAPlayer() {
		EditStore store = new EditStore();
		store.add(edit(1, "Steve", 0, 0));
		store.add(edit(2, "Alex", 0, 0));
		store.add(edit(3, "Steve", 40, 0));
		long revision = store.revision();
		assertEquals(2, store.removePlayer("STEVE"));
		assertTrue(store.revision() > revision);
		assertEquals(1, store.size());
		assertEquals(0, store.chunk(2, 0).size());
		assertEquals(Map.of("Alex", 1), store.players());
		assertTrue(store.add(edit(1, "Steve", 0, 0)));
	}

	@Test
	void stepsThroughOnePlayersEdits() {
		EditStore store = new EditStore();
		Edit first = edit(1, "Steve", 0, 0);
		Edit other = edit(2, "Alex", 0, 0);
		Edit second = edit(3, "Steve", 1, 0);
		store.add(second);
		store.add(other);
		store.add(first);
		assertEquals(second, store.next(first));
		assertEquals(first, store.previous(second));
		assertNull(store.previous(first));
		assertNull(store.next(second));
		assertEquals(Map.of("Steve", 2, "Alex", 1), store.players());
	}

	@Test
	void selectionFollowsTheStore() {
		Session session = new Session(new SessionKey("server", WorldMap.OVERWORLD));
		Edit first = edit(1, "Steve", 0, 0);
		Edit second = edit(2, "Steve", 0, 0);
		session.store().add(first);
		session.store().add(second);
		Selection selection = new Selection();
		selection.select(session, first);
		assertTrue(selection.step(1));
		assertEquals(second, selection.edit());
		assertFalse(selection.step(1));
		session.store().clear();
		assertNull(selection.edit());
	}
}
