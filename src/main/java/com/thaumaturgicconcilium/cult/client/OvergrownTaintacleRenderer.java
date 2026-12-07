package com.thaumaturgicconcilium.cult.client;

import com.thaumaturgicconcilium.cult.CultContent;
import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.entity.TaintacleModel;
import com.leclowndu93150.thaumaturge.content.entity.AbstractTaintacle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Thaumaturge's taintacle model and animation (its renderer is final, so this follows it) in the overgrown skin. */
public class OvergrownTaintacleRenderer extends MobRenderer<AbstractTaintacle, TaintacleModel> {
    private static final ResourceLocation TEXTURE = CultContent.id("textures/entity/overgrown_taintacle.png");

    public OvergrownTaintacleRenderer(EntityRendererProvider.Context context) {
        super(context, new TaintacleModel(context.bakeLayer(TTModelLayers.TAINTACLE)), 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractTaintacle entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(AbstractTaintacle entity, PoseStack poseStack, float partialTick) {
        float s = entity.getBbHeight() / 3.0F;
        poseStack.scale(s, s, s);
    }
}
