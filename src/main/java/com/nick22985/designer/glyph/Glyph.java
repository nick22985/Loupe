package com.nick22985.designer.glyph;

import java.util.Locale;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record Glyph(String font, int codepoint, GlyphKind kind, int ascent, int height, int advance, String file, int row, int column) {
	public static Glyph bitmap(String font, int codepoint, int ascent, int height, String file, int row, int column) {
		return new Glyph(font, codepoint, GlyphKind.BITMAP, ascent, height, 0, file, row, column);
	}

	public static Glyph space(String font, int codepoint, int advance) {
		return new Glyph(font, codepoint, GlyphKind.SPACE, 0, 0, advance, "", 0, 0);
	}

	public String character() {
		return new String(Character.toChars(this.codepoint));
	}

	public String code() {
		return String.format(Locale.ROOT, "U+%04X", this.codepoint);
	}

	public String cell() {
		return this.file + "|" + this.row + "|" + this.column + "|" + this.height;
	}

	public Glyph inFont(String font) {
		return new Glyph(font, this.codepoint, this.kind, this.ascent, this.height, this.advance, this.file, this.row, this.column);
	}
}
