package com.nick22985.forensics.screenshots;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenshotKeys {
	private final ModuleContext ctx;
	private final ScreenshotTaker taker;
	private Keybind key;

	public ScreenshotKeys(ModuleContext ctx, ScreenshotTaker taker) {
		this.ctx = ctx;
		this.taker = taker;
	}

	public void register() {
		this.key = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "screenshot", KeybindSpec.UNBOUND));
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void tick(ClientTickEvent event) {
		boolean pressed = false;
		while (this.key.consumeClick()) {
			pressed = true;
		}
		if (pressed && event.inWorld() && this.ctx.services().get(ForensicsSettings.class).on()) {
			this.taker.take(null);
		}
	}
}
