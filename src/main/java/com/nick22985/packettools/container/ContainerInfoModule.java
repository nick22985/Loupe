package com.nick22985.packettools.container;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.container.ContainerPanel;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ContainerInfoModule implements Module {
	@Override
	public String id() {
		return "packettools-container";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ContainerInfoPanel panel = new ContainerInfoPanel(ctx, ctx.config().bool("shown", true));
		ctx.register(ContainerPanel.REGISTRY, "container_info", new ContainerPanel(panel::lines, panel::copy));
	}
}
