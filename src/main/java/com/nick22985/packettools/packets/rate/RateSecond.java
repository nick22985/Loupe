package com.nick22985.packettools.packets.rate;

import com.nick22985.packettools.packets.PacketStats;
import java.util.Map;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public record RateSecond(long second, int incoming, int outgoing, float tps, Map<String, PacketStats> types) {
	public int total() {
		return this.incoming + this.outgoing;
	}

	public long start() {
		return this.second * 1000L;
	}
}
