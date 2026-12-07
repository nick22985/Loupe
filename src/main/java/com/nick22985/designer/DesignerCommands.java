package com.nick22985.designer;

import com.nick22985.designer.screen.DesignerScreen;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DesignerCommands {
	private final ModuleContext ctx;
	private final DesignStore store;

	public DesignerCommands(ModuleContext ctx, DesignStore store) {
		this.ctx = ctx;
		this.store = store;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("designer").executes(context -> CommandUtil.later(this.ctx, this::open)));
	}

	public void open() {
		this.ctx.client().screens().open(new DesignerScreen(this.ctx, this.store));
	}
}
