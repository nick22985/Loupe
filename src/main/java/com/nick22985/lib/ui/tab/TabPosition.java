package com.nick22985.lib.ui.tab;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public enum TabPosition {
	HIDDEN,
	SIDE;

	public boolean hidden() {
		return this == HIDDEN;
	}
}
