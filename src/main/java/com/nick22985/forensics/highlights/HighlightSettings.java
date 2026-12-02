package com.nick22985.forensics.highlights;

import com.nick22985.forensics.highlights.util.HighlightUtil;
import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HighlightSettings {
	public static final String CATEGORY = "highlights";
	private final Setting<Boolean> enabled;
	private final Setting<HighlightScope> scope;
	private final Setting<List<String>> lines;
	private List<String> parsedFrom;
	private List<HighlightRule> rules = List.of();
	private List<String> problems = List.of();
	private long revision;

	public HighlightSettings(ConfigSection config) {
		this.enabled = config.bool("enabled", true).category(CATEGORY).onChange(value -> this.revision++);
		this.scope = config.enumeration("scope", HighlightScope.ALL).category(CATEGORY).onChange(value -> this.revision++);
		this.lines = config.stringList("rules", List.of()).category(CATEGORY).onChange(value -> this.revision++);
	}

	public Setting<Boolean> enabled() {
		return this.enabled;
	}

	public Setting<HighlightScope> scope() {
		return this.scope;
	}

	public long revision() {
		return this.revision;
	}

	public List<String> lines() {
		return this.lines.get();
	}

	public void lines(List<String> lines) {
		this.lines.set(List.copyOf(lines));
	}

	public void add(String line) {
		List<String> next = new ArrayList<>(this.lines());
		next.add(line);
		this.lines(next);
	}

	public void set(int index, String line) {
		List<String> next = new ArrayList<>(this.lines());
		next.set(index, line);
		this.lines(next);
	}

	public void remove(int index) {
		List<String> next = new ArrayList<>(this.lines());
		next.remove(index);
		this.lines(next);
	}

	public synchronized List<HighlightRule> rules() {
		this.parse();
		return this.rules;
	}

	public synchronized List<String> problems() {
		this.parse();
		return this.problems;
	}

	private void parse() {
		List<String> current = this.lines();
		if (current.equals(this.parsedFrom)) {
			return;
		}
		List<String> found = new ArrayList<>();
		this.rules = List.copyOf(HighlightUtil.parse(current, found));
		this.problems = List.copyOf(found);
		this.parsedFrom = List.copyOf(current);
	}
}
