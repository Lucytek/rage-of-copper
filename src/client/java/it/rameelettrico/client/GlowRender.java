package it.rameelettrico.client;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import it.rameelettrico.RameElettrico;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Luce additiva per gli effetti: come il fulmine vanilla, ma <b>senza scrivere la profondità</b>
 * (così i bagliori non nascondono le armi e le entità dietro) e visibile da entrambi i lati.
 */
public final class GlowRender {
	public static final RenderPipeline PIPELINE = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
			.withLocation(RameElettrico.id("pipeline/glow"))
			.withVertexShader("core/rendertype_lightning")
			.withFragmentShader("core/rendertype_lightning")
			.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
			.withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
			.withCull(false)
			.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.build());

	public static final RenderType GLOW = RenderType.create("rame_elettrico_glow", RenderSetup.builder(PIPELINE).sortOnUpload().createRenderSetup());

	private GlowRender() {}
}
