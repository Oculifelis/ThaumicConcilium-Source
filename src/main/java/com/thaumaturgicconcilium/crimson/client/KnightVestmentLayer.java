package com.thaumaturgicconcilium.crimson.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.ClericArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.KnightArmorModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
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
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import com.thaumaturgicconcilium.crimson.CrimsonBulwark;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Crimson Knight's armour (tools/art_cult_r4.py option C): Thaumaturge's Knight arm plates and pauldrons, chest
 * plates with the crimson tabard and cape, tassets and hip plate; the Cleric hood dyed black-violet with our violet
 * eyes; our robe, skirts and hems underneath. The arms follow the render state, so the raised shield arm shows on the
 * plates too. Its shield is drawn by the usual held-item layer. While it casts its empowering spell, the empty main
 * hand rises ({@link #castPose}) and holds up the Summoner's spirit flame turned red; when the cast lands that flame
 * pours out of the hand along an arc to each empowered member ({@link FlameTrail}).
 */
public class KnightVestmentLayer<S extends CultRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("knight_vestments"), "main");
    private static final Identifier PLATE = PraetorVestmentLayer.equipment("humanoid/cultist_plate");
    private static final Identifier LEG_PLATE = PraetorVestmentLayer.equipment("humanoid_leggings/cultist_plate");
    private static final Identifier HOOD = PraetorVestmentLayer.equipment("humanoid/cultist_robe");
    private static final Identifier HOOD_CLOTH = PraetorVestmentLayer.equipment("humanoid/cultist_robe_cloth");

    /** Ticks the casting arm takes to rise. */
    public static final float CAST_RISE = 6.0F;
    /** Outer tint of the red flame's strands (the texture carries the red; white leaves it as painted). */
    public static final int RED_FLAME_TINT = 0xFFD0C8;
    /** Size of the red flame against the Summoner's resting flame. */
    public static final float RED_FLAME_SCALE = 0.85F;
    /** Ticks the hand flame takes to pour out once the cast lands. */
    public static final float POUR = 7.0F;
    /** Ticks the casting arm then takes to come down. */
    public static final float LOWER = 6.0F;
    /** Pixels above the palm that the flame stream leaves from. */
    public static final float TRAIL_LIFT = 3.0F;

    private final HumanoidModel<S> model;
    private final CultWorn<S> chest;
    private final CultWorn<S> legs;
    private final CultWorn<S> hood;
    private final RenderType base = RenderTypes.entityCutout(PraetorVestmentLayer.TEXTURE);
    private final RenderType glow = RenderTypes.eyes(PraetorVestmentLayer.GLOW);
    private final RenderType plate = RenderTypes.armorCutoutNoCull(PLATE);
    private final RenderType legPlate = RenderTypes.armorCutoutNoCull(LEG_PLATE);
    private final RenderType hoodBase = RenderTypes.armorCutoutNoCull(HOOD);
    private final RenderType hoodCloth = RenderTypes.armorCutoutNoCull(HOOD_CLOTH);

    public KnightVestmentLayer(RenderLayerParent<S, M> parent, EntityModelSet models) {
        super(parent);
        this.model = new Posed<>(models.bakeLayer(LAYER));
        this.chest = new CultWorn<>(new KnightArmorModel(models.bakeLayer(TTModelLayers.KNIGHT_ARMOR_CHEST)), KnightVestmentLayer::castPose);
        this.legs = new CultWorn<>(new KnightArmorModel(models.bakeLayer(TTModelLayers.KNIGHT_ARMOR_LEGS)), KnightVestmentLayer::castPose);
        this.hood = new CultWorn<>(new ClericArmorModel(models.bakeLayer(TTModelLayers.CLERIC_ARMOR_HEAD)), KnightVestmentLayer::castPose);
    }

    /** While casting, the main arm rises over {@link #CAST_RISE} ticks to hold the flame up, with the Summoner's slow bob. */
    public static void castPose(HumanoidRenderState state, HumanoidModel<?> m) {
        if (!(state instanceof CultRenderState s) || !s.chanting) {
            return;
        }
        float t = s.castProgress * s.castProgress * (3.0F - 2.0F * s.castProgress);
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        ModelPart arm = right ? m.rightArm : m.leftArm;
        float sign = right ? 1.0F : -1.0F;
        arm.xRot = Mth.lerp(t, arm.xRot, -2.7F + Mth.sin(state.ageInTicks * 0.08F) * 0.06F);
        arm.yRot = Mth.lerp(t, arm.yRot, -0.1F * sign);
        arm.zRot = Mth.lerp(t, arm.zRot, 0.1F * sign);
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
        // GEN-BEGIN art_cult_r5 knight (tools/art_cult_r5.py writes this block)
        PartDefinition p_cowl = head.addOrReplaceChild("cowl", CubeListBuilder.create()
                        .texOffs(61, 54).addBox(-2.5F, -4.7F, -4.62F, 5F, 1F, 0F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_cowl_peak = p_cowl.addOrReplaceChild("cowl_peak", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, -8.4F, 2.5F, -0.55F, 0F, 0F));
        PartDefinition p_vest = body.addOrReplaceChild("vest", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.5F))
                        .texOffs(0, 54).addBox(-4F, 9F, -2F, 8F, 2F, 4F, new CubeDeformation(0.65F)),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_sash = body.addOrReplaceChild("sash", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0.62F));
        PartDefinition p_tabard_front = body.addOrReplaceChild("tabard_front", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 11.2F, -2.75F, 0F, 0F, 0F));
        PartDefinition p_tabard_back = body.addOrReplaceChild("tabard_back", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 11.2F, 2.75F, 0F, 0F, 0F));
        PartDefinition p_right_sleeve = right_arm.addOrReplaceChild("right_sleeve", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_sleeve = left_arm.addOrReplaceChild("left_sleeve", CubeListBuilder.create(),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_skirt = right_leg.addOrReplaceChild("right_skirt", CubeListBuilder.create()
                        .texOffs(75, 0).addBox(-2.3F, -1F, -2.5F, 4F, 10F, 5F, new CubeDeformation(-0.1F))
                        .texOffs(64, 33).addBox(-2.8F, 9F, -3F, 4F, 3F, 6F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_skirt = left_leg.addOrReplaceChild("left_skirt", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-1.7F, -1F, -2.5F, 4F, 10F, 5F, new CubeDeformation(-0.1F))
                        .texOffs(85, 33).addBox(-1.2F, 9F, -3F, 4F, 3F, 6F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        // GEN-END art_cult_r5 knight
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (state.isInvisible) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        collector.order(1).submitModel(chest, state, pose, plate, light, overlay, -1, null, state.outlineColor, null);
        collector.order(1).submitModel(legs, state, pose, legPlate, light, overlay, -1, null, state.outlineColor, null);
        collector.order(1).submitModel(hood, state, pose, hoodBase, light, overlay, -1, null, state.outlineColor, null);
        collector.order(1).submitModel(model, state, pose, base, light, overlay, state.outlineColor, null);
        collector.order(2).submitModel(hood, state, pose, hoodCloth, light, overlay, SummonerVestmentLayer.VEIL_DYE, null,
                state.outlineColor, null);
        collector.order(3).submitModel(model, state, pose, glow, 0xF00000, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        if (state.chanting || state.trailAge >= 0.0F) {
            model.setupAnim(state);
            boolean right = state.mainArm == HumanoidArm.RIGHT;
            ModelPart arm = right ? model.rightArm : model.leftArm;
            Vector3f camera = VeilFlame.camera(pose);
            List<VeilFlame.Quad> quads = new ArrayList<>();
            if (state.chanting && state.flameLeft > 0.02F) {
                float size = RED_FLAME_SCALE * (0.35F + 0.65F * Math.min(1.0F, state.castProgress)) * state.flameLeft;
                quads.addAll(SummonerVestmentLayer.handFlame(arm, right ? -1.0F : 1.0F, state.ageInTicks, true, camera, RED_FLAME_TINT, size));
            }
            if (state.trailAge >= 0.0F) {
                // the stream leaves from the body of the hand flame, a little above the palm
                Vector3f from = new Matrix4f().translate(arm.x, arm.y, arm.z).rotateZYX(arm.zRot, arm.yRot, arm.xRot)
                        .transformPosition(right ? -1.0F : 1.0F, 10.5F, 0.0F, new Vector3f()).add(0.0F, -TRAIL_LIFT, 0.0F);
                float[] p = state.trailPoints;
                for (int i = 0; i + 2 < p.length; i += 3) {
                    FlameTrail.build(quads, from, new Vector3f(p[i], p[i + 1], p[i + 2]), state.trailAge, state.ageInTicks,
                            state.trailSeeds[i / 3], RED_FLAME_TINT, camera);
                }
            }
            VeilRender.submit(pose, collector, quads, VeilRender.RED_BLEND, VeilRender.RED_GLOW);
        }
    }

    /**
     * Fills the Bulwark's flame stream into the render state: after its cast lands the hand flame pours out over
     * {@link #POUR} ticks and the arm comes down over {@link #LOWER} more, and each empowered member's chest is put
     * into the model pixels of this layer (the inverse of the living renderer's scale, body turn, flip and 1.501 lift).
     */
    public static void extractTrail(CrimsonBulwark e, CultRenderState s) {
        s.flameLeft = 1.0F;
        s.trailAge = e.trailAge(s.partialTick);
        if (s.trailAge < 0.0F || s.trailAge >= FlameTrail.LIFE) {
            s.trailAge = -1.0F;
            s.trailPoints = new float[0];
            return;
        }
        if (!s.chanting) {
            float a = s.trailAge;
            s.flameLeft = (float) Math.pow(Math.max(0.0F, 1.0F - a / POUR), 0.7);
            s.chanting = a < POUR + LOWER;
            s.castProgress = Mth.clamp(1.0F - (a - POUR) / LOWER, 0.0F, 1.0F);
        }
        int[] ids = e.trailTargets();
        float[] pts = new float[ids.length * 3];
        int[] seeds = new int[ids.length];
        int n = 0;
        float scale = Math.max(0.01F, s.scale);
        for (int id : ids) {
            Entity t = e.level().getEntity(id);
            if (t == null) {
                continue;
            }
            Vec3 at = t.getPosition(s.partialTick);
            Vector3f d = new Vector3f((float) (at.x - s.x), (float) (at.y + t.getBbHeight() * 0.6 - s.y), (float) (at.z - s.z))
                    .div(scale).rotateY(-(180.0F - s.bodyRot) * Mth.DEG_TO_RAD);
            pts[n * 3] = -d.x * 16.0F;
            pts[n * 3 + 1] = (-d.y + 1.501F) * 16.0F;
            pts[n * 3 + 2] = d.z * 16.0F;
            seeds[n] = id;
            n++;
        }
        s.trailPoints = Arrays.copyOf(pts, n * 3);
        s.trailSeeds = Arrays.copyOf(seeds, n);
    }

    /** The biped walk animation, then the cast pose. */
    private static final class Posed<S extends CultRenderState> extends HumanoidModel<S> {
        Posed(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(S state) {
            super.setupAnim(state);
            castPose(state, this);
        }
    }
}
