package com.nick22985.lib.util;

import java.nio.charset.StandardCharsets;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class OggUtil {
	public static final int HEADER = 27 + 255 + 12;

	private OggUtil() {
	}

	public static int channels(byte[] header) {
		if (header.length < 28 || header[0] != 'O' || header[1] != 'g' || header[2] != 'g' || header[3] != 'S') {
			return 0;
		}
		int start = 27 + (header[26] & 0xFF);
		if (header.length < start + 12 || header[start] != 1 || !new String(header, start + 1, 6, StandardCharsets.US_ASCII).equals("vorbis")) {
			return 0;
		}
		return header[start + 11] & 0xFF;
	}
}
