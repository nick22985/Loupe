package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.ui.McSlotHighlights;
import com.nick22985.lib.fabric.ui.SlotHighlightHost;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
//import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
@Mixin(AbstractContainerScreen.class)
public abstract class SlotHighlightMixin implements SlotHighlightHost {
	@Unique
	private McSlotHighlights nick22985lib$highlights;

	@Override
	public void nick22985lib$slotHighlights(McSlotHighlights highlights) {
		this.nick22985lib$highlights = highlights;
	}

	@Override
	public McSlotHighlights nick22985lib$slotHighlights() {
		return this.nick22985lib$highlights;
	}

	//? if >=26.4 {
	/*@Inject(method = "extractContents", at = @At("TAIL"))
	private void nick22985lib$highlight(GuiGraphicsExtractor graphics, CallbackInfo info) {
		float delta = graphics.partialTicks();
	*///?} else if >=26.1 {
	@Inject(method = "extractContents", at = @At("TAIL"))
	private void nick22985lib$highlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
	//?} else if >=1.20 {
	/*@Inject(method = "renderContents", at = @At("TAIL"))
	private void nick22985lib$highlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
	*///?} else {
	/*@Inject(method = "renderContents", at = @At("TAIL"))
	private void nick22985lib$highlight(PoseStack graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
	*///?}
		if (this.nick22985lib$highlights != null) {
			this.nick22985lib$highlights.render(graphics, delta);
		}
	}
}
