package com.nick22985.forensics.screenshots;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenshotCommands {
	private static final int DELAY_TICKS = 3;
	private final ModuleContext ctx;
	private final ScreenshotTaker taker;

	public ScreenshotCommands(ModuleContext ctx, ScreenshotTaker taker) {
		this.ctx = ctx;
		this.taker = taker;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("screenshot").executes(context -> this.take(null))
			.then(CommandNode.argument("player", ArgSpec.word().suggest((context, remaining) -> ForensicsCommandUtil.players(this.ctx))).executes(this::player)));
	}

	private void player(CommandContext context) {
		this.take(context.string("player"));
	}

	private void take(String player) {
		this.ctx.platform().scheduler().later(DELAY_TICKS, () -> this.taker.take(player));
	}
}
