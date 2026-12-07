package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.crimson.TCCrimson;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * The faint red glow on a cult member the Crimson Bulwark has empowered, for as long as its Strength lasts
 * ({@link TCCrimson#EMPOWERED_UNTIL}), fading out over the last {@link #FADE_TICKS} ticks. Two passes, each easy to
 * tune: the mob's own skin washed red and lit from within ({@link #TINT}, {@link #TINT_ALPHA}), and a slow red swirl
 * just outside its body ({@link #SWIRL}, {@link #SWIRL_SCALE}). Not the Glowing outline. Added to every living
 * renderer, so it shows on any cult member however it is drawn.
 */
public class EmpoweredGlowLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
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
    private static final ResourceLocation SWIRL_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");

    private final LivingEntityRenderer<T, M> renderer;

    public EmpoweredGlowLayer(LivingEntityRenderer<T, M> renderer) {
        super(renderer);
        this.renderer = renderer;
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
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Float glow = strength(entity);
        if (glow == null || glow <= 0.0F || entity.isInvisible()) {
            return;
        }
        M model = getParentModel();
        int alpha = Math.round(TINT_ALPHA * glow * 255.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(renderer.getTextureLocation(entity))),
                0xF000F0, OverlayTexture.NO_OVERLAY, alpha << 24 | TINT);
        float t = ageInTicks;
        float centre = 1.501F - entity.getBbHeight() / entity.getScale() / 2.0F;
        pose.pushPose();
        pose.translate(0.0F, centre, 0.0F);
        pose.scale(SWIRL_SCALE, SWIRL_SCALE, SWIRL_SCALE);
        pose.translate(0.0F, -centre, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.energySwirl(SWIRL_TEXTURE, t * 0.006F % 1.0F, t * 0.004F % 1.0F)),
                0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | scale(SWIRL, glow));
        pose.popPose();
    }

    private static int scale(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 0xFF) * k);
        int g = Math.round((rgb >> 8 & 0xFF) * k);
        int b = Math.round((rgb & 0xFF) * k);
        return r << 16 | g << 8 | b;
    }
}
