package com.nick22985.packettools.packets;

import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketsCommands {
	private final ModuleContext ctx;
	private final PacketSettings settings;
	private final PacketLog log;

	public PacketsCommands(ModuleContext ctx, PacketSettings settings, PacketLog log) {
		this.ctx = ctx;
		this.settings = settings;
		this.log = log;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("packets").executes(context -> CommandUtil.later(this.ctx, this::open)));
	}

	public void open() {
		this.ctx.client().screens().open(new PacketsScreen(this.ctx, this.settings, this.log));
	}
}
