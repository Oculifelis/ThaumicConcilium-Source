package com.thaumaturgicconcilium.cult.client;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.thaumaturgicconcilium.cult.item.CultArmorItem;
import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.KnightArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.PraetorArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.ClericArmorModel;
import com.leclowndu93150.thaumaturge.client.model.gear.CrimsonBootsModel;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The three cult armour sets wear Thaumaturge's own 3D cult armour models (its textures are laid out for them, not
 * for vanilla's armour box): Ancient Crimson the knight's plate, the Paladin the praetor's, the Ranger the cleric robe,
 * the Alchemist the cleric robe too with the cult boots.
 */
@EventBusSubscriber(modid = CultContent.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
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
        event.registerItem(ARCHER_CLOTH, CRRegistry.CRIMSON_ARCHER_HELMET.get(), CRRegistry.CRIMSON_ARCHER_CHESTPLATE.get(),
                CRRegistry.CRIMSON_ARCHER_LEGGINGS.get());
        event.registerItem(new AlchemistModels(), CRRegistry.CRIMSON_ALCHEMIST_HELMET.get(), CRRegistry.CRIMSON_ALCHEMIST_CHESTPLATE.get(),
                CRRegistry.CRIMSON_ALCHEMIST_LEGGINGS.get(), CRRegistry.CRIMSON_ALCHEMIST_BOOTS_ITEM.get());
    }

    /** The Alchemist's robes: the cleric hood, robe (without its satchel, the belt vials stand in) and legs, and the cult boots. */
    private static final class AlchemistModels implements IClientItemExtensions {
        private HumanoidModel<LivingEntity> head;
        private HumanoidModel<LivingEntity> chest;
        private HumanoidModel<LivingEntity> legs;
        private HumanoidModel<LivingEntity> feet;

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            var models = Minecraft.getInstance().getEntityModels();
            return switch (slot) {
                case HEAD -> head == null ? head = new ClericArmorModel(models.bakeLayer(TTModelLayers.CLERIC_ARMOR_HEAD)) : head;
                case LEGS -> legs == null ? legs = new ClericArmorModel(models.bakeLayer(TTModelLayers.CLERIC_ARMOR_LEGS)) : legs;
                case FEET -> feet == null ? feet = new CrimsonBootsModel(models.bakeLayer(TTModelLayers.CRIMSON_BOOTS)) : feet;
                default -> {
                    if (chest == null) {
                        ModelPart root = models.bakeLayer(TTModelLayers.CLERIC_ARMOR_CHEST);
                        root.getChild("body").getChild("robe").getChild("robe_r1").visible = false;
                        chest = new ClericArmorModel(root);
                    }
                    yield chest;
                }
            };
        }
    }

    /** The archer's cloth is dyeable; undyed it is the cult's dusky red, not leather brown. */
    public static final int ARCHER_UNDYED = -7460053;
    private static final IClientItemExtensions ARCHER_CLOTH = new IClientItemExtensions() {
        @Override
        public int getDefaultDyeColor(ItemStack stack) {
            return FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, ARCHER_UNDYED));
        }
    };

    /** The archer pieces' item icons: layer 0 takes the dye, the overlay stays as drawn. */
    @SubscribeEvent
    static void itemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, ARCHER_UNDYED)) : -1,
                CRRegistry.CRIMSON_ARCHER_HELMET.get(), CRRegistry.CRIMSON_ARCHER_CHESTPLATE.get(), CRRegistry.CRIMSON_ARCHER_LEGGINGS.get());
    }

    /** One set's head, chest and legs models, baked on first use. */
    private static final class ArmorModels implements IClientItemExtensions {
        private final Function<ModelPart, HumanoidModel<LivingEntity>> factory;
        private final ModelLayerLocation headLayer;
        private final ModelLayerLocation chestLayer;
        private final ModelLayerLocation legsLayer;
        private HumanoidModel<LivingEntity> head;
        private HumanoidModel<LivingEntity> chest;
        private HumanoidModel<LivingEntity> legs;

        ArmorModels(Function<ModelPart, HumanoidModel<LivingEntity>> factory, ModelLayerLocation headLayer,
                    ModelLayerLocation chestLayer, ModelLayerLocation legsLayer) {
            this.factory = factory;
            this.headLayer = headLayer;
            this.chestLayer = chestLayer;
            this.legsLayer = legsLayer;
        }

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            return switch (slot) {
                case HEAD -> head == null ? head = bake(headLayer) : head;
                case LEGS -> legs == null ? legs = bake(legsLayer) : legs;
                default -> chest == null ? chest = bake(chestLayer) : chest;
            };
        }

        private HumanoidModel<LivingEntity> bake(ModelLayerLocation layer) {
            return factory.apply(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
        }
    }
}
