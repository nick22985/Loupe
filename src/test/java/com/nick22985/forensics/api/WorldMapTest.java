package com.nick22985.forensics.api;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class WorldMapTest {
	@Test
	void mapsBukkitWorldNames() {
		WorldMap map = WorldMap.defaults();
		assertEquals("minecraft:overworld", map.dimension("world"));
		assertEquals("minecraft:the_nether", map.dimension("world_nether"));
		assertEquals("minecraft:the_end", map.dimension("World_The_End"));
		assertEquals("minecraft:overworld", map.dimension("survival"));
		assertEquals(WorldMap.OVERWORLD, map.dimension(null));
		assertEquals(WorldMap.OVERWORLD, map.dimension(""));
	}

	@Test
	void firstMatchingRuleWins() {
		WorldMap map = WorldMap.parse(List.of("mining*=the_nether", "bad rule", "*=minecraft:overworld"));
		assertEquals(2, map.rules().size());
		assertEquals("minecraft:the_nether", map.dimension("mining_2"));
		assertEquals("minecraft:overworld", map.dimension("spawn"));
	}

	@Test
	void parsesRules() {
		assertNull(WorldRule.parse("nothing"));
		assertNull(WorldRule.parse("=minecraft:overworld"));
		assertEquals("res*=custom:dim", WorldRule.parse("res*=custom:dim").toString());
	}

	@Test
	void sessionsRouteByWorld() {
		Sessions sessions = new Sessions();
		Session nether = sessions.sessionFor("play.example.net", "world_nether");
		assertEquals(new SessionKey("play.example.net", "minecraft:the_nether"), nether.key());
		assertSame(nether, sessions.sessionFor("play.example.net", "survival_nether"));
		assertNull(sessions.active());
		sessions.server("play.example.net");
		sessions.dimension("minecraft:the_nether");
		assertSame(nether, sessions.active());
	}
}
