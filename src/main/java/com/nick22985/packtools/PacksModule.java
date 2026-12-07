package com.nick22985.packtools;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PacksModule implements Module {
	@Override
	public String id() {
		return "packtools";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ReloadHistory history = new ReloadHistory(ctx);
		history.start();
		PacksCommands commands = new PacksCommands(ctx, history);
		commands.register();
		ctx.register(ToolTab.REGISTRY, "packs", ToolTab.of(ctx.tr("title"), PacksScreen.class, commands::open), 250);
	}
}
