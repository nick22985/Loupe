package com.nick22985.lib.util;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PngUtilTest {
	private static byte[] header(int width, int height) {
		byte[] bytes = new byte[PngUtil.HEADER];
		System.arraycopy("IHDR".getBytes(StandardCharsets.US_ASCII), 0, bytes, 12, 4);
		bytes[18] = (byte) (width >> 8);
		bytes[19] = (byte) width;
		bytes[22] = (byte) (height >> 8);
		bytes[23] = (byte) height;
		return bytes;
	}

	@Test
	void readsTheSizeFromTheHeader() {
		assertArrayEquals(new int[] {16, 16}, PngUtil.size(header(16, 16)));
		assertArrayEquals(new int[] {512, 1024}, PngUtil.size(header(512, 1024)));
		assertNull(PngUtil.size("not a png".getBytes(StandardCharsets.US_ASCII)));
		assertNull(PngUtil.size(null));
	}

	@Test
	void bigCountsPixelsNotSides() {
		assertTrue(PngUtil.big(512, 512));
		assertTrue(PngUtil.big(2048, 128));
		assertFalse(PngUtil.big(511, 512));
		assertFalse(PngUtil.big(16, 4096));
	}
}
