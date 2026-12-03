package com.nick22985.forensics.api;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public enum Action {
	CREATED('C'),
	DESTROYED('D'),
	REPLACED('R'),
	KILLED('K'),
	INTERACTED('I'),
	ADDED('A'),
	REMOVED('M'),
	DROPPED('O'),
	PICKED_UP('P');

	private final char code;

	Action(char code) {
		this.code = code;
	}

	public char code() {
		return this.code;
	}

	public boolean block() {
		return this == CREATED || this == DESTROYED || this == REPLACED;
	}

	public boolean item() {
		return this == ADDED || this == REMOVED || this == DROPPED || this == PICKED_UP;
	}

	public static Action byCode(char code) {
		char upper = Character.toUpperCase(code);
		for (Action action : values()) {
			if (action.code == upper) {
				return action;
			}
		}
		return null;
	}
}
