package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineCommands {
	private final ModuleContext ctx;
	private final TimelinePlayer player;

	public TimelineCommands(ModuleContext ctx, TimelinePlayer player) {
		this.ctx = ctx;
		this.player = player;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("timeline").executes(this::status)
			.then(CommandNode.literal("start").executes(this::start))
			.then(CommandNode.literal("stop").executes(this::stop))
			.then(CommandNode.literal("play").executes(this::play))
			.then(CommandNode.literal("pause").executes(this::pause))
			.then(CommandNode.literal("step").executes(context -> this.step(context, 1))
				.then(CommandNode.argument("count", ArgSpec.integer(1, 100000)).executes(context -> this.step(context, context.integer("count")))))
			.then(CommandNode.literal("back").executes(context -> this.step(context, -1))
				.then(CommandNode.argument("count", ArgSpec.integer(1, 100000)).executes(context -> this.step(context, -context.integer("count")))))
			.then(CommandNode.literal("seek")
				.then(CommandNode.argument("position", ArgSpec.integer(0, Integer.MAX_VALUE)).executes(this::seek)))
			.then(CommandNode.literal("blocks").executes(context -> this.blocks(context, !this.player.settings().blocks().get()))
				.then(CommandNode.literal("on").executes(context -> this.blocks(context, true)))
				.then(CommandNode.literal("off").executes(context -> this.blocks(context, false))))
			.then(CommandNode.literal("items").executes(context -> this.items(context, !this.player.settings().items().get()))
				.then(CommandNode.literal("on").executes(context -> this.items(context, true)))
				.then(CommandNode.literal("off").executes(context -> this.items(context, false))))
			.then(CommandNode.literal("speed").executes(this::speed)
				.then(CommandNode.argument("multiplier", ArgSpec.decimal(0.5, 200)).executes(this::speed))));
	}

	private void status(CommandContext context) throws CommandException {
		if (!this.player.active()) {
			this.start(context);
			return;
		}
		this.report(context);
	}

	private void start(CommandContext context) throws CommandException {
		ForensicsCommandUtil.session(this.ctx);
		if (!this.ctx.services().get(ForensicsSettings.class).on()) {
			throw new CommandException(ForensicsCommandUtil.error("off"));
		}
		if (!this.player.start()) {
			throw new CommandException(this.ctx.tr("error.empty"));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("started", this.player.size())));
	}

	private void stop(CommandContext context) {
		boolean was = this.player.active();
		this.player.stop();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr(was ? "stopped" : "not_running")));
	}

	private void play(CommandContext context) throws CommandException {
		ForensicsCommandUtil.session(this.ctx);
		this.player.play();
		this.require();
		this.report(context);
	}

	private void pause(CommandContext context) throws CommandException {
		this.require();
		this.player.pause();
		this.report(context);
	}

	private void step(CommandContext context, int count) throws CommandException {
		if (!this.player.active()) {
			ForensicsCommandUtil.session(this.ctx);
			this.player.start();
		}
		this.require();
		this.player.pause();
		this.player.step(count);
		this.report(context);
	}

	private void seek(CommandContext context) throws CommandException {
		this.require();
		this.player.seek(context.integer("position"));
		this.report(context);
	}

	private void speed(CommandContext context) {
		if (context.has("multiplier")) {
			this.player.speed(context.decimal("multiplier"));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("speed", TimelineUtil.speedLabel(this.player.speed()))));
	}

	private void blocks(CommandContext context, boolean on) {
		this.player.settings().blocks().set(on);
		this.ctx.kernel().config().saveIfDirty();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr(on ? "blocks.on" : "blocks.off")));
	}

	private void items(CommandContext context, boolean on) {
		this.player.settings().items().set(on);
		this.ctx.kernel().config().saveIfDirty();
		if (this.player.active()) {
			this.player.start();
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr(on ? "items.on" : "items.off")));
	}

	private void require() throws CommandException {
		if (!this.player.active()) {
			throw new CommandException(this.ctx.tr("error.not_running"));
		}
	}

	private void report(CommandContext context) {
		context.feedback(ForensicsCommandUtil.info(new TimelineHud(this.ctx, this.player).title()));
	}
}
