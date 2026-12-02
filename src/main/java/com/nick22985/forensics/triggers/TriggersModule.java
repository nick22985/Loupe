package com.nick22985.forensics.triggers;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TriggersModule implements Module {
	@Override
	public String id() {
		return "forensics-triggers";
	}

	@Override
	public List<String> dependencies() {
		return List.of("forensics");
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		TriggerEngine engine = ctx.services().provide(TriggerEngine.class, new TriggerEngine(ctx, new TriggerSettings(ctx.config())));
		engine.register();
		new TriggerCommands(ctx, engine).register();
		ctx.register(ForensicsTab.REGISTRY, "triggers", new TriggersTab(ctx, engine), 800);
	}
}
