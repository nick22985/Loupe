package com.nick22985.builder.vision.util;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
class VisionUtilTest {
	@Test
	void readsNamedTimesInAnyCase() {
		assertEquals(OptionalInt.of(6000), VisionUtil.parseTime("noon"));
		assertEquals(OptionalInt.of(18000), VisionUtil.parseTime("Midnight"));
		assertEquals(OptionalInt.of(23000), VisionUtil.parseTime("sunrise"));
	}

	@Test
	void wrapsTicksIntoOneDay() {
		assertEquals(OptionalInt.of(1234), VisionUtil.parseTime("1234"));
		assertEquals(OptionalInt.of(1000), VisionUtil.parseTime("25000"));
		assertEquals(OptionalInt.of(23000), VisionUtil.parseTime("-1000"));
	}

	@Test
	void rejectsOtherWords() {
		assertEquals(OptionalInt.empty(), VisionUtil.parseTime("lunch"));
		assertEquals(OptionalInt.empty(), VisionUtil.parseTime(""));
	}
}
