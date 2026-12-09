package com.nick22985.packettools.packets.rate;

import java.util.List;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public record LagEvent(LagKind kind, long start, long end, long value, long gc, List<LagCulprit> culprits, boolean settled) {
	public static LagEvent of(LagKind kind, long start, long end, long value) {
		return new LagEvent(kind, start, end, value, 0, List.of(), false);
	}

	public long duration() {
		return this.end - this.start;
	}

	public LagEvent with(long gc, List<LagCulprit> culprits, boolean settled) {
		return new LagEvent(this.kind, this.start, this.end, this.value, gc, culprits, settled);
	}

	public boolean overlaps(long from, long to) {
		return this.start < to && this.end > from;
	}
}
