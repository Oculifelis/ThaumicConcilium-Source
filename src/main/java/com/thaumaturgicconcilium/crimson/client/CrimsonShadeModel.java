package com.thaumaturgicconcilium.crimson.client;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonShade;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * The Crimson Shade: a hooded wraith. An inner void inside a hood shell with folds, a brim and a drooping peak; a
 * dark core inside a ragged see-through robe and mantle; long reaching arms with bell cuffs, bony forearms and
 * two-jointed claws. The boxes and the 128x64 sheets come from tools/art_cult_r3.py. Drawn see-through and full
 * bright, with an additive core pass; its flame tail is a {@link VeilFlame} hung from {@link #body()}
 * ({@link CrimsonShadeRenderer}).
 */
public class CrimsonShadeModel extends HierarchicalModel<CrimsonShade> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_shade"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightForearm;
    private final ModelPart leftForearm;
    private final ModelPart[] claws = new ModelPart[6];

    public CrimsonShadeModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.body = part(root, "body");
        this.head = part(root, "head");
        this.rightArm = part(root, "right_arm");
        this.leftArm = part(root, "left_arm");
        this.rightForearm = part(root, "right_forearm");
        this.leftForearm = part(root, "left_forearm");
        for (int i = 0; i < 3; i++) {
            claws[i] = part(root, "right_claw" + i);
            claws[i + 3] = part(root, "left_claw" + i);
        }
    }

    /** The posed body bone, where the flame tail hangs from. */
    public ModelPart body() {
        return body;
    }

    /** A part anywhere in the tree by name. */
    static ModelPart part(ModelPart root, String name) {
        // GEN-BEGIN art_cult_r3 shade-paths (tools/art_cult_r3.py writes this block)
        switch (name) {
            case "body" -> { return root.getChild("body"); }
            case "head" -> { return root.getChild("body").getChild("head"); }
            case "hood_tip" -> { return root.getChild("body").getChild("head").getChild("hood_tip"); }
            case "hood_tip2" -> { return root.getChild("body").getChild("head").getChild("hood_tip").getChild("hood_tip2"); }
            case "right_arm" -> { return root.getChild("body").getChild("right_arm"); }
            case "right_forearm" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm"); }
            case "right_hand" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand"); }
            case "right_claw0" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand").getChild("right_claw0"); }
            case "right_claw0_tip" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand").getChild("right_claw0").getChild("right_claw0_tip"); }
            case "right_claw1" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand").getChild("right_claw1"); }
            case "right_claw1_tip" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand").getChild("right_claw1").getChild("right_claw1_tip"); }
            case "right_claw2" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand").getChild("right_claw2"); }
            case "right_claw2_tip" -> { return root.getChild("body").getChild("right_arm").getChild("right_forearm").getChild("right_hand").getChild("right_claw2").getChild("right_claw2_tip"); }
            case "left_arm" -> { return root.getChild("body").getChild("left_arm"); }
            case "left_forearm" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm"); }
            case "left_hand" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand"); }
            case "left_claw0" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand").getChild("left_claw0"); }
            case "left_claw0_tip" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand").getChild("left_claw0").getChild("left_claw0_tip"); }
            case "left_claw1" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand").getChild("left_claw1"); }
            case "left_claw1_tip" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand").getChild("left_claw1").getChild("left_claw1_tip"); }
            case "left_claw2" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand").getChild("left_claw2"); }
            case "left_claw2_tip" -> { return root.getChild("body").getChild("left_arm").getChild("left_forearm").getChild("left_hand").getChild("left_claw2").getChild("left_claw2_tip"); }
            default -> throw new IllegalArgumentException(name);
        }
        // GEN-END art_cult_r3 shade-paths
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // GEN-BEGIN art_cult_r3 shade (tools/art_cult_r3.py writes this block)
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(87, 0).addBox(-3.5F, 0F, -1.5F, 7F, 8F, 3F)
                        .texOffs(62, 0).addBox(-4F, -0.5F, -2F, 8F, 10F, 4F, new CubeDeformation(0.3F))
                        .texOffs(0, 17).addBox(-5.5F, -1F, -3F, 11F, 3F, 6F),
                        PartPose.offsetAndRotation(0F, 6F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(33, 0).addBox(-3.5F, -7.5F, -3.5F, 7F, 7F, 7F)
                        .texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.6F))
                        .texOffs(28, 27).addBox(-4.5F, -9.1F, -5.4F, 9F, 2F, 2F)
                        .texOffs(5, 34).addBox(-2.5F, -4.5F, -3.6F, 5F, 1F, 0F),
                        PartPose.offsetAndRotation(0F, -0.5F, -0.5F, 0.3F, 0F, 0F));
        PartDefinition p_hood_tip = p_head.addOrReplaceChild("hood_tip", CubeListBuilder.create()
                        .texOffs(61, 17).addBox(-2F, -1F, 0F, 4F, 3F, 4F),
                        PartPose.offsetAndRotation(0F, -7.2F, 3.8F, -0.45F, 0F, 0F));
        PartDefinition p_hood_tip2 = p_hood_tip.addOrReplaceChild("hood_tip2", CubeListBuilder.create()
                        .texOffs(17, 27).addBox(-1F, -1F, 0F, 2F, 2F, 3F),
                        PartPose.offsetAndRotation(0F, 0.5F, 3.6F, -0.6F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(35, 17).addBox(-1.5F, -1.5F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.2F))
                        .texOffs(96, 17).addBox(-2F, 4F, -2F, 4F, 2F, 4F),
                        PartPose.offsetAndRotation(-5F, 1F, -0.5F, -1.25F, 0.15F, -0.12F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(78, 17).addBox(-1F, 0F, -1F, 2F, 5F, 2F),
                        PartPose.offsetAndRotation(0F, 5.5F, 0F, -0.25F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(51, 27).addBox(-1.5F, 0F, -1F, 3F, 1F, 2F),
                        PartPose.offsetAndRotation(0F, 5F, 0F, -0.2F, 0F, 0F));
        PartDefinition p_right_claw0 = p_right_hand.addOrReplaceChild("right_claw0", CubeListBuilder.create()
                        .texOffs(73, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(-1F, 1F, -0.5F, -0.35F, 0F, -0.25F));
        PartDefinition p_right_claw0_tip = p_right_claw0.addOrReplaceChild("right_claw0_tip", CubeListBuilder.create()
                        .texOffs(78, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 2F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_right_claw1 = p_right_hand.addOrReplaceChild("right_claw1", CubeListBuilder.create()
                        .texOffs(83, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 1F, -0.5F, -0.35F, 0F, 0F));
        PartDefinition p_right_claw1_tip = p_right_claw1.addOrReplaceChild("right_claw1_tip", CubeListBuilder.create()
                        .texOffs(88, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 2F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_right_claw2 = p_right_hand.addOrReplaceChild("right_claw2", CubeListBuilder.create()
                        .texOffs(93, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(1F, 1F, -0.5F, -0.35F, 0F, 0.25F));
        PartDefinition p_right_claw2_tip = p_right_claw2.addOrReplaceChild("right_claw2_tip", CubeListBuilder.create()
                        .texOffs(98, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 2F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(48, 17).addBox(-1.5F, -1.5F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.2F))
                        .texOffs(0, 27).addBox(-2F, 4F, -2F, 4F, 2F, 4F),
                        PartPose.offsetAndRotation(5F, 1F, -0.5F, -1.25F, -0.15F, 0.12F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(87, 17).addBox(-1F, 0F, -1F, 2F, 5F, 2F),
                        PartPose.offsetAndRotation(0F, 5.5F, 0F, -0.25F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(62, 27).addBox(-1.5F, 0F, -1F, 3F, 1F, 2F),
                        PartPose.offsetAndRotation(0F, 5F, 0F, -0.2F, 0F, 0F));
        PartDefinition p_left_claw0 = p_left_hand.addOrReplaceChild("left_claw0", CubeListBuilder.create()
                        .texOffs(103, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(-1F, 1F, -0.5F, -0.35F, 0F, -0.25F));
        PartDefinition p_left_claw0_tip = p_left_claw0.addOrReplaceChild("left_claw0_tip", CubeListBuilder.create()
                        .texOffs(108, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 2F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_left_claw1 = p_left_hand.addOrReplaceChild("left_claw1", CubeListBuilder.create()
                        .texOffs(113, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 1F, -0.5F, -0.35F, 0F, 0F));
        PartDefinition p_left_claw1_tip = p_left_claw1.addOrReplaceChild("left_claw1_tip", CubeListBuilder.create()
                        .texOffs(118, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 2F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_left_claw2 = p_left_hand.addOrReplaceChild("left_claw2", CubeListBuilder.create()
                        .texOffs(123, 27).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(1F, 1F, -0.5F, -0.35F, 0F, 0.25F));
        PartDefinition p_left_claw2_tip = p_left_claw2.addOrReplaceChild("left_claw2_tip", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0F, 2F, 0F, -0.6F, 0F, 0F));
        // GEN-END art_cult_r3 shade
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CrimsonShade shade, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        animate(ageInTicks, limbSwingAmount, netHeadYaw, headPitch);
    }

    /** Offsets from the rest pose (the same motion as the 26.1.2 model). */
    void animate(float age, float speed, float yaw, float pitch) {
        float move = Math.min(1.0F, speed * 1.5F);
        body.y += Mth.sin(age * 0.1F) * 1.0F;
        body.xRot += move * 0.35F;
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.8F - move * 0.2F;
        float sway = Mth.sin(age * 0.09F);
        rightArm.xRot += sway * 0.12F - move * 0.25F;
        leftArm.xRot -= sway * 0.12F + move * 0.25F;
        rightArm.zRot += Mth.cos(age * 0.07F) * 0.06F;
        leftArm.zRot -= Mth.cos(age * 0.07F) * 0.06F;
        rightForearm.xRot += Mth.sin(age * 0.11F + 1.0F) * 0.1F;
        leftForearm.xRot += Mth.sin(age * 0.11F + 2.4F) * 0.1F;
        float curl = 0.25F + 0.25F * Mth.sin(age * 0.13F);
        for (ModelPart c : claws) {
            c.xRot -= curl;
        }
    }
}
