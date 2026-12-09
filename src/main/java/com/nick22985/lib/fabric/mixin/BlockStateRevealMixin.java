package com.nick22985.lib.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateRevealMixin {
	@Shadow
	public abstract Block getBlock();

	@ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
	private RenderShape nick22985lib$reveal(RenderShape shape) {
		return shape == RenderShape.INVISIBLE && LibRuntime.INSTANCE.view().reveals(this.getBlock()) ? RenderShape.MODEL : shape;
	}

	@ModifyReturnValue(method = "skipRendering", at = @At("RETURN"))
	private boolean nick22985lib$joinRevealed(boolean skip, @Local(argsOnly = true) BlockState neighbour) {
		return skip || neighbour.getBlock() == this.getBlock() && LibRuntime.INSTANCE.view().reveals(this.getBlock());
	}
}
