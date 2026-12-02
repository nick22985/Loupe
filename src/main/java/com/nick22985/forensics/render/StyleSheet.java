package com.nick22985.forensics.render;

import com.nick22985.forensics.api.BlockId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class StyleSheet {
	private final List<StyleRule> rules;
	private final Function<String, List<String>> tags;
	private final Map<String, Set<String>> members = new HashMap<>();
	private final Map<String, StyleRule> cache = new HashMap<>();

	public StyleSheet(List<StyleRule> rules, Function<String, List<String>> tags) {
		this.rules = List.copyOf(rules);
		this.tags = tags;
	}

	public static StyleSheet of(List<String> lines, Function<String, List<String>> tags, Consumer<String> problems) {
		List<StyleRule> rules = new ArrayList<>();
		for (String line : lines) {
			if (line.isBlank() || line.trim().startsWith("//")) {
				continue;
			}
			try {
				rules.add(StyleRule.parse(line));
			} catch (StyleException e) {
				problems.accept(line.trim() + ": " + e.getMessage());
			}
		}
		return new StyleSheet(rules, tags);
	}

	public List<StyleRule> rules() {
		return this.rules;
	}

	public StyleRule style(BlockId block) {
		String id = block.resolved() ? block.id() : null;
		return this.cache.computeIfAbsent(id == null ? "" : id, key -> this.find(id));
	}

	private StyleRule find(String id) {
		for (StyleRule rule : this.rules) {
			if (rule.selector().equals(StyleRule.ANY)) {
				return rule;
			}
			if (id == null) {
				continue;
			}
			if (rule.tag() ? this.members(rule.selector().substring(1)).contains(id) : rule.selector().equals(id)) {
				return rule;
			}
		}
		return StyleRule.FALLBACK;
	}

	private Set<String> members(String tag) {
		return this.members.computeIfAbsent(tag, key -> new HashSet<>(this.tags.apply(key)));
	}
}
