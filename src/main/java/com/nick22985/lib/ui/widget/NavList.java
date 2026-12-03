package com.nick22985.lib.ui.widget;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class NavList extends Widget {
	public static final int ITEM = 13;
	public static final int HEADER = 12;
	private static final int DIVIDER = 5;
	private static final int INSET = 6;
	private final List<NavItem> items;
	private final Consumer<NavItem> onSelect;
	private String selected;
	private int scroll;

	public NavList(List<NavItem> items, String selected, Consumer<NavItem> onSelect) {
		this.items = List.copyOf(items);
		this.selected = selected;
		this.onSelect = onSelect;
	}

	public String selected() {
		return this.selected;
	}

	public NavList selected(String selected) {
		this.selected = selected;
		return this;
	}

	public List<NavItem> items() {
		return this.items;
	}

	private boolean headed(int index) {
		return index == 0 ? this.items.get(0).group() != null : !Objects.equals(this.items.get(index).group(), this.items.get(index - 1).group());
	}

	private boolean compact() {
		return this.contentHeight(false) > this.height;
	}

	private int spacing(int index, boolean compact) {
		if (!this.headed(index)) {
			return 0;
		}
		if (compact) {
			return index == 0 ? 0 : DIVIDER;
		}
		return this.items.get(index).group() == null ? DIVIDER : HEADER + (index == 0 ? 0 : 2);
	}

	private int contentHeight(boolean compact) {
		int total = 2;
		for (int i = 0; i < this.items.size(); i++) {
			total += this.spacing(i, compact) + ITEM;
		}
		return total;
	}

	private int maxScroll() {
		return Math.max(0, this.contentHeight(this.compact()) - this.height);
	}

	private int top(int index, boolean compact) {
		int top = this.y + 2 - this.scroll;
		for (int i = 0; i < index; i++) {
			top += this.spacing(i, compact) + ITEM;
		}
		return top + this.spacing(index, compact);
	}

	private int indexAt(double mouseX, double mouseY) {
		if (!this.contains(mouseX, mouseY)) {
			return -1;
		}
		boolean compact = this.compact();
		for (int i = 0; i < this.items.size(); i++) {
			int top = this.top(i, compact);
			if (mouseY >= top && mouseY < top + ITEM) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		DrawUtil.rect(canvas, this.x, this.y, this.width, this.height, Theme.WELL);
		DrawUtil.rect(canvas, this.x + this.width - 1, this.y, 1, this.height, Theme.WELL_BORDER);
		boolean compact = this.compact();
		int hovered = this.indexAt(mouseX, mouseY);
		canvas.pushClip(this.x, this.y, this.width, this.height);
		for (int i = 0; i < this.items.size(); i++) {
			NavItem item = this.items.get(i);
			int top = this.top(i, compact);
			if (this.headed(i) && i > 0) {
				int gap = this.spacing(i, compact);
				DrawUtil.rect(canvas, this.x + INSET, top - gap + 1, this.width - INSET * 2, 1, Theme.SECTION_LINE);
			}
			if (this.headed(i) && !compact && item.group() != null) {
				DrawUtil.textClipped(canvas, item.group(), this.x + INSET, top - HEADER + 2, this.width - INSET * 2, Theme.FAINT);
			}
			boolean selected = item.id().equals(this.selected);
			if (selected) {
				DrawUtil.rect(canvas, this.x + 1, top, this.width - 2, ITEM, Theme.ROW_SELECTED);
				DrawUtil.rect(canvas, this.x + 1, top + 1, 2, ITEM - 2, Theme.TEXT);
			} else if (i == hovered) {
				DrawUtil.rect(canvas, this.x + 1, top, this.width - 2, ITEM, Theme.ROW_HOVER);
			}
			String badge = item.badge().get();
			int right = this.x + this.width - INSET;
			if (badge != null && !badge.isEmpty()) {
				int badgeWidth = canvas.textWidth(badge);
				right -= badgeWidth;
				DrawUtil.text(canvas, badge, right, top + 3, selected ? Theme.LABEL : Theme.FAINT);
				right -= 3;
			}
			int labelX = this.x + INSET + 2;
			DrawUtil.textClipped(canvas, item.label(), labelX, top + 3, right - labelX, selected || i == hovered ? Theme.TEXT : Theme.LABEL);
		}
		canvas.popClip();
	}

	@Override
	public List<Text> tooltip(int mouseX, int mouseY) {
		int index = this.indexAt(mouseX, mouseY);
		if (index >= 0 && this.compact() && this.items.get(index).group() != null) {
			return List.of(this.items.get(index).group().append(": ").append(this.items.get(index).label()));
		}
		return super.tooltip(mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!input.left()) {
			return false;
		}
		int index = this.indexAt(input.x(), input.y());
		if (index < 0) {
			return this.contains(input.x(), input.y());
		}
		NavItem item = this.items.get(index);
		if (!item.id().equals(this.selected)) {
			this.playClick();
			this.selected = item.id();
			this.onSelect.accept(item);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		if (!this.contains(mouseX, mouseY) || this.maxScroll() == 0) {
			return false;
		}
		this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int) Math.round(deltaY * ITEM)));
		return true;
	}

	@Override
	protected void onLayout() {
		this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
	}
}
