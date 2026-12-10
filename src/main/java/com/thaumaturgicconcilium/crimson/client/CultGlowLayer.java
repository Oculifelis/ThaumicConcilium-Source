package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** A full-bright glow sheet drawn over a cult biped with the same UVs, like a spider's eyes. */
public final class CultGlowLayer<T extends Mob> extends RenderLayer<T, HumanoidModel<T>> {
    private final Function<T, ResourceLocation> glow;

    public CultGlowLayer(RenderLayerParent<T, HumanoidModel<T>> parent, ResourceLocation glow) {
        this(parent, e -> glow);
    }

    /** @param glow the sheet for this frame, or null to draw none */
    public CultGlowLayer(RenderLayerParent<T, HumanoidModel<T>> parent, Function<T, ResourceLocation> glow) {
        super(parent);
        this.glow = glow;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation sheet = glow.apply(entity);
        if (!entity.isInvisible() && sheet != null) {
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(sheet)), 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
