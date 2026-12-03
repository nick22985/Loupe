package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.HudPlacements;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.widget.Button;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class HudEditScreen extends UiScreen {
	private static final int BUTTON_WIDTH = 70;
	private final ModuleContext ctx;
	private final Runnable back;

	public HudEditScreen(ModuleContext ctx, Runnable back) {
		super(ctx.tr("hud.edit.title"));
		this.ctx = ctx;
		this.back = back;
	}

	@Override
	protected void build() {
		HudPlacements placements = this.ctx.services().get(HudPlacements.class);
		this.add(new HudDragArea(placements, this.ctx.tr("hud.edit.hint"))).bounds(0, 0, this.width(), this.height());
		int centre = this.width() / 2;
		int top = this.height() * 2 / 3;
		this.add(new Button(this.ctx.tr("hud.edit.reset"), placements::reset)).bounds(centre - BUTTON_WIDTH - 2, top, BUTTON_WIDTH, Theme.BUTTON_HEIGHT);
		this.add(new Button(this.ctx.tr("hud.edit.done"), this::done)).bounds(centre + 2, top, BUTTON_WIDTH, Theme.BUTTON_HEIGHT);
	}

	@Override
	public boolean vanillaBackground() {
		return false;
	}

	@Override
	public boolean pausesGame() {
		return false;
	}

	@Override
	public void onRemoved() {
		this.ctx.kernel().config().saveIfDirty();
	}

	private void done() {
		this.close();
		this.back.run();
	}
}
