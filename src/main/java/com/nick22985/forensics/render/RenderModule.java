package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Display;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.QueryArea;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.render.WorldLayer;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class RenderModule implements Module {
	@Override
	public String id() {
		return "forensics-render";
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
		RenderState state = new RenderState(ctx, new DisplaySettings(ctx.config(), ctx.services().get(ForensicsSettings.class).enabled()));
		ctx.services().provide(Display.class, new RenderDisplay(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_edits", new EditsLayer(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_vectors", new VectorsLayer(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_flows", new FlowsLayer(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_labels", new LabelsLayer(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_annotations", new AnnotationsLayer(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_cursor", new CursorLayer(state));
		ctx.register(WorldLayer.REGISTRY, "forensics_area", new AreaLayer(ctx, ctx.services().get(QueryArea.class)));
		new HudReadout(ctx, state).register();
		new DisplayCommands(ctx, state).register();
		new DisplayKeys(ctx, state).register();
	}
}
