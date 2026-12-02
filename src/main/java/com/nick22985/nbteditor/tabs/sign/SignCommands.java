package com.nick22985.nbteditor.tabs.sign;

import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.RegistryService;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.nbteditor.api.util.TargetCommandUtil;
import com.nick22985.lib.util.ItemStackUtil;
import com.nick22985.lib.util.SignUtil;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class SignCommands {
	private final ModuleContext ctx;

	public SignCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		ArgSpec sign = ArgSpec.id().suggest(this::signs);
		CommandNode node = CommandNode.literal("sign").executes(context -> TargetCommandUtil.openEditor(this.ctx, TargetCommandUtil.heldOrTargeted(this.ctx), SignTab.ID))
			.then(CommandNode.literal("new").then(CommandNode.argument("sign", sign).executes(this::create)));
		CommandUtil.contribute(this.ctx, CommandContribution.FACTORY, node, "s");
	}

	private List<String> signs() {
		List<String> signs = new ArrayList<>();
		for (String id : this.ctx.client().registries().ids(RegistryService.ITEM)) {
			if (SignUtil.isSign(id)) {
				signs.add(id);
			}
		}
		return signs;
	}

	private void create(CommandContext context) throws CommandException {
		String id = ItemStackUtil.namespaced(context.string("sign"));
		if (!SignUtil.isSign(id)) {
			throw new CommandException(this.ctx.tr("command.not_sign", id));
		}
		TargetCommandUtil.openEditor(this.ctx, TargetCommandUtil.newHeld(this.ctx, id), SignTab.ID);
	}
}
