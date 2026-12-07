package com.nick22985.packettools.channels;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ChannelsModule implements Module {
	@Override
	public String id() {
		return "packettools-channels";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ChannelLog log = new ChannelLog();
		ctx.client().channels().watch(log::add);
		ChannelsCommands commands = new ChannelsCommands(ctx, log);
		commands.register();
		new ChannelsKeys(ctx, commands).register();
		ctx.register(ToolTab.REGISTRY, "channels", ToolTab.of(ctx.tr("title"), ChannelsScreen.class, commands::open), 200);
	}
}
