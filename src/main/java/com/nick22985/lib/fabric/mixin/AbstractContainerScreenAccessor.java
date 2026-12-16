package com.nick22985.lib.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if >=26.4 {
/*import java.util.List;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.gen.Invoker;
*///?} else
import net.minecraft.world.inventory.Slot;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	//? if >=26.4 {
	/*@Invoker("getHoveredSlot")
	SlotWidget nick22985lib$hoveredSlot();

	@Invoker("getFocusedSlotWidget")
	SlotWidget nick22985lib$focusedSlot();

	@Accessor("slotGroups")
	List<SlotGroup> nick22985lib$slotGroups();
	*///?} else {
	@Accessor("hoveredSlot")
	Slot nick22985lib$hoveredSlot();
	//?}

	@Accessor("leftPos")
	int nick22985lib$leftPos();

	@Accessor("topPos")
	int nick22985lib$topPos();

	@Accessor("imageWidth")
	int nick22985lib$imageWidth();

	@Accessor("titleLabelX")
	int nick22985lib$titleLabelX();

	@Accessor("titleLabelY")
	int nick22985lib$titleLabelY();
}
