package com.nick22985.designer.export;

import com.nick22985.designer.glyph.Anchor;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.Layout;
import com.nick22985.designer.glyph.LayoutJsonUtil;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.glyph.Section;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.template.TemplateUtil;
import com.nick22985.designer.util.JavaSourceUtil;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperLayoutWriter {
	private final PaperContext context;
	private final PaperExprWriter expr;
	private final PaperTextWriter text;

	public PaperLayoutWriter(PaperContext context, PaperExprWriter expr, PaperTextWriter text) {
		this.context = context;
		this.expr = expr;
		this.text = text;
	}

	public String write(Part part, String key, CodeScope scope, CodeWriter out) {
		Layout layout = this.layout(part, key);
		if (layout == null) {
			return null;
		}
		this.context.runtime();
		String name = this.context.local("layout");
		out.line("DialogGlyphLayout " + name + " = new DialogGlyphLayout(" + layout.frame() + ");");
		List<Section> sections = this.sections(layout.sections());
		GlyphLibrary library = this.context.library();
		int lines = 0;
		for (Piece piece : layout.pieces()) {
			lines = Math.max(lines, piece.line() + GlyphComposeUtil.wraps(piece, library));
		}
		for (Section section : sections) {
			lines = Math.max(lines, section.to() + 1);
		}
		int line = 0;
		int next = 0;
		while (line < lines) {
			Section section = next < sections.size() && sections.get(next).from() == line ? sections.get(next) : null;
			if (section != null) {
				this.section(layout.pieces(), section, name, scope, out);
				line = section.to() + 1;
				next++;
				continue;
			}
			int limit = next < sections.size() ? sections.get(next).from() : lines;
			this.blocks(layout.pieces(), line, limit, name, scope, out);
			line = limit;
		}
		return name;
	}

	private Layout layout(Part part, String key) {
		GlyphLibrary library = this.context.library();
		if (!this.context.templated() || library == null || part.string("layout").isEmpty()) {
			return null;
		}
		Layout layout = LayoutJsonUtil.read(part.string("layout"), library);
		if (layout.pieces().isEmpty() || !GlyphComposeUtil.same(GlyphComposeUtil.write(layout.pieces(), library, layout.frame()).text(), part.text(key))) {
			return null;
		}
		return this.dynamic(layout) ? layout : null;
	}

	private boolean dynamic(Layout layout) {
		if (!layout.sections().isEmpty()) {
			return true;
		}
		for (Piece piece : layout.pieces()) {
			if (!piece.showIf().isBlank() || this.text.dynamic(piece.style())) {
				return true;
			}
			if (piece.isText() && this.expr.dynamic(piece.text())) {
				return true;
			}
			if (piece.isStretch() && this.text.dynamic(piece.label())) {
				return true;
			}
		}
		return false;
	}

	private List<Section> sections(List<Section> sections) {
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

	private void section(List<Piece> pieces, Section section, String name, CodeScope scope, CodeWriter out) {
		CodeValue list = section.repeat().isBlank() ? null : this.expr.list(section.repeat(), scope);
		if (list == null) {
			String condition = this.expr.condition(section.showIf(), scope);
			if (condition != null) {
				out.open("if (" + condition + ")");
			}
			this.blocks(pieces, section.from(), section.to() + 1, name, scope, out);
			if (condition != null) {
				out.close();
			}
			return;
		}
		String index = this.context.local(TemplateUtil.INDEX);
		String as = section.as().isBlank() ? "item" : section.as().strip();
		String item = this.context.local(JavaSourceUtil.member(as));
		CodeScope indexed = scope.with(TemplateUtil.INDEX, index, DataType.INT);
		CodeScope each = indexed.with(as, item, list.type().element());
		CodeWriter body = new CodeWriter();
		String condition = this.expr.condition(section.showIf(), each);
		if (condition != null) {
			body.open("if (" + condition + ")");
		}
		this.blocks(pieces, section.from(), section.to() + 1, name, each, body);
		if (condition != null) {
			body.close();
		}
		if (indexed.used()) {
			out.line("int " + index + " = 0;");
		}
		out.open("for (" + list.type().element().boxed() + " " + item + " : " + list.expr() + ")");
		if (indexed.used()) {
			out.line(index + "++;");
		}
		out.append(body);
		out.close();
	}

	private void blocks(List<Piece> pieces, int from, int limit, String name, CodeScope scope, CodeWriter out) {
		GlyphLibrary library = this.context.library();
		int line = from;
		while (line < limit) {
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
			boolean used = false;
			for (Piece piece : pieces) {
				used |= piece.line() >= line && piece.line() < end;
			}
			out.line(name + ".group(" + (end - line) + ", " + used + ");");
			for (int at = line; at < end; at++) {
				for (Piece piece : pieces) {
					if (piece.line() == at) {
						this.add(piece, at - line, name, scope, out);
					}
				}
			}
			out.line(name + ".close();");
			line = end;
		}
	}

	private void add(Piece piece, int offset, String name, CodeScope scope, CodeWriter out) {
		String condition = this.expr.condition(piece.showIf(), scope);
		String statement = name + ".add(" + offset + ", " + this.piece(piece, scope) + ");";
		if (condition == null) {
			out.line(statement);
			return;
		}
		out.open("if (" + condition + ")");
		out.line(statement);
		out.close();
	}

	private String piece(Piece piece, CodeScope scope) {
		String style = this.text.styleOrEmpty(piece.style(), scope);
		StringBuilder out = new StringBuilder("DialogGlyphPiece.");
		if (piece.isText()) {
			this.font(piece.style(), piece.text());
			out.append("text(").append(this.expr.string(piece.text(), scope)).append(", ").append(style).append(", ").append(piece.x()).append(')');
			if (piece.wrap() > 0) {
				out.append(".wrap(").append(piece.wrap()).append(')');
			}
		} else if (piece.isStretch()) {
			out.append("stretch(").append(this.context.glyph(piece.glyph())).append(", ").append(style).append(", ").append(piece.x()).append(')');
			if (piece.capLeft() != null || piece.capRight() != null) {
				out.append(".caps(").append(this.context.glyph(piece.capLeft())).append(", ").append(this.context.glyph(piece.capRight())).append(')');
			}
			if (piece.span() != 0 || piece.pad() != Piece.PAD) {
				out.append(".span(").append(piece.span()).append(", ").append(piece.pad()).append(')');
			}
			for (TextSpan span : this.label(piece.label())) {
				this.font(span.style(), span.text());
				out.append(".label(").append(this.expr.string(span.text(), scope)).append(", ").append(this.text.styleOrEmpty(span.style(), scope)).append(')');
			}
		} else {
			out.append("glyph(").append(this.context.glyph(piece.glyph())).append(", ").append(style).append(", ").append(piece.x()).append(')');
		}
		if (piece.anchor() != Anchor.LEFT) {
			out.append(".anchor(DialogGlyphPiece.").append(piece.anchor().name()).append(", ").append(piece.offset()).append(')');
		}
		if (piece.extend()) {
			out.append(".extend()");
		}
		return out.toString();
	}

	private List<TextSpan> label(Text label) {
		List<TextSpan> spans = new ArrayList<>();
		if (label != null) {
			for (TextSpan span : label.flatten()) {
				if (!span.text().isEmpty()) {
					spans.add(span);
				}
			}
		}
		return spans;
	}

	private void font(Style style, String text) {
		this.context.textFont(style == null ? null : style.font());
		this.context.characters(TemplateUtil.PLACEHOLDER.matcher(text).replaceAll(""));
	}
}
