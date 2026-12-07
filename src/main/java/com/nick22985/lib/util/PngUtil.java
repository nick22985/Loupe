package com.nick22985.lib.util;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PngUtil {
	public static final int HEADER = 24;
	public static final long BIG_PIXELS = 512L * 512L;

	private PngUtil() {
	}

	public static int[] size(byte[] bytes) {
		if (bytes == null || bytes.length < HEADER || bytes[12] != 'I' || bytes[13] != 'H' || bytes[14] != 'D' || bytes[15] != 'R') {
			return null;
		}
		return new int[] {PngUtil.integer(bytes, 16), PngUtil.integer(bytes, 20)};
	}

	public static boolean big(int width, int height) {
		return (long) width * height >= BIG_PIXELS;
	}

	private static int integer(byte[] bytes, int offset) {
		return (bytes[offset] & 0xFF) << 24 | (bytes[offset + 1] & 0xFF) << 16 | (bytes[offset + 2] & 0xFF) << 8 | bytes[offset + 3] & 0xFF;
	}
}
