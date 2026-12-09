package com.nick22985.builder.runner;

import com.nick22985.builder.runner.util.ScriptUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;
import java.io.IOException;
import java.util.List;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class RunnerCommands {
	private final ModuleContext ctx;
	private final RunnerSettings settings;
	private final CommandRunner runner;
	private final ScriptStore store;

	public RunnerCommands(ModuleContext ctx, RunnerSettings settings, CommandRunner runner, ScriptStore store) {
		this.ctx = ctx;
		this.settings = settings;
		this.runner = runner;
		this.store = store;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("runner").executes(context -> CommandUtil.later(this.ctx, this::open))
			.then(CommandNode.literal("run").executes(context -> this.run(context, this.settings.selected().get()))
				.then(CommandNode.argument("script", ArgSpec.greedy().suggest(this.store::list)).executes(context -> this.run(context, context.string("script")))))
			.then(CommandNode.literal("stop").executes(this::stop)));
	}

	public void open() {
		this.ctx.client().screens().open(new RunnerScreen(this.ctx, this.settings, this.runner, this.store));
	}

	private void run(CommandContext context, String name) throws CommandException {
		if (this.runner.running()) {
			throw new CommandException(this.ctx.tr("busy", this.runner.script()));
		}
		if (name.isBlank() || !this.store.exists(name)) {
			throw new CommandException(this.ctx.tr("missing", name, String.join(", ", this.store.list())));
		}
		List<ScriptLine> commands;
		try {
			commands = ScriptUtil.commands(this.store.load(name));
		} catch (IOException e) {
			throw new CommandException(this.ctx.tr("error.load", name, e.getMessage()));
		}
		if (commands.isEmpty()) {
			throw new CommandException(this.ctx.tr("empty", name));
		}
		this.runner.start(name, commands, this.settings.delay().get());
		context.feedback(this.ctx.tr("started", name, commands.size()));
	}

	private void stop(CommandContext context) throws CommandException {
		if (!this.runner.stop()) {
			throw new CommandException(this.ctx.tr("idle"));
		}
	}
}
