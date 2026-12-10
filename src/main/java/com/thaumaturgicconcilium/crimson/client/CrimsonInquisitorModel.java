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
 * The Crimson Inquisitor: the cult biped with its hood, goggles, breastplate, tabard, boots and brand built in.
 * Built from the art's model_spec.json on a 128x64 sheet; a HumanoidModel bakes it, so the walk, arm poses
 * and held items work as on any biped.
 */
public final class CrimsonInquisitorModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("crimson_inquisitor"), "main");

    private CrimsonInquisitorModel() {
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
        PartDefinition p_head_hood = p_head.addOrReplaceChild("hood", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_goggles = p_head.addOrReplaceChild("goggles", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_breastplate = p_body.addOrReplaceChild("breastplate", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_tabard = p_body.addOrReplaceChild("tabard", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_leg_tabard = p_right_leg.addOrReplaceChild("tabard", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_leg_tabard = p_left_leg.addOrReplaceChild("tabard", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_leg_boots = p_right_leg.addOrReplaceChild("boots", CubeListBuilder.create().texOffs(100, 16).mirror(false).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_leg_boots = p_left_leg.addOrReplaceChild("boots", CubeListBuilder.create().texOffs(100, 16).mirror(true).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_brand = p_body.addOrReplaceChild("brand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood = p_head_hood.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(64, 0).mirror(false).addBox(-4.5F, -5.5F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_goggles_helmet = p_head_goggles.addOrReplaceChild("helmet", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_breastplate_chestplate = p_body_breastplate.addOrReplaceChild("chestplate", CubeListBuilder.create().texOffs(98, 32).mirror(false).addBox(-4.0F, -8.0F, -8.0F, 8.0F, 8.0F, 2.0F, new CubeDeformation(-0.25F)).texOffs(64, 18).mirror(false).addBox(-4.0F, -8.0F, -2.0F, 8.0F, 10.0F, 2.0F, new CubeDeformation(-0.25F)).texOffs(0, 43).mirror(false).addBox(-4.0F, -1.5F, -8.25F, 8.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F)).texOffs(64, 30).mirror(false).addBox(-5.0F, -3.0F, -7.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.5F)).texOffs(64, 30).mirror(false).addBox(-5.0F, -8.0F, -7.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(0.0F, 9.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_tabard_hip = p_body_tabard.addOrReplaceChild("hip", CubeListBuilder.create().texOffs(0, 32).mirror(false).addBox(-5.0F, 9.5F, -3.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(-0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_right_leg_tabard_right_pant = p_right_leg_tabard.addOrReplaceChild("right_pant", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_left_leg_tabard_left_pant = p_left_leg_tabard.addOrReplaceChild("left_pant", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_brand_brand = p_body_brand.addOrReplaceChild("brand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 15.0F, -3.9F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood_hood_r1 = p_head_hood_hood.addOrReplaceChild("hood_r1", CubeListBuilder.create().texOffs(112, 42).mirror(false).addBox(-4.0F, -5.0F, -1.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.0F, 3.0F, 4.5F, -0.48F, 0.0F, 0.0F));
        PartDefinition p_head_hood_hood_hood_r2 = p_head_hood_hood.addOrReplaceChild("hood_r2", CubeListBuilder.create().texOffs(66, 41).mirror(false).addBox(-4.0F, -5.0F, -1.0F, 5.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.5F, 1.0F, 4.0F, -0.2618F, 0.0F, 0.0F));
        PartDefinition p_head_goggles_helmet_mask = p_head_goggles_helmet.addOrReplaceChild("mask", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.5F, -4.0F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_body_tabard_hip_scabbard = p_body_tabard_hip.addOrReplaceChild("scabbard", CubeListBuilder.create().texOffs(100, 0).mirror(false).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(-1.2F)),
                PartPose.offsetAndRotation(5.0F, 11.0F, 0.0F, -1.4835F, -0.2618F, 1.5708F));
        PartDefinition p_body_tabard_hip_tabard_front = p_body_tabard_hip.addOrReplaceChild("tabard_front", CubeListBuilder.create().texOffs(98, 42).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 11.25F, -3.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_tabard_hip_tabard_back = p_body_tabard_hip.addOrReplaceChild("tabard_back", CubeListBuilder.create().texOffs(98, 42).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 10.75F, 3.0F, -0.0873F, 3.1416F, 0.0F));
        PartDefinition p_right_leg_tabard_right_pant_right_cuff = p_right_leg_tabard_right_pant.addOrReplaceChild("right_cuff", CubeListBuilder.create().texOffs(50, 41).mirror(false).addBox(-7.0F, -6.0F, -1.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(2.3065F, 6.4992F, -2.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_right_leg_tabard_right_pant_right_shin = p_right_leg_tabard_right_pant.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(34, 32).mirror(false).addBox(-3.1F, 2.75F, -3.0F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.51F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_right_leg_tabard_right_pant_pouch = p_right_leg_tabard_right_pant.addOrReplaceChild("pouch", CubeListBuilder.create().texOffs(82, 41).mirror(false).addBox(-3.0F, -4.25F, -1.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(-4.0F, 4.0F, -1.75F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p_left_leg_tabard_left_pant_left_cuff = p_left_leg_tabard_left_pant.addOrReplaceChild("left_cuff", CubeListBuilder.create().texOffs(50, 41).mirror(true).addBox(5.0F, -6.0F, -1.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(-2.3065F, 6.4992F, -2.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p_left_leg_tabard_left_pant_left_shin = p_left_leg_tabard_left_pant.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(34, 32).mirror(true).addBox(1.1F, 2.75F, -3.0F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.51F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p_body_brand_brand_p = p_body_brand_brand.addOrReplaceChild("p", CubeListBuilder.create().texOffs(24, 49).mirror(false).addBox(-2.5F, -1.5F, -0.5F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p_head_goggles_helmet_mask_goggles = p_head_goggles_helmet_mask.addOrReplaceChild("goggles", CubeListBuilder.create().texOffs(0, 49).mirror(false).addBox(-8.0F, -1.5F, -0.5F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 49).mirror(false).addBox(-4.0F, -1.5F, -0.5F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-0.5F, 2.0F, 0.5F, 0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_tabard_hip_tabard_front_tabard_front_hem = p_body_tabard_hip_tabard_front.addOrReplaceChild("tabard_front_hem", CubeListBuilder.create().texOffs(10, 49).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(36, 49).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_body_tabard_hip_tabard_back_tabard_back_hem = p_body_tabard_hip_tabard_back.addOrReplaceChild("tabard_back_hem", CubeListBuilder.create().texOffs(10, 49).mirror(false).addBox(-3.0F, -0.25F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)).texOffs(36, 49).mirror(false).addBox(-2.5F, 2.25F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.0873F, 0.0F, 0.0F));
        PartDefinition p_right_leg_tabard_right_pant_pouch_pouch_knot = p_right_leg_tabard_right_pant_pouch.addOrReplaceChild("pouch_knot", CubeListBuilder.create().texOffs(36, 43).mirror(false).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.6F)),
                PartPose.offsetAndRotation(-1.0F, -4.0F, 1.0F, 0.0F, -0.7854F, 0.0F));
        PartDefinition p_right_leg_tabard_right_pant_pouch_pouch_flap = p_right_leg_tabard_right_pant_pouch.addOrReplaceChild("pouch_flap", CubeListBuilder.create().texOffs(20, 43).mirror(false).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.5F)),
                PartPose.offsetAndRotation(-1.15F, -5.25F, 1.0F, 0.0F, 0.0F, -0.1745F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
