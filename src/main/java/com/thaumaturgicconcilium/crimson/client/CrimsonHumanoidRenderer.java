package com.thaumaturgicconcilium.crimson.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import com.thaumaturgicconcilium.crimson.CrimsonBulwark;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A TC4 biped (64x32 sheet, on Thaumaturge's own cultist model layer) with worn armour and held items drawn by the
 * usual layers: the crimson cultists' robes and plate, the Paranoid Warrior's armour and blade. An optional poser sets
 * arm poses or the crouch on the render state (the Archer's bow draw, the Standard-Bearer scrambling for its banner); a
 * hold pose runs after the walk animation, on the body and the armour alike. A mob may reskin its armour
 * ({@link CultArmorLayer}), drop the held-item layer and add layers of its own.
 */
public class CrimsonHumanoidRenderer<T extends Mob> extends HumanoidMobRenderer<T, CultRenderState, HumanoidModel<CultRenderState>> {
    private final Identifier texture;
    private final BiConsumer<T, CultRenderState> poser;
    private final Hold hold;

    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, Identifier texture, float shadow) {
        this(context, texture, shadow, (e, s) -> {
        });
    }

    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, Identifier texture, float shadow, BiConsumer<T, CultRenderState> poser) {
        this(context, texture, shadow, poser, null);
    }

    /**
     * @param armourSkin the reskin folder under {@code textures/entity/equipment/} for the worn gear, or null to wear it as is
     */
    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, Identifier texture, float shadow,
                                   BiConsumer<T, CultRenderState> poser, @Nullable String armourSkin) {
        this(context, TTModelLayers.CULTIST, texture, shadow, poser, armourSkin, new Hold());
    }

    /** A mob with its own biped layer (its gear built into the model and its sheet) in place of the cultist's. */
    public CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, Identifier texture, float shadow,
                                   BiConsumer<T, CultRenderState> poser) {
        this(context, layer, texture, shadow, poser, null, new Hold());
    }

    private CrimsonHumanoidRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, Identifier texture, float shadow,
                                    BiConsumer<T, CultRenderState> poser, @Nullable String armourSkin, Hold hold) {
        super(context, new PosedModel(context.bakeLayer(layer), hold), shadow);
        this.texture = texture;
        this.poser = poser;
        this.hold = hold;
        addLayer(new CultArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
                context.getEquipmentAssets(), armourSkin, hold));
    }

    /** Sets a pose applied after the walk animation (a held pole), to the body and its armour. */
    public CrimsonHumanoidRenderer<T> holdPose(BiConsumer<CultRenderState, HumanoidModel<?>> pose) {
        hold.pose = pose;
        return this;
    }

    /** Stops drawing held items (the Standard-Bearer's banner is its own model). */
    public CrimsonHumanoidRenderer<T> withoutHeldItems() {
        layers.removeIf(l -> l instanceof ItemInHandLayer);
        return this;
    }

    public CrimsonHumanoidRenderer<T> with(Function<CrimsonHumanoidRenderer<T>, RenderLayer<CultRenderState, HumanoidModel<CultRenderState>>> layer) {
        addLayer(layer.apply(this));
        return this;
    }

    @Override
    public CultRenderState createRenderState() {
        return new CultRenderState();
    }

    @Override
    public void extractRenderState(T entity, CultRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.bannerDown = false;
        poser.accept(entity, state);
    }

    /** A Bulwark pouring its flame out to the cult stays drawn while any of the stream may be on screen. */
    @Override
    protected AABB getBoundingBoxForCulling(T entity) {
        AABB box = super.getBoundingBoxForCulling(entity);
        return entity instanceof CrimsonBulwark b && b.trailAge(0.0F) >= 0.0F ? box.inflate(CrimsonBulwark.EMPOWER_RANGE + 1.0) : box;
    }

    @Override
    public Identifier getTextureLocation(CultRenderState state) {
        return texture;
    }

    /** The shared hold pose (none by default). */
    private static final class Hold implements BiConsumer<CultRenderState, HumanoidModel<?>> {
        private BiConsumer<CultRenderState, HumanoidModel<?>> pose = (s, m) -> {
        };

        @Override
        public void accept(CultRenderState state, HumanoidModel<?> model) {
            pose.accept(state, model);
        }
    }

    private static final class PosedModel extends HumanoidModel<CultRenderState> {
        private final Hold hold;

        PosedModel(ModelPart root, Hold hold) {
            super(root);
            this.hold = hold;
        }

        @Override
        public void setupAnim(CultRenderState state) {
            super.setupAnim(state);
            hold.accept(state, this);
        }
    }
}
