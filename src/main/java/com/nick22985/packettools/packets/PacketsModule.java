package com.nick22985.packettools.packets;

import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;
import com.nick22985.packettools.packets.rate.PacketRate;
import com.nick22985.packettools.packets.rate.PacketRateHud;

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
		PacketRate rate = new PacketRate(true);
		settings.onChange(() -> log.hidden(settings.hidden()));
		ctx.client().packets().watch(log::detailed, message -> {
			rate.add(message);
			log.add(message);
		});
		ctx.hooks().on(CoreHooks.CLIENT_TICK, event -> rate.tick(event.inWorld(), event.inWorld() && ctx.client().world().paused(), System.currentTimeMillis()));
		ctx.client().system().onGcPause(rate::gc);
		new PacketRateHud(ctx, settings, rate).register();
		PacketsCommands commands = new PacketsCommands(ctx, settings, log, rate, new PacketLogStore(ctx.dataDir()));
		commands.register();
		new PacketsKeys(ctx, commands).register();
		ctx.register(ToolTab.REGISTRY, "packets", ToolTab.of(ctx.tr("title"), PacketsScreen.class, commands::open), 100);
	}
}
