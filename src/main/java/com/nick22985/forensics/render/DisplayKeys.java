package com.nick22985.forensics.render;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class DisplayKeys {
	private final ModuleContext ctx;
	private final RenderState state;
	private Keybind toggle;

	public DisplayKeys(ModuleContext ctx, RenderState state) {
		this.ctx = ctx;
		this.state = state;
	}

	public void register() {
		this.toggle = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "toggle", KeybindSpec.UNBOUND));
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void tick(ClientTickEvent event) {
		boolean pressed = false;
		while (this.toggle.consumeClick()) {
			pressed = true;
		}
		if (pressed && event.inWorld() && this.ctx.services().get(ForensicsSettings.class).on()) {
			this.state.settings().shown().set(!this.state.settings().shown().get());
		}
	}
}
