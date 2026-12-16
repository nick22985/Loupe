package com.nick22985.lib.fabric.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.nick22985.lib.fabric.FabricGameInfo;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.ui.ImageHandle;
import com.nick22985.lib.ui.PixelImage;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class McPixelTexture implements ImageHandle {
	private static final AtomicInteger NEXT = new AtomicInteger();
	private final Identifier id;
	private final NativeImage pixels;
	//? if >=26.4 {
	/*private final TextureResources texture;
	*///?} else
	private final DynamicTexture texture;
	private int revision = -1;
	private boolean closed;

	public McPixelTexture(int width, int height) {
		String name = "image/" + NEXT.getAndIncrement();
		this.id = McIdUtil.of(FabricGameInfo.MOD_ID, name);
		this.pixels = new NativeImage(width, height, false);
		//? if >=26.4 {
		/*GpuDevice device = RenderSystem.getDevice();
		GpuTexture gpu = device.createTexture(() -> name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
		this.texture = new TextureResources(gpu, device.createTextureView(gpu), RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
		Minecraft.getInstance().getTextureManager().registerProvider(this.id, new ExternalTextureProvider(this.texture));
		*///?} else if >=1.21.5 {
		this.texture = new DynamicTexture(() -> name, this.pixels);
		Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
		//?} else {
		/*this.texture = new DynamicTexture(this.pixels);
		Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
		*///?}
	}

	public Identifier id() {
		return this.id;
	}

	public void sync(PixelImage image) {
		if (this.closed || image.revision() == this.revision) {
			return;
		}
		this.revision = image.revision();
		for (int y = 0; y < image.height(); y++) {
			for (int x = 0; x < image.width(); x++) {
				int argb = image.pixel(x, y);
				//? if >=1.21.2 {
				this.pixels.setPixel(x, y, argb);
				//?} else
				//this.pixels.setPixelRGBA(x, y, argb & 0xFF00FF00 | argb >> 16 & 0xFF | (argb & 0xFF) << 16);
			}
		}
		//? if >=26.4 {
		/*this.pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.texture.texture());
		*///?} else
		this.texture.upload();
	}

	@Override
	public void close() {
		if (!this.closed) {
			this.closed = true;
			Minecraft.getInstance().getTextureManager().release(this.id);
			//? if >=26.4 {
			/*this.texture.close();
			this.pixels.close();
			*///?}
		}
	}
}
