package com.nick22985.builder.vision;

import com.nick22985.lib.platform.ViewService;
import java.util.OptionalLong;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class Vision {
	private final ViewService view;
	private final VisionSettings settings;
	private boolean zooming;

	public Vision(ViewService view, VisionSettings settings) {
		this.view = view;
		this.settings = settings;
	}

	public void apply() {
		this.view.reveal(this.settings.revealedBlocks());
		this.view.revealEntities(this.settings.revealsEntities());
		this.view.fullbright(this.settings.fullbright().get());
		this.view.dayTime(this.settings.timeFixed().get() ? OptionalLong.of(this.settings.time().get()) : OptionalLong.empty());
		if (this.zooming) {
			this.view.zoom(this.settings.zoomFactor(), this.settings.zoomSmooth());
		}
	}

	public void zoom(boolean held) {
		if (held == this.zooming) {
			return;
		}
		this.zooming = held;
		this.view.zoom(held ? this.settings.zoomFactor() : 1, this.settings.zoomSmooth());
	}
}
