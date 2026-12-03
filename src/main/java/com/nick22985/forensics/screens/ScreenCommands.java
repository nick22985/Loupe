package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenCommands {
	private final ModuleContext ctx;
	private final ScreenLauncher launcher;

	public ScreenCommands(ModuleContext ctx, ScreenLauncher launcher) {
		this.ctx = ctx;
		this.launcher = launcher;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("screen").executes(context -> CommandUtil.later(this.ctx, this.launcher::open))
			.then(CommandNode.argument("tab", ArgSpec.word().suggest(this.launcher::tabs)).executes(this::open)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("hud").executes(context -> CommandUtil.later(this.ctx,
			() -> this.ctx.client().screens().open(new HudEditScreen(this.ctx, () -> {
			})))));
	}

	private void open(CommandContext context) throws CommandException {
		String tab = context.string("tab");
		List<String> tabs = this.launcher.tabs();
		if (!tabs.contains(tab)) {
			throw new CommandException(this.ctx.tr("error.no_tab", tab, String.join(", ", tabs)));
		}
		CommandUtil.later(this.ctx, () -> this.launcher.open(tab));
	}
}
