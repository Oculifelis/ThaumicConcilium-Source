package com.thaumaturgicconcilium.crimson.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * A TC4 biped (64x32 sheet, on Thaumaturge's own cultist model layer) with worn armour and held items drawn by the
 * usual layers: the crimson cultists' robes and plate, the Paranoid Warrior's armour and blade. An optional poser sets
 * arm poses or the crouch each frame before the walk animation (the Archer's bow draw, the Standard-Bearer scrambling
 * for its banner); a hold pose runs after it. A mob may reskin its armour ({@link CultArmorLayer}), drop the held-item
 * layer and add layers of its own.
 */
public class CrimsonHumanoidRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
    private final ResourceLocation texture;
    private final BiConsumer<T, HumanoidModel<T>> poser;

    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ResourceLocation texture, float shadow) {
        this(context, texture, shadow, (e, m) -> {
        });
    }

    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ResourceLocation texture, float shadow, BiConsumer<T, HumanoidModel<T>> poser) {
        this(context, texture, shadow, poser, null);
    }

    /**
     * @param armourSkin the reskin folder under {@code textures/models/armor/} for the worn gear, or null to wear it as is
     */
    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ResourceLocation texture, float shadow,
                                   BiConsumer<T, HumanoidModel<T>> poser, String armourSkin) {
        this(context, TTModelLayers.CULTIST, texture, shadow, poser, armourSkin);
    }

    /** A mob with its own biped layer (its gear built into the model and its sheet) in place of the cultist's. */
    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, ResourceLocation texture, float shadow,
                                   BiConsumer<T, HumanoidModel<T>> poser) {
        this(context, layer, texture, shadow, poser, null);
    }

    private CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, ResourceLocation texture, float shadow,
                                    BiConsumer<T, HumanoidModel<T>> poser, String armourSkin) {
        super(context, new PosedModel<>(context.bakeLayer(layer)), shadow);
        this.texture = texture;
        this.poser = poser;
        HumanoidModel<T> inner = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        HumanoidModel<T> outer = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        addLayer(armourSkin == null ? new HumanoidArmorLayer<>(this, inner, outer, context.getModelManager())
                : new CultArmorLayer<>(this, inner, outer, armourSkin));
    }

    /** Sets a pose applied after the walk animation (a held pole). */
    public CrimsonHumanoidRenderer<T> holdPose(BiConsumer<T, HumanoidModel<T>> pose) {
        ((PosedModel<T>) getModel()).after = pose;
        return this;
    }

    /** Stops drawing held items (the Standard-Bearer's banner is its own model). */
    public CrimsonHumanoidRenderer<T> withoutHeldItems() {
        layers.removeIf(l -> l instanceof ItemInHandLayer);
        return this;
    }

    public CrimsonHumanoidRenderer<T> with(Function<CrimsonHumanoidRenderer<T>, RenderLayer<T, HumanoidModel<T>>> layer) {
        addLayer(layer.apply(this));
        return this;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        HumanoidModel<T> m = getModel();
        m.crouching = false;
        m.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        m.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        poser.accept(entity, m);
        ((PosedModel<T>) m).tint = modelTint(entity);
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    /** Colour multiplied over the body this frame (ARGB), -1 for none. */
    protected int modelTint(T entity) {
        return -1;
    }

    /**
     * A part hung straight off the model root beside the biped parts (the Hierarch's ring of ward orbs), or null if this
     * model has none. Such a part is drawn with the body and turned by the hold pose.
     */
    static ModelPart rootPart(HumanoidModel<?> m, String name) {
        return m instanceof PosedModel<?> p && p.root.hasChild(name) ? p.root.getChild(name) : null;
    }

    /** Ticks this model has lived, partial tick included, as of its last setupAnim. */
    static float age(HumanoidModel<?> m) {
        return m instanceof PosedModel<?> p ? p.age : 0.0F;
    }

    private static final class PosedModel<T extends Mob> extends HumanoidModel<T> {
        /** Root parts drawn with the body that HumanoidModel itself skips. */
        private static final String[] EXTRA = {"orbs"};
        private BiConsumer<T, HumanoidModel<T>> after = (e, m) -> {
        };
        private int tint = -1;
        private float age;
        private final ModelPart root;

        PosedModel(ModelPart root) {
            super(root);
            this.root = root;
        }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            age = ageInTicks;
            after.accept(entity, this);
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, int color) {
            int c = tint == -1 ? color : net.minecraft.util.FastColor.ARGB32.multiply(color, tint);
            super.renderToBuffer(poseStack, buffer, light, overlay, c);
            for (String name : EXTRA) {
                if (root.hasChild(name)) {
                    root.getChild(name).render(poseStack, buffer, light, overlay, c);
                }
            }
        }
    }
}
