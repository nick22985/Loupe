package com.nick22985.lib.fabric.render;

import com.nick22985.lib.fabric.ui.McCanvas;
import com.nick22985.lib.fabric.util.McClientUtil;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.hook.Hooks;
import com.nick22985.lib.hook.HudRenderEvent;
import java.util.function.Supplier;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//?} else
//import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
//import com.mojang.blaze3d.vertex.PoseStack;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class McHudRender {
	private final Supplier<Hooks> hooks;

	public McHudRender(Supplier<Hooks> hooks) {
		this.hooks = hooks;
	}

	public void register() {
		//? if >=26.4 {
		/*HudElementRegistry.addLast(McIdUtil.of("nick22985lib", "hud"), graphics -> this.render(graphics, graphics.deltaTracker().getGameTimeDeltaPartialTick(true)));
		*///?} else if >=1.21.6 {
		HudElementRegistry.addLast(McIdUtil.of("nick22985lib", "hud"), (graphics, delta) -> this.render(graphics, delta.getGameTimeDeltaPartialTick(true)));
		//?} else if >=1.21 {
		/*HudRenderCallback.EVENT.register((graphics, delta) -> this.render(graphics, delta.getGameTimeDeltaPartialTick(true)));
		*///?} else
		//HudRenderCallback.EVENT.register(this::render);
	}

	//? if >=1.20 {
	private void render(GuiGraphicsExtractor graphics, float partialTick) {
	//?} else
	//private void render(PoseStack graphics, float partialTick) {
		Hooks hooks = this.hooks.get();
		if (hooks == null || !hooks.has(CoreHooks.HUD_RENDER) || McClientUtil.hudHidden()) {
			return;
		}
		McCanvas canvas = new McCanvas(graphics, null, partialTick);
		canvas.begin();
		try {
			hooks.fire(CoreHooks.HUD_RENDER, new HudRenderEvent(canvas, partialTick));
		} finally {
			canvas.end();
		}
	}
}
