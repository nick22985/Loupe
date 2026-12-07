package com.nick22985.designer.glyph;

import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.text.TextSpan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class GlyphComposeUtil {
	public static final int PADDING = 8;
	public static final int MAX_WIDTH = 1024;
	public static final int LINE = 9;
	public static final int BASELINE = 7;
	public static final int FRAME = 4;
	private static final int WHITE = 0xFFFFFF;

	private GlyphComposeUtil() {
	}

	public static int lines(List<Piece> pieces) {
		int lines = 0;
		for (Piece piece : pieces) {
			lines = Math.max(lines, piece.line() + 1);
		}
		return lines;
	}

	public static int left(List<Piece> pieces) {
		int left = pieces.isEmpty() ? 0 : Integer.MAX_VALUE;
		for (Piece piece : pieces) {
			left = Math.min(left, piece.x());
		}
		return left;
	}

	public static int extent(List<Piece> pieces, GlyphLibrary library) {
		List<Piece> flat = expand(pieces, library);
		int left = left(flat);
		int extent = 0;
		for (Piece piece : flat) {
			extent = Math.max(extent, piece.x() - left + library.width(piece));
		}
		return extent;
	}

	public static void anchor(List<Piece> pieces, int frame, GlyphLibrary library) {
		if (frame == 0) {
			return;
		}
		for (Piece piece : pieces) {
			if (piece.anchor() != Anchor.LEFT) {
				piece.x(piece.anchor().base(frame, bounds(piece, library)[2]) + piece.offset());
			}
		}
	}

	public static int wraps(Piece piece, GlyphLibrary library) {
		if (!piece.isText() || piece.wrap() <= 0) {
			return 1;
		}
		return Math.max(1, library.metrics().wrap(Text.literal(piece.text(), piece.style()), piece.wrap()).size());
	}

	public static int top(Piece piece) {
		return piece.line() * LINE + (piece.isText() ? 0 : BASELINE - piece.glyph().ascent());
	}

	public static boolean overflows(List<Piece> pieces, GlyphLibrary library) {
		List<Piece> flat = expand(pieces, library);
		int bottom = lines(flat) * LINE + FRAME;
		for (Piece piece : flat) {
			int top = top(piece);
			if (top < -FRAME || top + boxHeight(piece) > bottom) {
				return true;
			}
		}
		return false;
	}

	public static int boxHeight(Piece piece) {
		return piece.isText() ? 8 : Math.max(1, piece.glyph().height());
	}

	public static int boxWidth(Piece piece, GlyphLibrary library) {
		int width = library.width(piece);
		return Math.max(1, piece.isText() ? width : width - 1);
	}

	public static int visual(Glyph glyph, GlyphLibrary library) {
		return glyph == null ? 0 : Math.max(1, library.advance(glyph) - 1);
	}

	public static int[] bounds(Piece piece, GlyphLibrary library) {
		List<Piece> flat = expand(List.of(piece), library);
		if (flat.isEmpty()) {
			return new int[] {piece.x(), top(piece), 1, 8};
		}
		int left = Integer.MAX_VALUE;
		int top = Integer.MAX_VALUE;
		int right = Integer.MIN_VALUE;
		int bottom = Integer.MIN_VALUE;
		for (Piece part : flat) {
			left = Math.min(left, part.x());
			top = Math.min(top, top(part));
			right = Math.max(right, part.x() + boxWidth(part, library));
			bottom = Math.max(bottom, top(part) + boxHeight(part));
		}
		return new int[] {left, top, right - left, bottom - top};
	}

	public static int spanWidth(Piece piece, GlyphLibrary library) {
		int caps = visual(piece.capLeft(), library) + visual(piece.capRight(), library);
		int width = piece.span();
		if (width <= 0) {
			width = piece.label().isEmpty() ? caps + visual(piece.glyph(), library) : library.metrics().textWidth(piece.label()) + piece.pad() * 2;
		}
		return Math.max(caps + 1, width);
	}

	public static List<Piece> expand(List<Piece> pieces, GlyphLibrary library) {
		List<Piece> flat = new ArrayList<>();
		for (Piece piece : pieces) {
			if (piece.isStretch()) {
				stretch(piece, library, flat);
			} else if (piece.isText() && piece.wrap() > 0) {
				List<Text> lines = library.metrics().wrap(Text.literal(piece.text(), piece.style()), piece.wrap());
				for (int i = 0; i < lines.size(); i++) {
					spans(lines.get(i), piece.style(), piece.x(), piece.line() + i, library, flat);
				}
			} else {
				flat.add(piece);
			}
		}
		return flat;
	}

	private static void stretch(Piece piece, GlyphLibrary library, List<Piece> into) {
		int width = spanWidth(piece, library);
		int start = piece.x();
		int left = visual(piece.capLeft(), library);
		int right = visual(piece.capRight(), library);
		int fill = visual(piece.glyph(), library);
		if (piece.capLeft() != null) {
			into.add(Piece.glyph(piece.capLeft(), piece.style(), start, piece.line()));
		}
		int from = start + left;
		int to = start + width - right;
		if (to > from) {
			int position = from;
			while (position + fill < to) {
				into.add(Piece.glyph(piece.glyph(), piece.style(), position, piece.line()));
				position += fill;
			}
			into.add(Piece.glyph(piece.glyph(), piece.style(), Math.max(from, to - fill), piece.line()));
		}
		if (piece.capRight() != null) {
			into.add(Piece.glyph(piece.capRight(), piece.style(), to, piece.line()));
		}
		if (!piece.label().isEmpty()) {
			int labelWidth = library.metrics().textWidth(piece.label());
			spans(piece.label(), piece.style(), start + (width - labelWidth) / 2, piece.line(), library, into);
		}
	}

	private static void spans(Text text, Style owner, int x, int line, GlyphLibrary library, List<Piece> into) {
		int cursor = x;
		for (TextSpan span : text.flatten()) {
			if (span.text().isEmpty()) {
				continue;
			}
			Style style = span.style();
			if (style.clickEvent() == null && owner.clickEvent() != null) {
				style = style.withClickEvent(owner.clickEvent());
			}
			if (style.hoverEvent() == null && owner.hoverEvent() != null) {
				style = style.withHoverEvent(owner.hoverEvent());
			}
			Piece piece = Piece.text(span.text(), style, cursor, line);
			into.add(piece);
			cursor += library.width(piece);
		}
	}

	public static Style glyphStyle(Piece piece) {
		Style style = piece.style().withFont(piece.glyph().font());
		if (style.color() == null) {
			style = style.withColor(WHITE);
		}
		if (style.shadowColor() == null) {
			style = style.withShadowColor(0);
		}
		return style;
	}

	public static Style spanStyle(Piece piece) {
		return piece.isText() ? piece.style() : glyphStyle(piece);
	}

	public static Composed write(List<Piece> pieces, GlyphLibrary library) {
		return write(pieces, library, 0);
	}

	public static Composed write(List<Piece> pieces, GlyphLibrary library, int frame) {
		List<Piece> flat = expand(pieces, library);
		int left = frame > 0 ? 0 : left(flat);
		int extent = frame;
		for (Piece piece : flat) {
			extent = Math.max(extent, piece.x() - left + library.width(piece));
		}
		int lines = lines(flat);
		boolean layered = library.bestSpaces().negative();
		List<List<TextSpan>> rows = new ArrayList<>();
		int[] ends = new int[lines];
		Style[] lasts = new Style[lines];
		int target = extent;
		int inexact = 0;
		for (int line = 0; line < lines; line++) {
			List<TextSpan> spans = new ArrayList<>();
			rows.add(spans);
			List<Piece> row = new ArrayList<>();
			for (Piece piece : flat) {
				if (piece.line() == line) {
					row.add(piece);
				}
			}
			if (!layered) {
				row.sort(Comparator.comparingInt(Piece::x));
			}
			int cursor = 0;
			Style previous = null;
			for (Piece piece : row) {
				Style style = spanStyle(piece);
				int gap = piece.x() - left - cursor;
				SpaceRun run = space(library, gap, previous, style);
				if (run.advance() != gap) {
					inexact++;
				}
				cursor += run.advance();
				target = Math.max(target, cursor);
				append(spans, run.text(), spaceStyle(run, previous, style));
				append(spans, piece.text(), style);
				cursor += library.width(piece);
				target = Math.max(target, cursor);
				previous = style;
			}
			ends[line] = cursor;
			lasts[line] = previous;
		}
		List<TextSpan> spans = new ArrayList<>();
		int reach = 0;
		for (int line = 0; line < lines; line++) {
			if (line > 0) {
				append(spans, "\n", Style.EMPTY);
			}
			List<TextSpan> row = rows.get(line);
			if (row.isEmpty()) {
				continue;
			}
			for (TextSpan span : row) {
				append(spans, span.text(), span.style());
			}
			SpaceRun tail = space(library, target - ends[line], lasts[line], null);
			if (tail.advance() != target - ends[line]) {
				inexact++;
			}
			append(spans, tail.text(), spaceStyle(tail, lasts[line], null));
			reach = Math.max(reach, ends[line] + tail.advance());
		}
		Text text = spans.isEmpty() ? Text.EMPTY : Text.fromSpans(spans);
		int width = Math.max(1, Math.min(MAX_WIDTH, Math.max(reach, target) + PADDING));
		return new Composed(text, width, target, lines, inexact);
	}

	public static boolean same(Text a, Text b) {
		return merged(a).equals(merged(b));
	}

	private static List<TextSpan> merged(Text text) {
		List<TextSpan> spans = new ArrayList<>();
		for (TextSpan span : text.flatten()) {
			append(spans, span.text(), span.style());
		}
		return spans;
	}

	public static int overshoots(Text text, GlyphLibrary library) {
		List<int[]> lines = new ArrayList<>();
		int cursor = 0;
		int peak = 0;
		for (TextSpan span : text.flatten()) {
			Style style = span.style();
			String font = style.font() == null ? GlyphLibrary.DEFAULT_FONT : style.font();
			int index = 0;
			while (index < span.text().length()) {
				int codepoint = span.text().codePointAt(index);
				index += Character.charCount(codepoint);
				if (codepoint == '\n') {
					lines.add(new int[] {cursor, peak});
					cursor = 0;
					peak = 0;
					continue;
				}
				Glyph glyph = library.glyph(font, codepoint);
				if (glyph != null && (glyph.kind() == GlyphKind.SPACE || library.custom(glyph))) {
					cursor += library.advance(glyph);
				} else {
					cursor += library.metrics().textWidth(Text.literal(new String(Character.toChars(codepoint)), style));
				}
				peak = Math.max(peak, cursor);
			}
		}
		lines.add(new int[] {cursor, peak});
		int widest = 0;
		for (int[] line : lines) {
			widest = Math.max(widest, line[0]);
		}
		int count = 0;
		for (int[] line : lines) {
			if (line[1] > widest) {
				count++;
			}
		}
		return count;
	}

	private static SpaceRun space(GlyphLibrary library, int delta, Style previous, Style next) {
		if (delta == 0) {
			return SpaceRun.NONE;
		}
		for (Style style : new Style[] {previous, next}) {
			if (style != null && style.font() != null) {
				SpaceSet set = library.spaces(style.font());
				if (set.exact(delta)) {
					return set.run(delta);
				}
			}
		}
		return library.bestSpaces().run(delta);
	}

	private static Style spaceStyle(SpaceRun run, Style previous, Style next) {
		for (Style style : new Style[] {previous, next}) {
			if (style != null && run.font().equals(style.font())) {
				return style.withClickEvent(null).withHoverEvent(null);
			}
		}
		return Style.EMPTY.withFont(run.font());
	}

	private static void append(List<TextSpan> spans, String text, Style style) {
		if (text.isEmpty()) {
			return;
		}
		if (!spans.isEmpty() && spans.get(spans.size() - 1).style().equals(style)) {
			TextSpan last = spans.remove(spans.size() - 1);
			spans.add(new TextSpan(last.text() + text, style));
			return;
		}
		spans.add(new TextSpan(text, style));
	}

	public static List<Piece> read(Text text, GlyphLibrary library) {
		List<Piece> pieces = new ArrayList<>();
		List<Integer> widths = new ArrayList<>();
		int line = 0;
		int cursor = 0;
		Piece run = null;
		int runEnd = 0;
		for (TextSpan span : text.flatten()) {
			Style style = span.style();
			String font = style.font() == null ? GlyphLibrary.DEFAULT_FONT : style.font();
			int index = 0;
			while (index < span.text().length()) {
				int codepoint = span.text().codePointAt(index);
				index += Character.charCount(codepoint);
				if (codepoint == '\n') {
					widths.add(cursor);
					line++;
					cursor = 0;
					run = null;
					continue;
				}
				Glyph glyph = library.glyph(font, codepoint);
				if (glyph != null && glyph.kind() == GlyphKind.SPACE && (codepoint != ' ' || !font.equals(GlyphLibrary.DEFAULT_FONT))) {
					cursor += glyph.advance();
					run = null;
					continue;
				}
				if (glyph != null && library.custom(glyph)) {
					Piece piece = Piece.glyph(glyph, plain(style), cursor, line);
					pieces.add(piece);
					cursor += library.advance(glyph);
					run = null;
					continue;
				}
				String character = new String(Character.toChars(codepoint));
				if (run != null && run.style().equals(style) && runEnd == cursor) {
					run.text(run.text() + character);
				} else {
					run = Piece.text(character, style, cursor, line);
					pieces.add(run);
				}
				cursor += library.metrics().textWidth(Text.literal(character, style));
				runEnd = cursor;
			}
		}
		widths.add(cursor);
		int min = Integer.MAX_VALUE;
		for (Piece piece : pieces) {
			piece.x(piece.x() - widths.get(piece.line()) / 2);
			min = Math.min(min, piece.x());
		}
		for (Piece piece : pieces) {
			piece.x(piece.x() - min);
		}
		return pieces;
	}

	private static Style plain(Style style) {
		Style out = style.withFont(null);
		TextColor color = out.color();
		if (color != null && color.rgb() == WHITE) {
			out = out.withColor((TextColor) null);
		}
		if (out.shadowColor() != null && out.shadowColor() == 0) {
			out = out.withShadowColor(null);
		}
		return out;
	}
}
