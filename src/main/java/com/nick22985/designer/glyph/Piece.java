package com.nick22985.designer.glyph;

import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class Piece {
	public static final int PAD = 3;

	private final PieceKind kind;
	private Glyph glyph;
	private String text;
	private Style style;
	private int x;
	private int line;
	private Anchor anchor = Anchor.LEFT;
	private int offset;
	private int wrap;
	private Glyph capLeft;
	private Glyph capRight;
	private int span;
	private int pad = PAD;
	private Text label = Text.EMPTY;
	private String showIf = "";
	private boolean extend;

	private Piece(PieceKind kind, Glyph glyph, String text, Style style, int x, int line) {
		this.kind = kind;
		this.glyph = glyph;
		this.text = text;
		this.style = style;
		this.x = x;
		this.line = line;
	}

	public static Piece glyph(Glyph glyph, Style style, int x, int line) {
		return new Piece(PieceKind.GLYPH, glyph, glyph.character(), style, x, line);
	}

	public static Piece text(String text, Style style, int x, int line) {
		return new Piece(PieceKind.TEXT, null, text, style, x, line);
	}

	public static Piece stretch(Glyph fill, Style style, int x, int line) {
		return new Piece(PieceKind.STRETCH, fill, fill.character(), style, x, line);
	}

	public PieceKind kind() {
		return this.kind;
	}

	public boolean isGlyph() {
		return this.kind == PieceKind.GLYPH;
	}

	public boolean isText() {
		return this.kind == PieceKind.TEXT;
	}

	public boolean isStretch() {
		return this.kind == PieceKind.STRETCH;
	}

	public Glyph glyph() {
		return this.glyph;
	}

	public void glyph(Glyph glyph) {
		this.glyph = glyph;
		this.text = glyph.character();
	}

	public String text() {
		return this.text;
	}

	public void text(String text) {
		this.text = text;
	}

	public Style style() {
		return this.style;
	}

	public void style(Style style) {
		this.style = style;
	}

	public int x() {
		return this.x;
	}

	public void x(int x) {
		this.x = x;
	}

	public int line() {
		return this.line;
	}

	public void line(int line) {
		this.line = line;
	}

	public Anchor anchor() {
		return this.anchor;
	}

	public void anchor(Anchor anchor) {
		this.anchor = anchor;
	}

	public int offset() {
		return this.offset;
	}

	public void offset(int offset) {
		this.offset = offset;
	}

	public int wrap() {
		return this.wrap;
	}

	public void wrap(int wrap) {
		this.wrap = Math.max(0, wrap);
	}

	public Glyph capLeft() {
		return this.capLeft;
	}

	public void capLeft(Glyph capLeft) {
		this.capLeft = capLeft;
	}

	public Glyph capRight() {
		return this.capRight;
	}

	public void capRight(Glyph capRight) {
		this.capRight = capRight;
	}

	public int span() {
		return this.span;
	}

	public void span(int span) {
		this.span = Math.max(0, span);
	}

	public int pad() {
		return this.pad;
	}

	public void pad(int pad) {
		this.pad = Math.max(0, pad);
	}

	public Text label() {
		return this.label;
	}

	public void label(Text label) {
		this.label = label == null ? Text.EMPTY : label;
	}

	public String showIf() {
		return this.showIf;
	}

	public void showIf(String showIf) {
		this.showIf = showIf == null ? "" : showIf;
	}

	public boolean extend() {
		return this.extend;
	}

	public void extend(boolean extend) {
		this.extend = extend;
	}

	public Piece copy() {
		Piece copy = new Piece(this.kind, this.glyph, this.text, this.style, this.x, this.line);
		copy.anchor = this.anchor;
		copy.offset = this.offset;
		copy.wrap = this.wrap;
		copy.capLeft = this.capLeft;
		copy.capRight = this.capRight;
		copy.span = this.span;
		copy.pad = this.pad;
		copy.label = this.label;
		copy.showIf = this.showIf;
		copy.extend = this.extend;
		return copy;
	}
}
