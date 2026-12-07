package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Render types for {@link VeilFlame}: full bright, double sided, no depth write. BLEND lays the strands over the scene
 * as painted, GLOW adds the core and the bright tongues on top.
 */
public final class VeilRender {
    public static final ResourceLocation FLAME = ThaumaturgicConcilium.id("textures/entity/crimson_veil_flame.png");

    /** The same flame turned red (tools/art_bulwark_flame.py), for the Bulwark's empowering cast. */
    public static final ResourceLocation RED_FLAME = ThaumaturgicConcilium.id("textures/entity/crimson_bulwark_flame.png");

    public static final RenderType GLOW = glow("thaumaturgicconcilium_veil_glow", FLAME);
    public static final RenderType BLEND = blend("thaumaturgicconcilium_veil_blend", FLAME);
    public static final RenderType RED_GLOW = glow("thaumaturgicconcilium_veil_red_glow", RED_FLAME);
    public static final RenderType RED_BLEND = blend("thaumaturgicconcilium_veil_red_blend", RED_FLAME);

    private static RenderType glow(String name, ResourceLocation texture) {
        return RenderType.create(name, DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, true, RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                        .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .createCompositeState(false));
    }

    private static RenderType blend(String name, ResourceLocation texture) {
        return RenderType.create(name, DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, true, RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .createCompositeState(false));
    }

    private VeilRender() {
    }

    /** Draws built flame quads: the blended strands, then the additive pass. */
    static void draw(PoseStack pose, MultiBufferSource buffers, List<VeilFlame.Quad> quads) {
        draw(pose, buffers, quads, BLEND, GLOW);
    }

    /** The same two passes with other render types (the red flame). */
    static void draw(PoseStack pose, MultiBufferSource buffers, List<VeilFlame.Quad> quads, RenderType blend, RenderType glow) {
        if (quads.isEmpty()) {
            return;
        }
        VeilFlame.emit(pose.last(), buffers.getBuffer(blend), quads, false);
        VeilFlame.emit(pose.last(), buffers.getBuffer(glow), quads, true);
    }
}
