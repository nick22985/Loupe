package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class SwitchCommands {
	private final ModuleContext ctx;

	public SwitchCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("on").executes(context -> this.set(context, true)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("off").executes(context -> this.set(context, false)));
	}

	private void set(CommandContext context, boolean on) {
		this.ctx.services().get(ForensicsSettings.class).enabled().set(on);
		this.ctx.kernel().config().saveIfDirty();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr(on ? "switch.on" : "switch.off")));
	}
}
