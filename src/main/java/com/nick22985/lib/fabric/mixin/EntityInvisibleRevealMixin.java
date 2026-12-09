package com.nick22985.lib.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
@Mixin(Entity.class)
public abstract class EntityInvisibleRevealMixin {
	@ModifyReturnValue(method = "isInvisibleTo", at = @At("RETURN"))
	private boolean nick22985lib$reveal(boolean invisible, @Local(argsOnly = true) Player player) {
		return invisible && !(player instanceof LocalPlayer && LibRuntime.INSTANCE.view().revealsEntities());
	}
}
