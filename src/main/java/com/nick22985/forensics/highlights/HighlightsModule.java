package com.nick22985.forensics.highlights;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HighlightsModule implements Module {
	@Override
	public String id() {
		return "forensics-highlights";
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
		HighlightSettings settings = ctx.services().provide(HighlightSettings.class, new HighlightSettings(ctx.config()));
		new HighlightChat(ctx, settings).register();
		new HighlightCommands(ctx, settings).register();
		ctx.register(ForensicsTab.REGISTRY, "highlights", new HighlightsTab(ctx, settings), 700);
	}
}
