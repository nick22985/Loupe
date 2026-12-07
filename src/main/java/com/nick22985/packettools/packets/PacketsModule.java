package com.nick22985.packettools.packets;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketsModule implements Module {
	@Override
	public String id() {
		return "packettools-packets";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		PacketSettings settings = new PacketSettings(ctx.config());
		PacketLog log = new PacketLog(settings.hidden());
		settings.onChange(() -> log.hidden(settings.hidden()));
		ctx.client().packets().watch(log::detailed, log::add);
		PacketsCommands commands = new PacketsCommands(ctx, settings, log, new PacketLogStore(ctx.dataDir()));
		commands.register();
		new PacketsKeys(ctx, commands).register();
		ctx.register(ToolTab.REGISTRY, "packets", ToolTab.of(ctx.tr("title"), PacketsScreen.class, commands::open), 100);
	}
}
