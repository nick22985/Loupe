package com.nick22985.designer.glyph;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record SpaceRun(String font, String text, int advance) {
	public static final SpaceRun NONE = new SpaceRun("", "", 0);
}
