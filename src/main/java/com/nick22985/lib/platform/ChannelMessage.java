package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record ChannelMessage(long time, boolean incoming, String channel, int size, byte[] data) {
	public boolean captured() {
		return this.data != null;
	}

	public boolean truncated() {
		return this.data != null && this.data.length < this.size;
	}
}
