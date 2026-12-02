package com.nick22985.forensics.screens.util;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.util.EditTextUtil;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenUtil {

	private ScreenUtil() {
	}

	public static boolean matches(Edit edit, String query) {
		String wanted = query.trim().toLowerCase(Locale.ROOT);
		if (wanted.isEmpty()) {
			return true;
		}
		String haystack = String.join(" ", edit.player(), edit.action().name(), edit.block().id(), edit.replacedBy() == null ? "" : edit.replacedBy().id(),
			EditTextUtil.coords(edit.pos()), String.valueOf(edit.world())).toLowerCase(Locale.ROOT);
		for (String token : wanted.split("\\s+")) {
			if (!haystack.contains(token)) {
				return false;
			}
		}
		return true;
	}

	public static String title(String id) {
		String spaced = id.replace('_', ' ');
		return spaced.isEmpty() ? spaced : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
	}

	public static String dimension(String id) {
		int colon = id.indexOf(':');
		return title(colon < 0 ? id : id.substring(colon + 1));
	}

	public static String zone(ZoneId zone) {
		return zone.normalized().equals(ZoneOffset.UTC) ? "UTC" : zone.getId();
	}

	public static Path path(String text) {
		try {
			return Path.of(text.trim());
		} catch (InvalidPathException e) {
			return null;
		}
	}
}
