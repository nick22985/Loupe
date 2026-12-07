package com.nick22985.packettools.packets;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record TypeRow(PacketKind kind, PacketEntry entry, int hidden, int total) {
	public boolean group() {
		return this.entry == null;
	}
}
