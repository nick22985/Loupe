package com.nick22985.designer.screen;

import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.util.GlyphDrawUtil;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class GlyphPalette extends Widget {
	private static final int CELL = 20;
	private static final int ICON = 16;
	private static final int DRAG_DISTANCE = 3;
	private static final int ARMED = 0xFFFFFF55;
	private static final int HOVER = 0x30FFFFFF;

	private final GlyphLibrary library;
	private final Supplier<Glyph> armed;
	private final Consumer<Glyph> onArm;
	private final BiPredicate<Glyph, MouseInput> onDrop;
	private List<Glyph> glyphs = List.of();
	private Glyph pressed;
	private double pressX;
	private double pressY;
	private boolean dragging;
	private int scroll;

	public GlyphPalette(GlyphLibrary library, Supplier<Glyph> armed, Consumer<Glyph> onArm, BiPredicate<Glyph, MouseInput> onDrop) {
		this.library = library;
		this.armed = armed;
		this.onArm = onArm;
		this.onDrop = onDrop;
	}

	public void glyphs(List<Glyph> glyphs) {
		this.glyphs = glyphs;
		this.scroll = 0;
	}

	public Glyph dragging() {
		return this.dragging ? this.pressed : null;
	}

	private int columns() {
		return Math.max(1, (this.width - 4) / CELL);
	}

	private int contentHeight() {
		return (this.glyphs.size() + this.columns() - 1) / this.columns() * CELL;
	}

	private Glyph glyphAt(double mouseX, double mouseY) {
		if (!this.contains(mouseX, mouseY)) {
			return null;
		}
		int column = (int) Math.floor((mouseX - this.x - 2) / CELL);
		int row = (int) Math.floor((mouseY - this.y - 2 + this.scroll) / CELL);
		if (column < 0 || column >= this.columns() || row < 0) {
			return null;
		}
		int index = row * this.columns() + column;
		return index < this.glyphs.size() ? this.glyphs.get(index) : null;
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		DrawUtil.well(canvas, this.x, this.y, this.width, this.height);
		this.scroll = DrawUtil.clamp(this.scroll, 0, Math.max(0, this.contentHeight() - this.height + 4));
		canvas.pushClip(this.x + 1, this.y + 1, this.width - 2, this.height - 2);
		int columns = this.columns();
		Glyph hovered = this.glyphAt(mouseX, mouseY);
		Glyph armed = this.armed.get();
		for (int i = 0; i < this.glyphs.size(); i++) {
			int cellX = this.x + 2 + i % columns * CELL;
			int cellY = this.y + 2 + i / columns * CELL - this.scroll;
			if (cellY + CELL < this.y || cellY > this.bottom()) {
				continue;
			}
			Glyph glyph = this.glyphs.get(i);
			if (glyph == hovered) {
				canvas.fill(cellX, cellY, cellX + CELL, cellY + CELL, HOVER);
			}
			GlyphDrawUtil.fitted(canvas, glyph, this.library, cellX + (CELL - ICON) / 2, cellY + (CELL - ICON) / 2, ICON);
			if (glyph.equals(armed)) {
				DrawUtil.outline(canvas, cellX, cellY, CELL, CELL, ARMED);
			}
		}
		canvas.popClip();
		DrawUtil.scrollbar(canvas, this.right() - Theme.SCROLLBAR_WIDTH - 1, this.y + 1, this.height - 2, this.contentHeight() + 4, this.scroll);
	}

	@Override
	public List<Text> tooltip(int mouseX, int mouseY) {
		Glyph glyph = this.dragging ? null : this.glyphAt(mouseX, mouseY);
		if (glyph == null) {
			return null;
		}
		return List.of(Text.literal(glyph.code() + "  " + glyph.font()), Text.literal(glyph.file() + "  ascent " + glyph.ascent() + "  height " + glyph.height() + "  width " + this.library.advance(glyph)));
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!input.left() || !this.contains(input.x(), input.y())) {
			return false;
		}
		this.pressed = this.glyphAt(input.x(), input.y());
		this.pressX = input.x();
		this.pressY = input.y();
		this.dragging = false;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseInput input, double deltaX, double deltaY) {
		if (this.pressed != null && !this.dragging && Math.abs(input.x() - this.pressX) + Math.abs(input.y() - this.pressY) > DRAG_DISTANCE) {
			this.dragging = true;
		}
		return this.pressed != null;
	}

	@Override
	public boolean mouseReleased(MouseInput input) {
		Glyph glyph = this.pressed;
		boolean dragged = this.dragging;
		this.pressed = null;
		this.dragging = false;
		if (glyph == null) {
			return false;
		}
		if (dragged) {
			this.onDrop.test(glyph, input);
		} else {
			this.playClick();
			this.onArm.accept(glyph.equals(this.armed.get()) ? null : glyph);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		if (deltaY == 0) {
			return false;
		}
		this.scroll -= (int) Math.round(deltaY * CELL);
		return true;
	}
}
