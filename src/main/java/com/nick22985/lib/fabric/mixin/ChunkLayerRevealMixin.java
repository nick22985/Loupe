package com.nick22985.lib.fabric.mixin;

//? if <26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.6 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//?} else
//import net.minecraft.client.renderer.RenderType;

/^*
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 ^/
@Mixin(ItemBlockRenderTypes.class)
public abstract class ChunkLayerRevealMixin {
	@ModifyReturnValue(method = "getChunkRenderType", at = @At("RETURN"))
	//? if >=1.21.6 {
	private static ChunkSectionLayer nick22985lib$reveal(ChunkSectionLayer layer, @Local(argsOnly = true) BlockState state) {
		return LibRuntime.INSTANCE.view().reveals(state.getBlock()) ? ChunkSectionLayer.TRANSLUCENT : layer;
	}
	//?} else {
	/^private static RenderType nick22985lib$reveal(RenderType layer, @Local(argsOnly = true) BlockState state) {
		return LibRuntime.INSTANCE.view().reveals(state.getBlock()) ? RenderType.translucent() : layer;
	}
	^///?}
}
*///?}
