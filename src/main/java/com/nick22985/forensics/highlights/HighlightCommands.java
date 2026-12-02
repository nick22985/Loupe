package com.nick22985.forensics.highlights;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.highlights.util.HighlightUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HighlightCommands {
	private static final int MAX_RULES = 1000;
	private final ModuleContext ctx;
	private final HighlightSettings settings;

	public HighlightCommands(ModuleContext ctx, HighlightSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("highlight").executes(this::list)
			.then(CommandNode.literal("list").executes(this::list))
			.then(CommandNode.literal("add").then(CommandNode.argument("rule", ArgSpec.greedy()).executes(this::add)))
			.then(CommandNode.literal("remove").then(CommandNode.argument("number", ArgSpec.integer(1, MAX_RULES)).executes(this::remove)))
			.then(CommandNode.literal("test").then(CommandNode.argument("text", ArgSpec.greedy()).executes(this::test))));
	}

	private void list(CommandContext context) {
		List<String> lines = this.settings.lines();
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("highlight.title", lines.size())));
		if (lines.isEmpty()) {
			context.feedback(ForensicsCommandUtil.info(this.ctx.tr("highlight.empty")));
		}
		for (int i = 0; i < lines.size(); i++) {
			context.feedback(this.line(i, lines.get(i)));
		}
		for (String problem : this.settings.problems()) {
			context.feedback(Text.literal(problem, Style.EMPTY.withColor(Formatting.RED)));
		}
	}

	private Text line(int index, String line) {
		Text shown;
		try {
			shown = HighlightUtil.preview(HighlightRule.parse(line));
		} catch (HighlightException e) {
			shown = Text.literal(line, Style.EMPTY.withColor(Formatting.RED));
		}
		return Text.join(List.of(
			Text.literal("#" + (index + 1) + " ", Style.EMPTY.withColor(Formatting.GOLD)),
			shown,
			Text.literal(" "),
			ForensicsCommandUtil.run("[x]", Forensics.ROOT + " highlight remove " + (index + 1), this.ctx.tr("highlight.remove_hover"), Formatting.RED)));
	}

	private void add(CommandContext context) throws CommandException {
		HighlightRule rule = this.rule(context.string("rule"));
		this.settings.add(rule.line());
		this.ctx.kernel().config().save();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("highlight.added", this.settings.lines().size(), HighlightUtil.preview(rule))));
	}

	private void remove(CommandContext context) throws CommandException {
		int number = context.integer("number");
		List<String> lines = this.settings.lines();
		if (number > lines.size()) {
			throw new CommandException(this.ctx.tr("highlight.no_rule", number, lines.size()));
		}
		String removed = lines.get(number - 1);
		this.settings.remove(number - 1);
		this.ctx.kernel().config().save();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("highlight.removed", number, removed)));
	}

	private void test(CommandContext context) {
		Text sample = Text.literal(context.string("text"));
		Text result = HighlightUtil.apply(sample, this.settings.rules());
		context.feedback(Text.join(List.of(this.ctx.tr("highlight.test_prefix"), result)));
	}

	private HighlightRule rule(String line) throws CommandException {
		try {
			return HighlightRule.parse(line);
		} catch (HighlightException e) {
			throw new CommandException(this.ctx.tr("highlight.bad_rule", e.getMessage()));
		}
	}
}
