package com.nick22985.forensics.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
class SessionsTest {
	@Test
	void namedWorldsUseTheDimensionTheServerSent() {
		Sessions sessions = new Sessions();
		sessions.server("play.example.net");
		sessions.dimension("minecraft:spawn");
		assertSame(sessions.active(), sessions.sessionFor("play.example.net", "Spawn"));
		assertEquals("minecraft:spawn", sessions.dimensionOf("play.example.net", "Spawn"));
		assertEquals(WorldMap.OVERWORLD, sessions.dimensionOf("play.example.net", "world"));
		assertEquals(WorldMap.OVERWORLD, sessions.dimensionOf("play.example.net", "Resource"));
		assertEquals("minecraft:the_nether", sessions.dimensionOf("play.example.net", "world_nether"));
		assertEquals(WorldMap.OVERWORLD, sessions.dimensionOf("other.example.net", "Spawn"));
		sessions.dimension("minecraft:resource");
		assertEquals("minecraft:resource", sessions.dimensionOf("play.example.net", "Resource"));
		assertEquals("minecraft:spawn", sessions.dimensionOf("play.example.net", "Spawn"));
	}
}
