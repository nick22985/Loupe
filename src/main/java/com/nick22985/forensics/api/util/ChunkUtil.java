package com.nick22985.forensics.api.util;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ChunkUtil {
	private ChunkUtil() {
	}

	public static long key(int chunkX, int chunkZ) {
		return (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
	}
}
