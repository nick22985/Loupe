package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReloadPause(long offsetMillis, long millis, String collector, String cause) {
}
