package com.nick22985.packettools.connections;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionsModule implements Module {
	@Override
	public String id() {
		return "packettools-connections";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ConnectionWatch watch = new ConnectionWatch(ctx);
		watch.register();
		ConnectionsCommands commands = new ConnectionsCommands(ctx, watch);
		commands.register();
		ctx.register(ToolTab.REGISTRY, "connections", ToolTab.of(ctx.tr("title"), ConnectionsScreen.class, commands::open), 210);
	}
}
