package com.nick22985.forensics.api;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class HudPlacement {
	public static final int PREVIEW_WIDTH = 140;
	public static final int PREVIEW_HEIGHT = 30;
	public static final int MARGIN = 4;
	private final String id;
	private final Text title;
	private final Setting<Double> x;
	private final Setting<Double> y;
	private int width = PREVIEW_WIDTH;
	private int height = PREVIEW_HEIGHT;

	public HudPlacement(String id, Text title, Setting<Double> x, Setting<Double> y) {
		this.id = id;
		this.title = title;
		this.x = x;
		this.y = y;
	}

	public String id() {
		return this.id;
	}

	public Text title() {
		return this.title;
	}

	public int width() {
		return this.width;
	}

	public int height() {
		return this.height;
	}

	public Rect place(int screenWidth, int screenHeight, int width, int height) {
		this.width = width;
		this.height = height;
		return this.rect(screenWidth, screenHeight);
	}

	public Rect rect(int screenWidth, int screenHeight) {
		int left = MARGIN + (int) Math.round(this.x.get() * Math.max(0, screenWidth - MARGIN * 2 - this.width));
		int top = MARGIN + (int) Math.round(this.y.get() * Math.max(0, screenHeight - MARGIN * 2 - this.height));
		return new Rect(left, top, this.width, this.height);
	}

	public void move(int left, int top, int screenWidth, int screenHeight) {
		this.x.set(fraction(left - MARGIN, screenWidth - MARGIN * 2 - this.width));
		this.y.set(fraction(top - MARGIN, screenHeight - MARGIN * 2 - this.height));
	}

	public void reset() {
		this.x.reset();
		this.y.reset();
	}

	private static double fraction(int offset, int room) {
		return room <= 0 ? 0 : Math.max(0, Math.min(1, offset / (double) room));
	}
}
