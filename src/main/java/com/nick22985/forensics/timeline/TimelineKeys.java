package com.nick22985.forensics.timeline;

import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.Key;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineKeys {
	private static final int REPEAT_DELAY = 8;
	private static final int REPEAT_EVERY = 2;
	private final ModuleContext ctx;
	private final TimelinePlayer player;
	private Keybind toggle;
	private Keybind forward;
	private Keybind back;
	private int forwardHeld;
	private int backHeld;

	public TimelineKeys(ModuleContext ctx, TimelinePlayer player) {
		this.ctx = ctx;
		this.player = player;
	}

	public void register() {
		this.toggle = this.key("play", Key.BACKSLASH);
		this.forward = this.key("step", Key.RIGHT_BRACKET);
		this.back = this.key("back", Key.LEFT_BRACKET);
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private Keybind key(String id, int key) {
		return this.ctx.client().keybinds().register(KeybindSpec.of(this.ctx.namespace(), id, key));
	}

	private void tick(ClientTickEvent event) {
		int toggles = this.count(this.toggle);
		this.forwardHeld = this.forward.isDown() ? this.forwardHeld + 1 : 0;
		this.backHeld = this.back.isDown() ? this.backHeld + 1 : 0;
		int steps = this.count(this.forward) - this.count(this.back) + this.repeats(this.forwardHeld) - this.repeats(this.backHeld);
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

	private int repeats(int held) {
		return held > REPEAT_DELAY && held % REPEAT_EVERY == 0 ? 1 : 0;
	}

	private int count(Keybind key) {
		int count = 0;
		while (key.consumeClick()) {
			count++;
		}
		return count;
	}
}
