package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonStandardBearer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Standard-Bearer's raised standard: a dark wooden pole held upright in the right fist, a gold finial and a
 * crimson cloth with the cult sigil hanging from a crossbar above the head. It sways a little and is gone while the
 * banner is down (dropped and being scrambled for).
 */
public class CultStandardLayer<T extends CrimsonStandardBearer, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_standard"), "main");
    private static final ResourceLocation TEXTURE = ThaumaturgicConcilium.id("textures/entity/crimson_standard.png");
    /** The right fist with the arm raised to {@link #ARM_PITCH}, in model space (the pole's centre line). */
    public static final float HAND_X = -6.0F;
    public static final float HAND_Y = 10.5F;
    public static final float HAND_Z = -3.1F;
    public static final float ARM_PITCH = -0.35F;

    private final ModelPart root;
    private final ModelPart cloth;

    public CultStandardLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        this.root = models.bakeLayer(LAYER).getChild("standard");
        this.cloth = root.getChild("cloth");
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
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T bearer, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (bearer.isBannerDown() || bearer.isInvisible()) {
            return;
        }
        // The cloth trails a little when walking and stirs when standing.
        cloth.xRot = 0.06F * Mth.sin(ageInTicks * 0.09F) + 0.35F * limbSwingAmount;
        cloth.zRot = 0.02F * Mth.sin(ageInTicks * 0.05F + 1.0F);
        root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                LivingEntityRenderer.getOverlayCoords(bearer, 0.0F));
    }

    /** Holds the pole: the right arm raised and still (after the walk animation). */
    public static <T extends CrimsonStandardBearer> void holdPose(T bearer, HumanoidModel<T> model) {
        if (!bearer.isBannerDown()) {
            model.rightArm.xRot = ARM_PITCH;
            model.rightArm.yRot = 0.0F;
            model.rightArm.zRot = 0.0F;
        }
    }
}
