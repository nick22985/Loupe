package com.nick22985.lib.data;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record TextureAnimation(int frameWidth, int frameHeight, int sheetFrames, List<AnimationFrame> frames, boolean interpolate) {
	public boolean animated() {
		return this.frames.size() > 1;
	}

	public int columns(int sheetWidth) {
		return Math.max(1, sheetWidth / this.frameWidth);
	}

	public int totalTicks() {
		int total = 0;
		for (AnimationFrame frame : this.frames) {
			total += frame.time();
		}
		return total;
	}
}
