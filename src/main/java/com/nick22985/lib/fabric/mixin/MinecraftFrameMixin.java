package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
@Mixin(Minecraft.class)
public abstract class MinecraftFrameMixin {
	@Inject(method = "runTick", at = @At("HEAD"))
	private void nick22985lib$frame(boolean tick, CallbackInfo info) {
		LibRuntime.INSTANCE.reloads().frame();
	}
}
