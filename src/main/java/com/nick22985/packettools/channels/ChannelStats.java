package com.nick22985.packettools.channels;

import com.nick22985.lib.platform.ChannelMessage;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record ChannelStats(int incoming, int outgoing, long bytes) {
	public static final ChannelStats EMPTY = new ChannelStats(0, 0, 0);

	public ChannelStats with(ChannelMessage message) {
		return new ChannelStats(this.incoming + (message.incoming() ? 1 : 0), this.outgoing + (message.incoming() ? 0 : 1), this.bytes + Math.max(0, message.size()));
	}
}
