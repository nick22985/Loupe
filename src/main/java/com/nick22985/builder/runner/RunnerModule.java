package com.nick22985.builder.runner;

import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class RunnerModule implements Module {
	@Override
	public String id() {
		return "builder-runner";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		RunnerSettings settings = new RunnerSettings(ctx.config());
		CommandRunner runner = new CommandRunner(ctx, settings);
		runner.register();
		RunnerCommands commands = new RunnerCommands(ctx, settings, runner, new ScriptStore(ctx.dataDir()));
		commands.register();
		ctx.register(ToolTab.REGISTRY, "runner", ToolTab.of(ctx.tr("tool"), RunnerScreen.class, commands::open), 350);
	}
}
