package com.nick22985.designer.glyph;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class SpaceSetTest {
	private static SpaceSet powers() {
		SpaceSet set = new SpaceSet("demo:space");
		int codepoint = 0xF000;
		for (int advance = 1; advance <= 64; advance *= 2) {
			set.add(advance, codepoint++);
			set.add(-advance, codepoint++);
		}
		return set;
	}

	@Test
	void findsTheShortestRun() {
		SpaceSet set = powers();
		assertEquals(0, set.run(0).advance());
		SpaceRun run = set.run(37);
		assertEquals(37, run.advance());
		assertEquals(3, run.text().length());
		SpaceRun back = set.run(-63);
		assertEquals(-63, back.advance());
		assertEquals(2, back.text().length());
		assertEquals(200, set.run(200).advance());
	}

	@Test
	void stepsBackBeforeStepsForward() {
		SpaceSet set = powers();
		SpaceRun run = set.run(127);
		assertEquals(127, run.advance());
		assertEquals(3, run.text().length());
		assertEquals(1, (run.text().charAt(0) - 0xF000) % 2);
		assertTrue(set.negative());
		SpaceSet forward = new SpaceSet("demo:space");
		forward.add(4, 0xF000);
		assertFalse(forward.negative());
	}

	@Test
	void fallsBackToTheNearestReachableAdvance() {
		SpaceSet set = new SpaceSet("demo:space");
		set.add(4, 0xF000);
		set.add(' ', 4);
		assertEquals(8, set.run(9).advance());
		assertEquals(0, set.run(-3).advance());
		assertTrue(new SpaceSet("x").run(5).text().isEmpty());
	}
}
