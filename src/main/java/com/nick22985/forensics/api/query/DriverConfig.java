package com.nick22985.forensics.api.query;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record DriverConfig(boolean autoPage, int maxPages, long minIntervalMs, long timeoutMs, long quietMs) {
	public static DriverConfig defaults() {
		return new DriverConfig(true, 100, 1500, 10000, 1000);
	}
}
