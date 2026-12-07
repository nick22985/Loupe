package com.nick22985.designer.glyph;

import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import com.nick22985.lib.ui.TextMetrics;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class WidthStub implements TextMetrics {
	@Override
	public int textWidth(String text) {
		return text.length() * 6;
	}

	@Override
	public int textWidth(Text text) {
		int width = 0;
		for (TextSpan span : text.flatten()) {
			width += span.text().codePointCount(0, span.text().length()) * (span.style().font() == null ? 6 : 11);
		}
		return width;
	}

	@Override
	public List<Text> wrap(Text text, int width) {
		List<TextSpan> spans = text.flatten();
		Style style = spans.isEmpty() ? Style.EMPTY : spans.get(0).style();
		List<Text> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.plain().split(" ")) {
			if (line.length() > 0 && (line.length() + 1 + word.length()) * 6 > width) {
				lines.add(Text.literal(line.toString(), style));
				line.setLength(0);
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		lines.add(Text.literal(line.toString(), style));
		return lines;
	}

	@Override
	public String trimToWidth(String text, int width) {
		return text;
	}

	@Override
	public Text trimToWidth(Text text, int width) {
		return text;
	}
}
