package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonKing;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * The Crimson King, picked from his synced form: robed ({@link CrimsonKingModel}), eldritch
 * ({@link CrimsonKingEldritchModel}), and enraged (the eldritch model with its own burning textures and the enraged-only
 * parts). Each form draws its sheet as entity cutout without culling, then its glow sheet as a second full-bright
 * {@code eyes} pass. Drawn at {@link #SCALE} about the feet.
 */
public class CrimsonKingRenderer extends MobRenderer<CrimsonKing, CultRenderState, EntityModel<CultRenderState>> {
    public static final float SCALE = 0.6F;
    /** Skin per form: robed, eldritch, enraged. */
    static final Identifier[] TEXTURES = {
            ThaumaturgicConcilium.id("textures/entity/crimson_king.png"),
            ThaumaturgicConcilium.id("textures/entity/crimson_king_eldritch.png"),
            ThaumaturgicConcilium.id("textures/entity/crimson_king_eldritch_enraged.png")};
    /** Glow sheet per form. */
    static final Identifier[] GLOWS = {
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
            public void submit(PoseStack pose, SubmitNodeCollector collector, int light, CultRenderState state, float yRot, float xRot) {
                if (!state.isInvisible) {
                    collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(GLOWS[form(state)]), 0xF00000,
                            OverlayTexture.NO_OVERLAY, state.outlineColor, null);
                }
            }
        });
    }

    private static int form(CultRenderState state) {
        return Math.max(0, Math.min(2, state.kingForm));
    }

    @Override
    public CultRenderState createRenderState() {
        return new CultRenderState();
    }

    @Override
    public void extractRenderState(CrimsonKing king, CultRenderState state, float partialTick) {
        super.extractRenderState(king, state, partialTick);
        state.kingForm = king.form();
        state.chanting = king.ritualTicks() > 0;
        state.castProgress = state.chanting ? 1.0F : 0.0F;
        // advance the tentacle clock by the time passed, at the current pace, so a change of pace never jumps
        float age = king.tickCount + partialTick;
        float passed = age - king.tentacleClockAge;
        if (king.tentacleClockAge >= 0.0F && passed > 0.0F && passed < 20.0F) {
            king.tentacleClock += passed * CrimsonKingRig.speed(king.isAggressive() || king.swinging || state.chanting);
        }
        king.tentacleClockAge = age;
        state.kingClock = king.tentacleClock;
    }

    @Override
    public void submit(CultRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        model = form(state) == 0 ? robed : eldritch;
        super.submit(state, pose, collector, camera);
    }

    @Override
    public Identifier getTextureLocation(CultRenderState state) {
        return TEXTURES[form(state)];
    }

    @Override
    protected void scale(CultRenderState state, PoseStack poseStack) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }
}
