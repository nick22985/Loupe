package com.nick22985.lib.fabric.ui;

import com.nick22985.lib.fabric.item.FabricGameItem;
import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.ui.container.SlotHighlight;
import com.nick22985.lib.util.DrawUtil;
import java.util.List;
//? if <1.21.8
//import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
//? if >=26.4 {
/*import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
*///?} else
import net.minecraft.world.inventory.Slot;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
//import com.mojang.blaze3d.vertex.PoseStack;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class McSlotHighlights {
	private static final int SIZE = 16;
	private static final int TINT = 0x50000000;
	private static final int RGB = 0xFFFFFF;

	private final AbstractContainerScreen<?> screen;
	private final List<SlotHighlight> highlights;

	public McSlotHighlights(AbstractContainerScreen<?> screen, List<SlotHighlight> highlights) {
		this.screen = screen;
		this.highlights = List.copyOf(highlights);
	}

	public void register() {
		//? if >=1.21.8 {
		((SlotHighlightHost) this.screen).nick22985lib$slotHighlights(this);
		//?} else
		//ScreenEvents.afterRender(this.screen).register((target, graphics, mouseX, mouseY, delta) -> this.render(graphics, delta));
	}

	//? if >=1.20 {
	public void render(GuiGraphicsExtractor graphics, float delta) {
	//?} else
	//public void render(PoseStack graphics, float delta) {
		McCanvas canvas = new McCanvas(graphics, this.screen, delta);
		canvas.begin();
		try {
			//? if >=26.4 {
			/*for (SlotGroup group : ((AbstractContainerScreenAccessor) this.screen).nick22985lib$slotGroups()) {
				for (SlotWidget widget : group.children()) {
					if (widget.isActive()) {
						this.slot(canvas, widget.slot().getItem(), widget.getX() + (widget.getWidth() - SIZE) / 2, widget.getY() + (widget.getHeight() - SIZE) / 2);
					}
				}
			}
			*///?} else {
			AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) this.screen;
			for (Slot slot : this.screen.getMenu().slots) {
				if (slot.isActive()) {
					this.slot(canvas, slot.getItem(), accessor.nick22985lib$leftPos() + slot.x, accessor.nick22985lib$topPos() + slot.y);
				}
			}
			//?}
		} finally {
			canvas.end();
		}
	}

	public int colour(ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		FabricGameItem item = FabricGameItem.of(stack);
		for (SlotHighlight highlight : this.highlights) {
			int colour = highlight.colour().applyAsInt(item);
			if (colour != 0) {
				return colour;
			}
		}
		return 0;
	}

	private void slot(McCanvas canvas, ItemStack stack, int x, int y) {
		int colour = this.colour(stack);
		if (colour != 0) {
			canvas.fill(x, y, x + SIZE, y + SIZE, TINT | colour & RGB);
			DrawUtil.outline(canvas, x - 1, y - 1, SIZE + 2, SIZE + 2, colour);
		}
	}
}
