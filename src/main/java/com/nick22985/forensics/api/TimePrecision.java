package com.nick22985.forensics.api;

import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public enum TimePrecision {
	EXACT,
	MINUTE,
	RELATIVE;

	public String serializedName() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public static TimePrecision byName(String name) {
		for (TimePrecision precision : values()) {
			if (precision.serializedName().equalsIgnoreCase(name)) {
				return precision;
			}
		}
		return null;
	}
}
