package com.nick22985.lib.fabric.mixin;

//? if <1.19.3 {
/*import java.util.List;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/^*
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 ^/
@Mixin(TextureAtlas.Preparations.class)
public interface AtlasPreparationsAccessor {
	@Accessor("width")
	int nick22985lib$width();

	@Accessor("height")
	int nick22985lib$height();

	@Accessor("mipLevel")
	int nick22985lib$mipLevel();

	@Accessor("regions")
	List<TextureAtlasSprite> nick22985lib$regions();
}
*///?}
