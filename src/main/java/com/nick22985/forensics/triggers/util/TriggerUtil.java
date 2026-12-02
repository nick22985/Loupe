package com.nick22985.forensics.triggers.util;

import com.nick22985.forensics.triggers.TriggerException;
import com.nick22985.forensics.triggers.TriggerRule;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TriggerUtil {
	public static final String COMMENT = "//";
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");
	private static final Pattern UNSAFE = Pattern.compile("[^A-Za-z0-9_\\-.:,#+]");

	private TriggerUtil() {
	}

	public static List<TriggerRule> parse(List<String> lines, List<String> problems) {
		List<TriggerRule> rules = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i).strip();
			if (line.isEmpty() || line.startsWith(COMMENT)) {
				continue;
			}
			try {
				rules.add(TriggerRule.parse(line));
			} catch (TriggerException e) {
				problems.add("Trigger " + (i + 1) + ": " + e.getMessage());
			}
		}
		return rules;
	}

	public static String missingGroup(String template, Pattern pattern) {
		int groups = pattern.matcher("").groupCount();
		Matcher placeholders = PLACEHOLDER.matcher(template);
		while (placeholders.find()) {
			String name = placeholders.group(1);
			boolean found = name.chars().allMatch(Character::isDigit) ? Integer.parseInt(name) <= groups : pattern.pattern().contains("(?<" + name + ">");
			if (!found) {
				return name;
			}
		}
		return null;
	}

	public static String fill(String template, Matcher match) {
		Matcher placeholders = PLACEHOLDER.matcher(template);
		StringBuilder out = new StringBuilder();
		while (placeholders.find()) {
			String name = placeholders.group(1);
			String value;
			try {
				value = name.chars().allMatch(Character::isDigit) ? match.group(Integer.parseInt(name)) : match.group(name);
			} catch (IllegalArgumentException | IndexOutOfBoundsException e) {
				value = null;
			}
			placeholders.appendReplacement(out, Matcher.quoteReplacement(clean(value)));
		}
		placeholders.appendTail(out);
		return out.toString();
	}

	public static String clean(String value) {
		return value == null ? "" : UNSAFE.matcher(value).replaceAll("");
	}

	public static boolean glob(String glob, String host) {
		if (host == null) {
			return false;
		}
		StringBuilder regex = new StringBuilder();
		for (char c : glob.toLowerCase(Locale.ROOT).toCharArray()) {
			if (c == '*') {
				regex.append(".*");
			} else if (c == '?') {
				regex.append('.');
			} else {
				regex.append(Pattern.quote(String.valueOf(c)));
			}
		}
		return host.toLowerCase(Locale.ROOT).matches(regex.toString());
	}

	public static Map<String, Boolean> overrides(List<String> lines) {
		Map<String, Boolean> out = new LinkedHashMap<>();
		for (String line : lines) {
			String trimmed = line.strip();
			int space = trimmed.lastIndexOf(' ');
			if (space < 0) {
				continue;
			}
			String state = trimmed.substring(space + 1).toLowerCase(Locale.ROOT);
			if (state.equals("on") || state.equals("off")) {
				out.put(trimmed.substring(0, space).strip().toLowerCase(Locale.ROOT), state.equals("on"));
			}
		}
		return out;
	}

	public static List<String> override(List<String> lines, String name, Boolean state) {
		String key = name.toLowerCase(Locale.ROOT);
		List<String> out = new ArrayList<>();
		for (String line : lines) {
			String trimmed = line.strip();
			int space = trimmed.lastIndexOf(' ');
			if (space < 0 || !trimmed.substring(0, space).strip().toLowerCase(Locale.ROOT).equals(key)) {
				out.add(line);
			}
		}
		if (state != null) {
			out.add(name + (state ? " on" : " off"));
		}
		return out;
	}

	public static String command(String filled) {
		String trimmed = filled.strip();
		return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
	}
}
