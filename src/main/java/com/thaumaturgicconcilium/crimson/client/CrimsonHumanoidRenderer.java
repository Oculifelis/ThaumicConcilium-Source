package com.thaumaturgicconcilium.crimson.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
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
        super(context, new PosedModel<>(context.bakeLayer(TTModelLayers.CULTIST)), shadow);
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
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    private static final class PosedModel<T extends Mob> extends HumanoidModel<T> {
        private BiConsumer<T, HumanoidModel<T>> after = (e, m) -> {
        };

        PosedModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            after.accept(entity, this);
        }
    }
}
