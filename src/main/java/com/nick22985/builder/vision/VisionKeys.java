package com.nick22985.builder.vision;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.Key;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class VisionKeys {
	private final ModuleContext ctx;
	private final VisionSettings settings;
	private final Vision view;
	private Keybind reveal;
	private Keybind fullbright;
	private Keybind zoom;

	public VisionKeys(ModuleContext ctx, VisionSettings settings, Vision view) {
		this.ctx = ctx;
		this.settings = settings;
		this.view = view;
	}

	public void register() {
		this.reveal = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "vision_reveal", Key.B));
		this.fullbright = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "vision_fullbright", KeybindSpec.UNBOUND));
		this.zoom = this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), "vision_zoom", Key.Z));
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void tick(ClientTickEvent event) {
		this.toggle(this.reveal, this.settings.reveal(), event.inWorld());
		this.toggle(this.fullbright, this.settings.fullbright(), event.inWorld());
		this.view.zoom(event.inWorld() && this.zoom.isDown());
	}

	private void toggle(Keybind key, Setting<Boolean> setting, boolean inWorld) {
		boolean pressed = false;
		while (key.consumeClick()) {
			pressed = true;
		}
		if (pressed && inWorld) {
			setting.set(!setting.get());
		}
	}
}
