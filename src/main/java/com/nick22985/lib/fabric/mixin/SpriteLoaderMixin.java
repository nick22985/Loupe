package com.nick22985.lib.fabric.mixin;

//? if >=1.19.3 {
import com.nick22985.lib.fabric.util.McAtlasUtil;
import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderMixin {
	@Shadow
	@Final
	private Identifier location;

	@Inject(method = "stitch", at = @At("RETURN"))
	private void nick22985lib$atlas(List<SpriteContents> sprites, int mipLevel, Executor executor, CallbackInfoReturnable<SpriteLoader.Preparations> info) {
		McAtlasUtil.record(this.location, info.getReturnValue(), mipLevel, sprites);
	}
}
//?}
