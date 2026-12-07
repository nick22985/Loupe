package com.nick22985.nbteditor.commands;

import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandExecutor;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.command.CommandService;
import com.nick22985.lib.command.HelpTopic;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.nbteditor.api.util.TargetCommandUtil;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class CommandTree {
	private static final String HELP = "help";

	private final ModuleContext ctx;
	private final HelpPrinter help;
	private final Map<String, CommandNode> roots = new LinkedHashMap<>();

	public CommandTree(ModuleContext ctx, HelpPrinter help) {
		this.ctx = ctx;
		this.help = help;
	}

	public void build() {
		Map<String, CommandNode> groups = new LinkedHashMap<>();
		groups.put(CommandContribution.NBT, this.group(CommandContribution.NBT, context -> TargetCommandUtil.openEditor(this.ctx, TargetCommandUtil.heldOrTargeted(this.ctx), null)));
		groups.put(CommandContribution.GET, this.group(CommandContribution.GET, context -> this.help.print(context, CommandContribution.GET)));
		groups.put(CommandContribution.FACTORY, this.group(CommandContribution.FACTORY, context -> TargetCommandUtil.openEditor(this.ctx, TargetCommandUtil.heldOrTargeted(this.ctx), FactoryCommands.DEFAULT_TAB)));
		for (CommandContribution contribution : CommandUtil.contributions(this.ctx)) {
			if (contribution.root()) {
				this.roots.put(contribution.node().name(), contribution.node());
				continue;
			}
			CommandNode group = groups.get(contribution.group());
			if (group == null) {
				this.ctx.log().warn("Unknown command group " + contribution.group() + " for " + contribution.id());
				continue;
			}
			if (group.child(contribution.node().name()) == null) {
				group.then(contribution.node());
			}
		}
		for (Map.Entry<String, CommandNode> entry : groups.entrySet()) {
			CommandNode group = entry.getValue();
			String name = entry.getKey();
			CommandNode help = CommandNode.literal(HELP).executes(context -> this.help.print(context, name));
			for (HelpTopic topic : CommandUtil.helpTopics(this.ctx)) {
				if (name.equals(topic.group()) && help.child(topic.name()) == null) {
					help.then(CommandNode.literal(topic.name()).executes(context -> this.help.topic(context, topic)));
				}
			}
			group.then(help);
			this.roots.put(name, group);
		}
		CommandService commands = this.ctx.client().commands();
		for (CommandNode root : this.roots.values()) {
			commands.register(root);
		}
	}

	private CommandNode group(String name, CommandExecutor executor) {
		return CommandNode.literal(name).executes(executor);
	}
}
