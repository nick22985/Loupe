package com.nick22985.lib.render;

import java.util.Arrays;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class LineBatch {
	private final float width;
	private float[] coords = new float[96];
	private int[] colors = new int[16];
	private int count;

	public LineBatch(float width) {
		this.width = width;
	}

	public float width() {
		return this.width;
	}

	public int count() {
		return this.count;
	}

	public float[] coords() {
		return this.coords;
	}

	public int[] colors() {
		return this.colors;
	}

	public void add(float ax, float ay, float az, float bx, float by, float bz, int argb) {
		if (this.count == this.colors.length) {
			this.colors = Arrays.copyOf(this.colors, this.count * 2);
			this.coords = Arrays.copyOf(this.coords, this.count * 12);
		}
		int i = this.count * 6;
		this.coords[i] = ax;
		this.coords[i + 1] = ay;
		this.coords[i + 2] = az;
		this.coords[i + 3] = bx;
		this.coords[i + 4] = by;
		this.coords[i + 5] = bz;
		this.colors[this.count] = argb;
		this.count++;
	}
}
