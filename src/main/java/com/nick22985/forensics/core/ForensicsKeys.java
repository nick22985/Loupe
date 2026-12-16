package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsKeys {
	private final ModuleContext ctx;
	private final Map<Keybind, String> keys = new LinkedHashMap<>();

	public ForensicsKeys(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		this.bind("cursor_next", "cursor next");
		this.bind("cursor_prev", "cursor prev");
		this.bind("tp_next", "tp next");
		this.bind("tp_prev", "tp prev");
		this.bind("tp_cursor", "tp");
		this.bind("pre", "pre");
		this.bind("post", "post");
		this.bind("cancel", "cancel");
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void bind(String id, String command) {
		this.keys.put(this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), id, KeybindSpec.UNBOUND)), Forensics.ROOT + " " + command);
	}

	private void tick(ClientTickEvent event) {
		for (Map.Entry<Keybind, String> entry : this.keys.entrySet()) {
			boolean pressed = false;
			while (entry.getKey().consumeClick()) {
				pressed = true;
			}
			if (pressed && event.inWorld() && this.ctx.services().get(ForensicsSettings.class).on()) {
				this.ctx.client().commands().execute(entry.getValue());
			}
		}
	}
}
