package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.Key;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenKeys {
	private final ModuleContext ctx;
	private final ScreenLauncher launcher;
	private Keybind open;

	public ScreenKeys(ModuleContext ctx, ScreenLauncher launcher) {
		this.ctx = ctx;
		this.launcher = launcher;
	}

	public void register() {
		this.open = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "screen", Key.J));
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void tick(ClientTickEvent event) {
		boolean pressed = false;
		while (this.open.consumeClick()) {
			pressed = true;
		}
		if (pressed && event.inWorld() && this.ctx.services().get(ForensicsSettings.class).on() && !this.ctx.client().screens().anyOpen()) {
			this.launcher.open();
		}
	}
}
