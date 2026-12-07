package com.nick22985.designer.screen;

import com.nick22985.designer.glyph.Composed;
import com.nick22985.designer.glyph.Composition;
import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.glyph.Section;
import com.nick22985.designer.util.GlyphDrawUtil;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.Key;
import com.nick22985.lib.ui.KeyInput;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ComposerCanvas extends Widget {
	private static final int MARGIN = 16;
	private static final int MAX_ZOOM = 4;
	private static final int LINE_GUIDE = 0x18FFFFFF;
	private static final int BOX_GUIDE = 0x60FFFFFF;
	private static final int SELECTED = 0xFFFFFF55;
	private static final int HOVERED = 0x80FFFFFF;
	private static final int GHOST = 0xA0FFFFFF;
	private static final int SECTION = 0xC055FFFF;
	private static final int BRACKET = 4;

	private final Composition composition;
	private final Supplier<Glyph> dragged;
	private int originX;
	private int originY;
	private int zoom = 1;
	private boolean fitted;
	private Piece moving;
	private int grabX;
	private int grabY;
	private boolean panning;

	public ComposerCanvas(Composition composition, Supplier<Glyph> dragged) {
		this.composition = composition;
		this.dragged = dragged;
	}

	@Override
	protected void onLayout() {
		this.fitted = false;
	}

	public void fit() {
		this.fitted = false;
	}

	private void layout() {
		List<Piece> flat = this.composition.expanded();
		int left = this.composition.frame() > 0 ? 0 : GlyphComposeUtil.left(flat);
		int right = left + Math.max(Math.max(GlyphComposeUtil.extent(this.composition.pieces(), this.composition.library()), this.composition.frame()), 64);
		int top = 0;
		int bottom = Math.max(1, GlyphComposeUtil.lines(flat)) * GlyphComposeUtil.LINE;
		for (Piece piece : flat) {
			top = Math.min(top, GlyphComposeUtil.top(piece));
			bottom = Math.max(bottom, GlyphComposeUtil.top(piece) + GlyphComposeUtil.boxHeight(piece));
		}
		this.zoom = 1;
		while (this.zoom < MAX_ZOOM && (right - left) * (this.zoom + 1) + MARGIN * 2 <= this.width && (bottom - top) * (this.zoom + 1) + MARGIN * 2 <= this.height) {
			this.zoom++;
		}
		this.originX = this.x + (this.width - (right - left) * this.zoom) / 2 - left * this.zoom;
		this.originY = this.y + (this.height - (bottom - top) * this.zoom) / 2 - top * this.zoom;
		this.fitted = true;
	}

	private int virtualX(double mouseX) {
		return (int) Math.floor((mouseX - this.originX) / this.zoom);
	}

	private int virtualY(double mouseY) {
		return (int) Math.floor((mouseY - this.originY) / this.zoom);
	}

	public String zoomLabel() {
		return this.zoom + "x";
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		if (!this.fitted) {
			this.layout();
		}
		DrawUtil.well(canvas, this.x, this.y, this.width, this.height);
		canvas.pushClip(this.x + 1, this.y + 1, this.width - 2, this.height - 2);
		Composed composed = this.composition.compose();
		int lines = Math.max(1, composed.lines());
		int unit = GlyphComposeUtil.LINE * this.zoom;
		int firstLine = Math.floorDiv(this.y - this.originY, unit);
		int lastLine = Math.floorDiv(this.bottom() - this.originY, unit);
		for (int line = firstLine; line <= lastLine; line++) {
			canvas.fill(this.x + 1, this.originY + line * unit, this.right() - 1, this.originY + line * unit + 1, LINE_GUIDE);
		}
		List<Piece> flat = this.composition.expanded();
		int frame = this.composition.frame();
		int left = frame > 0 ? 0 : GlyphComposeUtil.left(flat);
		int boxLeft = this.originX + (left - GlyphComposeUtil.PADDING / 2) * this.zoom;
		int boxWidth = (composed.extent() + GlyphComposeUtil.PADDING) * this.zoom;
		int boxTop = this.originY - GlyphComposeUtil.FRAME * this.zoom;
		int boxHeight = (lines * GlyphComposeUtil.LINE + GlyphComposeUtil.FRAME * 2) * this.zoom;
		DrawUtil.dashedOutline(canvas, boxLeft, boxTop, boxWidth, boxHeight, BOX_GUIDE);
		for (Section section : this.composition.sections()) {
			int bracketX = boxLeft - BRACKET * 2;
			int sectionTop = this.originY + section.from() * unit;
			int sectionBottom = this.originY + (section.to() + 1) * unit;
			canvas.fill(bracketX, sectionTop, bracketX + 1, sectionBottom, SECTION);
			canvas.fill(bracketX, sectionTop, bracketX + BRACKET, sectionTop + 1, SECTION);
			canvas.fill(bracketX, sectionBottom - 1, bracketX + BRACKET, sectionBottom, SECTION);
		}
		if (frame > 0) {
			int center = this.originX + frame * this.zoom / 2;
			canvas.fill(center, boxTop, center + 1, boxTop + boxHeight, LINE_GUIDE);
			canvas.fill(this.originX, boxTop, this.originX + 1, boxTop + boxHeight, LINE_GUIDE);
			canvas.fill(this.originX + frame * this.zoom - 1, boxTop, this.originX + frame * this.zoom, boxTop + boxHeight, LINE_GUIDE);
		}
		canvas.pushScale(this.originX, this.originY, this.zoom);
		for (Piece piece : flat) {
			GlyphDrawUtil.piece(canvas, piece, this.originX, this.originY);
		}
		Piece selected = this.composition.selected();
		Piece hovered = this.contains(mouseX, mouseY) && this.moving == null ? this.composition.at(this.virtualX(mouseX), this.virtualY(mouseY)) : null;
		if (selected != null) {
			this.outline(canvas, selected, SELECTED);
		}
		if (hovered != null && hovered != selected) {
			this.outline(canvas, hovered, HOVERED);
		}
		Glyph ghost = this.ghost();
		if (ghost != null && this.contains(mouseX, mouseY)) {
			Piece preview = this.drop(ghost, mouseX, mouseY);
			canvas.text(Text.literal(preview.text(), GlyphComposeUtil.spanStyle(preview)), this.originX + preview.x(), this.originY + preview.line() * GlyphComposeUtil.LINE, GHOST, true);
			this.outline(canvas, preview, HOVERED);
		}
		canvas.popScale();
		canvas.popClip();
	}

	private Glyph ghost() {
		Glyph dragged = this.dragged.get();
		return dragged != null ? dragged : this.composition.armed();
	}

	private void outline(Canvas canvas, Piece piece, int color) {
		int[] box = GlyphComposeUtil.bounds(piece, this.composition.library());
		DrawUtil.outline(canvas, this.originX + box[0] - 1, this.originY + box[1] - 1, box[2] + 2, box[3] + 2, color);
	}

	private Piece drop(Glyph glyph, double mouseX, double mouseY) {
		Piece piece = Piece.glyph(glyph, Style.EMPTY, 0, 0);
		int width = GlyphComposeUtil.boxWidth(piece, this.composition.library());
		this.composition.place(piece, this.virtualX(mouseX) - width / 2, this.virtualY(mouseY) - GlyphComposeUtil.boxHeight(piece) / 2);
		return piece;
	}

	public boolean dropAt(Glyph glyph, MouseInput input) {
		if (!this.contains(input.x(), input.y())) {
			return false;
		}
		this.add(this.drop(glyph, input.x(), input.y()));
		return true;
	}

	private void add(Piece piece) {
		this.composition.add(piece);
		this.originX -= this.composition.normalize() * this.zoom;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!this.contains(input.x(), input.y())) {
			return false;
		}
		Glyph armed = this.composition.armed();
		if (input.right()) {
			if (armed != null) {
				this.composition.arm(null);
			} else {
				this.panning = true;
			}
			return true;
		}
		if (!input.left()) {
			return false;
		}
		if (armed != null) {
			this.playClick();
			this.add(this.drop(armed, input.x(), input.y()));
			if (!input.modifiers().shift()) {
				this.composition.arm(null);
			}
			return true;
		}
		Piece piece = this.composition.at(this.virtualX(input.x()), this.virtualY(input.y()));
		if (piece == null) {
			this.composition.select(null);
			this.panning = true;
			return true;
		}
		if (input.modifiers().primary()) {
			int x = piece.x();
			piece = this.composition.duplicate(piece);
			piece.x(x);
			this.composition.moved(piece);
		}
		this.composition.select(piece);
		this.moving = piece;
		this.grabX = this.virtualX(input.x()) - piece.x();
		this.grabY = this.virtualY(input.y()) - GlyphComposeUtil.top(piece);
		return true;
	}

	@Override
	public boolean mouseDragged(MouseInput input, double deltaX, double deltaY) {
		if (this.moving != null) {
			this.composition.place(this.moving, this.virtualX(input.x()) - this.grabX, this.virtualY(input.y()) - this.grabY);
			return true;
		}
		if (this.panning) {
			this.originX += (int) Math.round(deltaX);
			this.originY += (int) Math.round(deltaY);
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseInput input) {
		this.panning = false;
		if (this.moving == null) {
			return false;
		}
		this.moving = null;
		this.originX -= this.composition.normalize() * this.zoom;
		this.composition.changed();
		this.composition.select(this.composition.selected());
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		if (deltaY == 0) {
			return false;
		}
		int next = DrawUtil.clamp(this.zoom + (deltaY > 0 ? 1 : -1), 1, MAX_ZOOM);
		if (next != this.zoom) {
			int pivotX = this.virtualX(mouseX);
			int pivotY = this.virtualY(mouseY);
			this.zoom = next;
			this.originX = (int) Math.round(mouseX) - pivotX * this.zoom;
			this.originY = (int) Math.round(mouseY) - pivotY * this.zoom;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		Piece piece = this.composition.selected();
		if (input.is(Key.ESCAPE) && this.composition.armed() != null) {
			this.composition.arm(null);
			return true;
		}
		if (piece == null) {
			return false;
		}
		int step = input.modifiers().shift() ? 8 : 1;
		if (input.is(Key.LEFT) || input.is(Key.RIGHT)) {
			piece.x(piece.x() + (input.is(Key.LEFT) ? -step : step));
			this.composition.moved(piece);
		} else if (input.is(Key.UP) || input.is(Key.DOWN)) {
			this.composition.step(piece, input.is(Key.UP) ? -1 : 1);
		} else if (input.is(Key.DELETE) || input.is(Key.BACKSPACE)) {
			this.composition.remove(piece);
			return true;
		} else if (input.shortcut(Key.D)) {
			this.composition.duplicate(piece);
			return true;
		} else {
			return false;
		}
		this.originX -= this.composition.normalize() * this.zoom;
		this.composition.changed();
		this.composition.select(piece);
		return true;
	}
}
