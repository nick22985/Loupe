package com.nick22985.forensics.api;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class BlockNamesTest {
	private static final Set<String> KNOWN = Set.of("minecraft:stone", "minecraft:water", "minecraft:oak_planks", "minecraft:nether_quartz_ore", "minecraft:diamond_ore", "mymod:gem_ore");

	@Test
	void resolvesRegistryIds() {
		BlockNames names = new BlockNames(KNOWN::contains, Map.of());
		assertEquals(BlockId.of("minecraft:stone"), names.resolve("stone"));
		assertEquals(BlockId.of("minecraft:stone"), names.resolve("minecraft:stone"));
		assertEquals(BlockId.of("minecraft:stone"), names.resolve("STONE"));
		assertEquals(BlockId.of("minecraft:stone"), names.resolve("stone:3"));
		assertEquals(BlockId.of("minecraft:diamond_ore"), names.resolve("Diamond Ore"));
		assertEquals(BlockId.of("mymod:gem_ore"), names.resolve("mymod:gem_ore"));
		assertEquals("diamond_ore", names.resolve("diamond_ore").path());
	}

	@Test
	void fallsBackToAliasesThenUnresolved() {
		BlockNames names = new BlockNames(KNOWN::contains, Map.of("stationary_water", "water", "wood", "minecraft:oak_planks"));
		assertEquals(BlockId.of("minecraft:water"), names.resolve("stationary_water"));
		assertEquals(BlockId.of("minecraft:oak_planks"), names.resolve("WOOD"));
		BlockId missing = names.resolve("glowing_redstone_thing");
		assertFalse(missing.resolved());
		assertEquals("glowing_redstone_thing", missing.id());
		assertFalse(names.resolve("othermod:thing").resolved());
	}

	@Test
	void loadsTheBundledAliasTable() throws Exception {
		BlockNames names = BlockNames.fromResource(KNOWN::contains);
		assertEquals(BlockId.of("minecraft:water"), names.resolve("stationary_water"));
		assertEquals(BlockId.of("minecraft:nether_quartz_ore"), names.resolve("quartz_ore"));
		assertTrue(names.resolve("wood").resolved());
	}
}
