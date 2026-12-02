package com.nick22985.forensics.highlights;

import com.nick22985.forensics.highlights.util.HighlightUtil;
import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.text.TextSpan;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighlightUtilTest {
	@Test
	void parsesStyles() throws HighlightException {
		HighlightStyle bold = HighlightStyle.parse("red+");
		assertEquals(TextColor.of(Formatting.RED), bold.colour());
		assertTrue(bold.bold());
		assertFalse(bold.italic());
		HighlightStyle underlined = HighlightStyle.parse("dark_red_");
		assertEquals(TextColor.of(Formatting.DARK_RED), underlined.colour());
		assertTrue(underlined.underlined());
		assertFalse(HighlightStyle.parse("dark_red").underlined());
		HighlightStyle hex = HighlightStyle.parse("#FF8800/-?=");
		assertEquals(0xFF8800, hex.colour().rgb());
		assertTrue(hex.italic() && hex.strikethrough() && hex.obfuscated() && hex.select());
		HighlightStyle flagsOnly = HighlightStyle.parse("+_");
		assertNull(flagsOnly.colour());
		assertTrue(flagsOnly.bold() && flagsOnly.underlined());
	}

	@Test
	void rejectsBadRules() {
		assertThrows(HighlightException.class, () -> HighlightStyle.parse("blurple"));
		assertThrows(HighlightException.class, () -> HighlightStyle.parse(""));
		assertThrows(HighlightException.class, () -> HighlightRule.parse("red"));
		assertThrows(HighlightException.class, () -> HighlightRule.parse("red ("));
		assertThrows(HighlightException.class, () -> HighlightRule.parse("red= diamond"));
	}

	@Test
	void collectsProblems() {
		List<String> problems = new ArrayList<>();
		List<HighlightRule> rules = HighlightUtil.parse(List.of("// comment", "", "red+ diamond", "nope x", "gold iron"), problems);
		assertEquals(2, rules.size());
		assertEquals(List.of("Rule 4: Unknown colour or flags: nope"), problems);
	}

	@Test
	void stylesMatches() throws HighlightException {
		Text result = HighlightUtil.apply(Text.literal("found diamond and Diamond"), List.of(HighlightRule.parse("red+ (?i)diamond")));
		List<TextSpan> spans = result.flatten();
		assertEquals(List.of("found ", "diamond", " and ", "Diamond"), spans.stream().map(TextSpan::text).toList());
		assertEquals(Style.EMPTY, spans.get(0).style());
		assertEquals(Style.EMPTY.withColor(Formatting.RED).withBold(true), spans.get(1).style());
		assertEquals(spans.get(1).style(), spans.get(3).style());
	}

	@Test
	void selectStylesGroupsOnly() throws HighlightException {
		Text result = HighlightUtil.apply(Text.literal("Steve broke 12 ores"), List.of(HighlightRule.parse("aqua= (\\w+) broke (\\d+)")));
		List<TextSpan> spans = result.flatten();
		assertEquals(List.of("Steve", " broke ", "12", " ores"), spans.stream().map(TextSpan::text).toList());
		assertEquals(Style.EMPTY.withColor(Formatting.AQUA), spans.get(0).style());
		assertEquals(Style.EMPTY, spans.get(1).style());
	}

	@Test
	void keepsClickEventsAndOtherStyles() throws HighlightException {
		ClickEvent click = new ClickEvent(ClickAction.RUN_COMMAND, "/tp 1 2 3");
		Style link = Style.EMPTY.withColor(Formatting.GRAY).withClickEvent(click);
		Text message = Text.join(List.of(Text.literal("Griefer "), Text.literal("at 1 2 3", link)));
		List<TextSpan> spans = HighlightUtil.apply(message, List.of(HighlightRule.parse("_ Grief\\w+ at"))).flatten();
		assertEquals(List.of("Griefer ", "at", " 1 2 3"), spans.stream().map(TextSpan::text).toList());
		assertTrue(spans.get(0).style().isUnderlined());
		assertEquals(click, spans.get(1).style().clickEvent());
		assertTrue(spans.get(1).style().isUnderlined());
		assertEquals(click, spans.get(2).style().clickEvent());
		assertFalse(spans.get(2).style().isUnderlined());
	}

	@Test
	void returnsSameTextWhenNothingMatches() throws HighlightException {
		Text message = Text.literal("nothing here");
		assertSame(message, HighlightUtil.apply(message, List.of(HighlightRule.parse("red diamond"))));
		assertSame(message, HighlightUtil.apply(message, List.of()));
	}

	@Test
	void scopes() {
		assertTrue(HighlightScope.ALL.accepts(ChatKind.PLAYER));
		assertTrue(HighlightScope.PLAYER.accepts(ChatKind.PLAYER));
		assertFalse(HighlightScope.PLAYER.accepts(ChatKind.SYSTEM));
		assertTrue(HighlightScope.SYSTEM.accepts(ChatKind.SYSTEM));
		assertFalse(HighlightScope.ALL.accepts(ChatKind.OVERLAY));
	}
}
