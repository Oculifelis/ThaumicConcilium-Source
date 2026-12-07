package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.TCCrimson;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;

/**
 * The faint red glow on a cult member the Crimson Bulwark has empowered, for as long as its Strength lasts
 * ({@link TCCrimson#EMPOWERED_UNTIL}), fading out over the last {@link #FADE_TICKS} ticks. Two passes, each easy to
 * tune: the mob's own skin washed red and lit from within ({@link #TINT}, {@link #TINT_ALPHA}), and a slow red swirl
 * just outside its body ({@link #SWIRL}, {@link #SWIRL_SCALE}). Not the Glowing outline. Added to every living
 * renderer, so it shows on any cult member however it is drawn.
 */
public class EmpoweredGlowLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
    /** 0 to 1: how strong the glow is this frame (null when not empowered). */
    public static final ContextKey<Float> GLOW = new ContextKey<>(ThaumaturgicConcilium.id("empowered_glow"));
    /** Ticks the glow takes to fade as the Strength runs out. */
    public static final int FADE_TICKS = 30;
    /** Colour the skin is washed with. */
    public static final int TINT = 0xFF3018;
    /** How much of that wash shows, 0 to 1. */
    public static final float TINT_ALPHA = 0.30F;
    /** Colour of the swirl at full strength (added light, so darker is fainter). */
    public static final int SWIRL = 0x7A1410;
    /** How far the swirl sits outside the body. */
    public static final float SWIRL_SCALE = 1.05F;
    private static final Identifier SWIRL_TEXTURE = Identifier.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");

    private final LivingEntityRenderer<?, S, M> renderer;

    public EmpoweredGlowLayer(LivingEntityRenderer<?, S, M> renderer) {
        super(renderer);
        this.renderer = renderer;
    }

    /** Render-state modifier: how strong the glow is for this mob now, from its synced empowered-until time. */
    public static void extract(LivingEntity entity, LivingEntityRenderState state) {
        state.setRenderData(GLOW, strength(entity));
    }

    /** 0 to 1 while empowered (fading over the last {@link #FADE_TICKS} ticks), else null. */
    public static Float strength(LivingEntity entity) {
        if (!entity.hasData(TCCrimson.EMPOWERED_UNTIL)) {
            return null;
        }
        long left = entity.getData(TCCrimson.EMPOWERED_UNTIL) - entity.level().getGameTime();
        return left <= 0 ? null : Math.min(1.0F, left / (float) FADE_TICKS);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        Float glow = state.getRenderData(GLOW);
        if (glow == null || glow <= 0.0F || state.isInvisible) {
            return;
        }
        M model = getParentModel();
        int alpha = Math.round(TINT_ALPHA * glow * 255.0F);
        collector.order(4).submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(renderer.getTextureLocation(state)),
                0xF000F0, OverlayTexture.NO_OVERLAY, alpha << 24 | TINT, null, state.outlineColor, null);
        float t = state.ageInTicks;
        float centre = 1.501F - state.boundingBoxHeight / 2.0F;
        pose.pushPose();
        pose.translate(0.0F, centre, 0.0F);
        pose.scale(SWIRL_SCALE, SWIRL_SCALE, SWIRL_SCALE);
        pose.translate(0.0F, -centre, 0.0F);
        collector.order(4).submitModel(model, state, pose, RenderTypes.energySwirl(SWIRL_TEXTURE, t * 0.006F % 1.0F, t * 0.004F % 1.0F),
                0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | scale(SWIRL, glow), null, state.outlineColor, null);
        pose.popPose();
    }

    private static int scale(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 0xFF) * k);
        int g = Math.round((rgb >> 8 & 0xFF) * k);
        int b = Math.round((rgb & 0xFF) * k);
        return r << 16 | g << 8 | b;
    }
}
