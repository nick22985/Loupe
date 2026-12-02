package com.nick22985.forensics.highlights.util;

import com.nick22985.forensics.highlights.HighlightException;
import com.nick22985.forensics.highlights.HighlightRule;
import com.nick22985.forensics.highlights.HighlightStyle;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HighlightUtil {
	public static final String COMMENT = "//";

	private HighlightUtil() {
	}

	public static List<HighlightRule> parse(List<String> lines, List<String> problems) {
		List<HighlightRule> rules = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i).strip();
			if (line.isEmpty() || line.startsWith(COMMENT)) {
				continue;
			}
			try {
				rules.add(HighlightRule.parse(line));
			} catch (HighlightException e) {
				problems.add("Rule " + (i + 1) + ": " + e.getMessage());
			}
		}
		return rules;
	}

	public static Text apply(Text text, List<HighlightRule> rules) {
		if (rules.isEmpty()) {
			return text;
		}
		List<TextSpan> spans = text.flatten();
		StringBuilder plain = new StringBuilder();
		for (TextSpan span : spans) {
			plain.append(span.text());
		}
		String line = plain.toString();
		Style[] styles = new Style[line.length()];
		int at = 0;
		for (TextSpan span : spans) {
			Arrays.fill(styles, at, at + span.text().length(), span.style());
			at += span.text().length();
		}
		boolean changed = false;
		for (HighlightRule rule : rules) {
			Matcher matcher = rule.pattern().matcher(line);
			while (matcher.find()) {
				if (rule.style().select()) {
					for (int group = 1; group <= matcher.groupCount(); group++) {
						changed |= restyle(styles, matcher.start(group), matcher.end(group), rule.style());
					}
				} else {
					changed |= restyle(styles, matcher.start(), matcher.end(), rule.style());
				}
			}
		}
		return changed ? Text.fromSpans(spans(line, styles)) : text;
	}

	public static Text preview(HighlightRule rule) {
		return Text.join(List.of(
			Text.literal(rule.styleToken(), rule.style().applyTo(Style.EMPTY.withColor(Formatting.WHITE))),
			Text.literal(" " + rule.pattern().pattern(), Style.EMPTY.withColor(Formatting.GRAY))));
	}

	private static boolean restyle(Style[] styles, int start, int end, HighlightStyle style) {
		boolean changed = false;
		for (int i = Math.max(start, 0); i < end; i++) {
			Style next = style.applyTo(styles[i]);
			if (!next.equals(styles[i])) {
				styles[i] = next;
				changed = true;
			}
		}
		return changed;
	}

	private static List<TextSpan> spans(String line, Style[] styles) {
		List<TextSpan> out = new ArrayList<>();
		int start = 0;
		for (int i = 1; i <= line.length(); i++) {
			if (i == line.length() || !styles[i].equals(styles[start])) {
				out.add(new TextSpan(line.substring(start, i), styles[start]));
				start = i;
			}
		}
		return out;
	}
}
