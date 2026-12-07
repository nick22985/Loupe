package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McPackUtil;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadInstance;
//? if >=1.18 {
import net.minecraft.server.packs.resources.ReloadableResourceManager;
//?} else {
/*import net.minecraft.server.packs.resources.SimpleReloadableResourceManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.injection.Redirect;
*///?}
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.18 {
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?}
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
//? if >=1.18 {
@Mixin(ReloadableResourceManager.class)
//?} else {
/*@Mixin(SimpleReloadableResourceManager.class)
*///?}
public abstract class ResourceReloadMixin {
	@Shadow
	@Final
	private PackType type;

	@Unique
	private int nick22985lib$generation;

	@Inject(method = "createReload", at = @At("HEAD"))
	private void nick22985lib$start(Executor background, Executor main, CompletableFuture<Unit> waiting, List<PackResources> packs, CallbackInfoReturnable<ReloadInstance> info) {
		if (this.type == PackType.CLIENT_RESOURCES) {
			this.nick22985lib$generation = LibRuntime.INSTANCE.reloads().start(McPackUtil.ids(packs));
		}
	}

	@Inject(method = "createReload", at = @At("RETURN"))
	private void nick22985lib$watch(Executor background, Executor main, CompletableFuture<Unit> waiting, List<PackResources> packs, CallbackInfoReturnable<ReloadInstance> info) {
		if (this.type == PackType.CLIENT_RESOURCES) {
			LibRuntime.INSTANCE.reloads().watch(this.nick22985lib$generation, info.getReturnValue().done());
		}
	}

	//? if >=1.18 {
	@ModifyArg(method = "createReload", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/SimpleReloadInstance;create(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Z)Lnet/minecraft/server/packs/resources/ReloadInstance;"), index = 5)
	private boolean nick22985lib$profile(boolean profiled) {
		return profiled || this.type == PackType.CLIENT_RESOURCES;
	}
	//?} else {
	/*@Redirect(method = "createReload", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;isDebugEnabled()Z", remap = false))
	private boolean nick22985lib$profile(Logger logger) {
		return logger.isDebugEnabled() || this.type == PackType.CLIENT_RESOURCES;
	}
	*///?}
}
