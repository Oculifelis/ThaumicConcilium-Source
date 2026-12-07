package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.List;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * Render types for {@link VeilFlame}: full bright, double sided, no depth write. BLEND lays the strands over the scene
 * as painted, GLOW adds the core and the bright tongues on top.
 */
public final class VeilRender {
    public static final Identifier FLAME = ThaumaturgicConcilium.id("textures/entity/crimson_veil_flame.png");
    /** The same flame turned red (tools/art_bulwark_flame.py), for the Bulwark's empowering cast. */
    public static final Identifier RED_FLAME = ThaumaturgicConcilium.id("textures/entity/crimson_bulwark_flame.png");

    public static final RenderPipeline GLOW_PIPE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(ThaumaturgicConcilium.id("pipeline/veil_glow"))
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    public static final RenderPipeline BLEND_PIPE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(ThaumaturgicConcilium.id("pipeline/veil_blend"))
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("ALPHA_CUTOUT", 0.02F)
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    public static final RenderType GLOW = RenderType.create("thaumaturgicconcilium_veil_glow",
            RenderSetup.builder(GLOW_PIPE).withTexture("Sampler0", FLAME).sortOnUpload().createRenderSetup());
    public static final RenderType BLEND = RenderType.create("thaumaturgicconcilium_veil_blend",
            RenderSetup.builder(BLEND_PIPE).withTexture("Sampler0", FLAME).sortOnUpload().createRenderSetup());
    public static final RenderType RED_GLOW = RenderType.create("thaumaturgicconcilium_veil_red_glow",
            RenderSetup.builder(GLOW_PIPE).withTexture("Sampler0", RED_FLAME).sortOnUpload().createRenderSetup());
    public static final RenderType RED_BLEND = RenderType.create("thaumaturgicconcilium_veil_red_blend",
            RenderSetup.builder(BLEND_PIPE).withTexture("Sampler0", RED_FLAME).sortOnUpload().createRenderSetup());

    private VeilRender() {
    }

    static void pipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(GLOW_PIPE);
        event.registerPipeline(BLEND_PIPE);
    }

    /** Submits built flame quads: the blended strands, then the additive pass. */
    static void submit(PoseStack pose, SubmitNodeCollector collector, List<VeilFlame.Quad> quads) {
        submit(pose, collector, quads, BLEND, GLOW);
    }

    /** The same two passes with other render types (the red flame). */
    static void submit(PoseStack pose, SubmitNodeCollector collector, List<VeilFlame.Quad> quads, RenderType blend, RenderType glow) {
        if (quads.isEmpty()) {
            return;
        }
        collector.submitCustomGeometry(pose, blend, (p, b) -> VeilFlame.emit(p, b, quads, false));
        collector.submitCustomGeometry(pose, glow, (p, b) -> VeilFlame.emit(p, b, quads, true));
    }
}
