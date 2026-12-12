package com.thaumaturgicconcilium.compat.bases.link.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.compat.bases.link.DopeSquidEntity;
import net.minecraft.client.model.SquidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** TC4 Concilium {@code DopeSquidRenderer}: the vanilla squid model with the original's CC0 dope_squid skin. */
public class DopeSquidRenderer extends MobRenderer<DopeSquidEntity, SquidModel<DopeSquidEntity>> {
    private static final ResourceLocation TEXTURE = ThaumaturgicConcilium.id("textures/entity/dope_squid.png");

    public DopeSquidRenderer(EntityRendererProvider.Context context) {
        super(context, new SquidModel<>(context.bakeLayer(ModelLayers.SQUID)), 0.7F);
    }

    /** The squid model reads its tentacle angle from this value. */
    @Override
    protected float getBob(DopeSquidEntity entity, float partialTicks) {
        return Mth.lerp(partialTicks, entity.oldTentacleAngle, entity.tentacleAngle);
    }

    @Override
    protected void setupRotations(DopeSquidEntity entity, PoseStack poseStack, float bob, float bodyRot, float partialTicks, float scale) {
        float xRot = Mth.lerp(partialTicks, entity.xBodyRotO, entity.xBodyRot);
        float zRot = Mth.lerp(partialTicks, entity.zBodyRotO, entity.zBodyRot);
        poseStack.translate(0.0F, 0.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(xRot));
        poseStack.mulPose(Axis.YP.rotationDegrees(zRot));
        poseStack.translate(0.0F, -1.2F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(DopeSquidEntity entity) {
        return TEXTURE;
    }
}
