package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

	@Test
	void kindsAndBlocks() {
		PlayerFilter filter = new PlayerFilter();
		Edit kill = new Edit(Instant.ofEpochSecond(1), TimePrecision.EXACT, "Steve", Action.KILLED, BlockId.of("minecraft:cow"), null, new BlockPos(0, 0, 0), "world", "test", null);
		filter.actions(List.of(Action.KILLED, Action.PICKED_UP));
		assertTrue(filter.test(kill));
		assertFalse(filter.test(edit(1, "Steve")));
		filter.block("minecraft:zombie");
		assertFalse(filter.test(kill));
		filter.block("minecraft:cow");
		assertTrue(filter.test(kill));
		filter.actions(List.of());
		filter.block(null);
		assertTrue(filter.test(edit(1, "Steve")));
	}

	@Test
	void tracingSeveralItemsKeepsEachOfThem() {
		PlayerFilter filter = new PlayerFilter();
		Edit helmet = item(100, Action.REMOVED, "minecraft:netherite_helmet", new EditItem("VALHALLA HELMET", List.of("ID: #7")));
		Edit elytra = item(50, Action.DROPPED, "minecraft:elytra", null);
		filter.trace(List.of(helmet, elytra), Duration.ofSeconds(10));
		assertEquals(Instant.ofEpochSecond(40), filter.from());
		assertTrue(filter.test(item(200, Action.ADDED, "minecraft:netherite_helmet", new EditItem("VALHALLA HELMET", List.of("ID: #7")))));
		assertFalse(filter.test(item(200, Action.ADDED, "minecraft:netherite_helmet", new EditItem("OTHER HELMET", List.of("ID: #8")))));
		assertTrue(filter.test(item(200, Action.PICKED_UP, "minecraft:elytra", null)));
		assertFalse(filter.test(item(200, Action.ADDED, "minecraft:diamond", null)));
		assertFalse(filter.test(item(30, Action.ADDED, "minecraft:elytra", null)));
		filter.block(null);
		assertFalse(filter.listOnly());
		assertEquals(2, filter.list().size());
		assertTrue(filter.test(item(200, Action.ADDED, "minecraft:diamond", null)));
	}

	@Test
	void theItemListAddsOnceAndFiltersOnlyWhenAsked() {
		PlayerFilter filter = new PlayerFilter();
		Edit first = item(100, Action.REMOVED, "minecraft:netherite_sword", new EditItem("SVA", List.of("ID: #1")));
		Edit again = item(150, Action.ADDED, "minecraft:netherite_sword", new EditItem("SVA", List.of("ID: #1")));
		Edit second = item(100, Action.REMOVED, "minecraft:netherite_sword", new EditItem("SVA", List.of("ID: #2")));
		Edit other = item(100, Action.REMOVED, "minecraft:netherite_sword", new EditItem("SVA", List.of("ID: #3")));
		assertEquals(2, filter.add(List.of(first, again, second)));
		assertEquals(2, filter.list().size());
		assertTrue(filter.listed(again));
		assertFalse(filter.listed(other));
		assertTrue(filter.test(other));
		filter.listOnly(true);
		assertFalse(filter.test(other));
		assertTrue(filter.test(second));
		filter.remove(again);
		assertFalse(filter.test(first));
		filter.remove(second);
		assertFalse(filter.listOnly());
		assertTrue(filter.test(other));
	}

	@Test
	void idsKeepsOnlyItemsWithAnId() {
		PlayerFilter filter = new PlayerFilter();
		Edit helmet = item(100, Action.REMOVED, "minecraft:netherite_helmet", new EditItem("VALHALLA HELMET", List.of("ID: #7")));
		Edit named = item(100, Action.REMOVED, "minecraft:netherite_helmet", new EditItem("PLAIN HELMET", List.of("Lure III")));
		Edit elytra = item(100, Action.DROPPED, "minecraft:elytra", null);
		filter.ids(true);
		assertTrue(filter.test(helmet));
		assertFalse(filter.test(named));
		assertFalse(filter.test(elytra));
		filter.trace(List.of(helmet), Duration.ZERO);
		assertTrue(filter.ids());
		filter.trace(List.of(elytra), Duration.ZERO);
		assertFalse(filter.ids());
	}

	@Test
	void theItemListIsSharedBetweenSessionsAndSaved(@TempDir Path dir) throws Exception {
		Sessions sessions = new Sessions();
		Session overworld = sessions.session(new SessionKey("server", "overworld"));
		Session nether = sessions.session(new SessionKey("server", "the_nether"));
		Edit sword = item(100, Action.REMOVED, "minecraft:netherite_sword", new EditItem("SVA", List.of("ID: #3", "UUID: 3f2a9c1e-7b44-4d2a-9e61-0c5b8d7a1f30")));
		long before = nether.filter().revision();
		overworld.filter().add(List.of(sword));
		assertEquals(1, nether.filter().list().size());
		assertTrue(nether.filter().revision() > before);
		Path file = dir.resolve("item-list.fsn");
		sessions.itemList().save(file);
		ItemList loaded = new ItemList();
		loaded.load(file);
		assertEquals(1, loaded.items().size());
		assertTrue(loaded.listed(item(200, Action.ADDED, "minecraft:netherite_sword", new EditItem("Renamed", List.of("ID: #3")))));
		assertFalse(loaded.listed(item(200, Action.ADDED, "minecraft:netherite_sword", new EditItem("SVA", List.of("ID: #4")))));
	}

	private static Edit item(long second, Action action, String block, EditItem item) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, "Steve", action, BlockId.of(block), null, new BlockPos(0, 0, 0), "world", "test", null, item);
	}
}
