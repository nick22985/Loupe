package com.nick22985.forensics.api.source;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record DateFormat(String pattern, DateTimeFormatter formatter, boolean year, boolean seconds) {
	public static DateFormat of(String pattern) {
		String letters = pattern.replaceAll("'[^']*'", "");
		return new DateFormat(pattern, DateTimeFormatter.ofPattern(pattern, Locale.ROOT), letters.indexOf('y') >= 0 || letters.indexOf('u') >= 0, letters.indexOf('s') >= 0);
	}
}
