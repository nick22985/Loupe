package com.nick22985.forensics.triggers;

import com.nick22985.forensics.triggers.util.TriggerUtil;
import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TriggerSettings {
	public static final String CATEGORY = "triggers";
	public static final List<String> SHIPPED = List.of(
		"off WorldGuard region info | system | * | 5 | command /region info {region} | ^Applicable regions: (?<region>[\\w\\-]+)",
		"off ModMode on | system | * | 0 | display on | (?i)^you are now in modmode",
		"off ModMode off | system | * | 0 | display off | (?i)^you are no longer in modmode",
		"off Duties on | system | * | 0 | display on | (?i)^you are now on duty",
		"off Duties off | system | * | 0 | display off | (?i)^you are (?:now off|no longer on) duty");
	private final Setting<List<String>> lines;
	private List<String> parsedFrom;
	private List<TriggerRule> rules = List.of();
	private List<String> problems = List.of();
	private long revision;

	public TriggerSettings(ConfigSection config) {
		this.lines = config.stringList("rules", SHIPPED).category(CATEGORY).onChange(value -> this.revision++);
	}

	public long revision() {
		return this.revision;
	}

	public void touch() {
		this.revision++;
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

	public boolean enable(String name, boolean enabled) {
		List<String> current = this.lines();
		for (int i = 0; i < current.size(); i++) {
			try {
				TriggerRule rule = TriggerRule.parse(current.get(i));
				if (rule.name().equalsIgnoreCase(name)) {
					this.set(i, rule.withEnabled(enabled).format());
					return true;
				}
			} catch (TriggerException ignored) {
			}
		}
		return false;
	}

	public synchronized List<TriggerRule> rules() {
		this.parse();
		return this.rules;
	}

	public synchronized List<String> problems() {
		this.parse();
		return this.problems;
	}

	public List<String> names() {
		List<String> out = new ArrayList<>();
		for (TriggerRule rule : this.rules()) {
			out.add(rule.name());
		}
		return out;
	}

	private void parse() {
		List<String> current = this.lines();
		if (current.equals(this.parsedFrom)) {
			return;
		}
		List<String> found = new ArrayList<>();
		this.rules = List.copyOf(TriggerUtil.parse(current, found));
		this.problems = List.copyOf(found);
		this.parsedFrom = List.copyOf(current);
	}
}
