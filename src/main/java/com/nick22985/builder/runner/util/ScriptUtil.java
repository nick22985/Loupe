package com.nick22985.builder.runner.util;

import com.nick22985.builder.runner.ScriptLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class ScriptUtil {
	private static final String COMMENT = "#";
	private static final int MAX_NAME = 64;

	private ScriptUtil() {
	}

	public static List<ScriptLine> commands(String script) {
		List<ScriptLine> out = new ArrayList<>();
		String[] lines = script.split("\\R", -1);
		for (int i = 0; i < lines.length; i++) {
			String line = lines[i].strip();
			if (!skipped(line)) {
				out.add(new ScriptLine(i, line));
			}
		}
		return out;
	}

	public static boolean skipped(String line) {
		String stripped = line.strip();
		return stripped.isEmpty() || stripped.startsWith(COMMENT) || stripped.equals("/");
	}

	public static String clean(String name) {
		String cleaned = name.replaceAll("[^\\p{L}\\p{N} _.()-]", "_").replaceAll("\\s+", " ").strip();
		if (cleaned.length() > MAX_NAME) {
			cleaned = cleaned.substring(0, MAX_NAME).strip();
		}
		return cleaned.startsWith(".") ? "_" + cleaned : cleaned;
	}

	public static String unique(String base, List<String> taken) {
		List<String> lower = taken.stream().map(name -> name.toLowerCase(Locale.ROOT)).toList();
		if (!lower.contains(base.toLowerCase(Locale.ROOT))) {
			return base;
		}
		for (int i = 2; ; i++) {
			String name = base + " " + i;
			if (!lower.contains(name.toLowerCase(Locale.ROOT))) {
				return name;
			}
		}
	}

	public static long seconds(int commands, int delayTicks) {
		return Math.max(0, commands - 1) * (long) delayTicks / 20;
	}
}
