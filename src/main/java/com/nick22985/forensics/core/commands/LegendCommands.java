package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.LegendUtil;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class LegendCommands {
	private final ModuleContext ctx;

	public LegendCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("legend").executes(this::legend));
	}

	private void legend(CommandContext context) {
		context.feedback(ForensicsCommandUtil.heading(LegendUtil.title()));
		ForensicsSettings settings = this.ctx.services().get(ForensicsSettings.class);
		for (Text line : LegendUtil.lines(settings.recolour() && !settings.recolours().isEmpty())) {
			context.feedback(line);
		}
	}
}
