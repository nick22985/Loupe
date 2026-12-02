package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.HelpTopic;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsHelp {
	private final ModuleContext ctx;

	public ForensicsHelp(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void print(CommandContext context) {
		context.feedback(this.ctx.tr("help.title").withStyle(Style.EMPTY.withColor(Formatting.GOLD).withBold(true)));
		for (CommandContribution contribution : CommandUtil.contributions(this.ctx)) {
			if (Forensics.GROUP.equals(contribution.group())) {
				context.feedback(this.line(contribution));
			}
		}
		for (HelpTopic topic : CommandUtil.helpTopics(this.ctx)) {
			if (Forensics.GROUP.equals(topic.group())) {
				context.feedback(this.topicLine(topic));
			}
		}
	}

	public void topic(CommandContext context, HelpTopic topic) {
		for (Text line : topic.lines().get()) {
			context.feedback(line);
		}
	}

	public void command(CommandContext context, CommandContribution contribution) {
		context.feedback(this.line(contribution));
	}

	private Text topicLine(HelpTopic topic) {
		String command = Forensics.ROOT + " help " + topic.name();
		Style style = Style.EMPTY.withColor(Formatting.YELLOW)
			.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, command))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("help.run")));
		return Text.join(List.of(Text.literal(command, style), Text.literal(" - ", Style.EMPTY.withColor(Formatting.DARK_GRAY)), topic.description().withStyle(Style.EMPTY.withColor(Formatting.GRAY))));
	}

	private Text line(CommandContribution contribution) {
		String command = Forensics.ROOT + " " + CommandUtil.usage(contribution.node());
		Style style = Style.EMPTY.withColor(Formatting.YELLOW)
			.withClickEvent(new ClickEvent(ClickAction.SUGGEST_COMMAND, "/" + contribution.id() + " "))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("help.click")));
		return Text.join(List.of(Text.literal(command, style), Text.literal(" - ", Style.EMPTY.withColor(Formatting.DARK_GRAY)), contribution.description().withStyle(Style.EMPTY.withColor(Formatting.GRAY))));
	}
}
