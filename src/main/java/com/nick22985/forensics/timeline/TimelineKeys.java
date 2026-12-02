package com.nick22985.forensics.timeline;

import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineKeys {
	private final ModuleContext ctx;
	private final TimelinePlayer player;
	private Keybind toggle;
	private Keybind forward;
	private Keybind back;

	public TimelineKeys(ModuleContext ctx, TimelinePlayer player) {
		this.ctx = ctx;
		this.player = player;
	}

	public void register() {
		this.toggle = this.key("play");
		this.forward = this.key("step");
		this.back = this.key("back");
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private Keybind key(String id) {
		return this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), id, KeybindSpec.UNBOUND));
	}

	private void tick(ClientTickEvent event) {
		int toggles = this.count(this.toggle);
		int steps = this.count(this.forward) - this.count(this.back);
		if (event.inWorld()) {
			this.player.tick();
			if (toggles % 2 == 1) {
				this.player.toggle();
			}
			if (steps != 0) {
				if (!this.player.active() && !this.player.start()) {
					return;
				}
				this.player.pause();
				this.player.step(steps);
			}
		}
	}

	private int count(Keybind key) {
		int count = 0;
		while (key.consumeClick()) {
			count++;
		}
		return count;
	}
}
