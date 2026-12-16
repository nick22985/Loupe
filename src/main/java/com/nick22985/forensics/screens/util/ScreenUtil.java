package com.nick22985.forensics.screens.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.screens.EditSubject;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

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
			EditTextUtil.coords(edit.pos()), String.valueOf(edit.world()), edit.item() == null ? "" : String.valueOf(edit.itemName()) + " " + String.join(" ", edit.item().lines())).toLowerCase(Locale.ROOT);
		for (String token : wanted.split("\\s+")) {
			if (!haystack.contains(token)) {
				return false;
			}
		}
		return true;
	}

	public static List<EditSubject> subjects(Collection<Edit> edits, Set<Action> actions) {
		Map<String, Integer> items = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		Map<String, Integer> blocks = new TreeMap<>();
		int total = 0;
		for (Edit edit : edits) {
			if (!actions.isEmpty() && !actions.contains(edit.action())) {
				continue;
			}
			total++;
			blocks.merge(edit.block().id(), 1, Integer::sum);
			if (edit.itemName() != null) {
				items.merge(edit.itemName(), 1, Integer::sum);
			}
		}
		List<EditSubject> subjects = new ArrayList<>();
		subjects.add(new EditSubject(null, null, total));
		items.forEach((name, count) -> subjects.add(new EditSubject(null, name, count)));
		blocks.forEach((block, count) -> subjects.add(new EditSubject(block, null, count)));
		return subjects;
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
