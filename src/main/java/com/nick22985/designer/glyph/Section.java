package com.nick22985.designer.glyph;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class Section {
	private int from;
	private int to;
	private String repeat = "";
	private String as = "item";
	private String showIf = "";

	public Section(int from, int to) {
		this.from = Math.max(0, from);
		this.to = Math.max(this.from, to);
	}

	public int from() {
		return this.from;
	}

	public void from(int from) {
		this.from = Math.max(0, from);
		this.to = Math.max(this.from, this.to);
	}

	public int to() {
		return this.to;
	}

	public void to(int to) {
		this.to = Math.max(this.from, to);
	}

	public boolean covers(int line) {
		return line >= this.from && line <= this.to;
	}

	public String repeat() {
		return this.repeat;
	}

	public void repeat(String repeat) {
		this.repeat = repeat == null ? "" : repeat;
	}

	public String as() {
		return this.as;
	}

	public void as(String as) {
		this.as = as == null || as.isBlank() ? "item" : as;
	}

	public String showIf() {
		return this.showIf;
	}

	public void showIf(String showIf) {
		this.showIf = showIf == null ? "" : showIf;
	}

	public Section copy() {
		Section copy = new Section(this.from, this.to);
		copy.repeat = this.repeat;
		copy.as = this.as;
		copy.showIf = this.showIf;
		return copy;
	}
}
