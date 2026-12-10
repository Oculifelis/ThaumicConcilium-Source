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
 * The Crimson Hierarch: the cult biped in hood, robe, skirt and boots, with six ward orbs circling the waist.
 * Built from the art's model_spec.json on a 128x64 sheet; a HumanoidModel bakes it, so the walk, arm poses
 * and held items work as on any biped.
 */
public final class CrimsonHierarchModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_hierarch"), "main");

    private CrimsonHierarchModel() {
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
        PartDefinition p_orbs = root.addOrReplaceChild("orbs", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_orbs_o0 = p_orbs.addOrReplaceChild("o0", CubeListBuilder.create().texOffs(56, 22).mirror(false).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(9.55336489125606F, 0.0F, 2.3641616532907164F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_orbs_o1 = p_orbs.addOrReplaceChild("o1", CubeListBuilder.create().texOffs(56, 22).mirror(false).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.2174023826245572F, 0.0F, 7.800846176605446F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_orbs_o2 = p_orbs.addOrReplaceChild("o2", CubeListBuilder.create().texOffs(56, 22).mirror(false).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-7.335962508631501F, 0.0F, 5.436684523314732F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_orbs_o3 = p_orbs.addOrReplaceChild("o3", CubeListBuilder.create().texOffs(56, 22).mirror(false).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-9.553364891256061F, 0.0F, -2.364161653290714F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_orbs_o4 = p_orbs.addOrReplaceChild("o4", CubeListBuilder.create().texOffs(56, 22).mirror(false).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.2174023826245626F, 0.0F, -7.800846176605445F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_orbs_o5 = p_orbs.addOrReplaceChild("o5", CubeListBuilder.create().texOffs(56, 22).mirror(false).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(7.335962508631497F, 0.0F, -5.436684523314735F, 0.0F, 0.0F, 0.0F));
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
        PartDefinition p_head_hood_hood = p_head_hood.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(64, 0).mirror(false).addBox(-4.5F, -5.5F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe = p_body_robe.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(100, 0).mirror(false).addBox(-4.0F, -9.0F, -6.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.45F)).texOffs(16, 45).mirror(false).addBox(-4.0F, -7.5F, -8.0F, 8.0F, 8.0F, 2.0F, new CubeDeformation(-0.25F)).texOffs(36, 32).mirror(false).addBox(-4.0F, -8.0F, -2.0F, 8.0F, 10.0F, 2.0F, new CubeDeformation(-0.25F)).texOffs(56, 34).mirror(false).addBox(-5.0F, -3.0F, -7.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.5F)).texOffs(56, 34).mirror(false).addBox(-5.0F, -8.0F, -7.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.5F)).texOffs(16, 55).mirror(false).addBox(-2.5F, -5.65F, -8.25F, 5.0F, 5.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 9.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_arm_robe_right_sleeve = p_right_arm_robe.addOrReplaceChild("right_sleeve", CubeListBuilder.create().texOffs(100, 16).mirror(false).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.29F)).texOffs(120, 45).mirror(false).addBox(-1.5F, 5.25F, 2.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(120, 51).mirror(false).addBox(-1.0F, 7.25F, 2.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)).texOffs(64, 18).mirror(false).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-1.7F)),
                PartPose.offsetAndRotation(-1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_arm_robe_left_sleeve = p_left_arm_robe.addOrReplaceChild("left_sleeve", CubeListBuilder.create().texOffs(100, 16).mirror(true).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.29F)).texOffs(120, 45).mirror(true).addBox(-1.5F, 5.25F, 2.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(120, 51).mirror(true).addBox(-1.0F, 7.25F, 2.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)).texOffs(64, 18).mirror(true).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-1.7F)),
                PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_arm_robe_left_mantle = p_left_arm_robe.addOrReplaceChild("left_mantle", CubeListBuilder.create().texOffs(74, 45).mirror(true).addBox(1.25F, 0.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)).texOffs(74, 45).mirror(true).addBox(0.75F, 2.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.51F)),
                PartPose.offsetAndRotation(0.5F, -0.25F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p_right_leg_skirt_right_skirt = p_right_leg_skirt.addOrReplaceChild("right_skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0349F));
        PartDefinition p_left_leg_skirt_left_skirt = p_left_leg_skirt.addOrReplaceChild("left_skirt", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.0349F));
        PartDefinition p_body_skirt_hip = p_body_skirt.addOrReplaceChild("hip", CubeListBuilder.create().texOffs(90, 34).mirror(false).addBox(-5.0F, 9.5F, -3.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood_hood_r1 = p_head_hood_hood.addOrReplaceChild("hood_r1", CubeListBuilder.create().texOffs(104, 54).mirror(false).addBox(-4.0F, -5.0F, -1.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.0F, 3.0F, 4.5F, -0.48F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood_hood_r2 = p_head_hood_hood.addOrReplaceChild("hood_r2", CubeListBuilder.create().texOffs(0, 48).mirror(false).addBox(-4.0F, -5.0F, -1.0F, 5.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 1.0F, 4.0F, -0.2618F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_robe_r2 = p_body_robe_robe.addOrReplaceChild("robe_r2", CubeListBuilder.create().texOffs(90, 45).mirror(false).addBox(-4.0F, -1.0F, -3.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.6F)),
                PartPose.offsetAndRotation(0.0F, -8.0F, -3.5F, 0.1745F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_front_flap_upper = p_body_robe_robe.addOrReplaceChild("front_flap_upper", CubeListBuilder.create().texOffs(90, 54).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 3.5F, -7.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_back_flap_upper = p_body_robe_robe.addOrReplaceChild("back_flap_upper", CubeListBuilder.create().texOffs(90, 54).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 3.5F, -1.0F, -0.0873F, 3.1416F, 0.0F));
        PartDefinition p_right_arm_robe_right_sleeve_right_mantle = p_right_arm_robe_right_sleeve.addOrReplaceChild("right_mantle", CubeListBuilder.create().texOffs(74, 45).mirror(false).addBox(-3.25F, 0.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)).texOffs(74, 45).mirror(false).addBox(-2.75F, 2.25F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.51F)),
                PartPose.offsetAndRotation(0.5F, -0.25F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_left_arm_robe_left_mantle_left_mantle_r1 = p_left_arm_robe_left_mantle.addOrReplaceChild("left_mantle_r1", CubeListBuilder.create().texOffs(36, 44).mirror(true).addBox(-2.0F, -2.0F, -3.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, -2.75F, 0.0F, 0.0F, 0.0F, 0.3491F));
        PartDefinition p_left_arm_robe_left_mantle_left_mantle_r2 = p_left_arm_robe_left_mantle.addOrReplaceChild("left_mantle_r2", CubeListBuilder.create().texOffs(50, 45).mirror(true).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(1.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.3491F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_r1 = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_r1", CubeListBuilder.create().texOffs(54, 55).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.45F, 7.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_r2 = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_r2", CubeListBuilder.create().texOffs(54, 55).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.45F, 5.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_r3 = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_r3", CubeListBuilder.create().texOffs(54, 55).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.45F, 3.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_right_leg_skirt_right_skirt_right_skirt_panel = p_right_leg_skirt_right_skirt.addOrReplaceChild("right_skirt_panel", CubeListBuilder.create().texOffs(16, 32).mirror(false).addBox(-2.0F, 1.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_r1 = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_r1", CubeListBuilder.create().texOffs(60, 55).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 7.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_r2 = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_r2", CubeListBuilder.create().texOffs(60, 55).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 5.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_r3 = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_r3", CubeListBuilder.create().texOffs(60, 55).mirror(false).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 3.0F, -2.5F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p_left_leg_skirt_left_skirt_left_skirt_panel = p_left_leg_skirt_left_skirt.addOrReplaceChild("left_skirt_panel", CubeListBuilder.create().texOffs(16, 32).mirror(true).addBox(-3.0F, 1.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p_body_robe_robe_front_flap_upper_front_flap_lower = p_body_robe_robe_front_flap_upper.addOrReplaceChild("front_flap_lower", CubeListBuilder.create().texOffs(28, 55).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(42, 55).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_robe_robe_back_flap_upper_back_flap_lower = p_body_robe_robe_back_flap_upper.addOrReplaceChild("back_flap_lower", CubeListBuilder.create().texOffs(28, 55).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(42, 55).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_right_arm_robe_right_sleeve_right_mantle_right_mantle_r1 = p_right_arm_robe_right_sleeve_right_mantle.addOrReplaceChild("right_mantle_r1", CubeListBuilder.create().texOffs(36, 44).mirror(false).addBox(1.0F, -2.0F, -3.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.5F, -2.75F, 0.0F, 0.0F, 0.0F, -0.3491F));
        PartDefinition p_right_arm_robe_right_sleeve_right_mantle_right_mantle_r2 = p_right_arm_robe_right_sleeve_right_mantle.addOrReplaceChild("right_mantle_r2", CubeListBuilder.create().texOffs(50, 45).mirror(false).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(-1.0F, -1.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
