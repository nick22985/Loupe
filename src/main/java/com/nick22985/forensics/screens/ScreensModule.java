package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreensModule implements Module {
	@Override
	public String id() {
		return "forensics-screens";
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
		ScreenLauncher launcher = new ScreenLauncher(ctx);
		ctx.register(ForensicsTab.REGISTRY, "lookup", new LookupTab(ctx), 50);
		ctx.register(ForensicsTab.REGISTRY, "edits", new EditsTab(ctx), 100);
		ctx.register(ForensicsTab.REGISTRY, "players", new PlayersTab(ctx), 200);
		ctx.register(ForensicsTab.REGISTRY, "map", new MapTab(ctx), 250);
		ctx.register(ForensicsTab.REGISTRY, "ores", new OresTab(ctx), 300);
		ctx.register(ForensicsTab.REGISTRY, "notes", new AnnotationsTab(ctx), 400);
		ctx.register(ForensicsTab.REGISTRY, "sessions", new SessionsTab(ctx), 500);
		ctx.register(ForensicsTab.REGISTRY, "sources", new SourcesTab(ctx), 600);
		ctx.register(ForensicsTab.REGISTRY, "settings", new SettingsTab(ctx, launcher), 900);
		new ScreenCommands(ctx, launcher).register();
		new ScreenKeys(ctx, launcher).register();
		ctx.register(ToolTab.REGISTRY, "forensics", ToolTab.of(ctx.tr("screen.title"), ForensicsScreen.class, launcher::open), 300);
	}
}
