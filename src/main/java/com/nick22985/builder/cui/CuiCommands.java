package com.nick22985.builder.cui;

import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class CuiCommands {
	private final ModuleContext ctx;
	private final CuiSettings settings;
	private final Selections selections;
	private final CuiChannel channel;
	private final SizeProbe probe;

	public CuiCommands(ModuleContext ctx, CuiSettings settings, Selections selections, CuiChannel channel, SizeProbe probe) {
		this.ctx = ctx;
		this.settings = settings;
		this.selections = selections;
		this.channel = channel;
		this.probe = probe;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("cui").executes(this::status)
			.then(CommandNode.literal("toggle").executes(this::toggle))
			.then(CommandNode.literal("clear").executes(this::clear))
			.then(CommandNode.literal("sync").executes(this::sync)));
	}

	private void status(CommandContext context) {
		String mode = this.selections.protocol() ? "protocol" : this.settings.chatFallback() ? "chat" : "off";
		Region main = this.selections.main();
		context.feedback(this.ctx.tr("status." + mode));
		context.feedback(main == null ? this.ctx.tr("status.empty") : this.ctx.tr("status.shape", this.ctx.tr("shape." + main.shape().cuiName())));
	}

	private void toggle(CommandContext context) {
		boolean shown = !this.settings.shown().get();
		this.settings.shown().set(shown);
		context.feedback(this.ctx.tr(shown ? "shown" : "hidden"));
	}

	private void clear(CommandContext context) {
		this.selections.clearShapes();
		context.feedback(this.ctx.tr("cleared"));
	}

	private void sync(CommandContext context) {
		this.channel.handshake();
		this.probe.sync();
		context.feedback(this.ctx.tr("syncing"));
	}
}
