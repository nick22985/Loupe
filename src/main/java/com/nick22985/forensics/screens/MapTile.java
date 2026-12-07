package com.nick22985.forensics.screens;

import com.nick22985.lib.ui.PixelImage;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class MapTile {
	private final MapTileKey key;
	private PixelImage image;
	private long sampled;

	public MapTile(MapTileKey key) {
		this.key = key;
	}

	public MapTileKey key() {
		return this.key;
	}

	public PixelImage image() {
		return this.image;
	}

	public long sampled() {
		return this.sampled;
	}

	public void update(PixelImage image, long sampled) {
		if (this.image != null && this.image != image) {
			this.image.close();
		}
		this.image = image;
		this.sampled = sampled;
	}

	public void close() {
		this.update(null, this.sampled);
	}
}
