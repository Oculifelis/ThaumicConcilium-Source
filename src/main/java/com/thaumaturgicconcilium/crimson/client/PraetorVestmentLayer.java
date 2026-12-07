package com.thaumaturgicconcilium.crimson.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.PraetorArmorModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Crimson Praetor's vestments (tools/art_cult_r4.py option B): Thaumaturge's Praetor chest plates, boss and
 * pauldrons with the tabard and cape dyed black-violet over their gold glyphs, on our cowl, robe, belt, sleeves, bell
 * cuffs and split skirts to the ground. The banner, the grilled gorget and the loose vestments of the Praetor set are
 * left out. The Summoner's own void flame ({@link SummonerVestmentLayer#handFlame}) burns over each hand; while it
 * chants both arms go up and the flames grow as the Summoner's does, so the chant reads from across a fight.
 */
public class PraetorVestmentLayer<S extends CultRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("praetor_vestments"), "main");
    static final Identifier TEXTURE = ThaumaturgicConcilium.id("textures/entity/crimson_cult_vestments.png");
    static final Identifier GLOW = ThaumaturgicConcilium.id("textures/entity/crimson_cult_vestments_glow.png");
    private static final Identifier PLATE = equipment("humanoid/cultist_leader");
    private static final Identifier PLATE_CLOTH = equipment("humanoid/cultist_leader_cloth");
    /** The left hand's flame runs this many ticks ahead of the right, so the two never flicker in step. */
    private static final float LEFT_FLAME_PHASE = 37.0F;

    private final HumanoidModel<S> model;
    private final CultWorn<S> plate;
    private final RenderType base = RenderTypes.entityCutout(TEXTURE);
    private final RenderType glow = RenderTypes.eyes(GLOW);
    private final RenderType plateBase = RenderTypes.armorCutoutNoCull(PLATE);
    private final RenderType plateCloth = RenderTypes.armorCutoutNoCull(PLATE_CLOTH);

    public PraetorVestmentLayer(RenderLayerParent<S, M> parent, EntityModelSet models) {
        super(parent);
        this.model = new Posed<>(models.bakeLayer(LAYER));
        ModelPart chest = models.bakeLayer(TTModelLayers.PRAETOR_ARMOR_CHEST);
        ModelPart chestplate = chest.getChild("body").getChild("chestplate");
        for (String hidden : new String[]{"banner", "chestplate_r1", "right_vestment_upper", "left_vestment_upper"}) {
            chestplate.getChild(hidden).visible = false;
        }
        chest.getChild("right_arm").getChild("right_shoulder").skipDraw = true;
        chest.getChild("left_arm").getChild("left_shoulder").skipDraw = true;
        this.plate = new CultWorn<>(new PraetorArmorModel(chest), PraetorVestmentLayer::holdPose);
    }

    static Identifier equipment(String file) {
        return Identifier.fromNamespaceAndPath("thaumaturge", "textures/entity/equipment/" + file + ".png");
    }

    /** While chanting, both arms raised high and spread apart so the face stays in view, swaying slowly. */
    public static void holdPose(HumanoidRenderState state, HumanoidModel<?> m) {
        if (!(state instanceof CultRenderState s) || !s.chanting) {
            return;
        }
        float sway = Mth.sin(state.ageInTicks * 0.12F) * 0.08F;
        m.rightArm.xRot = -2.75F + sway;
        m.rightArm.yRot = -0.1F;
        m.rightArm.zRot = -0.45F;
        m.leftArm.xRot = -2.75F - sway;
        m.leftArm.yRot = 0.1F;
        m.leftArm.zRot = 0.45F;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        // GEN-BEGIN art_cult_r5 praetor (tools/art_cult_r5.py writes this block)
        PartDefinition p_cowl = head.addOrReplaceChild("cowl", CubeListBuilder.create()
                        .texOffs(17, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.75F))
                        .texOffs(38, 54).addBox(-4.5F, -9F, -5.3F, 9F, 1F, 2F)
                        .texOffs(0, 44).addBox(-5.1F, -8.2F, -5.1F, 1F, 7F, 2F)
                        .texOffs(7, 44).addBox(4.1F, -8.2F, -5.1F, 1F, 7F, 2F)
                        .texOffs(106, 33).addBox(-4F, -6.5F, 4.4F, 8F, 8F, 1F, new CubeDeformation(0.3F))
                        .texOffs(61, 54).addBox(-2.5F, -4.5F, -4.3F, 5F, 1F, 0F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_cowl_peak = p_cowl.addOrReplaceChild("cowl_peak", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, -8.4F, 2.5F, -0.55F, 0F, 0F));
        PartDefinition p_vest = body.addOrReplaceChild("vest", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.4F))
                        .texOffs(0, 54).addBox(-4F, 9F, -2F, 8F, 2F, 4F, new CubeDeformation(0.65F))
                        .texOffs(33, 33).addBox(-4.5F, 10F, -3F, 9F, 4F, 6F, new CubeDeformation(0.2F)),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_sash = body.addOrReplaceChild("sash", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0.62F));
        PartDefinition p_tabard_front = body.addOrReplaceChild("tabard_front", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 11.2F, -2.75F, 0F, 0F, 0F));
        PartDefinition p_tabard_back = body.addOrReplaceChild("tabard_back", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 11.2F, 2.75F, 0F, 0F, 0F));
        PartDefinition p_right_sleeve = right_arm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-3F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.35F))
                        .texOffs(34, 20).addBox(-4F, 5.5F, -3F, 6F, 5F, 6F, new CubeDeformation(0.15F)),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_sleeve = left_arm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                        .texOffs(17, 20).addBox(-1F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.35F))
                        .texOffs(59, 20).addBox(-2F, 5.5F, -3F, 6F, 5F, 6F, new CubeDeformation(0.15F)),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_skirt = right_leg.addOrReplaceChild("right_skirt", CubeListBuilder.create()
                        .texOffs(75, 0).addBox(-2.3F, -1F, -2.5F, 4F, 10F, 5F)
                        .texOffs(64, 33).addBox(-2.8F, 9F, -3F, 4F, 3F, 6F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_skirt = left_leg.addOrReplaceChild("left_skirt", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-1.7F, -1F, -2.5F, 4F, 10F, 5F)
                        .texOffs(85, 33).addBox(-1.2F, 9F, -3F, 4F, 3F, 6F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        // GEN-END art_cult_r5 praetor
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (state.isInvisible) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        collector.order(1).submitModel(plate, state, pose, plateBase, light, overlay, -1, null, state.outlineColor, null);
        collector.order(1).submitModel(model, state, pose, base, light, overlay, state.outlineColor, null);
        collector.order(2).submitModel(plate, state, pose, plateCloth, light, overlay, SummonerVestmentLayer.VEIL_DYE, null,
                state.outlineColor, null);
        collector.order(3).submitModel(model, state, pose, glow, 0xF00000, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        model.setupAnim(state);
        Vector3f camera = VeilFlame.camera(pose);
        List<VeilFlame.Quad> quads = new ArrayList<>(
                SummonerVestmentLayer.handFlame(model.rightArm, -1.0F, state.ageInTicks, state.chanting, camera));
        quads.addAll(SummonerVestmentLayer.handFlame(model.leftArm, 1.0F, state.ageInTicks + LEFT_FLAME_PHASE, state.chanting, camera));
        VeilRender.submit(pose, collector, quads);
    }

    /** The biped walk animation, then the chant pose. */
    private static final class Posed<S extends CultRenderState> extends HumanoidModel<S> {
        Posed(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(S state) {
            super.setupAnim(state);
            holdPose(state, this);
        }
    }
}
