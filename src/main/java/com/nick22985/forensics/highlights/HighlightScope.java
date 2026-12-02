package com.nick22985.forensics.highlights;

import com.nick22985.lib.hook.ChatKind;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public enum HighlightScope {
	ALL,
	PLAYER,
	SYSTEM;

	public boolean accepts(ChatKind kind) {
		if (kind == ChatKind.OVERLAY) {
			return false;
		}
		return this == ALL || (this == PLAYER) == (kind == ChatKind.PLAYER);
	}
}
