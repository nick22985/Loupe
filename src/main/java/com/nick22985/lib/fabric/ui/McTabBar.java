package com.nick22985.lib.fabric.ui;

import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.fabric.util.McInputUtil;
import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.platform.SoundService;
import com.nick22985.lib.ui.MouseButton;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.tab.InventoryTab;
import com.nick22985.lib.ui.tab.TabAnchor;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.TabUtil;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
//import com.mojang.blaze3d.vertex.PoseStack;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class McTabBar {
	private static final int PANEL_WIDTH = 176;
	private static final int PANEL_HEIGHT = 166;
	private static final int RECIPE_BOOK_SPAN = 180;

	private final Screen screen;
	private final List<InventoryTab> tabs;
	private final List<GameItem> icons = new ArrayList<>();
	private final SoundService sounds;

	public McTabBar(Screen screen, List<InventoryTab> tabs, SoundService sounds) {
		this.screen = screen;
		this.tabs = List.copyOf(tabs);
		this.sounds = sounds;
		for (InventoryTab tab : this.tabs) {
			this.icons.add(tab.icon().get());
		}
	}

	public void register() {
		//? if >=26.4 {
		/*ScreenEvents.afterExtract(this.screen).register((target, graphics) -> this.render(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks()));
		*///?} else if >=26.1 {
		ScreenEvents.afterExtract(this.screen).register((target, graphics, mouseX, mouseY, delta) -> this.render(graphics, mouseX, mouseY, delta));
		//?} else
		//ScreenEvents.afterRender(this.screen).register((target, graphics, mouseX, mouseY, delta) -> this.render(graphics, mouseX, mouseY, delta));
		//? if >=1.21.9 {
		ScreenMouseEvents.allowMouseClick(this.screen).register((target, event) -> !this.click(event.x(), event.y(), event.button()));
		//?} else
		//ScreenMouseEvents.allowMouseClick(this.screen).register((target, mouseX, mouseY, button) -> !this.click(mouseX, mouseY, button));
	}

	private boolean blocked() {
		return this.screen instanceof HostScreen host && host.ui().topOverlay() != null;
	}

	private Rect panel() {
		if (this.screen instanceof HostScreen host && host.ui() instanceof TabAnchor anchor) {
			return anchor.tabAnchor();
		}
		if (this.screen instanceof AbstractContainerScreen<?>) {
			AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) this.screen;
			int left = accessor.nick22985lib$leftPos();
			int width = accessor.nick22985lib$imageWidth();
			if (left > (this.screen.width - width) / 2) {
				return new Rect(left - RECIPE_BOOK_SPAN, accessor.nick22985lib$topPos(), width + RECIPE_BOOK_SPAN, PANEL_HEIGHT);
			}
			return new Rect(left, accessor.nick22985lib$topPos(), width, PANEL_HEIGHT);
		}
		return new Rect((this.screen.width - PANEL_WIDTH) / 2, (this.screen.height - PANEL_HEIGHT) / 2, PANEL_WIDTH, PANEL_HEIGHT);
	}

	private List<Rect> rects() {
		return TabUtil.layout(this.panel(), this.tabs.size());
	}

	private int at(List<Rect> rects, double mouseX, double mouseY) {
		for (int i = 0; i < rects.size(); i++) {
			if (rects.get(i).contains(mouseX, mouseY)) {
				return i;
			}
		}
		return -1;
	}

	private boolean click(double mouseX, double mouseY, int button) {
		if (this.blocked() || McInputUtil.button(button) != MouseButton.LEFT) {
			return false;
		}
		int index = this.at(this.rects(), mouseX, mouseY);
		if (index < 0) {
			return false;
		}
		this.sounds.click();
		this.tabs.get(index).onClick().run();
		return true;
	}

	//? if >=1.20 {
	private void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
	//?} else
	//private void render(PoseStack graphics, int mouseX, int mouseY, float delta) {
		if (this.blocked()) {
			return;
		}
		List<Rect> rects = this.rects();
		int hovered = this.at(rects, mouseX, mouseY);
		McCanvas canvas = new McCanvas(graphics, this.screen, delta);
		canvas.begin();
		try {
			canvas.nextLayer();
			for (int i = 0; i < rects.size(); i++) {
				Rect rect = rects.get(i);
				canvas.slot(rect.x(), rect.y());
				canvas.item(this.icons.get(i), rect.x() + 1, rect.y() + 1, 1.0F, false);
				if (i == hovered) {
					DrawUtil.slotHighlight(canvas, rect.x() + 1, rect.y() + 1, Theme.SLOT_HIGHLIGHT);
				}
			}
			if (hovered >= 0) {
				canvas.tooltip(List.of(this.tabs.get(hovered).label()), mouseX, mouseY);
			}
		} finally {
			canvas.end();
		}
		canvas.flushTooltip(mouseX, mouseY);
	}
}
