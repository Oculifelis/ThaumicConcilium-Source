package com.thaumaturgicconcilium.crimson.client;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The Crimson Warden: the cult biped in hood, robe, skirt, boots and vestments, with a small halo behind the head.
 * Built from the art's model_spec.json on a 128x128 sheet; a HumanoidModel bakes it, so the walk, arm poses
 * and held items work as on any biped.
 */
public final class CrimsonWardenModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_warden"), "main");

    private CrimsonWardenModel() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).mirror(false).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_hat = p_head.addOrReplaceChild("hat", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).mirror(false).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).mirror(false).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror(true).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).mirror(false).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.9F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror(true).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.9F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_halo = p_head.addOrReplaceChild("halo", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -4.0F, 5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_hood = p_head.addOrReplaceChild("hood", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_robe = p_body.addOrReplaceChild("robe", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_arm_robe = p_right_arm.addOrReplaceChild("robe", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_arm_robe = p_left_arm.addOrReplaceChild("robe", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_skirt = p_body.addOrReplaceChild("skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt = p_right_leg.addOrReplaceChild("skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt = p_left_leg.addOrReplaceChild("skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_leg_boots = p_right_leg.addOrReplaceChild("boots", CubeListBuilder.create().texOffs(0, 32).mirror(false).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_leg_boots = p_left_leg.addOrReplaceChild("boots", CubeListBuilder.create().texOffs(0, 32).mirror(true).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_vestments = p_body.addOrReplaceChild("vestments", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_halo_s0 = p_head_halo.addOrReplaceChild("s0", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 3).mirror(false).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.1840816777831187e-16F, -5.2F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_halo_s1 = p_head_halo.addOrReplaceChild("s1", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.6769552621700474F, -3.6769552621700474F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_head_halo_s2 = p_head_halo.addOrReplaceChild("s2", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 3).mirror(false).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(5.2F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p_head_halo_s3 = p_head_halo.addOrReplaceChild("s3", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.6769552621700474F, 3.6769552621700474F, 0.0F, 0.0F, 0.0F, 2.35619F));
        PartDefinition p_head_halo_s4 = p_head_halo.addOrReplaceChild("s4", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 3).mirror(false).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.1840816777831187e-16F, 5.2F, 0.0F, 0.0F, 0.0F, 3.14159F));
        PartDefinition p_head_halo_s5 = p_head_halo.addOrReplaceChild("s5", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.676955262170047F, 3.6769552621700474F, 0.0F, 0.0F, 0.0F, 3.92699F));
        PartDefinition p_head_halo_s6 = p_head_halo.addOrReplaceChild("s6", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 3).mirror(false).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-5.2F, 6.368163355566237e-16F, 0.0F, 0.0F, 0.0F, 4.71239F));
        PartDefinition p_head_halo_s7 = p_head_halo.addOrReplaceChild("s7", CubeListBuilder.create().texOffs(24, 0).mirror(false).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.676955262170048F, -3.676955262170047F, 0.0F, 0.0F, 0.0F, 5.49779F));
        PartDefinition p_head_hood_hood = p_head_hood.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(64, 0).mirror(false).addBox(-4.5F, -5.5F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe = p_body_robe.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(100, 0).mirror(false).addBox(-4.0F, -9.0F, -6.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.45F)).texOffs(16, 45).mirror(false).addBox(-4.0F, -7.5F, -8.0F, 8.0F, 8.0F, 2.0F, new CubeDeformation(-0.25F)).texOffs(36, 32).mirror(false).addBox(-4.0F, -8.0F, -2.0F, 8.0F, 10.0F, 2.0F, new CubeDeformation(-0.25F)).texOffs(56, 34).mirror(false).addBox(-5.0F, -3.0F, -7.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.5F)).texOffs(56, 34).mirror(false).addBox(-5.0F, -8.0F, -7.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.5F)).texOffs(70, 55).mirror(false).addBox(-2.5F, -5.65F, -8.25F, 5.0F, 5.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 9.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_arm_robe_right_sleeve = p_right_arm_robe.addOrReplaceChild("right_sleeve", CubeListBuilder.create().texOffs(100, 16).mirror(false).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.29F)).texOffs(82, 55).mirror(false).addBox(-1.5F, 5.25F, 2.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(78, 61).mirror(false).addBox(-1.0F, 7.25F, 2.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)).texOffs(64, 18).mirror(false).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-1.7F)),
                PartPose.offsetAndRotation(-1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_arm_robe_left_sleeve = p_left_arm_robe.addOrReplaceChild("left_sleeve", CubeListBuilder.create().texOffs(100, 16).mirror(true).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.29F)).texOffs(82, 55).mirror(true).addBox(-1.5F, 5.25F, 2.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(78, 61).mirror(true).addBox(-1.0F, 7.25F, 2.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)).texOffs(64, 18).mirror(true).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-1.7F)),
                PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_arm_robe_left_mantle = p_left_arm_robe.addOrReplaceChild("left_mantle", CubeListBuilder.create().texOffs(74, 45).mirror(true).addBox(1.25F, 0.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)).texOffs(74, 45).mirror(true).addBox(0.75F, 2.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.51F)),
                PartPose.offsetAndRotation(0.5F, -0.25F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p_right_leg_skirt_right_skirt = p_right_leg_skirt.addOrReplaceChild("right_skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0349F));
        PartDefinition p_left_leg_skirt_left_skirt = p_left_leg_skirt.addOrReplaceChild("left_skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.0349F));
        PartDefinition p_body_skirt_hip = p_body_skirt.addOrReplaceChild("hip", CubeListBuilder.create().texOffs(90, 34).mirror(false).addBox(-5.0F, 9.5F, -3.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate = p_body_vestments.addOrReplaceChild("chestplate", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 9.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood_hood_r1 = p_head_hood_hood.addOrReplaceChild("hood_r1", CubeListBuilder.create().texOffs(56, 55).mirror(false).addBox(-4.0F, -5.0F, -1.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.0F, 3.0F, 4.5F, -0.48F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood_hood_r2 = p_head_hood_hood.addOrReplaceChild("hood_r2", CubeListBuilder.create().texOffs(112, 54).mirror(false).addBox(-4.0F, -5.0F, -1.0F, 5.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 1.0F, 4.0F, -0.2618F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_robe_r2 = p_body_robe_robe.addOrReplaceChild("robe_r2", CubeListBuilder.create().texOffs(90, 45).mirror(false).addBox(-4.0F, -1.0F, -3.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.6F)),
                PartPose.offsetAndRotation(0.0F, -8.0F, -3.5F, 0.1745F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_front_flap_upper = p_body_robe_robe.addOrReplaceChild("front_flap_upper", CubeListBuilder.create().texOffs(22, 55).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 3.5F, -7.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_back_flap_upper = p_body_robe_robe.addOrReplaceChild("back_flap_upper", CubeListBuilder.create().texOffs(22, 55).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 3.5F, -1.0F, -0.0873F, 3.1416F, 0.0F));
        PartDefinition p_right_arm_robe_right_sleeve_right_mantle = p_right_arm_robe_right_sleeve.addOrReplaceChild("right_mantle", CubeListBuilder.create().texOffs(74, 45).mirror(false).addBox(-3.25F, 0.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)).texOffs(74, 45).mirror(false).addBox(-2.75F, 2.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.51F)),
                PartPose.offsetAndRotation(0.5F, -0.25F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_left_arm_robe_left_mantle_left_mantle_r1 = p_left_arm_robe_left_mantle.addOrReplaceChild("left_mantle_r1", CubeListBuilder.create().texOffs(36, 44).mirror(true).addBox(-2.0F, -2.0F, -3.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, -2.75F, 0.0F, 0.0F, 0.0F, 0.3491F));
        PartDefinition p_left_arm_robe_left_mantle_left_mantle_r2 = p_left_arm_robe_left_mantle.addOrReplaceChild("left_mantle_r2", CubeListBuilder.create().texOffs(50, 45).mirror(true).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(1.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.3491F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_r1 = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_r1", CubeListBuilder.create().texOffs(48, 63).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.45F, 7.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_r2 = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_r2", CubeListBuilder.create().texOffs(48, 63).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.45F, 5.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_r3 = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_r3", CubeListBuilder.create().texOffs(48, 63).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.45F, 3.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_panel = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_panel", CubeListBuilder.create().texOffs(16, 32).mirror(false).addBox(-2.0F, 1.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_r1 = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_r1", CubeListBuilder.create().texOffs(102, 63).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 7.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_r2 = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_r2", CubeListBuilder.create().texOffs(102, 63).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 5.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_r3 = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_r3", CubeListBuilder.create().texOffs(102, 63).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 3.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_panel = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_panel", CubeListBuilder.create().texOffs(16, 32).mirror(true).addBox(-3.0F, 1.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p_body_vestments_chestplate_right_vestment_upper = p_body_vestments_chestplate.addOrReplaceChild("right_vestment_upper", CubeListBuilder.create().texOffs(120, 45).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 2.0F, 8.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(-1.5F, -7.0F, -8.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_left_vestment_upper = p_body_vestments_chestplate.addOrReplaceChild("left_vestment_upper", CubeListBuilder.create().texOffs(120, 45).mirror(true).addBox(1.0F, -0.25F, -0.5F, 2.0F, 8.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(1.5F, -7.0F, -8.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_tabard_upper = p_body_vestments_chestplate.addOrReplaceChild("tabard_upper", CubeListBuilder.create().texOffs(36, 55).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 2.5F, -7.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_cape_upper = p_body_vestments_chestplate.addOrReplaceChild("cape_upper", CubeListBuilder.create().texOffs(90, 54).mirror(false).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 8.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_front_flap_upper_front_flap_lower = p_body_robe_robe_front_flap_upper.addOrReplaceChild("front_flap_lower", CubeListBuilder.create().texOffs(112, 62).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(36, 63).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_back_flap_upper_back_flap_lower = p_body_robe_robe_back_flap_upper.addOrReplaceChild("back_flap_lower", CubeListBuilder.create().texOffs(112, 62).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(36, 63).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_right_arm_robe_right_sleeve_right_mantle_right_mantle_r1 = p_right_arm_robe_right_sleeve_right_mantle.addOrReplaceChild("right_mantle_r1", CubeListBuilder.create().texOffs(36, 44).mirror(false).addBox(1.0F, -2.0F, -3.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.5F, -2.75F, 0.0F, 0.0F, 0.0F, -0.3491F));
        PartDefinition p_right_arm_robe_right_sleeve_right_mantle_right_mantle_r2 = p_right_arm_robe_right_sleeve_right_mantle.addOrReplaceChild("right_mantle_r2", CubeListBuilder.create().texOffs(50, 45).mirror(false).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(-1.0F, -1.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
        PartDefinition p_body_vestments_chestplate_right_vestment_upper_right_vestment_middle = p_body_vestments_chestplate_right_vestment_upper.addOrReplaceChild("right_vestment_middle", CubeListBuilder.create().texOffs(50, 55).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 7.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_left_vestment_upper_left_vestment_middle = p_body_vestments_chestplate_left_vestment_upper.addOrReplaceChild("left_vestment_middle", CubeListBuilder.create().texOffs(50, 55).mirror(true).addBox(1.0F, -0.25F, -0.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 7.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_tabard_upper_tabard_lower = p_body_vestments_chestplate_tabard_upper.addOrReplaceChild("tabard_lower", CubeListBuilder.create().texOffs(0, 63).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(90, 63).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_cape_upper_cape_middle = p_body_vestments_chestplate_cape_upper.addOrReplaceChild("cape_middle", CubeListBuilder.create().texOffs(0, 55).mirror(false).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 7.5F, 0.0F, -0.1309F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_right_vestment_upper_right_vestment_middle_right_vestment_lower = p_body_vestments_chestplate_right_vestment_upper_right_vestment_middle.addOrReplaceChild("right_vestment_lower", CubeListBuilder.create().texOffs(84, 61).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_left_vestment_upper_left_vestment_middle_left_vestment_lower = p_body_vestments_chestplate_left_vestment_upper_left_vestment_middle.addOrReplaceChild("left_vestment_lower", CubeListBuilder.create().texOffs(84, 61).mirror(true).addBox(1.0F, -0.25F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_vestments_chestplate_cape_upper_cape_middle_cape_lower = p_body_vestments_chestplate_cape_upper_cape_middle.addOrReplaceChild("cape_lower", CubeListBuilder.create().texOffs(56, 62).mirror(false).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(14, 63).mirror(false).addBox(-5.0F, 2.25F, -0.5F, 10.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, 0.1745F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
