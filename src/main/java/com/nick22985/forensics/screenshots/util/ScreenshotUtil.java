package com.nick22985.forensics.screenshots.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenshotUtil {
	public static final String EXTENSION = ".png";
	public static final int MAX_ATTEMPTS = 1000;
	private static final DateTimeFormatter FILE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
	private static final Pattern UNSAFE = Pattern.compile("[^A-Za-z0-9_]");

	private ScreenshotUtil() {
	}

	public static String name(LocalDateTime time, String player, boolean playerFolder, boolean playerSuffix, boolean dateFolder) {
		String safe = safe(player);
		StringBuilder out = new StringBuilder();
		if (playerFolder && !safe.isEmpty()) {
			out.append(safe).append('/');
		}
		if (dateFolder) {
			out.append(DAY.format(time)).append('/');
		}
		out.append(FILE.format(time));
		if (playerSuffix && !safe.isEmpty()) {
			out.append('-').append(safe);
		}
		return out.append(EXTENSION).toString();
	}

	public static String safe(String player) {
		return player == null ? "" : UNSAFE.matcher(player).replaceAll("");
	}

	public static String unique(String name, Predicate<String> taken) {
		if (!taken.test(name)) {
			return name;
		}
		String base = name.endsWith(EXTENSION) ? name.substring(0, name.length() - EXTENSION.length()) : name;
		for (int i = 1; i < MAX_ATTEMPTS; i++) {
			String candidate = base + "_" + i + EXTENSION;
			if (!taken.test(candidate)) {
				return candidate;
			}
		}
		return null;
	}
}
