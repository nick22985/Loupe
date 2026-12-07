package com.nick22985.builder.cui;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record Palette(int edge, int grid, int first, int second) {
	public static final Palette UNSET = new Palette(0, 0, 0, 0);

	public Palette over(Palette base) {
		return new Palette(this.edge == 0 ? base.edge : this.edge, this.grid == 0 ? base.grid : this.grid, this.first == 0 ? base.first : this.first, this.second == 0 ? base.second : this.second);
	}

	public Palette with(int index, int colour) {
		return switch (index) {
			case 0 -> new Palette(colour, this.grid, this.first, this.second);
			case 1 -> new Palette(this.edge, colour, this.first, this.second);
			case 2 -> new Palette(this.edge, this.grid, colour, this.second);
			case 3 -> new Palette(this.edge, this.grid, this.first, colour);
			default -> this;
		};
	}

	public Palette faded(float factor) {
		return new Palette(this.fade(this.edge, factor), this.fade(this.grid, factor), this.fade(this.first, factor), this.fade(this.second, factor));
	}

	private int fade(int argb, float factor) {
		int alpha = Math.round((argb >>> 24) * factor);
		return alpha << 24 | argb & 0xFFFFFF;
	}
}
