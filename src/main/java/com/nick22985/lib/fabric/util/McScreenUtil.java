package com.nick22985.lib.fabric.util;

import com.nick22985.lib.fabric.item.FabricGameItem;
import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.ui.HoveredItem;
//? if >=26.4 {
/*import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
*///?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class McScreenUtil {
	private McScreenUtil() {
	}

	public static HoveredItem hovered(Screen screen) {
		if (screen instanceof HostScreen) {
			return ((HostScreen) screen).ui().hoveredItem();
		}
		if (screen instanceof AbstractContainerScreen) {
			return hovered(hoveredSlot(screen));
		}
		return null;
	}

	public static Slot hoveredSlot(Screen screen) {
		//? if >=26.4 {
		/*AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
		SlotWidget widget = accessor.nick22985lib$hoveredSlot();
		if (widget == null) {
			widget = slotUnderMouse(accessor.nick22985lib$slotGroups());
		}
		if (widget == null) {
			widget = accessor.nick22985lib$focusedSlot();
		}
		return widget == null ? null : widget.slot();
		*///?} else
		return ((AbstractContainerScreenAccessor) screen).nick22985lib$hoveredSlot();
	}

	//? if >=26.4 {
	/*private static SlotWidget slotUnderMouse(List<SlotGroup> groups) {
		Minecraft mc = McClientUtil.mc();
		double x = mc.mouseHandler.getScaledXPos(mc.getWindow());
		double y = mc.mouseHandler.getScaledYPos(mc.getWindow());
		for (SlotGroup group : groups) {
			for (SlotWidget widget : group.children()) {
				if (widget.isActive() && x >= widget.getX() && y >= widget.getY() && x < widget.getX() + widget.getWidth() && y < widget.getY() + widget.getHeight()) {
					return widget;
				}
			}
		}
		return null;
	}
	*///?}

	public static HoveredItem hovered(Slot slot) {
		if (slot == null || !slot.hasItem()) {
			return null;
		}
		Player player = McClientUtil.mc().player;
		boolean own = player != null && slot.container == player.getInventory();
		return new HoveredItem(FabricGameItem.of(slot.getItem()), null, own ? slot.getContainerSlot() : HoveredItem.NO_SLOT);
	}
}
