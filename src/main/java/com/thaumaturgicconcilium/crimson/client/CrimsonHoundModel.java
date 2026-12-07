package com.thaumaturgicconcilium.crimson.client;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * The Crimson Hound: a lean hunting hound of the cult, carried low. Deep chest and tucked waist, a neck carried low and
 * forward, a narrow skull with a long muzzle and pricked ears, short straight legs on broad paws, heavy haunches and a
 * thin tail held low. Every leg swings from its shoulder or hip. 64x32 sheet, one texture pixel per model pixel; its eyes
 * glow ({@link CrimsonHoundRenderer}).
 */
public class CrimsonHoundModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_hound"), "main");

    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart tail;

    public CrimsonHoundModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.tail = root.getChild("tail");
    }

    /** Leg swing in radians at full speed. */
    private static final float SWING = 0.8F;

    /**
     * How far to lower the body so the paws stay on the ground while the legs swing. A leg tilted by {@code angle} lifts
     * its paw by {@code length * (1 - cos)}, less the paw corner that dips by its reach times {@code sin}; this splits the
     * difference between the 7 pixel forelegs and the 9 pixel hind legs.
     */
    static float groundDrop(float angle) {
        float a = Math.abs(angle);
        return Math.max(0.0F, 8.0F * (1.0F - Mth.cos(a)) - 1.5F * Mth.sin(a));
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Body: chest 13..19 and a level back; the waist tucks up to 17, so the belly rises toward the haunches.
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 8.0F),
                PartPose.offset(0.0F, 16.0F, -2.0F));
        root.addOrReplaceChild("waist", CubeListBuilder.create().texOffs(28, 0).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 15.0F, 2.0F));
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(50, 0).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 15.0F, -5.0F, 1.05F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-2.5F, -3.0F, -2.0F, 5.0F, 4.0F, 4.0F)                 // skull
                        .texOffs(20, 14).addBox(-1.5F, -1.0F, -6.0F, 3.0F, 3.0F, 4.0F)                // muzzle
                        .texOffs(34, 14).addBox(-2.5F, -5.0F, 0.0F, 2.0F, 2.0F, 1.0F)                 // ears
                        .texOffs(34, 17).addBox(0.5F, -5.0F, 0.0F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 13.0F, -8.5F));
        // Forelegs: pivot at the shoulder inside the chest, a straight 2x2 leg and a broad paw reaching 1 forward. Set a
        // quarter pixel inside the chest side so the leg and chest faces never share a plane.
        CubeListBuilder foreleg = CubeListBuilder.create()
                .texOffs(40, 14).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(14, 23).addBox(-1.0F, 6.0F, -2.0F, 2.0F, 1.0F, 3.0F);
        root.addOrReplaceChild("right_front_leg", foreleg, PartPose.offset(-1.75F, 17.0F, -4.0F));
        root.addOrReplaceChild("left_front_leg", foreleg, PartPose.offset(1.75F, 17.0F, -4.0F));
        // Hind legs: pivot at the hip, a heavy thigh over a straight leg on the same line as the forelegs, same paw. The
        // haunch stands half a pixel proud of the waist's back face so the two never share a plane.
        CubeListBuilder hindleg = CubeListBuilder.create()
                .texOffs(0, 23).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 5.0F, 3.0F)                         // thigh
                .texOffs(48, 14).addBox(-1.0F, 4.0F, -1.0F, 2.0F, 4.0F, 2.0F)                          // leg
                .texOffs(14, 23).addBox(-1.0F, 8.0F, -2.0F, 2.0F, 1.0F, 3.0F);                         // paw
        root.addOrReplaceChild("right_hind_leg", hindleg, PartPose.offset(-2.0F, 15.0F, 7.0F));
        root.addOrReplaceChild("left_hind_leg", hindleg, PartPose.offset(2.0F, 15.0F, 7.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(56, 20).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 14.0F, 8.0F, 0.7F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        float swing = state.walkAnimationPos * 0.6662F;
        float amount = state.walkAnimationSpeed;
        rightHindLeg.xRot = Mth.cos(swing) * SWING * amount;
        leftHindLeg.xRot = Mth.cos(swing + Mth.PI) * SWING * amount;
        rightFrontLeg.xRot = Mth.cos(swing + Mth.PI) * SWING * amount;
        leftFrontLeg.xRot = Mth.cos(swing) * SWING * amount;
        root().y += groundDrop(rightHindLeg.xRot);
        head.xRot = state.xRot * Mth.DEG_TO_RAD;
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        // The tail hangs low and twitches; it lifts behind a running hound.
        tail.xRot = 0.7F + 0.4F * amount;
        tail.zRot = 0.12F * Mth.sin(state.ageInTicks * 0.25F) + 0.15F * Mth.cos(swing) * amount;
    }
}
