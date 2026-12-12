package com.thaumaturgicconcilium.compat.horizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.compat.horizons.RedPoweredMindBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** TC4 Concilium {@code RedPoweredMindTileRenderer}: the brain without its cord, turning toward the nearest player. */
public final class RedPoweredMindBlockRenderer implements BlockEntityRenderer<RedPoweredMindBlockEntity> {
    private final RedPoweredMindModel model;

    public RedPoweredMindBlockRenderer(BlockEntityRendererProvider.Context context) {
        model = new RedPoweredMindModel(context.bakeLayer(HorizonsClient.RED_POWERED_MIND));
    }

    @Override
    public void render(RedPoweredMindBlockEntity be, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        float time = be.getLevel() == null ? 0.0F : be.getLevel().getGameTime() + partialTicks;
        float yaw = be.rotb + RedPoweredMindBlockEntity.wrap(be.rota - be.rotb) * partialTicks;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        model.render(poseStack, buffers, light, time, yaw, false);
        poseStack.popPose();
    }
}
