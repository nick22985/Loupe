package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.lib.util.SettingTextUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ConfigCommands {
	private static final String RESET = "reset";

	private final ModuleContext ctx;

	public ConfigCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("config").executes(this::list)
			.then(CommandNode.argument("key", ArgSpec.word().suggest(() -> List.copyOf(this.settings().keySet()))).executes(this::show)
				.then(CommandNode.argument("value", ArgSpec.greedy().suggest(this::values)).executes(this::set))));
	}

	public Map<String, Setting<?>> settings() {
		Map<String, Setting<?>> out = new LinkedHashMap<>();
		for (ConfigSection section : this.ctx.kernel().config().sections()) {
			if (!section.namespace().equals(this.ctx.namespace())) {
				continue;
			}
			for (Setting<?> setting : section.settings()) {
				if (!setting.isHidden()) {
					out.putIfAbsent(setting.category() + "." + setting.key(), setting);
				}
			}
		}
		return out;
	}

	private List<String> values(CommandContext context, String remaining) {
		Setting<?> setting = this.settings().get(context.string("key"));
		if (setting == null) {
			return List.of();
		}
		List<String> out = new ArrayList<>(SettingTextUtil.suggestions(setting));
		out.add(RESET);
		return out;
	}

	private Setting<?> setting(CommandContext context) throws CommandException {
		Setting<?> setting = this.settings().get(context.string("key"));
		if (setting == null) {
			throw new CommandException(ForensicsCommandUtil.error("unknown_setting", context.string("key")));
		}
		return setting;
	}

	private void list(CommandContext context) {
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("config.title")));
		for (Map.Entry<String, Setting<?>> entry : this.settings().entrySet()) {
			context.feedback(this.line(entry.getKey(), entry.getValue()));
		}
	}

	private Text line(String key, Setting<?> setting) {
		return Text.join(List.of(
			ForensicsCommandUtil.suggest(key, Forensics.ROOT + " config " + key + " ", setting.description(), Formatting.YELLOW),
			Text.literal(" = ", Style.EMPTY.withColor(Formatting.DARK_GRAY)),
			Text.literal(SettingTextUtil.format(setting), Style.EMPTY.withColor(setting.isDefault() ? Formatting.GRAY : Formatting.WHITE))));
	}

	private void show(CommandContext context) throws CommandException {
		Setting<?> setting = this.setting(context);
		context.feedback(this.line(context.string("key"), setting));
		context.feedback(ForensicsCommandUtil.info(setting.description()));
	}

	private void set(CommandContext context) throws CommandException {
		Setting<?> setting = this.setting(context);
		String value = context.string("value").trim();
		if (value.equalsIgnoreCase(RESET)) {
			setting.reset();
		} else {
			try {
				SettingTextUtil.apply(setting, value);
			} catch (RuntimeException e) {
				throw new CommandException(ForensicsCommandUtil.error("bad_value", value, context.string("key")));
			}
		}
		this.ctx.kernel().config().save();
		context.feedback(this.line(context.string("key"), setting));
	}
}
