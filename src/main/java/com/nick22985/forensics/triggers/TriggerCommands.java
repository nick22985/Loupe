package com.nick22985.forensics.triggers;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TriggerCommands {
	private static final List<String> STATES = List.of("on", "off", "inherit");
	private final ModuleContext ctx;
	private final TriggerEngine engine;

	public TriggerCommands(ModuleContext ctx, TriggerEngine engine) {
		this.ctx = ctx;
		this.engine = engine;
	}

	public void register() {
		TriggerSettings settings = this.engine.settings();
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("trigger").executes(this::list)
			.then(CommandNode.literal("list").executes(this::list))
			.then(CommandNode.literal("enable").then(CommandNode.argument("name", ArgSpec.greedy().suggest(settings::names)).executes(context -> this.enable(context, true))))
			.then(CommandNode.literal("disable").then(CommandNode.argument("name", ArgSpec.greedy().suggest(settings::names)).executes(context -> this.enable(context, false))))
			.then(CommandNode.literal("here").then(CommandNode.argument("state", ArgSpec.word().suggest(() -> STATES))
				.then(CommandNode.argument("name", ArgSpec.greedy().suggest(settings::names)).executes(this::here))))
			.then(CommandNode.literal("test").then(CommandNode.argument("text", ArgSpec.greedy()).executes(this::test))));
	}

	private void list(CommandContext context) {
		List<TriggerRule> rules = this.engine.settings().rules();
		String server = this.engine.server();
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("trigger.title", rules.size())));
		for (TriggerRule rule : rules) {
			boolean active = this.engine.active(rule, server);
			Boolean override = this.engine.override(server, rule.name());
			String command = Forensics.ROOT + " trigger " + (rule.enabled() ? "disable " : "enable ") + rule.name();
			Text state = ForensicsCommandUtil.run(active ? "[on] " : "[off] ", command, this.ctx.tr(rule.enabled() ? "trigger.click_disable" : "trigger.click_enable"), active ? Formatting.GREEN : Formatting.RED);
			Text name = Text.literal(rule.name(), Style.EMPTY.withColor(Formatting.WHITE));
			Text summary = Text.literal(" " + this.summary(rule), Style.EMPTY.withColor(Formatting.GRAY));
			Text here = override == null ? Text.EMPTY : this.ctx.tr(override ? "trigger.here_on" : "trigger.here_off").withStyle(Style.EMPTY.withColor(Formatting.AQUA));
			context.feedback(Text.join(List.of(state, name, summary, here)));
		}
		for (String problem : this.engine.settings().problems()) {
			context.feedback(Text.literal(problem, Style.EMPTY.withColor(Formatting.RED)));
		}
	}

	private String summary(TriggerRule rule) {
		return rule.scope().name().toLowerCase(Locale.ROOT) + " · " + String.join(",", rule.servers()) + " · " + rule.cooldown() + "s · " + rule.action().format();
	}

	private void enable(CommandContext context, boolean enabled) throws CommandException {
		String name = context.string("name").strip();
		if (!this.engine.settings().enable(name, enabled)) {
			throw new CommandException(this.ctx.tr("trigger.unknown", name));
		}
		this.ctx.kernel().config().save();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("trigger.switched", name, ForensicsCommandUtil.toggle(enabled))));
	}

	private void here(CommandContext context) throws CommandException {
		String name = context.string("name").strip();
		String state = context.string("state").toLowerCase(Locale.ROOT);
		if (!STATES.contains(state)) {
			throw new CommandException(this.ctx.tr("trigger.bad_state", state));
		}
		if (this.engine.settings().names().stream().noneMatch(name::equalsIgnoreCase)) {
			throw new CommandException(this.ctx.tr("trigger.unknown", name));
		}
		String server = ForensicsCommandUtil.server(this.ctx);
		try {
			this.engine.override(server, name, state.equals("inherit") ? null : state.equals("on"));
		} catch (IOException e) {
			throw new CommandException(this.ctx.tr("trigger.save_failed", e.getMessage()));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("trigger.here", name, server, state)));
	}

	private void test(CommandContext context) {
		List<TriggerMatch> matches = this.engine.matches(context.string("text"));
		if (matches.isEmpty()) {
			context.feedback(ForensicsCommandUtil.info(this.ctx.tr("trigger.test_none")));
			return;
		}
		for (TriggerMatch match : matches) {
			context.feedback(ForensicsCommandUtil.info(this.ctx.tr("trigger.test_match", match.rule().name(), match.rule().action().kind().name().toLowerCase(Locale.ROOT) + " " + match.argument())));
		}
	}
}
