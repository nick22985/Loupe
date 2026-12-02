package com.nick22985.nbteditor.items;

import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.Hand;
import com.nick22985.lib.platform.PlayerService;
import com.nick22985.nbteditor.api.target.ItemTargets;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.nbteditor.api.util.TargetCommandUtil;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class ItemCommands {
	private final ModuleContext ctx;
	private final ItemTargets targets;

	public ItemCommands(ModuleContext ctx, ItemTargets targets) {
		this.ctx = ctx;
		this.targets = targets;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, CommandContribution.NBT, CommandNode.literal("slot").then(CommandNode.argument("slot", ArgSpec.integer(0, PlayerService.OFFHAND_SLOT)).executes(context -> TargetCommandUtil.openEditor(this.ctx, this.targets.slot(context.integer("slot")), null))), "sl");
		CommandUtil.contribute(this.ctx, CommandContribution.NBT, CommandNode.literal("offhand").executes(context -> TargetCommandUtil.openEditor(this.ctx, this.targets.held(Hand.OFF), null)), "oh");
	}
}
