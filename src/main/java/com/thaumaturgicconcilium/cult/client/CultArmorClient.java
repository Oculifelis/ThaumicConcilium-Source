package com.thaumaturgicconcilium.cult.client;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.thaumaturgicconcilium.cult.item.CultArmorItem;
import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.KnightArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.PraetorArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.ClericArmorModel;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The three cult armour sets wear Thaumaturge's own 3D cult armour models (its textures are laid out for them, not
 * for vanilla's armour box): Ancient Crimson the knight's plate, the Paladin the praetor's, the Ranger the cleric robe.
 */
@EventBusSubscriber(modid = CultContent.MODID, value = Dist.CLIENT)
public final class CultArmorClient {
    private CultArmorClient() {
    }

    @SubscribeEvent
    static void extensions(RegisterClientExtensionsEvent event) {
        for (DeferredItem<CultArmorItem> item : CRRegistry.CULT_ARMOUR) {
            String name = item.getId().getPath();
            ArmorModels models = name.startsWith("ancient_crimson")
                    ? new ArmorModels(KnightArmorModel::new, TTModelLayers.KNIGHT_ARMOR_HEAD, TTModelLayers.KNIGHT_ARMOR_CHEST, TTModelLayers.KNIGHT_ARMOR_LEGS)
                    : name.startsWith("crimson_paladin")
                    ? new ArmorModels(PraetorArmorModel::new, TTModelLayers.PRAETOR_ARMOR_HEAD, TTModelLayers.PRAETOR_ARMOR_CHEST, TTModelLayers.PRAETOR_ARMOR_LEGS)
                    : new ArmorModels(ClericArmorModel::new, TTModelLayers.CLERIC_ARMOR_HEAD, TTModelLayers.CLERIC_ARMOR_CHEST, TTModelLayers.CLERIC_ARMOR_LEGS);
            event.registerItem(models, item.get());
        }
    }

    /** One set's head, chest and legs models, baked on first use. */
    private static final class ArmorModels implements IClientItemExtensions {
        private final Function<ModelPart, HumanoidModel<HumanoidRenderState>> factory;
        private final ModelLayerLocation headLayer;
        private final ModelLayerLocation chestLayer;
        private final ModelLayerLocation legsLayer;
        private HumanoidModel<HumanoidRenderState> head;
        private HumanoidModel<HumanoidRenderState> chest;
        private HumanoidModel<HumanoidRenderState> legs;

        ArmorModels(Function<ModelPart, HumanoidModel<HumanoidRenderState>> factory, ModelLayerLocation headLayer,
                    ModelLayerLocation chestLayer, ModelLayerLocation legsLayer) {
            this.factory = factory;
            this.headLayer = headLayer;
            this.chestLayer = chestLayer;
            this.legsLayer = legsLayer;
        }

        @Override
        public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layerType, Model original) {
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            EquipmentSlot slot = equippable == null ? EquipmentSlot.CHEST : equippable.slot();
            return switch (slot) {
                case HEAD -> head == null ? head = bake(headLayer) : head;
                case LEGS -> legs == null ? legs = bake(legsLayer) : legs;
                default -> chest == null ? chest = bake(chestLayer) : chest;
            };
        }

        private HumanoidModel<HumanoidRenderState> bake(ModelLayerLocation layer) {
            return factory.apply(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
        }
    }
}
