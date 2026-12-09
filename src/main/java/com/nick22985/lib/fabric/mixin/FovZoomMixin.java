package com.nick22985.lib.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nick22985.lib.fabric.LibRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=26.1 {
import net.minecraft.client.Camera;
//?} else {
/*import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.GameRenderer;
*///?}

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
//? if >=26.1 {
@Mixin(Camera.class)
//?} else
//@Mixin(GameRenderer.class)
public abstract class FovZoomMixin {
	//? if >=26.1 {
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float nick22985lib$zoom(float fov) {
		return (float) LibRuntime.INSTANCE.view().fov(fov);
	}
	//?} else if >=1.21.2 {
	/*@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float nick22985lib$zoom(float fov, @Local(argsOnly = true) boolean useFovSetting) {
		return useFovSetting ? (float) LibRuntime.INSTANCE.view().fov(fov) : fov;
	}
	*///?} else {
	/*@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private double nick22985lib$zoom(double fov, @Local(argsOnly = true) boolean useFovSetting) {
		return useFovSetting ? LibRuntime.INSTANCE.view().fov(fov) : fov;
	}
	*///?}
}
