package com.nick22985.lib.ui;

import com.nick22985.lib.platform.GameItem;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public record HoveredItem(GameItem item, Object context, int playerSlot) {
	public static final int NO_SLOT = -1;
}
