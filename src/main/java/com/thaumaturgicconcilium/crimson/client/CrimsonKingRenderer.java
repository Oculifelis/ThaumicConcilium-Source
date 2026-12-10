package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonKing;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The Crimson King, picked from his synced form: robed ({@link CrimsonKingModel}), eldritch
 * ({@link CrimsonKingEldritchModel}), and enraged (the eldritch model with its own burning textures and the enraged-only
 * parts). Each form draws its sheet as entity cutout without culling, then its glow sheet as a second full-bright
 * {@code eyes} pass. Drawn at {@link #SCALE} about the feet.
 */
public class CrimsonKingRenderer extends MobRenderer<CrimsonKing, EntityModel<CrimsonKing>> {
    public static final float SCALE = 0.6F;
    /** Skin per form: robed, eldritch, enraged. */
    static final ResourceLocation[] TEXTURES = {
            ThaumaturgicConcilium.id("textures/entity/crimson_king.png"),
            ThaumaturgicConcilium.id("textures/entity/crimson_king_eldritch.png"),
            ThaumaturgicConcilium.id("textures/entity/crimson_king_eldritch_enraged.png")};
    /** Glow sheet per form. */
    static final ResourceLocation[] GLOWS = {
            ThaumaturgicConcilium.id("textures/entity/crimson_king_glow.png"),
            ThaumaturgicConcilium.id("textures/entity/crimson_king_eldritch_glow.png"),
            ThaumaturgicConcilium.id("textures/entity/crimson_king_eldritch_enraged_glow.png")};

    private final CrimsonKingModel robed;
    private final CrimsonKingEldritchModel eldritch;

    public CrimsonKingRenderer(EntityRendererProvider.Context context) {
        super(context, new CrimsonKingModel(context.bakeLayer(CrimsonKingModel.LAYER)), 1.0F);
        this.robed = (CrimsonKingModel) model;
        this.eldritch = new CrimsonKingEldritchModel(context.bakeLayer(CrimsonKingEldritchModel.LAYER));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, CrimsonKing king, float limbSwing,
                               float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                if (!king.isInvisible()) {
                    getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOWS[form(king)])), 0xF00000,
                            OverlayTexture.NO_OVERLAY, -1);
                }
            }
        });
    }

    private static int form(CrimsonKing king) {
        return Math.max(0, Math.min(2, king.form()));
    }

    @Override
    public void render(CrimsonKing king, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // advance the tentacle clock by the time passed, at the current pace, so a change of pace never jumps
        float age = king.tickCount + partialTick;
        float passed = age - king.tentacleClockAge;
        if (king.tentacleClockAge >= 0.0F && passed > 0.0F && passed < 20.0F) {
            king.tentacleClock += passed * CrimsonKingRig.speed(king.isAggressive() || king.swinging || king.ritualTicks() > 0);
        }
        king.tentacleClockAge = age;
        model = form(king) == 0 ? robed : eldritch;
        super.render(king, entityYaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonKing king) {
        return TEXTURES[form(king)];
    }

    @Override
    protected void scale(CrimsonKing king, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }
}
