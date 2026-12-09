package com.nick22985.builder.vision;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class VisionModule implements Module {
	private Vision view;

	@Override
	public String id() {
		return "builder-vision";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		VisionSettings settings = new VisionSettings(ctx.config());
		this.view = new Vision(ctx.client().view(), settings);
		settings.onChange(this.view::apply);
		new VisionCommands(ctx, settings).register();
		new VisionKeys(ctx, settings, this.view).register();
	}

	@Override
	public void ready(ModuleContext ctx) {
		this.view.apply();
	}

	@Override
	public void shutdown(ModuleContext ctx) {
		if (this.view != null) {
			this.view.zoom(false);
		}
	}
}
