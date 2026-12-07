package com.thaumaturgicconcilium.crimson.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.ClericArmorModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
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
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Crimson Summoner's vestments: Thaumaturge's Cleric robes worn over its body, dyed black-violet (hood, robe with
 * its chest plate, belt and collar, sleeves with their mantles, skirt panels and hip wrap) with the front and back
 * flaps left crimson, plus our own pieces: two violet eyes in the hood, split skirts with hems to the ground and wide
 * bell cuffs. The Cleric parts are Thaumaturge's own model layers and textures (a required dependency), drawn the way
 * a dyed robe is: the base sheet, then the cloth sheet tinted {@link #VEIL_DYE}. The satchel on the robe's back is
 * left out. Our pieces come from the 128x64 sheet of tools/art_cult_r3.py, picked as tools/art_cult_r4.py option A
 * shows them. Drawn as cutout passes plus an additive glow pass (eyes), and a spirit flame ({@link VeilFlame}) rising
 * from the raised right hand, taller and brighter while it chants.
 */
public class SummonerVestmentLayer<S extends CultRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("summoner_vestments"), "main");
    private static final Identifier TEXTURE = ThaumaturgicConcilium.id("textures/entity/crimson_summoner_vestments.png");
    private static final Identifier GLOW = ThaumaturgicConcilium.id("textures/entity/crimson_summoner_vestments_glow.png");
    private static final Identifier ROBE = robe("humanoid/cultist_robe");
    private static final Identifier ROBE_CLOTH = robe("humanoid/cultist_robe_cloth");
    private static final Identifier SKIRT = robe("humanoid_leggings/cultist_robe");
    private static final Identifier SKIRT_CLOTH = robe("humanoid_leggings/cultist_robe_cloth");
    /** The dye on the robe's grey cloth sheet: lands on the summoner's black-violet. */
    public static final int VEIL_DYE = 0xFF7C56B0;

    private final Vestments<S> model;
    private final Worn<S> hood;
    private final Worn<S> robe;
    private final Worn<S> flaps;
    private final Worn<S> skirt;
    private final RenderType base = RenderTypes.entityCutout(TEXTURE);
    private final RenderType glow = RenderTypes.eyes(GLOW);
    private final RenderType robeBase = RenderTypes.armorCutoutNoCull(ROBE);
    private final RenderType robeCloth = RenderTypes.armorCutoutNoCull(ROBE_CLOTH);
    private final RenderType skirtBase = RenderTypes.armorCutoutNoCull(SKIRT);
    private final RenderType skirtCloth = RenderTypes.armorCutoutNoCull(SKIRT_CLOTH);

    public SummonerVestmentLayer(RenderLayerParent<S, M> parent, EntityModelSet models) {
        super(parent);
        this.model = new Vestments<>(models.bakeLayer(LAYER));
        this.hood = new Worn<>(new ClericArmorModel(models.bakeLayer(TTModelLayers.CLERIC_ARMOR_HEAD)));
        // the robe, sleeves and mantles, without the satchel and the flaps
        ModelPart chest = models.bakeLayer(TTModelLayers.CLERIC_ARMOR_CHEST);
        ModelPart robeBody = chest.getChild("body").getChild("robe");
        robeBody.getChild("robe_r1").visible = false;
        robeBody.getChild("front_flap_upper").visible = false;
        robeBody.getChild("back_flap_upper").visible = false;
        this.robe = new Worn<>(new ClericArmorModel(chest));
        // only the front and back flaps, undyed
        ModelPart flapChest = models.bakeLayer(TTModelLayers.CLERIC_ARMOR_CHEST);
        ModelPart flapRobe = flapChest.getChild("body").getChild("robe");
        flapRobe.skipDraw = true;
        flapRobe.getChild("robe_r1").visible = false;
        flapRobe.getChild("robe_r2").visible = false;
        flapChest.getChild("right_arm").visible = false;
        flapChest.getChild("left_arm").visible = false;
        this.flaps = new Worn<>(new ClericArmorModel(flapChest));
        this.skirt = new Worn<>(new ClericArmorModel(models.bakeLayer(TTModelLayers.CLERIC_ARMOR_LEGS)));
    }

    private static Identifier robe(String file) {
        return Identifier.fromNamespaceAndPath("thaumaturge", "textures/entity/equipment/" + file + ".png");
    }

    /** The void flame over the raised hand: rises in model space from the posed arm's hand. */
    static List<VeilFlame.Quad> handFlame(ModelPart arm, float age, boolean chanting, Vector3f camera) {
        return handFlame(arm, -1.0F, age, chanting, camera);
    }

    /**
     * The same void flame over either hand (side -1 the right hand, +1 the left, mirrored). The High Priest burns
     * this exact flame on both hands.
     */
    static List<VeilFlame.Quad> handFlame(ModelPart arm, float side, float age, boolean chanting, Vector3f camera) {
        return handFlame(arm, side, age, chanting, camera, 0xC8A0FF, 1.0F);
    }

    /**
     * The hand flame with its own outer tint and size (1 the Summoner's): the Bulwark's red flame, drawn with
     * {@link VeilRender#RED_BLEND} and {@link VeilRender#RED_GLOW}.
     */
    static List<VeilFlame.Quad> handFlame(ModelPart arm, float side, float age, boolean chanting, Vector3f camera, int outer, float scale) {
        Vector3f hand = new Matrix4f().translate(arm.x, arm.y, arm.z).rotateZYX(arm.zRot, arm.yRot, arm.xRot)
                .transformPosition(side, 10.5F, 0.0F, new Vector3f());
        Matrix4f local = new Matrix4f().translate(hand).rotateZ(Mth.PI);
        float k = (chanting ? 1.4F : 1.0F) * scale;
        VeilFlame.Shape shape = new VeilFlame.Shape(0.5F, 12.0F * k, 3.0F * k, 0.3F * k, -1.0F, outer, 0xFFFFFF);
        return VeilFlame.build(shape, local, age, chanting ? 1.0F : 0.8F, 1000.0F, camera);
    }

    /** The right hand raised, holding up the void flame, with a slow bob. */
    public static void holdPose(HumanoidRenderState state, HumanoidModel<?> m) {
        m.rightArm.xRot = -2.7F + Mth.sin(state.ageInTicks * 0.08F) * 0.06F;
        m.rightArm.yRot = -0.1F;
        m.rightArm.zRot = 0.1F;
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
        // GEN-BEGIN art_cult_r3 vestments (tools/art_cult_r3.py writes this block)
        PartDefinition p_cowl = head.addOrReplaceChild("cowl", CubeListBuilder.create()
                        .texOffs(17, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.75F))
                        .texOffs(38, 54).addBox(-4.5F, -9F, -5.3F, 9F, 1F, 2F)
                        .texOffs(0, 44).addBox(-5.1F, -8.2F, -5.1F, 1F, 7F, 2F)
                        .texOffs(7, 44).addBox(4.1F, -8.2F, -5.1F, 1F, 7F, 2F)
                        .texOffs(106, 33).addBox(-4F, -6.5F, 4.4F, 8F, 8F, 1F, new CubeDeformation(0.3F))
                        .texOffs(61, 54).addBox(-2.5F, -4.5F, -4.3F, 5F, 1F, 0F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_cowl_peak = p_cowl.addOrReplaceChild("cowl_peak", CubeListBuilder.create()
                        .texOffs(25, 54).addBox(-1.5F, -3F, -1.5F, 3F, 3F, 3F, new CubeDeformation(0.2F)),
                        PartPose.offsetAndRotation(0F, -8.4F, 2.5F, -0.55F, 0F, 0F));
        PartDefinition p_vest = body.addOrReplaceChild("vest", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.4F))
                        .texOffs(0, 33).addBox(-5F, -0.6F, -3F, 10F, 4F, 6F, new CubeDeformation(0.15F))
                        .texOffs(0, 54).addBox(-4F, 9F, -2F, 8F, 2F, 4F, new CubeDeformation(0.65F))
                        .texOffs(33, 33).addBox(-4.5F, 10F, -3F, 9F, 4F, 6F, new CubeDeformation(0.2F))
                        .texOffs(106, 44).addBox(2.2F, 13.6F, -3.3F, 2F, 7F, 0F),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_sash = body.addOrReplaceChild("sash", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -7F, -2.5F, 3F, 14F, 5F, new CubeDeformation(0.32F)),
                        PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0.62F));
        PartDefinition p_tabard_front = body.addOrReplaceChild("tabard_front", CubeListBuilder.create()
                        .texOffs(84, 20).addBox(-2F, 0F, 0F, 4F, 11F, 0F),
                        PartPose.offsetAndRotation(0F, 11.2F, -2.75F, 0F, 0F, 0F));
        PartDefinition p_tabard_back = body.addOrReplaceChild("tabard_back", CubeListBuilder.create()
                        .texOffs(93, 20).addBox(-2F, 0F, 0F, 4F, 11F, 0F),
                        PartPose.offsetAndRotation(0F, 11.2F, 2.75F, 0F, 0F, 0F));
        PartDefinition p_right_sleeve = right_arm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                        .texOffs(64, 44).addBox(-4F, -2.8F, -2.5F, 5F, 2F, 5F, new CubeDeformation(0.3F))
                        .texOffs(14, 44).addBox(-4.5F, -1F, -3F, 6F, 2F, 6F, new CubeDeformation(0.1F))
                        .texOffs(0, 20).addBox(-3F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.35F))
                        .texOffs(34, 20).addBox(-4F, 5.5F, -3F, 6F, 5F, 6F, new CubeDeformation(0.15F)),
                        PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_sleeve = left_arm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                        .texOffs(85, 44).addBox(-1F, -2.8F, -2.5F, 5F, 2F, 5F, new CubeDeformation(0.3F))
                        .texOffs(39, 44).addBox(-1.5F, -1F, -3F, 6F, 2F, 6F, new CubeDeformation(0.1F))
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
        // GEN-END art_cult_r3 vestments
        wornUnderCleric(head, body, right_arm, left_arm);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * Of the vestments above, only the pieces worn under the Cleric robes (art_cult_r4 option A): the eyes, a little
     * lower and in front of the hood's face, the bell cuffs a pixel lower and wider, and the skirts and hems as they
     * are. Same boxes and sheet places as the block art_cult_r3.py writes.
     */
    private static void wornUnderCleric(PartDefinition head, PartDefinition body, PartDefinition rightArm, PartDefinition leftArm) {
        head.addOrReplaceChild("cowl", CubeListBuilder.create()
                        .texOffs(61, 54).addBox(-2.5F, -4.7F, -4.62F, 5F, 1F, 0F),
                PartPose.ZERO);
        for (String name : new String[]{"vest", "sash", "tabard_front", "tabard_back"}) {
            body.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        rightArm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                        .texOffs(34, 20).addBox(-4F, 6.5F, -3F, 6F, 5F, 6F, new CubeDeformation(0.35F)),
                PartPose.ZERO);
        leftArm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                        .texOffs(59, 20).addBox(-2F, 6.5F, -3F, 6F, 5F, 6F, new CubeDeformation(0.35F)),
                PartPose.ZERO);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (state.isInvisible) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        OrderedSubmitNodeCollector first = collector.order(1);
        for (Worn<S> m : List.of(hood, robe, flaps)) {
            first.submitModel(m, state, pose, robeBase, light, overlay, -1, null, state.outlineColor, null);
        }
        first.submitModel(skirt, state, pose, skirtBase, light, overlay, -1, null, state.outlineColor, null);
        first.submitModel(model, state, pose, base, light, overlay, state.outlineColor, null);
        OrderedSubmitNodeCollector second = collector.order(2);
        for (Worn<S> m : List.of(hood, robe)) {
            second.submitModel(m, state, pose, robeCloth, light, overlay, VEIL_DYE, null, state.outlineColor, null);
        }
        second.submitModel(skirt, state, pose, skirtCloth, light, overlay, VEIL_DYE, null, state.outlineColor, null);
        collector.order(3).submitModel(model, state, pose, glow, 0xF00000, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        model.setupAnim(state);
        VeilRender.submit(pose, collector, handFlame(model.rightArm, state.ageInTicks, state.chanting, VeilFlame.camera(pose)));
    }

    /** The biped walk animation and the raised hand. */
    private static final class Vestments<S extends CultRenderState> extends HumanoidModel<S> {
        Vestments(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(S state) {
            super.setupAnim(state);
            holdPose(state, this);
        }
    }

    /** A Cleric armour model posed as Thaumaturge poses it (flaps swaying with the stride), then given the raised hand. */
    private static final class Worn<S extends CultRenderState> extends Model<S> {
        private final HumanoidModel<HumanoidRenderState> inner;

        Worn(HumanoidModel<HumanoidRenderState> inner) {
            super(inner.root(), inner.renderType());
            this.inner = inner;
        }

        @Override
        public void setupAnim(S state) {
            inner.setupAnim(state);
            holdPose(state, inner);
        }
    }
}
