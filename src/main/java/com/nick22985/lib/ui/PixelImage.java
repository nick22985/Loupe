package com.nick22985.lib.ui;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PixelImage {
	private final int width;
	private final int height;
	private final int[] pixels;
	private int revision;
	private ImageHandle handle;

	public PixelImage(int width, int height) {
		this.width = width;
		this.height = height;
		this.pixels = new int[width * height];
	}

	public int width() {
		return this.width;
	}

	public int height() {
		return this.height;
	}

	public int pixel(int x, int y) {
		return this.pixels[y * this.width + x];
	}

	public void pixel(int x, int y, int argb) {
		this.pixels[y * this.width + x] = argb;
	}

	public void changed() {
		this.revision++;
	}

	public int revision() {
		return this.revision;
	}

	public ImageHandle handle() {
		return this.handle;
	}

	public void handle(ImageHandle handle) {
		this.handle = handle;
	}

	public void close() {
		if (this.handle != null) {
			this.handle.close();
			this.handle = null;
		}
	}
}
