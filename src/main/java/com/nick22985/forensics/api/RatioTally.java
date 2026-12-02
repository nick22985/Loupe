package com.nick22985.forensics.api;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record RatioTally(int host, int ore) {
	public static final RatioTally EMPTY = new RatioTally(0, 0);

	public RatioTally plus(RatioTally other) {
		return new RatioTally(this.host + other.host, this.ore + other.ore);
	}

	public double ratio() {
		return this.ore == 0 ? 0 : (double) this.host / this.ore;
	}
}
