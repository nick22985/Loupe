package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditKey;
import com.nick22985.forensics.api.SessionDiff;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class DiffUtil {
	private DiffUtil() {
	}

	public static SessionDiff diff(Collection<Edit> older, Collection<Edit> newer) {
		Set<EditKey> olderKeys = keys(older);
		Set<EditKey> newerKeys = keys(newer);
		List<Edit> onlyOlder = only(older, newerKeys);
		List<Edit> onlyNewer = only(newer, olderKeys);
		int shared = 0;
		for (EditKey key : newerKeys) {
			if (olderKeys.contains(key)) {
				shared++;
			}
		}
		return new SessionDiff(onlyOlder, onlyNewer, shared, byPlayer(onlyNewer), byPlayer(onlyOlder));
	}

	private static Set<EditKey> keys(Collection<Edit> edits) {
		Set<EditKey> keys = new HashSet<>();
		for (Edit edit : edits) {
			keys.add(edit.key());
		}
		return keys;
	}

	private static List<Edit> only(Collection<Edit> edits, Set<EditKey> other) {
		List<Edit> out = new ArrayList<>();
		Set<EditKey> seen = new HashSet<>();
		for (Edit edit : edits) {
			if (!other.contains(edit.key()) && seen.add(edit.key())) {
				out.add(edit);
			}
		}
		out.sort(Comparator.comparing(Edit::time));
		return out;
	}

	private static Map<String, Integer> byPlayer(List<Edit> edits) {
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (Edit edit : edits) {
			counts.merge(edit.player(), 1, Integer::sum);
		}
		List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
		entries.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
		Map<String, Integer> sorted = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> entry : entries) {
			sorted.put(entry.getKey(), entry.getValue());
		}
		return sorted;
	}
}
