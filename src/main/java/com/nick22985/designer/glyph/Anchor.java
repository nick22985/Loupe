package com.nick22985.designer.glyph;

import java.util.Locale;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public enum Anchor {
	LEFT,
	CENTER,
	RIGHT;

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public int base(int frame, int width) {
		switch (this) {
			case CENTER:
				return (frame - width) / 2;
			case RIGHT:
				return frame - width;
			default:
				return 0;
		}
	}

	public static Anchor byId(Object id) {
		for (Anchor anchor : values()) {
			if (anchor.id().equals(id)) {
				return anchor;
			}
		}
		return LEFT;
	}
}
