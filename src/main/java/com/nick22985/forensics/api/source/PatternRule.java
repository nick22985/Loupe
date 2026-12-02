package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.Action;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record PatternRule(String id, RuleKind kind, Pattern pattern, Set<String> groups, Action action, List<String> examples) {
	private static final Pattern GROUP = Pattern.compile("\\(\\?<([a-zA-Z][a-zA-Z0-9]*)>");

	public static PatternRule of(String id, RuleKind kind, String regex, Action action, List<String> examples) {
		Pattern pattern = Pattern.compile(regex);
		Set<String> groups = new HashSet<>();
		Matcher matcher = GROUP.matcher(regex);
		while (matcher.find()) {
			groups.add(matcher.group(1));
		}
		return new PatternRule(id, kind, pattern, Set.copyOf(groups), action, List.copyOf(examples));
	}

	public Matcher match(String line) {
		Matcher matcher = this.pattern.matcher(line);
		return matcher.matches() ? matcher : null;
	}

	public String group(Matcher matcher, String name) {
		return this.groups.contains(name) ? matcher.group(name) : null;
	}

	public boolean has(String... names) {
		for (String name : names) {
			if (!this.groups.contains(name)) {
				return false;
			}
		}
		return true;
	}
}
