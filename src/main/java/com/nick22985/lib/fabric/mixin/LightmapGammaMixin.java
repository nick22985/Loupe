package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.19 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
//?} else
//import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >=26.1 {
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
//?} else
//import net.minecraft.client.renderer.LightTexture;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
//? if >=26.1 {
@Mixin(LightmapRenderStateExtractor.class)
//?} else
//@Mixin(LightTexture.class)
public abstract class LightmapGammaMixin {
	//? if >=1.19 {
	//? if >=26.1 {
	@WrapOperation(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
	//?} else
	//@WrapOperation(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
	private Object nick22985lib$fullbright(OptionInstance<?> option, Operation<Object> original) {
		Object value = original.call(option);
		return value instanceof Double gamma && option == Minecraft.getInstance().options.gamma() ? LibRuntime.INSTANCE.view().gamma(gamma) : value;
	}
	//?} else {
	/*@ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;gamma:D"))
	private double nick22985lib$fullbright(double gamma) {
		return LibRuntime.INSTANCE.view().gamma(gamma);
	}
	*///?}
}
