package com.nick22985.designer.glyph;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class SpaceSet {
	private final String font;
	private final TreeMap<Integer, Integer> advances = new TreeMap<>();
	private final Map<Integer, SpaceRun> cache = new HashMap<>();

	public SpaceSet(String font) {
		this.font = font;
	}

	public void add(int advance, int codepoint) {
		if (advance != 0 && codepoint != ' ') {
			this.advances.putIfAbsent(advance, codepoint);
		}
	}

	public String font() {
		return this.font;
	}

	public int size() {
		return this.advances.size();
	}

	public boolean isEmpty() {
		return this.advances.isEmpty();
	}

	public Map<Integer, Integer> advances() {
		return Collections.unmodifiableMap(this.advances);
	}

	public boolean negative() {
		return !this.advances.isEmpty() && this.advances.firstKey() < 0;
	}

	public boolean exact(int delta) {
		return this.run(delta).advance() == delta;
	}

	public SpaceRun run(int delta) {
		if (delta == 0 || this.advances.isEmpty()) {
			return SpaceRun.NONE;
		}
		return this.cache.computeIfAbsent(delta, this::search);
	}

	private SpaceRun search(int delta) {
		int reach = Math.max(Math.abs(this.advances.firstKey()), Math.abs(this.advances.lastKey()));
		int low = Math.min(0, delta) - reach;
		int high = Math.max(0, delta) + reach;
		int span = high - low + 1;
		int[] from = new int[span];
		int[] via = new int[span];
		boolean[] seen = new boolean[span];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		seen[-low] = true;
		queue.add(0);
		int best = 0;
		while (!queue.isEmpty()) {
			int state = queue.poll();
			if (Math.abs(delta - state) < Math.abs(delta - best)) {
				best = state;
			}
			if (state == delta) {
				break;
			}
			for (int advance : this.advances.keySet()) {
				int next = state + advance;
				if (next < low || next > high || seen[next - low]) {
					continue;
				}
				seen[next - low] = true;
				from[next - low] = state;
				via[next - low] = advance;
				queue.add(next);
			}
		}
		StringBuilder back = new StringBuilder();
		StringBuilder forward = new StringBuilder();
		int state = best;
		while (state != 0) {
			int advance = via[state - low];
			(advance < 0 ? back : forward).appendCodePoint(this.advances.get(advance));
			state = from[state - low];
		}
		return new SpaceRun(this.font, back.append(forward).toString(), best);
	}
}
