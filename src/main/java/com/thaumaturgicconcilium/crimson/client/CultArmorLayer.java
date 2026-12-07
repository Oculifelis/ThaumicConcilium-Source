package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jspecify.annotations.Nullable;

/**
 * The worn-armour layer with a per-mob reskin: each layer texture {@code <ns>:textures/entity/equipment/<type>/<file>.png}
 * is swapped for {@code thaumaturgicconcilium:textures/entity/equipment/<skin>/<type>/<file>.png} when a resource pack
 * (or this jar) has one, so the Ritualist's robe reads bone and the Hexer's black while the gear, its models and stats
 * stay the cult's. The wearer's hold pose is applied to the armour models too (the Standard-Bearer's raised arm).
 * Otherwise the same as the vanilla armour layer (item models, per-layer tint, glint); trims are not drawn.
 */
public class CultArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    private static final Map<Identifier, Identifier> SWAPS = new ConcurrentHashMap<>();

    private final ArmorModelSet<HumanoidModel<S>> models;
    private final EquipmentAssetManager assets;
    private final @Nullable String skin;
    private final BiConsumer<S, HumanoidModel<?>> hold;
    private final Map<Model<?>, Model<S>> held = new IdentityHashMap<>();

    public CultArmorLayer(RenderLayerParent<S, M> parent, ArmorModelSet<HumanoidModel<S>> models, EquipmentAssetManager assets,
                          @Nullable String skin, BiConsumer<S, HumanoidModel<?>> hold) {
        super(parent);
        this.models = models;
        this.assets = assets;
        this.skin = skin;
        this.hold = hold;
    }

    /** Forgets which reskins exist (on a resource reload). */
    public static void clearCache() {
        SWAPS.clear();
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        piece(pose, collector, state.chestEquipment, EquipmentSlot.CHEST, light, state);
        piece(pose, collector, state.legsEquipment, EquipmentSlot.LEGS, light, state);
        piece(pose, collector, state.feetEquipment, EquipmentSlot.FEET, light, state);
        piece(pose, collector, state.headEquipment, EquipmentSlot.HEAD, light, state);
    }

    @SuppressWarnings("unchecked")
    private void piece(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, S state) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || !HumanoidArmorLayer.shouldRender(stack, slot)) {
            return;
        }
        EquipmentClientInfo.LayerType type = slot == EquipmentSlot.LEGS
                ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS : EquipmentClientInfo.LayerType.HUMANOID;
        IClientItemExtensions extensions = IClientItemExtensions.of(stack);
        Model<? super S> model = (Model<? super S>) extensions.getGenericArmorModel(stack, type, models.get(slot));
        if (model instanceof HumanoidModel<?> humanoid) {
            model = held.computeIfAbsent(humanoid, m -> new HeldModel<>(humanoid, hold));
        }
        List<EquipmentClientInfo.Layer> layers = assets.get(equippable.assetId().orElseThrow()).getLayers(type);
        int dye = extensions.getDefaultDyeColor(stack);
        boolean foil = stack.hasFoil();
        int order = 1;
        int index = 0;
        for (EquipmentClientInfo.Layer layer : layers) {
            int colour = extensions.getArmorLayerTintColor(stack, layer, index, dye);
            if (colour != 0) {
                Identifier texture = ClientHooks.getArmorTexture(stack, type, layer, layer.getTextureLocation(type));
                collector.order(order++).submitModel(model, state, pose, RenderTypes.armorCutoutNoCull(reskin(texture)), light,
                        OverlayTexture.NO_OVERLAY, colour, null, state.outlineColor, null);
                if (foil) {
                    collector.order(order++).submitModel(model, state, pose, RenderTypes.armorEntityGlint(), light,
                            OverlayTexture.NO_OVERLAY, colour, null, state.outlineColor, null);
                }
                foil = false;
            }
            index++;
        }
    }

    private Identifier reskin(Identifier texture) {
        String path = texture.getPath();
        String prefix = "textures/entity/equipment/";
        if (skin == null || !path.startsWith(prefix)) {
            return texture;
        }
        Identifier swap = ThaumaturgicConcilium.id(prefix + skin + "/" + path.substring(prefix.length()));
        return SWAPS.computeIfAbsent(swap, s -> Minecraft.getInstance().getResourceManager().getResource(s).isPresent() ? s : texture);
    }

    /** An armour model posed as usual, then given the wearer's hold pose (same parts, drawn as the wrapped model). */
    private static final class HeldModel<S> extends Model<S> {
        private final HumanoidModel<?> inner;
        private final BiConsumer<S, HumanoidModel<?>> hold;

        HeldModel(HumanoidModel<?> inner, BiConsumer<S, HumanoidModel<?>> hold) {
            super(inner.root(), inner.renderType());
            this.inner = inner;
            this.hold = hold;
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void setupAnim(S state) {
            ((Model) inner).setupAnim(state);
            hold.accept(state, inner);
        }
    }
}
