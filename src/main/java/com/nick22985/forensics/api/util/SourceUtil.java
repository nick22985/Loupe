package com.nick22985.forensics.api.util;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SourceUtil {
	private static final Pattern FORMATTING = Pattern.compile("§.");
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z_]+)}");
	private static final Pattern NUMBERED = Pattern.compile("^#\\d+ \\((.*)\\)$");

	private SourceUtil() {
	}

	public static String plain(String text) {
		return text == null ? "" : FORMATTING.matcher(text).replaceAll("").trim();
	}

	public static String fill(String template, Map<String, String> values) {
		Matcher matcher = PLACEHOLDER.matcher(template);
		StringBuilder out = new StringBuilder();
		while (matcher.find()) {
			String value = values.get(matcher.group(1));
			matcher.appendReplacement(out, Matcher.quoteReplacement(value == null ? matcher.group() : value));
		}
		matcher.appendTail(out);
		return out.toString();
	}

	public static String blockName(String raw) {
		if (raw == null) {
			return "";
		}
		String name = raw.trim();
		while (name.endsWith(".")) {
			name = name.substring(0, name.length() - 1).trim();
		}
		Matcher numbered = NUMBERED.matcher(name);
		if (numbered.matches()) {
			name = numbered.group(1).trim();
		}
		return name;
	}

	public static Integer integer(String text) {
		if (text == null) {
			return null;
		}
		try {
			return Integer.parseInt(text.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
