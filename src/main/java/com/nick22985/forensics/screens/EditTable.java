package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.ScrollPanel;
import com.nick22985.lib.util.ColorUtil;
import com.nick22985.lib.util.DrawUtil;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditTable extends ScrollPanel {
	public static final int ROW_HEIGHT = 11;
	private static final int NUMBER_WIDTH = 26;
	private static final int TIME_WIDTH = 64;
	private static final int PLAYER_WIDTH = 82;
	private static final int ACTION_WIDTH = 10;
	private static final int SWATCH = 6;
	private static final int HEAD = 8;
	private static final int STRIPE = 2;
	private List<EditRow> rows = List.of();
	private Edit selected;
	private Set<Edit> marked = Set.of();
	private Predicate<Edit> listed = edit -> false;
	private ZoneId zone = ZoneOffset.UTC;
	private ToIntFunction<String> colours = player -> Theme.TEXT;
	private Function<String, String> heads = player -> null;
	private Consumer<Edit> onSelect = edit -> {
	};
	private Consumer<Edit> onMark = edit -> {
	};
	private Consumer<Edit> onRange = edit -> {
	};
	private Consumer<Edit> onTeleport = edit -> {
	};
	private Function<Edit, List<Text>> details = edit -> List.of();
	private Text empty = Text.literal("");

	public EditTable rows(List<EditRow> rows) {
		this.rows = List.copyOf(rows);
		this.contentHeight(this.rows.size() * ROW_HEIGHT + this.padding() * 2);
		return this;
	}

	public List<EditRow> rows() {
		return this.rows;
	}

	public EditTable selected(Edit selected) {
		this.selected = selected;
		return this;
	}

	public EditTable marked(Set<Edit> marked) {
		this.marked = marked;
		return this;
	}

	public Set<Edit> marked() {
		return this.marked;
	}

	public EditTable onMark(Consumer<Edit> onMark) {
		this.onMark = onMark;
		return this;
	}

	public EditTable listed(Predicate<Edit> listed) {
		this.listed = listed;
		return this;
	}

	public EditTable onRange(Consumer<Edit> onRange) {
		this.onRange = onRange;
		return this;
	}

	public EditTable zone(ZoneId zone) {
		this.zone = zone;
		return this;
	}

	public EditTable colours(ToIntFunction<String> colours) {
		this.colours = colours;
		return this;
	}

	public EditTable heads(Function<String, String> heads) {
		this.heads = heads;
		return this;
	}

	public EditTable onSelect(Consumer<Edit> onSelect) {
		this.onSelect = onSelect;
		return this;
	}

	public EditTable onTeleport(Consumer<Edit> onTeleport) {
		this.onTeleport = onTeleport;
		return this;
	}

	public EditTable details(Function<Edit, List<Text>> details) {
		this.details = details;
		return this;
	}

	public EditTable empty(Text empty) {
		this.empty = empty;
		return this;
	}

	public void reveal(Edit edit) {
		for (int i = 0; i < this.rows.size(); i++) {
			if (this.rows.get(i).edit().equals(edit)) {
				int top = this.contentY() + i * ROW_HEIGHT;
				this.ensureVisible(top, top + ROW_HEIGHT);
				return;
			}
		}
	}

	@Override
	protected void renderBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		super.renderBackground(canvas, mouseX, mouseY, delta);
		if (this.rows.isEmpty()) {
			DrawUtil.text(canvas, this.empty, this.contentX() + 2, this.contentY() + 2, Theme.FAINT);
			return;
		}
		canvas.pushClip(this.x, this.y + 1, this.width, this.height - 2);
		int hovered = this.indexAt(mouseX, mouseY);
		int first = Math.max(0, (this.scroll() - this.padding()) / ROW_HEIGHT);
		int last = Math.min(this.rows.size() - 1, (this.scroll() + this.height) / ROW_HEIGHT);
		for (int i = first; i <= last; i++) {
			this.drawRow(canvas, this.rows.get(i), this.contentY() + i * ROW_HEIGHT - this.scroll(), i == hovered);
		}
		canvas.popClip();
	}

	private void drawRow(Canvas canvas, EditRow row, int top, boolean hovered) {
		Edit edit = row.edit();
		int left = this.contentX();
		int width = this.contentWidth();
		if (edit.equals(this.selected)) {
			DrawUtil.rect(canvas, left, top, width, ROW_HEIGHT, Theme.ROW_SELECTED);
		} else if (hovered) {
			DrawUtil.rect(canvas, left, top, width, ROW_HEIGHT, Theme.ROW_HOVER);
		}
		if (this.marked.contains(edit)) {
			DrawUtil.outline(canvas, left, top, width, ROW_HEIGHT, Theme.GOLD);
		}
		int textY = top + 2;
		String number = Integer.toString(row.number());
		DrawUtil.text(canvas, number, left + NUMBER_WIDTH - 6 - canvas.textWidth(number), textY, Theme.FAINT);
		int x = left + NUMBER_WIDTH;
		DrawUtil.text(canvas, TimeUtil.shortTime(edit.time(), this.zone), x, textY, Theme.LABEL);
		x += TIME_WIDTH;
		String head = this.heads.apply(edit.player());
		int marker = SWATCH;
		if (head == null) {
			DrawUtil.rect(canvas, x, top + (ROW_HEIGHT - SWATCH) / 2, SWATCH, SWATCH, this.colours.applyAsInt(edit.player()));
		} else {
			DrawUtil.rect(canvas, x, top + (ROW_HEIGHT - HEAD) / 2, STRIPE, HEAD, this.colours.applyAsInt(edit.player()));
			DrawUtil.head(canvas, head, x + STRIPE + 1, top + (ROW_HEIGHT - HEAD) / 2, HEAD);
			marker = STRIPE + 1 + HEAD;
		}
		DrawUtil.textClipped(canvas, edit.player(), x + marker + 3, textY, PLAYER_WIDTH - marker - 7, Theme.TEXT);
		x += PLAYER_WIDTH;
		DrawUtil.text(canvas, EditTextUtil.symbol(edit.action()), x, textY, ColorUtil.opaque(EditTextUtil.colour(edit.action())));
		x += ACTION_WIDTH;
		String coords = EditTextUtil.coords(edit.pos());
		int coordsX = left + width - 4 - canvas.textWidth(coords);
		DrawUtil.text(canvas, coords, coordsX, textY, Theme.AQUA);
		DrawUtil.textClipped(canvas, EditTextUtil.block(edit), x, textY, coordsX - x - Theme.GAP, edit.action().item() && this.listed.test(edit) ? Theme.GOLD : Theme.TEXT);
	}

	private int indexAt(double mouseX, double mouseY) {
		if (!this.contains(mouseX, mouseY) || mouseX >= this.contentX() + this.contentWidth()) {
			return -1;
		}
		double offset = mouseY - this.contentY() + this.scroll();
		if (offset < 0) {
			return -1;
		}
		int index = (int) (offset / ROW_HEIGHT);
		return index < this.rows.size() ? index : -1;
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (super.mouseClicked(input)) {
			return true;
		}
		int index = this.indexAt(input.x(), input.y());
		if (index < 0) {
			return false;
		}
		Edit edit = this.rows.get(index).edit();
		if (input.right()) {
			this.onTeleport.accept(edit);
		} else if (input.left() && input.modifiers().shift()) {
			this.playClick();
			this.onRange.accept(edit);
		} else if (input.left() && (input.modifiers().control() || input.modifiers().superKey())) {
			this.playClick();
			this.onMark.accept(edit);
		} else if (input.left()) {
			this.playClick();
			this.onSelect.accept(edit);
		}
		return true;
	}

	@Override
	public List<Text> tooltip(int mouseX, int mouseY) {
		int index = this.indexAt(mouseX, mouseY);
		return index < 0 ? List.of() : this.details.apply(this.rows.get(index).edit());
	}
}
