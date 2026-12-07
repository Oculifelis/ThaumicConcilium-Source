package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The Standard-Bearer's raised standard: a dark wooden pole held upright in the right fist, a gold finial and a
 * crimson cloth with the cult sigil hanging from a crossbar above the head. It sways a little and is gone while the
 * banner is down (dropped and being scrambled for).
 */
public class CultStandardLayer<M extends HumanoidModel<CultRenderState>> extends RenderLayer<CultRenderState, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_standard"), "main");
    private static final Identifier TEXTURE = ThaumaturgicConcilium.id("textures/entity/crimson_standard.png");
    /** The right fist with the arm raised to {@link #ARM_PITCH}, in model space (the pole's centre line). */
    public static final float HAND_X = -6.0F;
    public static final float HAND_Y = 10.5F;
    public static final float HAND_Z = -3.1F;
    public static final float ARM_PITCH = -0.35F;

    private final StandardModel model;

    public CultStandardLayer(RenderLayerParent<CultRenderState, M> parent, EntityModelSet models) {
        super(parent);
        this.model = new StandardModel(models.bakeLayer(LAYER));
    }

    /**
     * 64x64 sheet, one texture pixel per model pixel. The pole runs from the ground (24 below the fist line's origin)
     * to 56 pixels up; the cloth is 14 wide and 18 tall with a swallow-tail hem.
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition standard = mesh.getRoot().addOrReplaceChild("standard", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -42.5F, -1.0F, 2.0F, 56.0F, 2.0F)          // pole, ground to y -32
                        .texOffs(40, 24).addBox(-1.5F, -45.5F, -1.5F, 3.0F, 3.0F, 3.0F)         // finial knob
                        .texOffs(52, 24).addBox(-0.5F, -47.5F, -0.5F, 1.0F, 2.0F, 1.0F)         // finial spike
                        .texOffs(8, 22).addBox(1.0F, -41.0F, -0.5F, 15.0F, 1.0F, 1.0F)          // crossbar
                        .texOffs(40, 30).addBox(16.0F, -41.5F, -1.0F, 1.0F, 2.0F, 2.0F)         // crossbar cap
                        .texOffs(8, 25).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 1.0F, 3.0F),          // ferrule above the fist
                PartPose.offset(HAND_X, HAND_Y, HAND_Z));
        standard.addOrReplaceChild("cloth", CubeListBuilder.create()
                        .texOffs(8, 0).addBox(-7.0F, 0.0F, -0.5F, 14.0F, 18.0F, 1.0F),
                PartPose.offset(8.5F, -40.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, CultRenderState state, float yRot, float xRot) {
        if (!state.bannerDown) {
            coloredCutoutModelCopyLayerRender(model, TEXTURE, pose, collector, light, state, -1, 1);
        }
    }

    /** Holds the pole: the right arm raised and still (after the walk animation). */
    public static void holdPose(CultRenderState state, HumanoidModel<?> model) {
        if (!state.bannerDown) {
            model.rightArm.xRot = ARM_PITCH;
            model.rightArm.yRot = 0.0F;
            model.rightArm.zRot = 0.0F;
        }
    }

    /** The pole and its cloth; the cloth trails a little when walking and stirs when standing. */
    private static final class StandardModel extends EntityModel<CultRenderState> {
        private final ModelPart cloth;

        StandardModel(ModelPart root) {
            super(root);
            this.cloth = root.getChild("standard").getChild("cloth");
        }

        @Override
        public void setupAnim(CultRenderState state) {
            super.setupAnim(state);
            cloth.xRot = 0.06F * Mth.sin(state.ageInTicks * 0.09F) + 0.35F * state.walkAnimationSpeed;
            cloth.zRot = 0.02F * Mth.sin(state.ageInTicks * 0.05F + 1.0F);
        }
    }
}
