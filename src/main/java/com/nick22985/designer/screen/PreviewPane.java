package com.nick22985.designer.screen;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Edition;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.template.Rendered;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PreviewPane extends Widget {
	private static final int SCROLL_STEP = 24;
	private static final int SELECTED = 0xFFFFFF55;
	private static final int HOVERED = 0x80FFFFFF;

	private final DialogPainter dialogPainter;
	private final FormPainter formPainter;
	private final Supplier<Rendered> rendered;
	private final Supplier<Part> selected;
	private final Consumer<Part> onPick;
	private final List<PreviewHit> hits = new ArrayList<>();
	private float scale = 1.0F;
	private int scroll;
	private int contentHeight;

	public PreviewPane(ModuleContext ctx, Supplier<Rendered> rendered, Supplier<Part> selected, Consumer<Part> onPick) {
		this.dialogPainter = new DialogPainter(ctx);
		this.formPainter = new FormPainter(ctx);
		this.rendered = rendered;
		this.selected = selected;
		this.onPick = onPick;
	}

	public void resetScroll() {
		this.scroll = 0;
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		Rendered rendered = this.rendered.get();
		Design design = rendered.design();
		boolean java = design.edition() == Edition.JAVA;
		int preferred = java ? this.dialogPainter.width(design) : FormPainter.WIDTH;
		this.scale = Math.min(1.0F, this.width / (float) preferred);
		int virtualWidth = Math.max(preferred, (int) Math.floor(this.width / this.scale));
		int viewHeight = (int) Math.floor(this.height / this.scale);
		this.scroll = DrawUtil.clamp(this.scroll, 0, Math.max(0, this.contentHeight - viewHeight));
		this.hits.clear();
		canvas.pushClip(this.x, this.y, this.width, this.height);
		canvas.pushScale(this.x, this.y, this.scale);
		int top = this.y - this.scroll;
		this.contentHeight = java
			? this.dialogPainter.paint(canvas, design, this.x, top, virtualWidth, viewHeight, this.hits)
			: this.formPainter.paint(canvas, design, this.x, top, virtualWidth, viewHeight, this.hits);
		Part selected = this.selected.get();
		PreviewHit hovered = this.contains(mouseX, mouseY) ? this.hitAt(mouseX, mouseY) : null;
		for (PreviewHit hit : this.hits) {
			if (rendered.origin(hit.part()) == selected) {
				DrawUtil.outline(canvas, hit.x() - 1, hit.y() - 1, hit.width() + 2, hit.height() + 2, SELECTED);
			}
		}
		if (hovered != null && rendered.origin(hovered.part()) != selected) {
			DrawUtil.outline(canvas, hovered.x() - 1, hovered.y() - 1, hovered.width() + 2, hovered.height() + 2, HOVERED);
		}
		canvas.popScale();
		canvas.popClip();
	}

	private PreviewHit hitAt(double mouseX, double mouseY) {
		double virtualX = this.x + (mouseX - this.x) / this.scale;
		double virtualY = this.y + (mouseY - this.y) / this.scale;
		for (int i = this.hits.size() - 1; i >= 0; i--) {
			PreviewHit hit = this.hits.get(i);
			if (hit.contains(virtualX, virtualY)) {
				return hit;
			}
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!input.left() || !this.contains(input.x(), input.y())) {
			return false;
		}
		PreviewHit hit = this.hitAt(input.x(), input.y());
		if (hit != null) {
			this.playClick();
			this.onPick.accept(this.rendered.get().origin(hit.part()));
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		if (deltaY == 0) {
			return false;
		}
		this.scroll -= (int) Math.round(deltaY * SCROLL_STEP);
		return true;
	}
}
