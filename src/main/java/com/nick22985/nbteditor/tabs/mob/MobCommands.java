package com.nick22985.nbteditor.tabs.mob;

import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.nbteditor.api.target.SubjectKind;
import com.nick22985.nbteditor.api.target.Target;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.nbteditor.api.util.TargetCommandUtil;
import java.util.Optional;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class MobCommands {
	private final ModuleContext ctx;

	public MobCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandNode node = CommandNode.literal("mob").executes(context -> TargetCommandUtil.openEditor(this.ctx, this.target(), MobTab.ID));
		CommandUtil.contribute(this.ctx, CommandContribution.FACTORY, node, "mo");
	}

	private Target target() throws CommandException {
		Optional<Target> targeted = TargetCommandUtil.targeted(this.ctx);
		if (targeted.isPresent() && targeted.get().kind() == SubjectKind.ENTITY) {
			return targeted.get();
		}
		return TargetCommandUtil.heldOrTargeted(this.ctx);
	}
}
