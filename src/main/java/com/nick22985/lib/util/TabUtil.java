package com.nick22985.lib.util;

import com.nick22985.lib.ui.Rect;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class TabUtil {
	public static final int SIZE = 18;
	private static final int GAP = 2;
	private static final int SPACING = 2;
	private static final int TOP = 4;
	private static final int EDGE = 2;

	private TabUtil() {
	}

	public static List<Rect> layout(Rect panel, int count) {
		List<Rect> rects = new ArrayList<>(Math.max(0, count));
		int x = Math.max(EDGE, panel.x() - GAP - SIZE);
		for (int i = 0; i < count; i++) {
			rects.add(new Rect(x, panel.y() + TOP + i * (SIZE + SPACING), SIZE, SIZE));
		}
		return rects;
	}
}
