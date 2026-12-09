package com.nick22985.packettools.packets.rate;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public record LagCulprit(String name, int incoming, int outgoing, double usual) {
	public int total() {
		return this.incoming + this.outgoing;
	}

	public boolean known() {
		return this.usual >= 0;
	}

	public double excess() {
		return this.known() ? this.total() - this.usual : this.total();
	}

	public double ratio() {
		return this.known() ? this.total() / Math.max(1.0, this.usual) : 0;
	}
}
