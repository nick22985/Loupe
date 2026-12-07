package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.ui.Theme;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public enum ModelFlag {
	MISSING("missing", Theme.RED),
	BIG("big", Theme.GOLD),
	DUPLICATE("duplicate", Theme.LIGHT_PURPLE),
	ANIMATED("animated", Theme.AQUA);

	private final String id;
	private final int color;

	ModelFlag(String id, int color) {
		this.id = id;
		this.color = color;
	}

	public String id() {
		return this.id;
	}

	public int color() {
		return this.color;
	}
}
