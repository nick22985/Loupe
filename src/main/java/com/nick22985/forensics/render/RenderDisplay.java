package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Display;
import com.nick22985.lib.config.Setting;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class RenderDisplay implements Display {
	private final RenderState state;

	public RenderDisplay(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean shown() {
		return this.state.settings().shown().get();
	}

	@Override
	public void shown(boolean shown) {
		this.state.settings().shown().set(shown);
	}

	@Override
	public void redraw() {
		this.state.redraw();
	}

	@Override
	public List<String> layers() {
		return List.copyOf(this.state.settings().layers().keySet());
	}

	@Override
	public boolean layer(String layer) {
		Setting<Boolean> setting = this.state.settings().layers().get(layer);
		return setting != null && setting.get();
	}

	@Override
	public void layer(String layer, boolean on) {
		Setting<Boolean> setting = this.state.settings().layers().get(layer);
		if (setting != null) {
			setting.set(on);
		}
	}
}
