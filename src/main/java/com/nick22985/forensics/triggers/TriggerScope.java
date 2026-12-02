package com.nick22985.forensics.triggers;

import com.nick22985.lib.hook.ChatKind;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public enum TriggerScope {
	ALL,
	PLAYER,
	SYSTEM;

	public boolean accepts(ChatKind kind) {
		return switch (this) {
			case ALL -> true;
			case PLAYER -> kind == ChatKind.PLAYER;
			case SYSTEM -> kind != ChatKind.PLAYER;
		};
	}
}
