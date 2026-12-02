package com.nick22985.nbteditor.tabs.tooltip;

import com.nick22985.nbteditor.api.editor.EditorTab;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class TooltipModule implements Module {
	@Override
	public String id() {
		return "tooltip";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ctx.register(EditorTab.REGISTRY, TooltipTab.ID, new TooltipTab(ctx), 40);
	}
}
