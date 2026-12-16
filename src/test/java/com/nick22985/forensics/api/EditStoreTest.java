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

	private static Edit relative(Instant time) {
		return new Edit(time, TimePrecision.RELATIVE, "Steve", Action.DESTROYED, BlockId.of("minecraft:stone"), null, new BlockPos(1, 12, 0), "world", "test", null);
	}

	@Test
	void matchesRelativeLinesSeenAgain() {
		EditStore store = new EditStore();
		Instant now = Instant.ofEpochSecond(100_000);
		assertTrue(store.add(relative(now.minusSeconds(600)), 1, now));
		assertTrue(store.add(relative(now.minusSeconds(636)), 1, now));
		Instant later = now.plusSeconds(120);
		assertFalse(store.add(relative(later.minusSeconds(740)), 2, later));
		assertFalse(store.add(relative(later.minusSeconds(750)), 2, later));
		assertEquals(2, store.size());
		assertTrue(store.add(relative(later.minusSeconds(5)), 2, later));
		assertTrue(store.add(relative(later.minusSeconds(745)), 2, later));
		assertEquals(4, store.size());
	}

	@Test
	void mergeReturnsTheStoredEditForALineSeenAgain() {
		EditStore store = new EditStore();
		Instant now = Instant.ofEpochSecond(100_000);
		Edit first = relative(now.minusSeconds(600));
		assertEquals(first, store.merge(first, 1, now));
		Instant later = now.plusSeconds(120);
		Edit again = relative(later.minusSeconds(730));
		Edit stored = store.merge(again, 2, later);
		assertEquals(first, stored);
		assertTrue(store.at(again.pos()).contains(stored));
		assertFalse(store.at(again.pos()).contains(again));
	}

	private static Edit taken(Instant time, String world, String amount) {
		return new Edit(time, TimePrecision.RELATIVE, "summ_r", Action.REMOVED, BlockId.of("minecraft:paper"), null, new BlockPos(5138, 133, -1394), world, "test", amount);
	}

	@Test
	void matchesInspectorLinesAgainstLookupWorldNames() {
		EditStore store = new EditStore();
		Instant now = Instant.ofEpochSecond(100_000);
		assertTrue(store.add(taken(now.minusSeconds(3600), "earth", "x64"), 1, now));
		Instant later = now.plusSeconds(30);
		assertFalse(store.add(taken(later.minusSeconds(3630), "minecraft:overworld", "x64"), 2, later));
		assertTrue(store.add(new Edit(Instant.ofEpochSecond(5), TimePrecision.EXACT, "Steve", Action.DESTROYED, BlockId.of("minecraft:stone"), null, new BlockPos(0, 0, 0), "minecraft:overworld", "test", null)));
		assertFalse(store.add(new Edit(Instant.ofEpochSecond(5), TimePrecision.EXACT, "Steve", Action.DESTROYED, BlockId.of("minecraft:stone"), null, new BlockPos(0, 0, 0), "earth", "test", null)));
		assertEquals(2, store.size());
	}

	@Test
	void matchesRelativeLinesByAmount() {
		EditStore store = new EditStore();
		Instant now = Instant.ofEpochSecond(100_000);
		assertTrue(store.add(taken(now.minusSeconds(3600), "earth", "x192"), 1, now));
		assertTrue(store.add(taken(now.minusSeconds(3600), "earth", "x64"), 1, now.plusMillis(1)));
		assertTrue(store.add(taken(now.minusSeconds(3610), "earth", "x64"), 1, now));
		Instant later = now.plusSeconds(90);
		assertFalse(store.add(taken(later.minusSeconds(3690), "earth", "x64"), 2, later));
		assertFalse(store.add(taken(later.minusSeconds(3700), "earth", "x64"), 3, later));
		assertFalse(store.add(taken(later.minusSeconds(3690), "minecraft:overworld", "x192"), 4, later));
		assertEquals(3, store.size());
	}

	@Test
	void fillsInItemsOnEditsSeenAgain() {
		EditStore store = new EditStore();
		Instant now = Instant.ofEpochSecond(100_000);
		assertTrue(store.add(taken(now.minusSeconds(3600), "earth", "x1"), 1, now));
		EditItem boots = new EditItem("MYTHICAL FISHING BOOTS", List.of());
		assertFalse(store.add(taken(now.minusSeconds(3610), "earth", "x1").withItem(boots), 2, now));
		assertEquals(1, store.size());
		assertEquals(boots, store.edits().get(0).item());
		assertEquals(boots, store.at(new BlockPos(5138, 133, -1394)).get(0).item());
		assertEquals(boots, store.player("summ_r").get(0).item());
		assertTrue(store.add(taken(now.minusSeconds(3605), "earth", "x1").withItem(new EditItem("OTHER BOOTS", List.of())), 3, now));
		Edit exact = new Edit(Instant.ofEpochSecond(5), TimePrecision.EXACT, "Steve", Action.ADDED, BlockId.of("minecraft:paper"), null, new BlockPos(0, 0, 0), "world", "test", "x1");
		assertTrue(store.add(exact));
		assertFalse(store.add(exact.withItem(boots)));
		assertEquals(boots, store.at(new BlockPos(0, 0, 0)).get(0).item());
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
