package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.CommandUtil;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class DisplayCommands {
	private static final String ON = "on";
	private static final String OFF = "off";
	private final ModuleContext ctx;
	private final RenderState state;

	public DisplayCommands(ModuleContext ctx, RenderState state) {
		this.ctx = ctx;
		this.state = state;
	}

	public void register() {
		DisplaySettings settings = this.state.settings();
		CommandNode display = this.toggles(CommandNode.literal("display"), "shown", settings.shown());
		for (Map.Entry<String, Setting<Boolean>> layer : settings.layers().entrySet()) {
			CommandNode node = this.toggles(CommandNode.literal(layer.getKey()), layer.getKey(), layer.getValue());
			if (layer.getKey().equals("vectors")) {
				node.then(this.toggles(CommandNode.literal("creations"), "vector_creations", settings.vectorCreations()));
				node.then(this.toggles(CommandNode.literal("destructions"), "vector_destructions", settings.vectorDestructions()));
				node.then(CommandNode.literal("length").executes(this::length)
					.then(CommandNode.argument("blocks", ArgSpec.decimal(0, 64)).executes(this::length)));
			}
			display.then(node);
		}
		CommandUtil.contribute(this.ctx, Forensics.GROUP, display);
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("redraw").executes(this::redraw));
	}

	private CommandNode toggles(CommandNode node, String name, Setting<Boolean> setting) {
		return node.executes(context -> this.set(context, name, setting, !setting.get()))
			.then(CommandNode.literal(ON).executes(context -> this.set(context, name, setting, true)))
			.then(CommandNode.literal(OFF).executes(context -> this.set(context, name, setting, false)));
	}

	private void set(CommandContext context, String name, Setting<Boolean> setting, boolean on) {
		setting.set(on);
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("display." + name, ForensicsCommandUtil.toggle(on))));
	}

	private void length(CommandContext context) {
		Setting<Double> setting = this.state.settings().vectorMinLength();
		if (context.has("blocks")) {
			setting.set(context.decimal("blocks"));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("display.length", setting.get())));
	}

	private void redraw(CommandContext context) {
		this.state.redraw();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("redrawn")));
	}
}
