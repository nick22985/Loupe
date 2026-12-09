package com.nick22985.packettools.packets.rate;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public record RateSummary(int secondIn, int secondOut, int minuteIn, int minuteOut, int peak, long peakTime, float tps, int events) {
	public static final RateSummary EMPTY = new RateSummary(0, 0, 0, 0, 0, 0, -1, 0);

	public int second() {
		return this.secondIn + this.secondOut;
	}

	public int minute() {
		return this.minuteIn + this.minuteOut;
	}
}
