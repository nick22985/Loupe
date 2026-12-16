package com.nick22985.lib.fabric.ui;

import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.fabric.util.McInputUtil;
import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.platform.SoundService;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.MouseButton;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.container.ContainerInfo;
import com.nick22985.lib.ui.container.ContainerPanel;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
//import com.mojang.blaze3d.vertex.PoseStack;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class McContainerPanel {
	private static final int TITLE_HEIGHT = 9;
	private static final int LABEL = 0xFF404040;

	private final AbstractContainerScreen<?> screen;
	private final List<ContainerPanel> panels;
	private final SoundService sounds;
	private final Text title;
	private final Text underlined;
	private final String titleJson;
	private ContainerPanel hovered;

	public McContainerPanel(AbstractContainerScreen<?> screen, List<ContainerPanel> panels, SoundService sounds) {
		this.screen = screen;
		this.panels = List.copyOf(panels);
		this.sounds = sounds;
		Component title = screen.getTitle();
		String json = McTextUtil.toJson(title);
		this.title = McTextUtil.fromMc(title);
		this.underlined = this.title.withStyle(this.title.style().withUnderlined(true));
		this.titleJson = json == null ? "" : json;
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

	private ContainerInfo info() {
		return new ContainerInfo(this.screen.getMenu().containerId, this.screen.getMenu().getStateId(), this.title, this.titleJson);
	}

	private Rect titleBounds(int width) {
		AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) this.screen;
		return new Rect(accessor.nick22985lib$leftPos() + accessor.nick22985lib$titleLabelX(), accessor.nick22985lib$topPos() + accessor.nick22985lib$titleLabelY(), width, TITLE_HEIGHT);
	}

	private boolean click(double mouseX, double mouseY, int button) {
		if (this.hovered == null || McInputUtil.button(button) != MouseButton.LEFT) {
			return false;
		}
		this.sounds.click();
		this.hovered.onClick().accept(this.info());
		return true;
	}

	//? if >=1.20 {
	private void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
	//?} else
	//private void render(PoseStack graphics, int mouseX, int mouseY, float delta) {
		this.hovered = null;
		McCanvas canvas = new McCanvas(graphics, this.screen, delta);
		Rect bounds = this.titleBounds(canvas.textWidth(this.title));
		if (bounds.width() == 0 || !bounds.contains(mouseX, mouseY)) {
			return;
		}
		ContainerInfo info = this.info();
		List<Text> lines = new ArrayList<>();
		for (ContainerPanel panel : this.panels) {
			List<Text> added = panel.lines().apply(info);
			if (!added.isEmpty() && this.hovered == null) {
				this.hovered = panel;
			}
			lines.addAll(added);
		}
		if (lines.isEmpty()) {
			return;
		}
		canvas.begin();
		try {
			canvas.nextLayer();
			canvas.text(this.underlined, bounds.x(), bounds.y(), LABEL, false);
			canvas.tooltip(lines, mouseX, mouseY);
		} finally {
			canvas.end();
		}
		canvas.flushTooltip(mouseX, mouseY);
	}
}
