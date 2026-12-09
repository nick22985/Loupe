package com.nick22985.builder.runner.util;

import com.nick22985.builder.runner.ScriptLine;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
class ScriptUtilTest {
	@Test
	void keepsCommandsWithTheirLineAndSkipsBlanksAndComments() {
		String script = "/rg flag __global__ tnt deny\n\n  # water\r\n  /rg flag __global__ water-flow deny  \n/\n//set stone";
		assertEquals(List.of(
			new ScriptLine(0, "/rg flag __global__ tnt deny"),
			new ScriptLine(3, "/rg flag __global__ water-flow deny"),
			new ScriptLine(5, "//set stone")
		), ScriptUtil.commands(script));
	}

	@Test
	void anEmptyScriptHasNoCommands() {
		assertEquals(List.of(), ScriptUtil.commands(""));
		assertEquals(List.of(), ScriptUtil.commands("\n# only a note\n"));
	}

	@Test
	void timeCountsTheGapsBetweenCommands() {
		assertEquals(0, ScriptUtil.seconds(1, 20));
		assertEquals(33, ScriptUtil.seconds(34, 20));
		assertEquals(3, ScriptUtil.seconds(7, 10));
	}

	@Test
	void namesBecomeSafeFileNames() {
		assertEquals("Global flags", ScriptUtil.clean("  Global   flags "));
		assertEquals("a_b_c", ScriptUtil.clean("a/b\\c"));
		assertEquals("_.hidden", ScriptUtil.clean(".hidden"));
		assertEquals("Région 2 (spawn)", ScriptUtil.clean("Région 2 (spawn)"));
	}

	@Test
	void uniqueNamesCountUpIgnoringCase() {
		assertEquals("Script", ScriptUtil.unique("Script", List.of("Other")));
		assertEquals("Script 2", ScriptUtil.unique("Script", List.of("script")));
		assertEquals("Script 3", ScriptUtil.unique("Script", List.of("Script", "Script 2")));
	}
}
