package com.nick22985.builder.vision;

import com.nick22985.builder.vision.util.VisionUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import java.util.OptionalInt;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class VisionCommands {
	private final ModuleContext ctx;
	private final VisionSettings settings;

	public VisionCommands(ModuleContext ctx, VisionSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("vision").executes(this::status)
			.then(CommandNode.literal("reveal").executes(context -> this.toggle(context, this.settings.reveal(), "reveal")))
			.then(CommandNode.literal("fullbright").executes(context -> this.toggle(context, this.settings.fullbright(), "fullbright")))
			.then(CommandNode.literal("time")
				.then(CommandNode.literal("reset").executes(this::resetTime))
				.then(CommandNode.argument("time", ArgSpec.word().suggest(() -> VisionUtil.TIME_NAMES)).executes(this::setTime))));
	}

	private void status(CommandContext context) {
		context.feedback(this.ctx.tr("status.reveal", this.state(this.settings.reveal().get())));
		context.feedback(this.ctx.tr("status.fullbright", this.state(this.settings.fullbright().get())));
		context.feedback(this.settings.timeFixed().get() ? this.ctx.tr("status.time", this.settings.time().get()) : this.ctx.tr("status.time_server"));
	}

	private void toggle(CommandContext context, Setting<Boolean> setting, String name) {
		boolean enabled = !setting.get();
		setting.set(enabled);
		context.feedback(this.ctx.tr("status." + name, this.state(enabled)));
	}

	private void setTime(CommandContext context) throws CommandException {
		OptionalInt time = VisionUtil.parseTime(context.string("time"));
		if (time.isEmpty()) {
			throw new CommandException(this.ctx.tr("time.invalid", context.string("time"), String.join(", ", VisionUtil.TIME_NAMES)));
		}
		this.settings.time().set(time.getAsInt());
		this.settings.timeFixed().set(true);
		context.feedback(this.ctx.tr("status.time", time.getAsInt()));
	}

	private void resetTime(CommandContext context) {
		this.settings.timeFixed().set(false);
		context.feedback(this.ctx.tr("status.time_server"));
	}

	private Text state(boolean enabled) {
		return this.ctx.tr(enabled ? "on" : "off");
	}
}
