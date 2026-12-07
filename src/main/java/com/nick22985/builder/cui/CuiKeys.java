package com.nick22985.builder.cui;

import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class CuiKeys {
	private final ModuleContext ctx;
	private final CuiSettings settings;
	private Keybind toggle;

	public CuiKeys(ModuleContext ctx, CuiSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public void register() {
		this.toggle = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "cui_toggle", KeybindSpec.UNBOUND));
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void tick(ClientTickEvent event) {
		boolean pressed = false;
		while (this.toggle.consumeClick()) {
			pressed = true;
		}
		if (pressed && event.inWorld()) {
			this.settings.shown().set(!this.settings.shown().get());
		}
	}
}
