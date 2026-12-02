package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.command.HelpTopic;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsTree {
	private static final String HELP = "help";

	private final ModuleContext ctx;
	private final ForensicsHelp help;

	public ForensicsTree(ModuleContext ctx, ForensicsHelp help) {
		this.ctx = ctx;
		this.help = help;
	}

	public CommandNode build() {
		CommandNode root = CommandNode.literal(Forensics.GROUP).executes(this.help::print);
		CommandNode help = CommandNode.literal(HELP).executes(this.help::print);
		for (CommandContribution contribution : CommandUtil.contributions(this.ctx)) {
			if (!Forensics.GROUP.equals(contribution.group())) {
				continue;
			}
			String name = contribution.node().name();
			if (root.child(name) == null) {
				root.then(contribution.node());
			} else {
				this.ctx.log().warn("Duplicate /forensics " + name + " from " + contribution.id());
			}
			if (help.child(name) == null) {
				help.then(CommandNode.literal(name).executes(context -> this.help.command(context, contribution)));
			}
		}
		for (HelpTopic topic : CommandUtil.helpTopics(this.ctx)) {
			if (Forensics.GROUP.equals(topic.group()) && help.child(topic.name()) == null) {
				help.then(CommandNode.literal(topic.name()).executes(context -> this.help.topic(context, topic)));
			}
		}
		root.then(help);
		this.ctx.client().commands().register(root);
		return root;
	}
}
