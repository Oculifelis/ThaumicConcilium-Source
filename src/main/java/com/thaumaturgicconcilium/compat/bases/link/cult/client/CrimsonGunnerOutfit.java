package com.thaumaturgicconcilium.compat.bases.link.cult.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.AbstractTTArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.ClericArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.CrimsonBootsModel;
import com.leclowndu93150.thaumaturge.client.model.gear.RangerArmorModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.compat.bases.link.cult.CrimsonGunner;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** What a cultist with a gun wears: the ranger's trousers, the crimson boots, its own coat and headwear, and gloved hands. */
final class CrimsonGunnerOutfit extends RenderLayer<CrimsonGunner, HumanoidModel<CrimsonGunner>> {
    /** One cultist's outfit: its model, its sheets, whose gloves it wears, whether it has the cleric's hood, and whether its glow follows its aim. */
    record Look(ModelLayerLocation outfit, ResourceLocation coat, ResourceLocation glow, ResourceLocation hands, boolean hood, boolean watches) {
        private static Look of(String name, String hands, boolean hood, boolean watches) {
            return new Look(layer(name, "outfit"), sheet(name), sheet(name + "_glow"), sheet(hands + "_hands"), hood, watches);
        }
    }

    static final ModelLayerLocation BODY = layer("crimson_gunner", "main");
    static final ModelLayerLocation HANDS = layer("crimson_gunner", "hands");
    static final Look DUELIST = Look.of("crimson_duelist", "crimson_duelist", false, false);
    static final Look SEER = Look.of("crimson_seer", "crimson_duelist", false, true);
    static final Look BLOODLETTER = Look.of("crimson_bloodletter", "crimson_bloodletter", true, false);

    private static final int DIM = 0xFF5A5A5A;
    private static final ResourceLocation HOOD_SHEET =
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/models/armor/cultist_robe_layer_1.png");
    private static final ResourceLocation LEGS_SHEET =
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/models/armor/cultist_ranger_layer_2.png");
    private static final ResourceLocation BOOTS_SHEET =
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/models/armor/cultist_boots_layer_1.png");

    private final RangerArmorModel legs;
    private final CrimsonBootsModel boots;
    private final HumanoidModel<CrimsonGunner> outfit;
    private final HumanoidModel<CrimsonGunner> hands;

    private final Look look;
    private final ClericArmorModel hood;

    private static ModelLayerLocation layer(String name, String part) {
        return new ModelLayerLocation(ThaumaturgicConcilium.id(name), part);
    }

    private static ResourceLocation sheet(String name) {
        return ThaumaturgicConcilium.id("textures/entity/" + name + ".png");
    }

    CrimsonGunnerOutfit(RenderLayerParent<CrimsonGunner, HumanoidModel<CrimsonGunner>> parent, EntityModelSet models, Look look) {
        super(parent);
        this.look = look;
        hood = look.hood() ? new ClericArmorModel(models.bakeLayer(TTModelLayers.CLERIC_ARMOR_HEAD)) : null;
        legs = new RangerArmorModel(models.bakeLayer(TTModelLayers.RANGER_ARMOR_LEGS));
        legs.body.visible = false;
        boots = new CrimsonBootsModel(models.bakeLayer(TTModelLayers.CRIMSON_BOOTS));
        outfit = new HumanoidModel<>(models.bakeLayer(look.outfit()));
        hands = new HumanoidModel<>(models.bakeLayer(HANDS));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, CrimsonGunner mob, float limb, float limbAmount, float partial, float age,
            float yaw, float pitch) {
        if (mob.isInvisible()) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0.0F);
        draw(legs, RenderType.armorCutoutNoCull(LEGS_SHEET), pose, buffers, light, overlay, mob, limb, limbAmount, age, yaw, pitch);
        draw(boots, RenderType.armorCutoutNoCull(BOOTS_SHEET), pose, buffers, light, overlay, mob, limb, limbAmount, age, yaw, pitch);
        draw(hands, RenderType.entityCutout(look.hands()), pose, buffers, light, overlay, mob, limb, limbAmount, age, yaw, pitch);
        draw(outfit, RenderType.entityCutout(look.coat()), pose, buffers, light, overlay, mob, limb, limbAmount, age, yaw, pitch);
        if (hood != null) draw(hood, RenderType.armorCutoutNoCull(HOOD_SHEET), pose, buffers, light, overlay, mob, limb, limbAmount, age, yaw, pitch);
        int aim = CrimsonGunnerRenderer.aim(mob);
        if (look.watches() && aim == CrimsonGunner.AIM_SHUT) return;
        outfit.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(look.glow())), 0xF00000, OverlayTexture.NO_OVERLAY,
                look.watches() && aim == CrimsonGunner.AIM_NONE ? DIM : -1);
    }

    /** The model in the body's pose. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void draw(HumanoidModel<?> model, RenderType type, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CrimsonGunner mob, float limb,
            float limbAmount, float age, float yaw, float pitch) {
        getParentModel().copyPropertiesTo((HumanoidModel) model);
        if (model instanceof AbstractTTArmorModel armor) armor.setupAnim(mob, limb, limbAmount, age, yaw, pitch);
        model.renderToBuffer(pose, buffers.getBuffer(type), light, overlay, -1);
    }

    /** The cultist's body with the arms cut at the cuff. The gloved hands are their own layer. */
    static LayerDefinition body() {
        MeshDefinition mesh = joints();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4F, 0F, -2F, 8F, 12F, 4F), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3F, -2F, -2F, 4F, 8F, 4F),
                PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1F, -2F, -2F, 4F, 8F, 4F),
                PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2F, 0F, -2F, 4F, 12F, 4F),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2F, 0F, -2F, 4F, 12F, 4F),
                PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition duelist() {
        MeshDefinition mesh = joints();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition right_arm = root.getChild("right_arm");
        PartDefinition left_arm = root.getChild("left_arm");
        PartDefinition right_leg = root.getChild("right_leg");
        PartDefinition left_leg = root.getChild("left_leg");
        head.addOrReplaceChild("d_head", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4F, -4F, -4F, 8F, 4F, 8F, new CubeDeformation(0.42F))
                .texOffs(0, 64).addBox(-3F, -5.2F, -4.2F, 6F, 1F, 0F),
                PartPose.ZERO);
        body.addOrReplaceChild("d_body", CubeListBuilder.create()
                .texOffs(53, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.35F))
                .texOffs(0, 57).addBox(-4F, 10F, -2F, 8F, 2F, 4F, new CubeDeformation(0.6F))
                .texOffs(110, 57).addBox(-1.5F, 9.5F, -3.1F, 3F, 3F, 1F, new CubeDeformation(-0.1F)),
                PartPose.ZERO);
        right_arm.addOrReplaceChild("d_right_arm", CubeListBuilder.create()
                .texOffs(33, 34).addBox(-3F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.3F))
                .texOffs(71, 47).addBox(-3F, 5F, -2F, 4F, 3F, 4F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        left_arm.addOrReplaceChild("d_left_arm", CubeListBuilder.create()
                .texOffs(50, 34).addBox(-1F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.3F))
                .texOffs(88, 47).addBox(-1F, 5F, -2F, 4F, 3F, 4F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        PartDefinition p_d_right_leg = right_leg.addOrReplaceChild("d_right_leg", CubeListBuilder.create(),
                PartPose.ZERO);
        left_leg.addOrReplaceChild("d_left_leg", CubeListBuilder.create(),
                PartPose.ZERO);
        PartDefinition p_hat = head.addOrReplaceChild("duel_hat", CubeListBuilder.create()
                .texOffs(72, 18).addBox(-4F, -5F, -4F, 8F, 5F, 8F, new CubeDeformation(0.4F))
                .texOffs(0, 0).addBox(-5F, 0F, -8F, 10F, 1F, 16F),
                PartPose.offsetAndRotation(0F, -6.6F, 0F, -0.1F, 0F, 0.04F));
        p_hat.addOrReplaceChild("hat_top", CubeListBuilder.create()
                .texOffs(46, 47).addBox(-3F, -0.6F, -3F, 6F, 1F, 6F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0F, -5.6F, 0F, 0.1F, 0F, 0F));
        p_hat.addOrReplaceChild("brim_r", CubeListBuilder.create()
                .texOffs(91, 0).addBox(-3F, -0.5F, -7F, 3F, 1F, 14F, new CubeDeformation(-0.02F)),
                PartPose.offsetAndRotation(-5F, 0.5F, 0F, 0F, 0F, 0.38F));
        p_hat.addOrReplaceChild("brim_l", CubeListBuilder.create()
                .texOffs(0, 18).addBox(0F, -0.5F, -7F, 3F, 1F, 14F, new CubeDeformation(-0.02F)),
                PartPose.offsetAndRotation(5F, 0.5F, 0F, 0F, 0F, -0.38F));
        PartDefinition p_plume = p_hat.addOrReplaceChild("plume", CubeListBuilder.create()
                .texOffs(28, 47).addBox(-0.5F, -5F, -1.5F, 1F, 5F, 3F),
                PartPose.offsetAndRotation(4.6F, -0.8F, 1F, -0.75F, 0.25F, 0.3F));
        PartDefinition p_plume2 = p_plume.addOrReplaceChild("plume2", CubeListBuilder.create()
                .texOffs(37, 47).addBox(-0.5F, -5F, -1.5F, 1F, 5F, 3F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0F, -4.6F, 0.2F, -0.55F, 0F, 0.1F));
        p_plume2.addOrReplaceChild("plume3", CubeListBuilder.create()
                .texOffs(84, 57).addBox(-0.5F, -3F, -1F, 1F, 3F, 2F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0F, -4.6F, 0.2F, -0.5F, 0F, 0.1F));
        body.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(91, 57).addBox(-4F, -2F, 2F, 8F, 3F, 1F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(0F, 0.2F, 0F, 0F, 0F, 0F));
        body.addOrReplaceChild("tail_br", CubeListBuilder.create()
                .texOffs(67, 34).addBox(-2.25F, 0F, -0.5F, 4F, 11F, 1F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(-2.3F, 11.6F, 2.35F, 0.14F, 0F, 0.05F));
        body.addOrReplaceChild("tail_sr", CubeListBuilder.create()
                .texOffs(50, 18).addBox(-0.5F, 0F, -2F, 1F, 10F, 4F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-4.5F, 11.6F, 0F, 0F, 0F, 0.17F));
        body.addOrReplaceChild("tail_fr", CubeListBuilder.create()
                .texOffs(89, 34).addBox(-1F, 0F, -0.5F, 2F, 10F, 1F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-3.3F, 11.6F, -2.45F, -0.098F, 0F, 0.1F));
        body.addOrReplaceChild("tail_bl", CubeListBuilder.create()
                .texOffs(78, 34).addBox(-2.25F, 0F, -0.5F, 4F, 11F, 1F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(2.3F, 11.6F, 2.35F, 0.14F, 0F, -0.05F));
        body.addOrReplaceChild("tail_sl", CubeListBuilder.create()
                .texOffs(61, 18).addBox(-0.5F, 0F, -2F, 1F, 10F, 4F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(4.5F, 11.6F, 0F, 0F, 0F, -0.17F));
        body.addOrReplaceChild("tail_fl", CubeListBuilder.create()
                .texOffs(96, 34).addBox(-1F, 0F, -0.5F, 2F, 10F, 1F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(3.3F, 11.6F, -2.45F, -0.098F, 0F, -0.1F));
        body.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(25, 57).addBox(-4F, 11F, -2F, 8F, 2F, 4F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        right_leg.addOrReplaceChild("thigh_r", CubeListBuilder.create()
                .texOffs(103, 34).addBox(-2F, 0.5F, -2F, 4F, 5F, 4F, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        left_leg.addOrReplaceChild("thigh_l", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-2F, 0.5F, -2F, 4F, 5F, 4F, new CubeDeformation(0.34F)),
                PartPose.ZERO);
        p_d_right_leg.addOrReplaceChild("holster", CubeListBuilder.create()
                .texOffs(17, 47).addBox(-1.2F, 0F, -1.5F, 2F, 6F, 3F)
                .texOffs(73, 57).addBox(-1.2F, -0.4F, -1.5F, 2F, 3F, 3F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-2.3F, 0.8F, 0.2F, 0.12F, 0F, 0.12F));
        body.addOrReplaceChild("bandf", CubeListBuilder.create()
                .texOffs(105, 18).addBox(-1F, -6F, -0.5F, 2F, 12F, 1F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 5.4F, -2.62F, 0F, 0F, 0.72F));
        body.addOrReplaceChild("bandb", CubeListBuilder.create()
                .texOffs(112, 18).addBox(-1F, -6F, -0.5F, 2F, 12F, 1F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 5.4F, 2.62F, 0F, 0F, 0.72F));
        PartDefinition p_cape = left_arm.addOrReplaceChild("cape", CubeListBuilder.create()
                .texOffs(50, 57).addBox(-3.5F, -0.4F, -2.5F, 6F, 1F, 5F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(1F, -2.1F, 0F, 0F, 0F, 0F));
        p_cape.addOrReplaceChild("cape_b", CubeListBuilder.create()
                .texOffs(35, 18).addBox(-3.2F, 0.05F, -0.5F, 6F, 13F, 1F, new CubeDeformation(-0.03F)),
                PartPose.offsetAndRotation(-0.6F, 0.2F, 2.7F, 0.12F, 0F, 0F));
        p_cape.addOrReplaceChild("cape_s", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-0.5F, 0F, -2.5F, 1F, 11F, 5F),
                PartPose.offsetAndRotation(2.4F, 0.2F, 0F, 0F, 0F, -0.13F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition seer() {
        MeshDefinition mesh = joints();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition right_arm = root.getChild("right_arm");
        PartDefinition left_arm = root.getChild("left_arm");
        PartDefinition right_leg = root.getChild("right_leg");
        PartDefinition left_leg = root.getChild("left_leg");
        head.addOrReplaceChild("d_head", CubeListBuilder.create()
                .texOffs(17, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.3F)),
                PartPose.ZERO);
        PartDefinition p_d_body = body.addOrReplaceChild("d_body", CubeListBuilder.create()
                .texOffs(50, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.35F))
                .texOffs(16, 41).addBox(-4F, 10F, -2F, 8F, 2F, 4F, new CubeDeformation(0.6F)),
                PartPose.ZERO);
        right_arm.addOrReplaceChild("d_right_arm", CubeListBuilder.create()
                .texOffs(75, 0).addBox(-3F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.3F))
                .texOffs(101, 31).addBox(-3F, 5F, -2F, 4F, 3F, 4F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        PartDefinition p_d_left_arm = left_arm.addOrReplaceChild("d_left_arm", CubeListBuilder.create()
                .texOffs(92, 0).addBox(-1F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.3F))
                .texOffs(28, 31).addBox(-1F, 4F, -2F, 4F, 4F, 4F, new CubeDeformation(0.56F)),
                PartPose.ZERO);
        PartDefinition p_d_right_leg = right_leg.addOrReplaceChild("d_right_leg", CubeListBuilder.create(),
                PartPose.ZERO);
        left_leg.addOrReplaceChild("d_left_leg", CubeListBuilder.create(),
                PartPose.ZERO);
        head.addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(11, 18).addBox(-4F, 0F, -0.5F, 8F, 9F, 1F, new CubeDeformation(0.03F)),
                PartPose.offsetAndRotation(0F, -8F, -4.8F, 0.05F, 0F, 0F));
        head.addOrReplaceChild("cheek_r", CubeListBuilder.create()
                .texOffs(45, 31).addBox(-1F, 0F, -0.1F, 1F, 6F, 2F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-3.9F, -6.9F, -4.8F, 0F, 0.45F, 0F));
        head.addOrReplaceChild("cheek_l", CubeListBuilder.create()
                .texOffs(52, 31).addBox(0F, 0F, -0.1F, 1F, 6F, 2F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(3.9F, -6.9F, -4.8F, 0F, -0.45F, 0F));
        PartDefinition p_tie = head.addOrReplaceChild("tie", CubeListBuilder.create()
                .texOffs(87, 41).addBox(-1.5F, -1F, -0.6F, 3F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -5.4F, 4.6F, 0.5F, 0F, 0F));
        PartDefinition p_tail1 = p_tie.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(118, 31).addBox(-1F, 0F, -1F, 2F, 5F, 2F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0F, 0.6F, 0.6F, 0F, 0F, 0F));
        p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(0, 41).addBox(-1F, 0F, -1F, 2F, 5F, 2F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, -0.3F, 0F, 0F));
        p_tie.addOrReplaceChild("ribbon_r", CubeListBuilder.create()
                .texOffs(77, 41).addBox(-0.5F, 0F, 0F, 1F, 5F, 1F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(-1.2F, 0.5F, 1.2F, 0.1F, 0F, 0.35F));
        body.addOrReplaceChild("collar_r", CubeListBuilder.create()
                .texOffs(30, 18).addBox(-0.5F, -4F, -2F, 1F, 5F, 5F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-4.1F, 0.8F, -1.2F, 0F, -0.3F, -0.22F));
        p_tie.addOrReplaceChild("ribbon_l", CubeListBuilder.create()
                .texOffs(82, 41).addBox(-0.5F, 0F, 0F, 1F, 5F, 1F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(1.2F, 0.5F, 1.2F, 0.1F, 0F, -0.35F));
        body.addOrReplaceChild("collar_l", CubeListBuilder.create()
                .texOffs(43, 18).addBox(-0.5F, -4F, -2F, 1F, 5F, 5F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(4.1F, 0.8F, -1.2F, 0F, 0.3F, 0.22F));
        p_d_left_arm.addOrReplaceChild("spaul0", CubeListBuilder.create()
                .texOffs(7, 31).addBox(-2.5F, 0F, -2.5F, 5F, 3F, 5F, new CubeDeformation(0.45F)),
                PartPose.offsetAndRotation(1F, -3F, 0F, 0F, 0F, 0.2F));
        p_d_left_arm.addOrReplaceChild("spaul1", CubeListBuilder.create()
                .texOffs(59, 31).addBox(-2F, 0F, -2.5F, 5F, 2F, 5F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(1F, -0.6F, 0F, 0F, 0F, 0.12F));
        p_d_left_arm.addOrReplaceChild("spaul2", CubeListBuilder.create()
                .texOffs(80, 31).addBox(-2F, 0F, -2.5F, 5F, 2F, 5F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(1F, 1.6F, 0F, 0F, 0F, 0.06F));
        body.addOrReplaceChild("tail_br", CubeListBuilder.create()
                .texOffs(56, 18).addBox(-2.25F, 0F, -0.5F, 4F, 9F, 1F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(-2.3F, 11.6F, 2.35F, 0.14F, 0F, 0.05F));
        body.addOrReplaceChild("tail_sr", CubeListBuilder.create()
                .texOffs(109, 0).addBox(-0.5F, 0F, -2F, 1F, 8F, 4F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-4.5F, 11.6F, 0F, 0F, 0F, 0.17F));
        body.addOrReplaceChild("tail_bl", CubeListBuilder.create()
                .texOffs(67, 18).addBox(-2.25F, 0F, -0.5F, 4F, 9F, 1F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(2.3F, 11.6F, 2.35F, 0.14F, 0F, -0.05F));
        body.addOrReplaceChild("tail_sl", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-0.5F, 0F, -2F, 1F, 8F, 4F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(4.5F, 11.6F, 0F, 0F, 0F, -0.17F));
        body.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(41, 41).addBox(-4F, 11F, -2F, 8F, 2F, 4F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        right_leg.addOrReplaceChild("thigh_r", CubeListBuilder.create()
                .texOffs(78, 18).addBox(-2F, 0.5F, -2F, 4F, 5F, 4F, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        left_leg.addOrReplaceChild("thigh_l", CubeListBuilder.create()
                .texOffs(95, 18).addBox(-2F, 0.5F, -2F, 4F, 5F, 4F, new CubeDeformation(0.34F)),
                PartPose.ZERO);
        p_d_body.addOrReplaceChild("sash_a", CubeListBuilder.create()
                .texOffs(0, 31).addBox(-1F, 0F, -0.5F, 2F, 8F, 1F),
                PartPose.offsetAndRotation(1.8F, 11.2F, -2.75F, -0.1F, 0F, 0.1F));
        p_d_body.addOrReplaceChild("sash_b", CubeListBuilder.create()
                .texOffs(9, 41).addBox(-1F, 0F, -0.5F, 2F, 6F, 1F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(3.4F, 11.2F, -3.05F, -0.1F, 0F, -0.1F));
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, 0F, -0.5F, 7F, 16F, 1F),
                PartPose.offsetAndRotation(2.4F, 0.6F, 3.1F, 0.14F, 0F, -0.1F));
        body.addOrReplaceChild("chain", CubeListBuilder.create()
                .texOffs(98, 41).addBox(-4F, -0.5F, -0.5F, 8F, 1F, 1F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-0.6F, 2.2F, -2.65F, 0F, 0F, -0.35F));
        p_d_right_leg.addOrReplaceChild("holster", CubeListBuilder.create()
                .texOffs(112, 18).addBox(-1.2F, 0F, -1.5F, 2F, 6F, 3F)
                .texOffs(66, 41).addBox(-1.2F, -0.4F, -1.5F, 2F, 3F, 3F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-2.3F, 0.8F, 0.2F, 0.12F, 0F, 0.12F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition bloodletter() {
        MeshDefinition mesh = joints();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition right_arm = root.getChild("right_arm");
        PartDefinition left_arm = root.getChild("left_arm");
        PartDefinition right_leg = root.getChild("right_leg");
        PartDefinition left_leg = root.getChild("left_leg");
        head.addOrReplaceChild("d_head", CubeListBuilder.create()
                .texOffs(9, 40).addBox(-3F, -4.8F, -4.55F, 6F, 1F, 0F),
                PartPose.ZERO);
        body.addOrReplaceChild("d_body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.35F))
                .texOffs(62, 30).addBox(-4F, 10F, -2F, 8F, 2F, 4F, new CubeDeformation(0.6F))
                .texOffs(0, 40).addBox(-1.5F, 9.5F, -3.1F, 3F, 3F, 1F, new CubeDeformation(-0.1F)),
                PartPose.ZERO);
        PartDefinition p_d_right_arm = right_arm.addOrReplaceChild("d_right_arm", CubeListBuilder.create()
                .texOffs(97, 0).addBox(-3F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.3F))
                .texOffs(28, 30).addBox(-3F, 5F, -2F, 4F, 3F, 4F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        PartDefinition p_d_left_arm = left_arm.addOrReplaceChild("d_left_arm", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-1F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.3F))
                .texOffs(45, 30).addBox(-1F, 5F, -2F, 4F, 3F, 4F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        PartDefinition p_d_right_leg = right_leg.addOrReplaceChild("d_right_leg", CubeListBuilder.create(),
                PartPose.ZERO);
        left_leg.addOrReplaceChild("d_left_leg", CubeListBuilder.create(),
                PartPose.ZERO);
        body.addOrReplaceChild("collar_r", CubeListBuilder.create()
                .texOffs(31, 17).addBox(-0.5F, -4F, -2F, 1F, 5F, 6F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-3.9F, 0.6F, -1.5F, 0F, -0.35F, -0.2F));
        p_d_right_arm.addOrReplaceChild("mantle_r", CubeListBuilder.create()
                .texOffs(61, 17).addBox(-2.8F, 0F, -3F, 5F, 4F, 6F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-0.4F, -2.4F, 0F, 0F, 0F, -0.18F));
        body.addOrReplaceChild("collar_l", CubeListBuilder.create()
                .texOffs(46, 17).addBox(-0.5F, -4F, -2F, 1F, 5F, 6F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(3.9F, 0.6F, -1.5F, 0F, 0.35F, 0.2F));
        p_d_left_arm.addOrReplaceChild("mantle_l", CubeListBuilder.create()
                .texOffs(84, 17).addBox(-2.4F, 0F, -3F, 5F, 4F, 6F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.4F, -2.4F, 0F, 0F, 0F, 0.18F));
        body.addOrReplaceChild("tail_br", CubeListBuilder.create()
                .texOffs(47, 0).addBox(-2.25F, 0F, -0.5F, 4F, 12F, 1F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(-2.3F, 11.6F, 2.35F, 0.1F, 0F, 0.05F));
        body.addOrReplaceChild("tail_sr", CubeListBuilder.create()
                .texOffs(25, 0).addBox(-0.5F, 0F, -2F, 1F, 11F, 4F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-4.5F, 11.6F, 0F, 0F, 0F, 0.17F));
        body.addOrReplaceChild("tail_fr", CubeListBuilder.create()
                .texOffs(17, 17).addBox(-1F, 0F, -0.5F, 2F, 11F, 1F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-3.3F, 11.6F, -2.45F, -0.07F, 0F, 0.1F));
        body.addOrReplaceChild("tail_bl", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-2.25F, 0F, -0.5F, 4F, 12F, 1F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(2.3F, 11.6F, 2.35F, 0.1F, 0F, -0.05F));
        body.addOrReplaceChild("tail_sl", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-0.5F, 0F, -2F, 1F, 11F, 4F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(4.5F, 11.6F, 0F, 0F, 0F, -0.17F));
        body.addOrReplaceChild("tail_fl", CubeListBuilder.create()
                .texOffs(24, 17).addBox(-1F, 0F, -0.5F, 2F, 11F, 1F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(3.3F, 11.6F, -2.45F, -0.07F, 0F, -0.1F));
        body.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(87, 30).addBox(-4F, 11F, -2F, 8F, 2F, 4F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        right_leg.addOrReplaceChild("thigh_r", CubeListBuilder.create()
                .texOffs(107, 17).addBox(-2F, 0.5F, -2F, 4F, 5F, 4F, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        left_leg.addOrReplaceChild("thigh_l", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-2F, 0.5F, -2F, 4F, 5F, 4F, new CubeDeformation(0.34F)),
                PartPose.ZERO);
        p_d_right_leg.addOrReplaceChild("holster", CubeListBuilder.create()
                .texOffs(17, 30).addBox(-1.2F, 0F, -1.5F, 2F, 6F, 3F)
                .texOffs(112, 30).addBox(-1.2F, -0.4F, -1.5F, 2F, 3F, 3F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-2.3F, 0.8F, 0.2F, 0.12F, 0F, 0.12F));
        body.addOrReplaceChild("bandxf", CubeListBuilder.create()
                .texOffs(69, 0).addBox(-1F, -6F, -0.5F, 2F, 12F, 1F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 5.4F, -2.62F, 0F, 0F, 0.72F));
        body.addOrReplaceChild("bandxb", CubeListBuilder.create()
                .texOffs(76, 0).addBox(-1F, -6F, -0.5F, 2F, 12F, 1F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 5.4F, 2.62F, 0F, 0F, 0.72F));
        body.addOrReplaceChild("bandyf", CubeListBuilder.create()
                .texOffs(83, 0).addBox(-1F, -6F, -0.5F, 2F, 12F, 1F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 5.4F, -2.95F, 0F, 0F, -0.72F));
        body.addOrReplaceChild("bandyb", CubeListBuilder.create()
                .texOffs(90, 0).addBox(-1F, -6F, -0.5F, 2F, 12F, 1F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0F, 5.4F, 2.95F, 0F, 0F, -0.72F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition hands() {
        MeshDefinition mesh = joints();
        PartDefinition root = mesh.getRoot();
        PartDefinition right_arm = root.getChild("right_arm");
        PartDefinition left_arm = root.getChild("left_arm");
        right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(21, 10).addBox(-2F, 7.5F, -1.5F, 2F, 2F, 3F)
                .texOffs(43, 10).addBox(-2F, 9.5F, -1.5F, 2F, 1F, 3F)
                .texOffs(22, 17).addBox(-2F, 10.5F, -1.5F, 1F, 1F, 2F)
                .texOffs(36, 17).addBox(-1F, 8F, -2.5F, 1F, 2F, 1F),
                PartPose.ZERO);
        left_arm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(32, 10).addBox(0F, 7.5F, -1.5F, 2F, 2F, 3F)
                .texOffs(54, 10).addBox(0F, 9.5F, -1.5F, 2F, 1F, 3F)
                .texOffs(29, 17).addBox(1F, 10.5F, -1.5F, 1F, 1F, 2F)
                .texOffs(41, 17).addBox(0F, 8F, -2.5F, 1F, 2F, 1F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static MeshDefinition joints() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12F, 0F));
        return mesh;
    }
}
