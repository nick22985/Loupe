package com.nick22985.designer;

import com.nick22985.designer.screen.DesignerScreen;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DesignerModule implements Module {
	@Override
	public String id() {
		return "designer";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		DesignerCommands commands = new DesignerCommands(ctx, new DesignStore(ctx.dataDir()));
		commands.register();
		ctx.register(ToolTab.REGISTRY, "designer", ToolTab.of(ctx.tr("title"), DesignerScreen.class, commands::open), 400);
	}
}
