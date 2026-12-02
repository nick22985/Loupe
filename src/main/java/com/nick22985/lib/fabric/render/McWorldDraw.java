package com.nick22985.lib.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nick22985.lib.fabric.util.McCameraUtil;
import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.render.Billboard;
import com.nick22985.lib.render.LineBatch;
import com.nick22985.lib.render.Mesh;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else
//import net.minecraft.client.renderer.MultiBufferSource;
//? if <1.21.5 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
*///?}
//? if >=1.21 && <1.21.5 {
/*import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
*///?}
//? if >=1.21.2 && <1.21.5 {
/*import net.minecraft.client.renderer.CoreShaders;
*///?} else if <1.21.2
//import net.minecraft.client.renderer.GameRenderer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class McWorldDraw {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final float TEXT_SCALE = 0.025F;
	//? if >=1.21.5
	private final McLineTypes types = new McLineTypes();

	//? if >=26.1 {
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, List<McLayerMesh> meshes) {
		Camera camera = McCameraUtil.main();
		Vec3 cam = McCameraUtil.position(camera);
		for (McLayerMesh layer : meshes) {
			Mesh mesh = layer.mesh();
			double ox = mesh.originX() - cam.x;
			double oy = mesh.originY() - cam.y;
			double oz = mesh.originZ() - cam.z;
			double range = this.range(layer);
			for (LineBatch batch : mesh.lines()) {
				collector.submitCustomGeometry(poseStack, this.types.get(batch.width(), layer.depthTest()), (pose, consumer) -> this.emit(consumer, pose, batch, ox, oy, oz, range));
			}
			Font.DisplayMode mode = layer.depthTest() ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH;
			for (Billboard billboard : mesh.billboards()) {
				FormattedCharSequence text = this.begin(poseStack, camera, cam, billboard, range);
				if (text != null) {
					collector.submitText(poseStack, -Minecraft.getInstance().font.width(text) / 2F, 0, text, false, mode, FULL_BRIGHT, billboard.foreground(), billboard.background(), 0);
					poseStack.popPose();
				}
			}
		}
	}
	//?} else {
	/*public void render(PoseStack poseStack, List<McLayerMesh> meshes) {
		//? if <1.20.5 {
		/^PoseStack view = RenderSystem.getModelViewStack();
		view.pushPose();
		view.setIdentity();
		RenderSystem.applyModelViewMatrix();
		try {
			this.layers(poseStack, meshes);
		} finally {
			view.popPose();
			RenderSystem.applyModelViewMatrix();
		}
		^///?} else
		//this.layers(poseStack, meshes);
	}

	private void layers(PoseStack poseStack, List<McLayerMesh> meshes) {
		Camera camera = McCameraUtil.main();
		Vec3 cam = McCameraUtil.position(camera);
		MultiBufferSource.BufferSource source = Minecraft.getInstance().renderBuffers().bufferSource();
		PoseStack.Pose pose = poseStack.last();
		for (McLayerMesh layer : meshes) {
			Mesh mesh = layer.mesh();
			double ox = mesh.originX() - cam.x;
			double oy = mesh.originY() - cam.y;
			double oz = mesh.originZ() - cam.z;
			double range = this.range(layer);
			if (!mesh.lines().isEmpty()) {
				this.lines(source, pose, layer, ox, oy, oz, range);
			}
			Font font = Minecraft.getInstance().font;
			for (Billboard billboard : mesh.billboards()) {
				FormattedCharSequence text = this.begin(poseStack, camera, cam, billboard, range);
				if (text != null) {
					this.text(font, text, poseStack, source, billboard, layer.depthTest());
					poseStack.popPose();
				}
			}
			source.endBatch();
		}
	}

	*///?}

	//? if >=1.19.4 && <26.1 {
	/*private void text(Font font, FormattedCharSequence text, PoseStack poseStack, MultiBufferSource source, Billboard billboard, boolean depth) {
		font.drawInBatch(text, -font.width(text) / 2F, 0, billboard.foreground(), false, poseStack.last().pose(), source, depth ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH, billboard.background(), FULL_BRIGHT);
	}
	*///?} else if <1.19.4 {
	/*private void text(Font font, FormattedCharSequence text, PoseStack poseStack, MultiBufferSource source, Billboard billboard, boolean depth) {
		font.drawInBatch(text, -font.width(text) / 2F, 0, billboard.foreground(), false, poseStack.last().pose(), source, !depth, billboard.background(), FULL_BRIGHT);
	}
	*///?}

	//? if >=1.21.5 && <26.1 {
	/*private void lines(MultiBufferSource source, PoseStack.Pose pose, McLayerMesh layer, double ox, double oy, double oz, double range) {
		for (LineBatch batch : layer.mesh().lines()) {
			this.emit(source.getBuffer(this.types.get(batch.width(), layer.depthTest())), pose, batch, ox, oy, oz, range);
		}
	}
	*///?} else if <1.21.5 {
	/*private void lines(MultiBufferSource source, PoseStack.Pose pose, McLayerMesh layer, double ox, double oy, double oz, double range) {
		this.shader();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.depthMask(false);
		if (layer.depthTest()) {
			RenderSystem.enableDepthTest();
		} else {
			RenderSystem.disableDepthTest();
		}
		for (LineBatch batch : layer.mesh().lines()) {
			RenderSystem.lineWidth(batch.width());
			this.draw(pose, batch, ox, oy, oz, range);
		}
		RenderSystem.lineWidth(1);
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
	}
	*///?}

	//? if >=1.21.2 && <1.21.5 {
	/*private void shader() {
		RenderSystem.setShader(CoreShaders.RENDERTYPE_LINES);
	}
	*///?} else if <1.21.2 {
	/*private void shader() {
		RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
	}
	*///?}

	//? if >=1.21 && <1.21.5 {
	/*private void draw(PoseStack.Pose pose, LineBatch batch, double ox, double oy, double oz, double range) {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
		this.emit(builder, pose, batch, ox, oy, oz, range);
		MeshData data = builder.build();
		if (data != null) {
			BufferUploader.drawWithShader(data);
		}
	}
	*///?} else if <1.21 {
	/*private void draw(PoseStack.Pose pose, LineBatch batch, double ox, double oy, double oz, double range) {
		Tesselator tesselator = Tesselator.getInstance();
		BufferBuilder builder = tesselator.getBuilder();
		builder.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
		this.emit(builder, pose, batch, ox, oy, oz, range);
		tesselator.end();
	}
	*///?}

	private double range(McLayerMesh layer) {
		return layer.maxDistance() > 0 ? layer.maxDistance() * layer.maxDistance() : Double.MAX_VALUE;
	}

	private FormattedCharSequence begin(PoseStack poseStack, Camera camera, Vec3 cam, Billboard billboard, double range) {
		double dx = billboard.position().x() - cam.x;
		double dy = billboard.position().y() - cam.y;
		double dz = billboard.position().z() - cam.z;
		if (dx * dx + dy * dy + dz * dz > range) {
			return null;
		}
		poseStack.pushPose();
		poseStack.translate(dx, dy, dz);
		//? if >=26.3 {
		poseStack.rotate(camera.rotation());
		//?} else
		//poseStack.mulPose(camera.rotation());
		float scale = TEXT_SCALE * billboard.scale();
		//? if >=1.21 {
		poseStack.scale(scale, -scale, scale);
		//?} else
		//poseStack.scale(-scale, -scale, scale);
		return McTextUtil.sequence(billboard.text());
	}

	private void emit(VertexConsumer consumer, PoseStack.Pose pose, LineBatch batch, double ox, double oy, double oz, double range) {
		float[] coords = batch.coords();
		int[] colors = batch.colors();
		for (int i = 0; i < batch.count(); i++) {
			int c = i * 6;
			float ax = (float) (coords[c] + ox);
			float ay = (float) (coords[c + 1] + oy);
			float az = (float) (coords[c + 2] + oz);
			float bx = (float) (coords[c + 3] + ox);
			float by = (float) (coords[c + 4] + oy);
			float bz = (float) (coords[c + 5] + oz);
			if (range != Double.MAX_VALUE) {
				double mx = (ax + bx) / 2D;
				double my = (ay + by) / 2D;
				double mz = (az + bz) / 2D;
				if (mx * mx + my * my + mz * mz > range) {
					continue;
				}
			}
			float nx = bx - ax;
			float ny = by - ay;
			float nz = bz - az;
			float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			if (length > 0) {
				nx /= length;
				ny /= length;
				nz /= length;
			}
			this.vertex(consumer, pose, ax, ay, az, colors[i], nx, ny, nz, batch.width());
			this.vertex(consumer, pose, bx, by, bz, colors[i], nx, ny, nz, batch.width());
		}
	}

	private void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int argb, float nx, float ny, float nz, float width) {
		//? if >=1.21.11 {
		consumer.addVertex(pose, x, y, z).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(width);
		//?} else if >=1.21 {
		/*consumer.addVertex(pose, x, y, z).setColor(argb).setNormal(pose, nx, ny, nz);
		*///?} else if >=1.20.5 {
		/*consumer.vertex(pose, x, y, z).color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24).normal(pose, nx, ny, nz).endVertex();
		*///?} else {
		/*consumer.vertex(pose.pose(), x, y, z).color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24).normal(pose.normal(), nx, ny, nz).endVertex();
		*///?}
	}
}
