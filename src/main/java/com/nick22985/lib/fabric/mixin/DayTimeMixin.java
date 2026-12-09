package com.nick22985.lib.fabric.mixin;

//? if >=26.1 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
//? if >=26.3 {
@Mixin(ClientClockManager.ClientClockInstance.class)
//?} else
//@Mixin(ClientClockManager.class)
public abstract class DayTimeMixin {
	//? if >=26.3 {
	@ModifyReturnValue(method = "totalTicks", at = @At("RETURN"))
	//?} else
	//@ModifyReturnValue(method = "getTotalTicks", at = @At("RETURN"))
	private long nick22985lib$fixedTime(long ticks) {
		return LibRuntime.INSTANCE.view().dayTime(ticks);
	}

	//? if >=26.3 {
	@ModifyReturnValue(method = "partialTick", at = @At("RETURN"))
	private float nick22985lib$fixedPartial(float partial) {
		return LibRuntime.INSTANCE.view().timeFixed() ? 0 : partial;
	}
	//?}
}
//?}
