package com.nick22985.forensics.render;

import com.nick22985.forensics.api.BlockId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StyleSheetTest {
	private static final Map<String, List<String>> TAGS = Map.of("minecraft:diamond_ores", List.of("minecraft:diamond_ore", "minecraft:deepslate_diamond_ore"));

	@Test
	void parsesRules() throws StyleException {
		StyleRule rule = StyleRule.parse("#Diamond_Ores color=#FF00FFFF width=3 inset=0.25");
		assertEquals("#minecraft:diamond_ores", rule.selector());
		assertTrue(rule.tag());
		assertEquals(0xFF00FFFF, rule.colour());
		assertEquals(3F, rule.width());
		assertEquals(0.25, rule.inset());
		assertEquals("#minecraft:diamond_ores colour=#FF00FFFF width=3 inset=0.25", rule.format());
		assertEquals(0xFF123456, StyleRule.parse("stone colour=#123456").colour());
	}

	@Test
	void rejectsBadRules() {
		assertThrows(StyleException.class, () -> StyleRule.parse("stone width=99"));
		assertThrows(StyleException.class, () -> StyleRule.parse("stone colour=blue"));
		assertThrows(StyleException.class, () -> StyleRule.parse("stone glow=1"));
		assertThrows(StyleException.class, () -> StyleRule.parse("stone width"));
	}

	@Test
	void firstMatchWins() {
		List<String> problems = new ArrayList<>();
		StyleSheet sheet = StyleSheet.of(List.of("// comment", "", "#minecraft:diamond_ores colour=#FF00FFFF", "minecraft:stone colour=#FF808080", "stone colour=#FF000000", "dirt width=oops", "* colour=#FFFFFF00"),
			tag -> TAGS.getOrDefault(tag, List.of()), problems::add);
		assertEquals(1, problems.size());
		assertEquals(4, sheet.rules().size());
		assertEquals(0xFF00FFFF, sheet.style(BlockId.of("minecraft:deepslate_diamond_ore")).colour());
		assertEquals(0xFF808080, sheet.style(BlockId.of("minecraft:stone")).colour());
		assertEquals(0xFFFFFF00, sheet.style(BlockId.of("minecraft:dirt")).colour());
		assertEquals(0xFFFFFF00, sheet.style(BlockId.unresolved("mystery")).colour());
	}

	@Test
	void fallsBackWithoutCatchAll() {
		StyleSheet sheet = StyleSheet.of(List.of("stone colour=#FF808080"), tag -> List.of(), problem -> {
		});
		assertSame(StyleRule.FALLBACK, sheet.style(BlockId.of("minecraft:dirt")));
	}
}
