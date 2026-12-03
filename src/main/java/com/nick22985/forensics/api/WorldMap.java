package com.nick22985.forensics.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class WorldMap {
	public static final String NAMESPACE = "minecraft:";
	public static final String OVERWORLD = "minecraft:overworld";
	public static final List<String> DEFAULT_RULES = List.of("*_nether=minecraft:the_nether", "*_the_end=minecraft:the_end", "*=minecraft:overworld");

	private final List<WorldRule> rules;

	public WorldMap(List<WorldRule> rules) {
		this.rules = List.copyOf(rules);
	}

	public static WorldMap defaults() {
		return parse(DEFAULT_RULES);
	}

	public static WorldMap parse(List<String> lines) {
		List<WorldRule> rules = new ArrayList<>();
		for (String line : lines) {
			WorldRule rule = WorldRule.parse(line);
			if (rule != null) {
				rules.add(rule);
			}
		}
		return new WorldMap(rules);
	}

	public String dimension(String world) {
		if (world == null || world.isEmpty()) {
			return OVERWORLD;
		}
		if (world.indexOf(':') > 0) {
			return world;
		}
		for (WorldRule rule : this.rules) {
			if (rule.matches(world)) {
				return rule.dimension();
			}
		}
		return OVERWORLD;
	}

	public List<WorldRule> rules() {
		return Collections.unmodifiableList(this.rules);
	}
}
