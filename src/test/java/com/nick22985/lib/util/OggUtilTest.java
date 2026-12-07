package com.nick22985.lib.util;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class OggUtilTest {
	private static byte[] header(int channels) {
		byte[] bytes = new byte[27 + 1 + 30];
		System.arraycopy("OggS".getBytes(StandardCharsets.US_ASCII), 0, bytes, 0, 4);
		bytes[26] = 1;
		bytes[27] = 30;
		bytes[28] = 1;
		System.arraycopy("vorbis".getBytes(StandardCharsets.US_ASCII), 0, bytes, 29, 6);
		bytes[28 + 11] = (byte) channels;
		return bytes;
	}

	@Test
	void readsTheChannelCount() {
		assertEquals(1, OggUtil.channels(header(1)));
		assertEquals(2, OggUtil.channels(header(2)));
		assertEquals(0, OggUtil.channels("not an ogg file at all, just text".getBytes(StandardCharsets.US_ASCII)));
	}
}
