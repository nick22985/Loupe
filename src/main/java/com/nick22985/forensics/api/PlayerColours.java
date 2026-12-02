package com.nick22985.forensics.api;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PlayerColours {
	public static final List<Integer> PALETTE = List.of(0xFFFF4040, 0xFF40C0FF, 0xFFFFD040, 0xFF60E060, 0xFFFF80FF, 0xFFFF9020, 0xFF9070FF, 0xFF40FFC0, 0xFFC0C0C0, 0xFFFF6090, 0xFFA0E040, 0xFF6090FF);
	private final Map<String, Integer> colours = new HashMap<>();
	private int next;
	private long revision;

	public int colour(String player) {
		return this.colours.computeIfAbsent(player.toLowerCase(Locale.ROOT), key -> PALETTE.get(this.next++ % PALETTE.size()));
	}

	public void set(String player, int argb) {
		this.colours.put(player.toLowerCase(Locale.ROOT), argb | 0xFF000000);
		this.revision++;
	}

	public void cycle(String player) {
		int index = PALETTE.indexOf(this.colour(player));
		this.set(player, PALETTE.get((index + 1) % PALETTE.size()));
	}

	public long revision() {
		return this.revision;
	}
}
