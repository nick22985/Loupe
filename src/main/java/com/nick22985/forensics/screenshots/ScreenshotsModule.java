package com.nick22985.forensics.screenshots;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenshotsModule implements Module {
	@Override
	public String id() {
		return "forensics-screenshots";
	}

	@Override
	public List<String> dependencies() {
		return List.of("forensics");
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ScreenshotTaker taker = ctx.services().provide(ScreenshotTaker.class, new ScreenshotTaker(ctx, new ScreenshotSettings(ctx.config())));
		new ScreenshotKeys(ctx, taker).register();
		new ScreenshotCommands(ctx, taker).register();
	}
}
