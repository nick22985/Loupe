package com.nick22985.nbteditor.tabs.display;

import com.nick22985.nbteditor.api.editor.EditorTab;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class DisplayModule implements Module {
	@Override
	public String id() {
		return "display";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ctx.register(EditorTab.REGISTRY, DisplayTab.ID, new DisplayTab(ctx), 10);
		new DisplayCommands(ctx).register();
		ModelCommands models = new ModelCommands(ctx);
		models.register();
		ctx.register(ToolTab.REGISTRY, "models", ToolTab.of(ctx.tr("models.tool"), PackModelsScreen.class, models::open), 60);
	}
}
