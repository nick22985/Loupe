package com.nick22985.forensics.screenshots;

import com.nick22985.forensics.screenshots.util.ScreenshotUtil;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScreenshotUtilTest {
	private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 2, 9, 5, 7);

	@Test
	void namesFiles() {
		assertEquals("2026-12-02_09.05.07.png", ScreenshotUtil.name(TIME, null, true, true, false));
		assertEquals("Griefer/2026-12-02_09.05.07.png", ScreenshotUtil.name(TIME, "Griefer", true, false, false));
		assertEquals("2026-12-02_09.05.07-Griefer.png", ScreenshotUtil.name(TIME, "Griefer", false, true, false));
		assertEquals("Griefer/2026-12-02/2026-12-02_09.05.07-Griefer.png", ScreenshotUtil.name(TIME, "Griefer", true, true, true));
		assertEquals("2026-12-02/2026-12-02_09.05.07.png", ScreenshotUtil.name(TIME, "", true, false, true));
	}

	@Test
	void stripsUnsafePlayerNames() {
		assertEquals("evil/2026-12-02_09.05.07.png", ScreenshotUtil.name(TIME, "../ev il", true, false, false));
		assertEquals("", ScreenshotUtil.safe(null));
		assertEquals("Name_1", ScreenshotUtil.safe("Name_1"));
	}

	@Test
	void findsFreeNames() {
		assertEquals("a.png", ScreenshotUtil.unique("a.png", Set.of()::contains));
		assertEquals("a_2.png", ScreenshotUtil.unique("a.png", Set.of("a.png", "a_1.png")::contains));
		assertNull(ScreenshotUtil.unique("a.png", name -> true));
	}
}
