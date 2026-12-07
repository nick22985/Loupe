package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PacketBundle(int id, int index, int size) {
	public static final int HEADER = -1;

	public boolean header() {
		return this.index == HEADER;
	}
}
