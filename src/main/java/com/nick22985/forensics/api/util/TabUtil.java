package com.nick22985.forensics.api.util;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.TextMetrics;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.ButtonStyle;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.util.DrawUtil;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TabUtil {
	public static final int TEXT_ROW = 12;
	private static final int ROW_BUTTON_GAP = 2;
	private static final int ROW_BUTTON_PAD = 10;

	private TabUtil() {
	}

	public static int rowButton(TextMetrics metrics, Row row, Button button, int right) {
		int width = metrics.textWidth(button.label()) + ROW_BUTTON_PAD;
		row.placeRight(button.style(ButtonStyle.FLAT), right, 1, width, row.height() - 2);
		return right + width + ROW_BUTTON_GAP;
	}

	public static Row textRow(Text text, int colour) {
		Row row = new Row(TEXT_ROW);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, text, self.x() + 4, self.y() + 2, self.width() - 8, colour));
		return row;
	}

	public static Row heading(Text text) {
		Row row = new Row(TEXT_ROW);
		row.decorate((canvas, self) -> DrawUtil.sectionHeading(canvas, text, self.x(), self.y() + 2, self.width()));
		return row;
	}
}
