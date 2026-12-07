package com.nick22985.builder.cui;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.render.WorldLayer;
import java.util.List;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class CuiModule implements Module {
	@Override
	public String id() {
		return "builder-cui";
	}

	@Override
	public List<String> conflicts() {
		return List.of("worldeditcui", "worldeditcui_protocol");
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		CuiSettings settings = new CuiSettings(ctx.config());
		Selections selections = new Selections();
		CuiChannel channel = new CuiChannel(ctx, selections);
		SizeProbe probe = new SizeProbe(ctx, settings, selections);
		channel.register();
		probe.register();
		new ChatFallback(ctx, settings, selections, probe).register();
		ctx.register(WorldLayer.REGISTRY, "builder_selection", new SelectionLayer(ctx, settings, selections, false));
		ctx.register(WorldLayer.REGISTRY, "builder_selection_hidden", new SelectionLayer(ctx, settings, selections, true));
		new CuiCommands(ctx, settings, selections, channel, probe).register();
		new CuiKeys(ctx, settings).register();
	}
}
