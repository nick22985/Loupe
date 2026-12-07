package com.nick22985.designer.template;

import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.Layout;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.glyph.Section;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class TemplateLayoutUtil {
	private TemplateLayoutUtil() {
	}

	public static Layout fill(Layout layout, Scope scope, GlyphLibrary library) {
		List<Section> sections = TemplateLayoutUtil.sections(layout.sections());
		int lines = 0;
		for (Piece piece : layout.pieces()) {
			lines = Math.max(lines, piece.line() + GlyphComposeUtil.wraps(piece, library));
		}
		for (Section section : sections) {
			lines = Math.max(lines, section.to() + 1);
		}
		List<Piece> out = new ArrayList<>();
		int cursor = 0;
		int line = 0;
		int next = 0;
		while (line < lines) {
			Section section = next < sections.size() && sections.get(next).from() == line ? sections.get(next) : null;
			if (section != null) {
				for (Scope each : TemplateUtil.each(section.repeat(), section.as(), scope)) {
					if (TemplateUtil.test(section.showIf(), each)) {
						cursor = TemplateLayoutUtil.block(layout.pieces(), section.from(), section.to() + 1, each, library, cursor, out);
					}
				}
				line = section.to() + 1;
				next++;
				continue;
			}
			int limit = next < sections.size() ? sections.get(next).from() : lines;
			cursor = TemplateLayoutUtil.block(layout.pieces(), line, limit, scope, library, cursor, out);
			line = limit;
		}
		GlyphComposeUtil.anchor(out, layout.frame(), library);
		return new Layout(out, layout.frame());
	}

	private static List<Section> sections(List<Section> sections) {
		List<Section> sorted = new ArrayList<>(sections);
		sorted.sort((a, b) -> Integer.compare(a.from(), b.from()));
		List<Section> kept = new ArrayList<>();
		int end = -1;
		for (Section section : sorted) {
			if (section.from() > end) {
				kept.add(section);
				end = section.to();
			}
		}
		return kept;
	}

	private static int block(List<Piece> pieces, int from, int limit, Scope scope, GlyphLibrary library, int cursor, List<Piece> out) {
		int line = from;
		while (line < limit) {
			List<Piece> filled = new ArrayList<>();
			int raw = 1;
			for (Piece piece : pieces) {
				if (piece.line() == line) {
					raw = Math.max(raw, GlyphComposeUtil.wraps(piece, library));
				}
			}
			int end = Math.min(limit, line + raw);
			for (int at = line + 1; at < end; at++) {
				for (Piece piece : pieces) {
					if (piece.line() == at) {
						end = Math.min(limit, Math.max(end, at + GlyphComposeUtil.wraps(piece, library)));
					}
				}
			}
			int height = 1;
			for (Piece piece : pieces) {
				if (piece.line() == line && TemplateUtil.test(piece.showIf(), scope)) {
					Piece copy = TemplateLayoutUtil.fill(piece, scope);
					filled.add(copy);
					height = Math.max(height, GlyphComposeUtil.wraps(copy, library));
				}
			}
			for (int at = line + 1; at < end && at - line < height; at++) {
				for (Piece piece : pieces) {
					if (piece.line() == at && TemplateUtil.test(piece.showIf(), scope)) {
						Piece copy = TemplateLayoutUtil.fill(piece, scope);
						filled.add(copy);
						height = Math.max(height, at - line + GlyphComposeUtil.wraps(copy, library));
					}
				}
			}
			if (filled.isEmpty() && TemplateLayoutUtil.used(pieces, line, end)) {
				line = end;
				continue;
			}
			int last = line;
			for (Piece piece : filled) {
				if (piece.extend()) {
					last = Math.max(last, piece.line());
				}
			}
			int span = end - line;
			for (Piece piece : filled) {
				int offset = piece.line() - line;
				if (offset < height) {
					Piece placed = piece.copy();
					placed.line(cursor + offset);
					out.add(placed);
				}
				if (piece.extend() && piece.line() == last) {
					for (int extra = span; extra < height; extra++) {
						Piece repeated = piece.copy();
						repeated.line(cursor + extra);
						out.add(repeated);
					}
				}
			}
			cursor += height;
			line = end;
		}
		return cursor;
	}

	private static boolean used(List<Piece> pieces, int from, int to) {
		for (Piece piece : pieces) {
			if (piece.line() >= from && piece.line() < to) {
				return true;
			}
		}
		return false;
	}

	private static Piece fill(Piece piece, Scope scope) {
		Piece copy = piece.copy();
		copy.style(TemplateUtil.fill(piece.style(), scope));
		if (piece.isText()) {
			copy.text(TemplateUtil.fill(piece.text(), scope));
		}
		if (piece.isStretch()) {
			copy.label(TemplateUtil.fill(piece.label(), scope));
		}
		copy.showIf("");
		return copy;
	}
}
