package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.HudPlacement;
import com.nick22985.forensics.api.HudPlacements;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import java.util.List;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class HudDragArea extends Widget {
	private static final int FILL = 0x50000000;
	private static final int HOVER = 0x30FFFFFF;
	private final HudPlacements placements;
	private final Text hint;
	private HudPlacement dragging;
	private int grabX;
	private int grabY;

	public HudDragArea(HudPlacements placements, Text hint) {
		this.placements = placements;
		this.hint = hint;
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		DrawUtil.textCentered(canvas, this.hint, this.x + this.width / 2, this.y + this.height * 2 / 3 - 14, Theme.TEXT);
		for (HudPlacement placement : this.placements.all()) {
			Rect box = placement.rect(this.width, this.height);
			boolean hot = placement == this.dragging || this.dragging == null && box.contains(mouseX - this.x, mouseY - this.y);
			int left = this.x + box.x();
			int top = this.y + box.y();
			DrawUtil.rect(canvas, left, top, box.width(), box.height(), hot ? HOVER : FILL);
			DrawUtil.dashedOutline(canvas, left, top, box.width(), box.height(), hot ? Theme.YELLOW : Theme.GOLD);
			DrawUtil.textClipped(canvas, placement.title(), left + 3, top + 3, box.width() - 6, hot ? Theme.YELLOW : Theme.GOLD);
		}
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!input.left()) {
			return false;
		}
		List<HudPlacement> all = this.placements.all();
		for (int i = all.size() - 1; i >= 0; i--) {
			Rect box = all.get(i).rect(this.width, this.height);
			if (box.contains(input.x() - this.x, input.y() - this.y)) {
				this.dragging = all.get(i);
				this.grabX = (int) input.x() - this.x - box.x();
				this.grabY = (int) input.y() - this.y - box.y();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseInput input, double deltaX, double deltaY) {
		if (this.dragging == null) {
			return false;
		}
		this.dragging.move((int) input.x() - this.x - this.grabX, (int) input.y() - this.y - this.grabY, this.width, this.height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseInput input) {
		boolean was = this.dragging != null;
		this.dragging = null;
		return was;
	}
}
