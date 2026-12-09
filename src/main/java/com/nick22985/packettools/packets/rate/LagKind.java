package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.ui.Theme;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public enum LagKind {
	FREEZE("freeze", 0xFF7799FF),
	STALL("stall", Theme.RED),
	SLOW("slow", Theme.YELLOW),
	FLOOD("flood", Theme.LIGHT_PURPLE);

	private final String key;
	private final int color;

	LagKind(String key, int color) {
		this.key = key;
		this.color = color;
	}

	public String key() {
		return this.key;
	}

	public int color() {
		return this.color;
	}

	public static LagKind of(String key) {
		for (LagKind kind : LagKind.values()) {
			if (kind.key.equals(key)) {
				return kind;
			}
		}
		return null;
	}
}
