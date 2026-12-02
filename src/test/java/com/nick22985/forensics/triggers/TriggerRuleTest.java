package com.nick22985.forensics.triggers;

import com.nick22985.forensics.triggers.util.TriggerUtil;
import com.nick22985.lib.hook.ChatKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class TriggerRuleTest {
	@Test
	void parsesAndFormats() throws TriggerException {
		TriggerRule rule = TriggerRule.parse("on Region | system | *.example.com, play.test | 5 | command /region info {region} | ^Applicable regions: (?<region>[\\w\\-]+)");
		assertTrue(rule.enabled());
		assertEquals("Region", rule.name());
		assertEquals(TriggerScope.SYSTEM, rule.scope());
		assertEquals(List.of("*.example.com", "play.test"), rule.servers());
		assertEquals(5, rule.cooldown());
		assertEquals(TriggerActionKind.COMMAND, rule.action().kind());
		assertEquals("/region info {region}", rule.action().argument());
		assertEquals(rule.format(), TriggerRule.parse(rule.format()).format());
		assertEquals("off Region | system | *.example.com,play.test | 5 | command /region info {region} | ^Applicable regions: (?<region>[\\w\\-]+)", rule.withEnabled(false).format());
	}

	@Test
	void keepsPipesInThePattern() throws TriggerException {
		TriggerRule rule = TriggerRule.parse("off Either | all | | 0 | notify | (?i)a|b");
		assertEquals("(?i)a|b", rule.pattern().pattern());
		assertEquals(List.of("*"), rule.servers());
		assertEquals(TriggerActionKind.NOTIFY, rule.action().kind());
		assertEquals("notify", rule.action().format());
	}

	@Test
	void rejectsBadRules() {
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on Short | all | * | 0 | notify"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("maybe X | all | * | 0 | notify | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on | all | * | 0 | notify | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | everyone | * | 0 | notify | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | soon | notify | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 90000 | notify | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 0 | shout | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 0 | display sideways | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 0 | command | x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 0 | notify | (x"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 0 | command /tp {2} | (x)"));
		assertThrows(TriggerException.class, () -> TriggerRule.parse("on X | all | * | 0 | command /tp {who} | (x)"));
	}

	@Test
	void collectsProblems() {
		List<String> problems = new ArrayList<>();
		List<TriggerRule> rules = TriggerUtil.parse(List.of("// note", "", "on A | all | * | 0 | notify | a", "broken"), problems);
		assertEquals(1, rules.size());
		assertEquals(1, problems.size());
		assertTrue(problems.get(0).startsWith("Trigger 4: "));
	}

	@Test
	void shippedRulesParse() {
		List<String> problems = new ArrayList<>();
		List<TriggerRule> rules = TriggerUtil.parse(TriggerSettings.SHIPPED, problems);
		assertEquals(List.of(), problems);
		assertEquals(TriggerSettings.SHIPPED.size(), rules.size());
		assertTrue(rules.stream().noneMatch(TriggerRule::enabled));
		Matcher region = rules.get(0).pattern().matcher("Applicable regions: spawn-north");
		assertTrue(region.find());
		assertEquals("/region info spawn-north", TriggerUtil.fill(rules.get(0).action().argument(), region));
		assertTrue(rules.get(4).pattern().matcher("You are no longer on duty").find());
		assertTrue(rules.get(4).pattern().matcher("You are now off duty").find());
	}

	@Test
	void fillsAndCleans() {
		Matcher match = Pattern.compile("(\\S+) said (?<what>.+)").matcher("Bob said hi; /op me");
		assertTrue(match.find());
		assertEquals("/msg Bob hiopme", TriggerUtil.fill("/msg {1} {what}", match));
		assertEquals("", TriggerUtil.fill("{3}", match));
		assertEquals("a-b_c.1:2,#+x", TriggerUtil.clean("a-b_c.1:2,#+ \"x\""));
		assertEquals("", TriggerUtil.clean(null));
		assertEquals("region info x", TriggerUtil.command(" /region info x "));
		assertNull(TriggerUtil.missingGroup("{1} {name}", Pattern.compile("(?<name>a)")));
		assertEquals("2", TriggerUtil.missingGroup("{2}", Pattern.compile("(a)")));
	}

	@Test
	void matchesGlobs() {
		assertTrue(TriggerUtil.glob("*", "play.example.com"));
		assertTrue(TriggerUtil.glob("*.EXAMPLE.com", "play.example.com"));
		assertTrue(TriggerUtil.glob("play?.test", "play1.test"));
		assertFalse(TriggerUtil.glob("*.example.com", "example.com"));
		assertFalse(TriggerUtil.glob("a.b", "axb"));
		assertFalse(TriggerUtil.glob("*", null));
	}

	@Test
	void editsOverrides() {
		List<String> lines = TriggerUtil.override(List.of("ModMode on off"), "Duties on", true);
		assertEquals(List.of("ModMode on off", "Duties on on"), lines);
		Map<String, Boolean> overrides = TriggerUtil.overrides(lines);
		assertEquals(Boolean.FALSE, overrides.get("modmode on"));
		assertEquals(Boolean.TRUE, overrides.get("duties on"));
		assertEquals(List.of("Duties on on"), TriggerUtil.override(lines, "MODMODE ON", null));
		assertEquals(List.of("ModMode on off", "duties on off"), TriggerUtil.override(lines, "duties on", false));
	}

	@Test
	void scopesFilterKinds() {
		assertTrue(TriggerScope.ALL.accepts(ChatKind.PLAYER));
		assertTrue(TriggerScope.PLAYER.accepts(ChatKind.PLAYER));
		assertFalse(TriggerScope.PLAYER.accepts(ChatKind.SYSTEM));
		assertTrue(TriggerScope.SYSTEM.accepts(ChatKind.SYSTEM));
		assertFalse(TriggerScope.SYSTEM.accepts(ChatKind.PLAYER));
	}
}
