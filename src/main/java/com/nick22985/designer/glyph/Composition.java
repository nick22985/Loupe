package com.nick22985.designer.glyph;

import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class Composition {
	private final GlyphLibrary library;
	private final List<Piece> pieces = new ArrayList<>();
	private final List<Section> sections = new ArrayList<>();
	private Piece selected;
	private Glyph armed;
	private int frame;
	private Runnable onChange = () -> {
	};
	private Runnable onSelect = () -> {
	};

	public Composition(GlyphLibrary library) {
		this.library = library;
	}

	public void onChange(Runnable onChange) {
		this.onChange = onChange;
	}

	public void onSelect(Runnable onSelect) {
		this.onSelect = onSelect;
	}

	public GlyphLibrary library() {
		return this.library;
	}

	public List<Piece> pieces() {
		return this.pieces;
	}

	public List<Section> sections() {
		return this.sections;
	}

	public Section section(int line) {
		for (Section section : this.sections) {
			if (section.covers(line)) {
				return section;
			}
		}
		return null;
	}

	public Section addSection(int from, int to) {
		Section section = new Section(from, to);
		this.sections.removeIf(other -> other.from() <= section.to() && other.to() >= section.from());
		this.sections.add(section);
		this.sections.sort((a, b) -> Integer.compare(a.from(), b.from()));
		this.changed();
		return section;
	}

	public void removeSection(Section section) {
		if (this.sections.remove(section)) {
			this.changed();
		}
	}

	public Piece selected() {
		return this.selected;
	}

	public int frame() {
		return this.frame;
	}

	public void frame(int frame) {
		this.frame = Math.max(0, frame);
		if (this.frame == 0) {
			for (Piece piece : this.pieces) {
				piece.anchor(Anchor.LEFT);
			}
		}
		this.changed();
	}

	public Glyph armed() {
		return this.armed;
	}

	public void arm(Glyph glyph) {
		this.armed = glyph;
	}

	public void load(Text text) {
		this.pieces.clear();
		this.sections.clear();
		this.pieces.addAll(GlyphComposeUtil.read(text, this.library));
		this.frame = 0;
		this.select(null);
	}

	public void load(Layout layout) {
		this.pieces.clear();
		this.pieces.addAll(layout.pieces());
		this.sections.clear();
		for (Section section : layout.sections()) {
			this.sections.add(section.copy());
		}
		this.frame = Math.max(0, layout.frame());
		this.anchor();
		this.select(null);
	}

	public List<Piece> expanded() {
		return GlyphComposeUtil.expand(this.pieces, this.library);
	}

	public int lines() {
		return GlyphComposeUtil.lines(this.expanded());
	}

	public void select(Piece piece) {
		this.selected = piece;
		this.onSelect.run();
	}

	public void changed() {
		this.anchor();
		this.onChange.run();
	}

	private void anchor() {
		GlyphComposeUtil.anchor(this.pieces, this.frame, this.library);
	}

	public void moved(Piece piece) {
		piece.offset(piece.x() - piece.anchor().base(this.frame, GlyphComposeUtil.bounds(piece, this.library)[2]));
	}

	public void anchor(Piece piece, Anchor anchor) {
		if (anchor != Anchor.LEFT && this.frame == 0) {
			this.normalize();
			this.frame = GlyphComposeUtil.extent(this.pieces, this.library);
		}
		piece.anchor(anchor);
		this.moved(piece);
		this.changed();
	}

	public Piece add(Piece piece) {
		this.pieces.add(piece);
		this.select(piece);
		this.changed();
		return piece;
	}

	public void remove(Piece piece) {
		if (piece != null && this.pieces.remove(piece)) {
			if (this.selected == piece) {
				this.select(null);
			}
			this.changed();
		}
	}

	public void clear() {
		this.pieces.clear();
		this.select(null);
		this.changed();
	}

	public Piece duplicate(Piece piece) {
		if (piece == null) {
			return null;
		}
		Piece copy = piece.copy();
		copy.x(piece.x() + GlyphComposeUtil.bounds(piece, this.library)[2] + 1);
		this.moved(copy);
		return this.add(copy);
	}

	public void insert(List<Piece> pieces, int line) {
		int first = Integer.MAX_VALUE;
		for (Piece piece : pieces) {
			first = Math.min(first, piece.line());
		}
		for (Piece piece : pieces) {
			piece.line(piece.line() - first + line);
			this.pieces.add(piece);
		}
		this.select(pieces.isEmpty() ? null : pieces.get(0));
		this.changed();
	}

	public void front(Piece piece) {
		if (piece != null && this.pieces.remove(piece)) {
			this.pieces.add(piece);
			this.changed();
		}
	}

	public void back(Piece piece) {
		if (piece != null && this.pieces.remove(piece)) {
			this.pieces.add(0, piece);
			this.changed();
		}
	}

	public Piece at(int x, int y) {
		for (int i = this.pieces.size() - 1; i >= 0; i--) {
			Piece piece = this.pieces.get(i);
			int[] box = GlyphComposeUtil.bounds(piece, this.library);
			if (x >= box[0] && y >= box[1] && x < box[0] + box[2] && y < box[1] + box[3]) {
				return piece;
			}
		}
		return null;
	}

	public void place(Piece piece, int x, int top) {
		piece.x(x);
		this.moved(piece);
		if (piece.isText()) {
			piece.line(Math.max(0, Math.round(top / (float) GlyphComposeUtil.LINE)));
			return;
		}
		if (piece.isStretch()) {
			piece.line(Math.max(0, Math.round((top - GlyphComposeUtil.BASELINE + piece.glyph().ascent()) / (float) GlyphComposeUtil.LINE)));
			return;
		}
		Glyph best = piece.glyph();
		int bestLine = piece.line();
		int bestError = Integer.MAX_VALUE;
		for (Glyph variant : this.library.variants(piece.glyph())) {
			int line = Math.max(0, Math.round((top - GlyphComposeUtil.BASELINE + variant.ascent()) / (float) GlyphComposeUtil.LINE));
			int error = Math.abs(line * GlyphComposeUtil.LINE + GlyphComposeUtil.BASELINE - variant.ascent() - top);
			if (error < bestError || error == bestError && variant.equals(piece.glyph())) {
				best = variant;
				bestLine = line;
				bestError = error;
			}
		}
		piece.glyph(best);
		piece.line(bestLine);
	}

	public void step(Piece piece, int direction) {
		if (!piece.isGlyph()) {
			piece.line(Math.max(0, piece.line() + direction));
			return;
		}
		int current = GlyphComposeUtil.top(piece);
		Glyph best = null;
		int bestLine = 0;
		int bestTop = 0;
		for (Glyph variant : this.library.variants(piece.glyph())) {
			for (int line = 0; line <= piece.line() + 2; line++) {
				int top = line * GlyphComposeUtil.LINE + GlyphComposeUtil.BASELINE - variant.ascent();
				boolean ahead = direction > 0 ? top > current : top < current;
				boolean closer = best == null || (direction > 0 ? top < bestTop : top > bestTop);
				if (ahead && closer) {
					best = variant;
					bestLine = line;
					bestTop = top;
				}
			}
		}
		if (best != null) {
			piece.glyph(best);
			piece.line(bestLine);
		}
	}

	public int normalize() {
		if (this.pieces.isEmpty() || this.frame > 0) {
			return 0;
		}
		int minX = Integer.MAX_VALUE;
		for (Piece piece : this.pieces) {
			minX = Math.min(minX, piece.x());
		}
		for (Piece piece : this.pieces) {
			piece.x(piece.x() - minX);
		}
		this.anchor();
		return -minX;
	}

	public Layout layout() {
		return new Layout(this.pieces, this.frame, this.sections);
	}

	public Composed compose() {
		return GlyphComposeUtil.write(this.pieces, this.library, this.frame);
	}
}
