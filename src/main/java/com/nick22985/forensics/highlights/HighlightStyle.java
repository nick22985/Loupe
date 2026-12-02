package com.nick22985.forensics.highlights;

import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.TextColor;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record HighlightStyle(TextColor colour, boolean bold, boolean italic, boolean underlined, boolean strikethrough, boolean obfuscated, boolean select) {
	public static final String FLAGS = "+/_-?=";

	public static HighlightStyle parse(String token) throws HighlightException {
		int end = token.length();
		while (end > 0 && FLAGS.indexOf(token.charAt(end - 1)) >= 0) {
			end--;
		}
		for (int split = token.length(); split >= end; split--) {
			String name = token.substring(0, split);
			String flags = token.substring(split);
			TextColor colour = name.isEmpty() ? null : TextColor.parse(name);
			if (colour == null && !name.isEmpty()) {
				continue;
			}
			if (colour == null && flags.isEmpty()) {
				break;
			}
			return new HighlightStyle(colour, flags.indexOf('+') >= 0, flags.indexOf('/') >= 0, flags.indexOf('_') >= 0, flags.indexOf('-') >= 0, flags.indexOf('?') >= 0, flags.indexOf('=') >= 0);
		}
		throw new HighlightException("Unknown colour or flags: " + token);
	}

	public Style applyTo(Style style) {
		Style out = style;
		if (this.colour != null) {
			out = out.withColor(this.colour);
		}
		if (this.bold) {
			out = out.withBold(true);
		}
		if (this.italic) {
			out = out.withItalic(true);
		}
		if (this.underlined) {
			out = out.withUnderlined(true);
		}
		if (this.strikethrough) {
			out = out.withStrikethrough(true);
		}
		if (this.obfuscated) {
			out = out.withObfuscated(true);
		}
		return out;
	}
}
