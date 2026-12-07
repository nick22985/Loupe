package com.nick22985.designer.util;

import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class GlyphDrawUtil {
	private static final int WHITE = 0xFFFFFFFF;

	private GlyphDrawUtil() {
	}

	public static void piece(Canvas canvas, Piece piece, int originX, int originY) {
		canvas.text(Text.literal(piece.text(), GlyphComposeUtil.spanStyle(piece)), originX + piece.x(), originY + piece.line() * GlyphComposeUtil.LINE, WHITE, true);
	}

	public static void fitted(Canvas canvas, Glyph glyph, GlyphLibrary library, int x, int y, int size) {
		int width = Math.max(1, library.advance(glyph) - 1);
		int height = Math.max(1, glyph.height());
		float scale = Math.min(1.0F, size / (float) Math.max(width, height));
		canvas.pushScale(x, y, scale);
		int virtual = Math.round(size / scale);
		int left = x + (virtual - width) / 2;
		int top = y + (virtual - height) / 2 - GlyphComposeUtil.BASELINE + glyph.ascent();
		canvas.text(Text.literal(glyph.character(), Style.EMPTY.withFont(glyph.font()).withColor(0xFFFFFF).withShadowColor(0)), left, top, WHITE, false);
		canvas.popScale();
	}
}
