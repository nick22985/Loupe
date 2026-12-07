package com.nick22985.designer.template;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class TemplateUtilTest {
	private static final String DATA = "{\"player\":\"Alex\",\"coins\":250,\"rate\":1.5,\"vip\":true,\"rank\":\"gold\",\"muted\":false,"
		+ "\"profile\":{\"level\":12},\"quests\":[{\"name\":\"Mine\",\"done\":3},{\"name\":\"Farm\",\"done\":0}]}";

	@Test
	void fillsPlaceholdersFromPaths() throws JsonException {
		Scope scope = TemplateUtil.data(DATA);
		assertEquals("Hi Alex, 250 coins", TemplateUtil.fill("Hi {player}, {coins} coins", scope));
		assertEquals("Level 12, rate 1.5", TemplateUtil.fill("Level {profile.level}, rate {rate}", scope));
		assertEquals("2 quests, first Mine", TemplateUtil.fill("{quests.size} quests, first {quests.0.name}", scope));
		assertEquals("Guild: none", TemplateUtil.fill("Guild: {guild|none}", scope));
		assertEquals("Guild: {guild}", TemplateUtil.fill("Guild: {guild}", scope));
		assertEquals("{ not a placeholder }", TemplateUtil.fill("{ not a placeholder }", scope));
		assertEquals(8, scope.size());
		assertTrue(TemplateUtil.placeholders("a {b} c"));
		assertFalse(TemplateUtil.placeholders("a {} c"));
	}

	@Test
	void repeatsBindTheEntryAndIndex() throws JsonException {
		Scope scope = TemplateUtil.data(DATA);
		List<Scope> each = TemplateUtil.each("quests", "quest", scope);
		assertEquals(2, each.size());
		assertEquals("2. Farm for Alex", TemplateUtil.fill("{index}. {quest.name} for {player}", each.get(1)));
		assertEquals(1, TemplateUtil.each("", "quest", scope).size());
		assertTrue(TemplateUtil.each("missing", "quest", scope).isEmpty());
		assertEquals("Mine", TemplateUtil.fill("{item.name}", TemplateUtil.each("quests", "", scope).get(0)));
	}

	@Test
	void testsConditions() throws JsonException {
		Scope scope = TemplateUtil.data(DATA);
		assertTrue(TemplateUtil.test("", scope));
		assertTrue(TemplateUtil.test("vip", scope));
		assertTrue(TemplateUtil.test("!muted", scope));
		assertFalse(TemplateUtil.test("guild", scope));
		assertTrue(TemplateUtil.test("coins >= 250", scope));
		assertFalse(TemplateUtil.test("coins > 250", scope));
		assertTrue(TemplateUtil.test("rank == \"gold\"", scope));
		assertTrue(TemplateUtil.test("rank != 'iron'", scope));
		assertTrue(TemplateUtil.test("quests.size == 2 && profile.level < 20", scope));
		assertTrue(TemplateUtil.test("muted || vip", scope));
		assertFalse(TemplateUtil.test("muted || coins < 10", scope));
		Scope quest = TemplateUtil.each("quests", "quest", scope).get(1);
		assertFalse(TemplateUtil.test("quest.done", quest));
		assertTrue(TemplateUtil.test("index == 2", quest));
	}

	@Test
	void fillsTextClicksAndHovers() throws JsonException {
		Scope scope = TemplateUtil.data(DATA);
		Style style = Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.CUSTOM, "demo:claim", Map.of("who", "{player}")))
			.withHoverEvent(HoverEvent.showText(Text.literal("{coins} coins")));
		Text filled = TemplateUtil.fill(Text.literal("Claim, {player}", style), scope);
		assertEquals("Claim, Alex", filled.plain());
		TextSpan span = filled.flatten().get(0);
		assertEquals(Map.of("who", "Alex"), span.style().clickEvent().payload());
		assertEquals("250 coins", span.style().hoverEvent().text().plain());
		Text command = TemplateUtil.fill(Text.literal("Pay", Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, "/pay {player}"))), scope);
		assertEquals("/pay Alex", command.flatten().get(0).style().clickEvent().value());
	}

	@Test
	void rejectsDataThatIsNotAnObject() throws JsonException {
		assertThrows(JsonException.class, () -> TemplateUtil.data("[1, 2]"));
		assertThrows(JsonException.class, () -> TemplateUtil.data("{\"a\":"));
		assertEquals(0, TemplateUtil.data("").size());
	}
}
