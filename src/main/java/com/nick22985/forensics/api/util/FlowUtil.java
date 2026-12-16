package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ItemFlow;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class FlowUtil {
	public static final Duration WINDOW = Duration.ofMinutes(10);

	private FlowUtil() {
	}

	public static List<ItemFlow> flows(Collection<Edit> edits, Duration window) {
		List<Edit> sorted = new ArrayList<>(edits);
		sorted.sort(Comparator.comparing(Edit::time));
		Map<String, List<Edit>> taken = new LinkedHashMap<>();
		Map<String, ItemFlow> flows = new LinkedHashMap<>();
		for (Edit edit : sorted) {
			if (taking(edit.action())) {
				taken.computeIfAbsent(player(edit), key -> new ArrayList<>()).add(edit);
				continue;
			}
			if (!putting(edit.action())) {
				continue;
			}
			Edit source = source(taken.get(player(edit)), edit, window);
			if (source == null) {
				continue;
			}
			String key = player(edit) + " " + source.pos() + " " + edit.pos();
			ItemFlow known = flows.get(key);
			flows.put(key, new ItemFlow(edit.player(), source.pos(), edit.pos(), known == null ? 1 : known.moves() + 1));
		}
		return List.copyOf(flows.values());
	}

	private static Edit source(List<Edit> taken, Edit put, Duration window) {
		if (taken == null) {
			return null;
		}
		for (int i = taken.size() - 1; i >= 0; i--) {
			Edit take = taken.get(i);
			Duration gap = Duration.between(take.time(), put.time());
			if (gap.compareTo(window) > 0) {
				return null;
			}
			if (same(take, put) && !take.pos().equals(put.pos())) {
				return take;
			}
		}
		return null;
	}

	private static boolean same(Edit take, Edit put) {
		return take.block().equals(put.block()) && ItemUtil.same(take.item(), put.item());
	}

	private static boolean taking(Action action) {
		return action == Action.REMOVED || action == Action.PICKED_UP;
	}

	private static boolean putting(Action action) {
		return action == Action.ADDED || action == Action.DROPPED;
	}

	private static String player(Edit edit) {
		return edit.player().toLowerCase(Locale.ROOT);
	}
}
