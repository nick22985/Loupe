package com.nick22985.lib.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ColorUtilTest {
	@Test
	void parsesArgbAndRgb() {
		assertEquals(0x40808080, ColorUtil.parseArgb("#40808080"));
		assertEquals(0xFF00FFFF, ColorUtil.parseArgb("#00FFFF"));
		assertNull(ColorUtil.parseArgb("#12345"));
		assertNull(ColorUtil.parseArgb("nope"));
	}

	@Test
	void formatsArgb() {
		assertEquals("#A8000000", ColorUtil.toArgbHex(0xA8000000));
		assertEquals(0xA8000000, ColorUtil.parseArgb(ColorUtil.toArgbHex(0xA8000000)));
	}

	@Test
	void shadesKeepingAlpha() {
		assertEquals(0x80403020, ColorUtil.shade(0x80806040, 0.5F));
		assertEquals(0xFFFFFFFF, ColorUtil.shade(0xFFC0C0C0, 2F));
	}
}
