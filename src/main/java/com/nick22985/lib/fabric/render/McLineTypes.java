package com.nick22985.lib.fabric.render;

//? if >=1.21.5 {
import com.nick22985.lib.fabric.util.McIdUtil;
import java.util.HashMap;
import java.util.Map;
//?}
//? if >=26.4 {
/*import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
*///?} else if >=26.3 {
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
//?} else if >=26.1 {
/*import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
*///?} else if >=1.21.5 {
/*import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if >=26.1 {
import java.util.Optional;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else if >=1.21.11 {
/*import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
*///?} else if >=1.21.5 {
/*import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
*///?}

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class McLineTypes {
	//? if >=1.21.5 {
	private final Map<String, RenderType> types = new HashMap<>();

	public RenderType get(float width, boolean depth) {
		//? if >=1.21.11 {
		String key = depth ? "depth" : "no_depth";
		//?} else
		//String key = (depth ? "depth_" : "no_depth_") + width;
		return this.types.computeIfAbsent(key, k -> this.create(k, width, depth));
	}

	private RenderType create(String key, float width, boolean depth) {
		String name = "nick22985lib_lines_" + key.replace('.', '_');
		//? if >=26.4 {
		/*if (depth) {
			return RenderTypes.linesTranslucent();
		}
		LineRenderPipelineVariant variant = new LineRenderPipelineVariant(name, new ColorTargetState(BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.ALWAYS_PASS, false), false);
		return RenderType.create(name, RenderSetup.builder(stage -> RenderPipelines.lines(new RenderPipelines.LinesParameters(variant, stage))).createRenderSetup());
		*///?} else if >=26.1 {
		if (depth) {
			return RenderTypes.linesTranslucent();
		}
		RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
			.withLocation(McIdUtil.of("nick22985lib", "pipeline/" + name))
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withDepthStencilState(Optional.empty())
			.withCull(false)
			.build();
		return RenderType.create(name, RenderSetup.builder(pipeline).createRenderSetup());
		//?} else {
		/*RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
			.withLocation(McIdUtil.of("nick22985lib", "pipeline/" + name))
			.withBlend(BlendFunction.TRANSLUCENT)
			.withDepthWrite(false)
			.withDepthTestFunction(depth ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST)
			.withCull(false)
			.build();
		*///?}
		//? if >=1.21.11 && <26.1 {
		/*return RenderType.create(name, RenderSetup.builder(pipeline).createRenderSetup());
		*///?} else if <1.21.11 {
		/*return RenderType.create(name, 1536, pipeline, RenderType.CompositeState.builder()
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(width)))
			.createCompositeState(false));
		*///?}
	}
	//?}
}
