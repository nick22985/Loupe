package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReloadMessage(String level, String logger, String text, int count) {
	public boolean error() {
		return this.level.equals("ERROR") || this.level.equals("FATAL");
	}
}
