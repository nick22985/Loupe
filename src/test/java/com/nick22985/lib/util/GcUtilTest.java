package com.nick22985.lib.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
class GcUtilTest {
	@Test
	void concurrentCyclesAreNotPauses() {
		assertTrue(GcUtil.concurrent("ZGC Major Cycles"));
		assertTrue(GcUtil.concurrent("ZGC Minor Cycles"));
		assertTrue(GcUtil.concurrent("Shenandoah Cycles"));
		assertTrue(GcUtil.concurrent("G1 Concurrent GC"));
		assertFalse(GcUtil.concurrent("ZGC Major Pauses"));
		assertFalse(GcUtil.concurrent("Shenandoah Pauses"));
		assertFalse(GcUtil.concurrent("G1 Young Generation"));
		assertFalse(GcUtil.concurrent("G1 Old Generation"));
		assertFalse(GcUtil.concurrent("PS Scavenge"));
	}
}
