package com.nick22985.lib.fabric.mixin;

//? if <1.19.3 {
/*import com.nick22985.lib.fabric.util.McAtlasUtil;
import java.util.stream.Stream;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 ^/
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasStitchMixin {
	@Shadow
	@Final
	private Identifier location;

	@Inject(method = "prepareToStitch", at = @At("RETURN"))
	private void nick22985lib$atlas(ResourceManager manager, Stream<Identifier> sprites, ProfilerFiller profiler, int mipLevel, CallbackInfoReturnable<TextureAtlas.Preparations> info) {
		McAtlasUtil.record(this.location, info.getReturnValue(), mipLevel);
	}
}
*///?}
