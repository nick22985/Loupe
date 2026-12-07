package com.nick22985.packtools;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record TextureEntry(String path, int width, int height, long size) {
	public long pixels() {
		return (long) this.width * this.height;
	}
}
