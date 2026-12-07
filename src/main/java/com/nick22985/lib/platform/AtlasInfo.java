package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record AtlasInfo(String id, int width, int height, int mipLevel, int requestedMip, int sprites, int limitingCount, List<String> limiting) {
	public long bytes() {
		long total = 0;
		for (int level = 0; level <= this.mipLevel; level++) {
			total += (long) Math.max(1, this.width >> level) * Math.max(1, this.height >> level) * 4L;
		}
		return total;
	}

	public boolean mipDropped() {
		return this.mipLevel < this.requestedMip;
	}
}
