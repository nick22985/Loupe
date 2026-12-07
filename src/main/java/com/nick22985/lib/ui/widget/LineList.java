package com.nick22985.lib.ui.widget;

import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.util.DrawUtil;
import java.util.function.IntConsumer;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public class LineList extends ScrollPanel {
	private final int lineHeight;
	private LinePainter painter = (canvas, index, x, y, width, hovered) -> {
	};
	private IntConsumer onSelect = index -> {
	};
	private int count;
	private int selected = -1;
	private boolean follow;

	public LineList(int lineHeight) {
		this.lineHeight = lineHeight;
		this.scrollStep(lineHeight * 3);
		this.contentHeight(0);
	}

	public LineList painter(LinePainter painter) {
		this.painter = painter;
		return this;
	}

	public LineList onSelect(IntConsumer onSelect) {
		this.onSelect = onSelect;
		return this;
	}

	public LineList follow(boolean follow) {
		this.follow = follow;
		return this;
	}

	public int count() {
		return this.count;
	}

	public void count(int count) {
		boolean atBottom = this.scroll() >= this.maxScroll();
		this.count = count;
		this.contentHeight(this.padding() * 2 + count * this.lineHeight);
		if (this.selected >= count) {
			this.selected = -1;
		}
		if (this.follow && atBottom) {
			this.scrollToBottom();
		}
	}

	public int selected() {
		return this.selected;
	}

	public void selected(int selected) {
		this.selected = selected;
	}

	@Override
	protected void renderChildren(Canvas canvas, int mouseX, int mouseY, float delta) {
		this.scroll(this.scroll());
		canvas.pushClip(this.x, this.y, this.width, this.height);
		int width = this.contentWidth();
		int first = Math.max(0, (this.scroll() - this.padding()) / this.lineHeight);
		for (int i = first; i < this.count; i++) {
			int lineY = this.contentY() + i * this.lineHeight - this.scroll();
			if (lineY >= this.y + this.height) {
				break;
			}
			boolean hovered = this.contains(mouseX, mouseY) && mouseX < this.contentX() + width && mouseY >= lineY && mouseY < lineY + this.lineHeight;
			if (i == this.selected) {
				DrawUtil.rect(canvas, this.contentX(), lineY, width, this.lineHeight, Theme.ROW_SELECTED);
			} else if (hovered) {
				DrawUtil.rect(canvas, this.contentX(), lineY, width, this.lineHeight, Theme.ROW_HOVER);
			}
			this.painter.paint(canvas, i, this.contentX() + 2, lineY, width - 4, hovered);
		}
		canvas.popClip();
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (super.mouseClicked(input)) {
			return true;
		}
		if (!input.left()) {
			return false;
		}
		int index = (int) Math.floor((input.y() - this.contentY() + this.scroll()) / this.lineHeight);
		if (index < 0 || index >= this.count) {
			return false;
		}
		this.selected = index;
		this.onSelect.accept(index);
		return true;
	}
}
