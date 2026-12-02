package com.nick22985.lib.fabric.render;

import com.nick22985.lib.log.Log;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.RegistryEntry;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else if >=1.21.9 {
/*import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
*///?} else
//import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class McWorldRender {
	private final Supplier<Kernel> kernel;
	private final Log log;
	private final Map<String, McLayerMesh> cache = new HashMap<>();
	private final McWorldDraw draw = new McWorldDraw();
	private boolean failed;

	public McWorldRender(Supplier<Kernel> kernel, Log log) {
		this.kernel = kernel;
		this.log = log;
	}

	public void register() {
		//? if >=26.1 {
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> this.submit(context.poseStack(), context.submitNodeCollector()));
		//?} else if >=1.21.9 {
		/*WorldRenderEvents.END_MAIN.register(context -> this.render(context.matrices()));
		*///?} else
		//WorldRenderEvents.LAST.register(context -> this.render(context.matrixStack()));
	}

	//? if >=26.1 {
	private void submit(PoseStack poseStack, SubmitNodeCollector collector) {
		List<McLayerMesh> meshes = this.meshes();
		if (meshes.isEmpty()) {
			return;
		}
		try {
			this.draw.submit(poseStack == null ? new PoseStack() : poseStack, collector, meshes);
		} catch (RuntimeException e) {
			this.fail(e);
		}
	}
	//?} else {
	/*private void render(PoseStack poseStack) {
		List<McLayerMesh> meshes = this.meshes();
		if (meshes.isEmpty()) {
			return;
		}
		try {
			this.draw.render(poseStack == null ? new PoseStack() : poseStack, meshes);
		} catch (RuntimeException e) {
			this.fail(e);
		}
	}
	*///?}

	private void fail(RuntimeException e) {
		if (!this.failed) {
			this.failed = true;
			this.log.error("World layer drawing failed", e);
		}
	}

	private List<McLayerMesh> meshes() {
		Kernel kernel = this.kernel.get();
		if (kernel == null || Minecraft.getInstance().level == null) {
			return List.of();
		}
		List<RegistryEntry<WorldLayer>> entries = kernel.registries().get(WorldLayer.REGISTRY).entries();
		if (entries.isEmpty()) {
			return List.of();
		}
		List<McLayerMesh> out = new ArrayList<>(entries.size());
		for (RegistryEntry<WorldLayer> entry : entries) {
			WorldLayer layer = entry.value();
			try {
				if (!kernel.isEnabled(entry.owner()) || !layer.visible()) {
					continue;
				}
				McLayerMesh mesh = this.mesh(entry.id(), layer);
				if (!mesh.mesh().empty()) {
					out.add(mesh);
				}
			} catch (RuntimeException e) {
				this.log.error("World layer " + entry.id() + " failed", e);
			}
		}
		return out;
	}

	private McLayerMesh mesh(String id, WorldLayer layer) {
		long revision = layer.revision();
		McLayerMesh cached = this.cache.get(id);
		if (cached == null || cached.revision() != revision) {
			MeshBuilder builder = new MeshBuilder();
			layer.build(builder);
			cached = new McLayerMesh(revision, builder.build(), layer.depthTest(), layer.maxDistance());
		} else {
			cached = cached.with(layer.depthTest(), layer.maxDistance());
		}
		this.cache.put(id, cached);
		return cached;
	}
}
