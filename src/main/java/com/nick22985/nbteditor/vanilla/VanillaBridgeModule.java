package com.nick22985.nbteditor.vanilla;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.nbteditor.api.target.TargetException;
import com.nick22985.nbteditor.api.target.WorldBackends;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class VanillaBridgeModule implements Module {
	@Override
	public String id() {
		return "vanilla-bridge";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		Setting<Boolean> enabled = ctx.config().bool("enabled", true);
		CommandQueue queue = new CommandQueue(ctx);
		VanillaBackend backend = new VanillaBackend(ctx, queue, enabled);
		ctx.hooks().on(CoreHooks.CLIENT_TICK, event -> queue.tick());
		ctx.hooks().on(CoreHooks.CHAT_RECEIVE, -100, queue::receive);
		ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> {
			queue.failAll(new TargetException(ctx.tr("error.disconnected")));
			backend.reset();
		});
		ctx.services().obtain(WorldBackends.class, WorldBackends::new).add(backend);
	}
}
