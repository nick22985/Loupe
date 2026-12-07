package com.nick22985.packettools.packets;

import com.nick22985.lib.platform.PacketMessage;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record PacketStats(int incoming, int outgoing) {
	public static final PacketStats EMPTY = new PacketStats(0, 0);

	public PacketStats with(PacketMessage message) {
		return message.incoming() ? new PacketStats(this.incoming + 1, this.outgoing) : new PacketStats(this.incoming, this.outgoing + 1);
	}

	public int total() {
		return this.incoming + this.outgoing;
	}
}
