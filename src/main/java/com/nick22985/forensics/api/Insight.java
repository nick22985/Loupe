package com.nick22985.forensics.api;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Insight(String player, int deposits, double hours, double depositsPerHour, int tunnelBlocks, double straightness, double beeline) {
	public static final double UNKNOWN = -1;
	public static final double SUSPICIOUS_BEELINE = 0.75;

	public boolean suspicious() {
		return this.beeline >= SUSPICIOUS_BEELINE;
	}
}
