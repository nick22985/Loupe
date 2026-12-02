package com.nick22985.forensics.highlights;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record HighlightRule(String line, String styleToken, HighlightStyle style, Pattern pattern) {
	public static HighlightRule parse(String line) throws HighlightException {
		String trimmed = line.strip();
		int space = trimmed.indexOf(' ');
		if (space < 0) {
			throw new HighlightException("A rule needs a style and a pattern, like: red+ diamond");
		}
		String token = trimmed.substring(0, space);
		String regex = trimmed.substring(space + 1).strip();
		HighlightStyle style = HighlightStyle.parse(token);
		Pattern pattern;
		try {
			pattern = Pattern.compile(regex);
		} catch (PatternSyntaxException e) {
			throw new HighlightException("Bad pattern: " + e.getDescription());
		}
		if (style.select() && pattern.matcher("").groupCount() == 0) {
			throw new HighlightException("Select mode (=) needs a capture group in the pattern");
		}
		return new HighlightRule(token + " " + regex, token, style, pattern);
	}
}
