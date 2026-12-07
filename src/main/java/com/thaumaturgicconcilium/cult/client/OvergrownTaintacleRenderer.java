package com.thaumaturgicconcilium.cult.client;

import com.thaumaturgicconcilium.cult.CultContent;
import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.entity.TaintacleRenderState;
import com.leclowndu93150.thaumaturge.client.model.entity.TaintacleModel;
import com.leclowndu93150.thaumaturge.content.entity.AbstractTaintacle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Thaumaturge's taintacle model and animation (its renderer is final, so this follows it) in the overgrown skin. */
public class OvergrownTaintacleRenderer extends MobRenderer<AbstractTaintacle, TaintacleRenderState, TaintacleModel> {
    private static final Identifier TEXTURE = CultContent.id("textures/entity/overgrown_taintacle.png");

    public OvergrownTaintacleRenderer(EntityRendererProvider.Context context) {
        super(context, new TaintacleModel(context.bakeLayer(TTModelLayers.TAINTACLE)), 1.0F);
    }

    @Override
    public Identifier getTextureLocation(TaintacleRenderState state) {
        return TEXTURE;
    }

    @Override
    public TaintacleRenderState createRenderState() {
        return new TaintacleRenderState();
    }

    @Override
    public void extractRenderState(AbstractTaintacle entity, TaintacleRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.flail = entity.flailIntensity;
        state.hurt = Math.max(0.0F, entity.hurtTime - partialTick);
        state.enrage = entity.enrage();
        state.strikeTime = Math.max(0.0F, entity.strikeTicks() - partialTick);
        state.emergence = Mth.clamp(state.ageInTicks / (state.boundingBoxHeight * 10.0F), 0.0F, 1.0F);
    }

    @Override
    protected void scale(TaintacleRenderState state, PoseStack poseStack) {
        float s = state.boundingBoxHeight / 3.0F;
        poseStack.scale(s, s, s);
    }
}
