package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import java.util.List;
import net.minecraft.server.packs.resources.ProfiledReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.19 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
@Mixin(ProfiledReloadInstance.class)
public abstract class ProfiledReloadMixin {
	@Inject(method = "finish", at = @At("HEAD"))
	//? if >=1.19 {
	private void nick22985lib$stages(List<ProfiledReloadInstance.State> states, CallbackInfoReturnable<List<ProfiledReloadInstance.State>> info) {
	//?} else {
	/*private void nick22985lib$stages(List<ProfiledReloadInstance.State> states, CallbackInfo info) {
	*///?}
		for (ProfiledReloadInstance.State state : states) {
			ProfiledStateAccessor access = (ProfiledStateAccessor) (Object) state;
			LibRuntime.INSTANCE.reloads().stage(access.nick22985lib$name(), access.nick22985lib$preparationNanos().get(), access.nick22985lib$reloadNanos().get());
		}
	}
}
