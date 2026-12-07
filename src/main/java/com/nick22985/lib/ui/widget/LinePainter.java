package com.nick22985.lib.ui.widget;

import com.nick22985.lib.ui.Canvas;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
@FunctionalInterface
public interface LinePainter {
	void paint(Canvas canvas, int index, int x, int y, int width, boolean hovered);
}
