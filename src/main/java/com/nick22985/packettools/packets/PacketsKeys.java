package com.nick22985.packettools.packets;

import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketsKeys {
	private final ModuleContext ctx;
	private final PacketsCommands commands;
	private Keybind open;

	public PacketsKeys(ModuleContext ctx, PacketsCommands commands) {
		this.ctx = ctx;
		this.commands = commands;
	}

	public void register() {
		this.open = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "packets", KeybindSpec.UNBOUND));
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void tick(ClientTickEvent event) {
		boolean pressed = false;
		while (this.open.consumeClick()) {
			pressed = true;
		}
		if (pressed && event.inWorld() && !this.ctx.client().screens().anyOpen()) {
			this.commands.open();
		}
	}
}
