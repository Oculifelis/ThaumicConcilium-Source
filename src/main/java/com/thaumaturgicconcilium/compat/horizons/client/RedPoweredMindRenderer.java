package com.thaumaturgicconcilium.compat.horizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.compat.horizons.RedPoweredMindEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** TC4 Concilium {@code RedPoweredMindRender}: the brain with its cord hanging below, facing a fixed way. */
public final class RedPoweredMindRenderer extends EntityRenderer<RedPoweredMindEntity> {
    private final RedPoweredMindModel model;

    public RedPoweredMindRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new RedPoweredMindModel(context.bakeLayer(HorizonsClient.RED_POWERED_MIND));
    }

    @Override
    public void render(RedPoweredMindEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {
        model.render(poseStack, buffers, light, entity.tickCount + partialTicks, 0.0F, true);
        super.render(entity, yaw, partialTicks, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RedPoweredMindEntity entity) {
        return RedPoweredMindModel.TEXTURE;
    }
}
