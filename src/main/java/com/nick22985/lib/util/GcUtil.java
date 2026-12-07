package com.nick22985.lib.util;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class GcUtil {
	private GcUtil() {
	}

	public static boolean concurrent(String collector) {
		return collector.endsWith(" Cycles") || collector.equals("G1 Concurrent GC");
	}
}
