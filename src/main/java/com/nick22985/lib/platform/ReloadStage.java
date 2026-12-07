package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReloadStage(String name, long prepareNanos, long applyNanos) {
	public long nanos() {
		return this.prepareNanos + this.applyNanos;
	}
}
