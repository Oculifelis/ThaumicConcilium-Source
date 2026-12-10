package com.thaumaturgicconcilium.cult;

import static com.thaumaturgicconcilium.cult.CultContent.MODID;

import com.thaumaturgicconcilium.cult.enchant.CREnchantments;
import com.thaumaturgicconcilium.cult.enchant.Chameleon;
import com.thaumaturgicconcilium.cult.infusion.InfusionEnchantingRecipe;
import com.thaumaturgicconcilium.cult.entity.OvergrownTaintacle;
import com.thaumaturgicconcilium.cult.item.CrimsonSwordItem;
import com.thaumaturgicconcilium.cult.item.CultArmorItem;
import com.thaumaturgicconcilium.cult.item.DistortionPickaxeItem;
import com.thaumaturgicconcilium.cult.item.ExecutionAxeItem;
import com.thaumaturgicconcilium.cult.item.RunicBonus;
import com.thaumaturgicconcilium.cult.item.ScribingToolsItem;
import com.leclowndu93150.thaumaturge.api.items.ChargeDisplay;
import com.leclowndu93150.thaumaturge.api.items.ChargeProfile;
import com.leclowndu93150.thaumaturge.content.equipment.bauble.VerdantCharmItem;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CRRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);

    /** Repairs every piece of cult gear (item tag, so packs can add to it). */
    public static final TagKey<Item> CRIMSON_PLATE_REPAIR = TagKey.create(Registries.ITEM, CultContent.id("repairs_cult_gear"));
    /** NCR's cultist tool material: harvest level 3, 321 uses, speed 7.5, +2.5 damage, enchantability 20. */
    public static final ToolMaterial CULTIST = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 321, 7.5F, 2.5F, 20, CRIMSON_PLATE_REPAIR);

    // ---- phase 1: the cult's materials and its sword
    // The cult's fabric is Concilium's Crimson Cloth (com.thaumaturgicconcilium.crimson.CrimsonRegalia).
    public static final DeferredItem<Item> EMBELLISHED_CRIMSON_FABRIC = tabbed(ITEMS.registerSimpleItem("embellished_crimson_fabric",
            p -> p.rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CRIMSON_PLATE = tabbed(ITEMS.registerSimpleItem("crimson_plate", p -> p.rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CRIMSON_SWORD = tabbed(ITEMS.registerItem("crimson_sword",
            p -> new CrimsonSwordItem(p.sword(CULTIST, 3.0F, -2.4F).rarity(Rarity.UNCOMMON))));

    // ---- phase 2: the Crimson Archer armour (the Crimson Archer itself is Concilium's crimson_archer)
    public static final ResourceKey<EquipmentAsset> CULTIST_ARCHER_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, CultContent.id("cultist_archer"));
    /** NCR's CULTIST_ARCHER: durability factor 17, {boots 2, legs 5, chest 5, helm 2}, enchantability 13, chain sound. */
    public static final ArmorMaterial ARCHER = new ArmorMaterial(17,
            Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 5, ArmorType.CHESTPLATE, 5, ArmorType.HELMET, 2), 13,
            SoundEvents.ARMOR_EQUIP_CHAIN, 0.0F, 0.0F, CRIMSON_PLATE_REPAIR, CULTIST_ARCHER_ASSET);
    public static final DeferredItem<Item> CRIMSON_ARCHER_HELMET = tabbed(ITEMS.registerItem("crimson_archer_helmet",
            p -> new Item(p.humanoidArmor(ARCHER, ArmorType.HELMET).rarity(Rarity.UNCOMMON))));
    public static final DeferredItem<Item> CRIMSON_ARCHER_CHESTPLATE = tabbed(ITEMS.registerItem("crimson_archer_chestplate",
            p -> new Item(p.humanoidArmor(ARCHER, ArmorType.CHESTPLATE).rarity(Rarity.UNCOMMON))));
    public static final DeferredItem<Item> CRIMSON_ARCHER_LEGGINGS = tabbed(ITEMS.registerItem("crimson_archer_leggings",
            p -> new Item(p.humanoidArmor(ARCHER, ArmorType.LEGGINGS).rarity(Rarity.UNCOMMON))));

    // ---- phase 3: the Axe of Execution and the infusion enchantments
    /** Repairs the Axe of Execution: blaze powder, and the thaumium its elemental make shares (NCR). */
    public static final TagKey<Item> EXECUTION_AXE_REPAIR = TagKey.create(Registries.ITEM, CultContent.id("repairs_execution_axe"));
    /** Thaumaturge's elemental tool numbers (1500 uses, speed 9, +3, enchantability 18), repaired as above. */
    public static final ToolMaterial EXECUTION = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1500, 9.0F, 3.0F, 18, EXECUTION_AXE_REPAIR);
    /** NCR's 10 damage and 1.2 speed on the elemental material: 1 + 3 + 7 = 11 attack damage, 1.2 attacks a second. */
    public static final DeferredItem<ExecutionAxeItem> EXECUTION_AXE = ITEMS.registerItem("execution_axe",
            p -> new ExecutionAxeItem(p.axe(EXECUTION, 7.0F, -2.8F).rarity(Rarity.RARE)));

    public static final DeferredHolder<RecipeType<?>, RecipeType<InfusionEnchantingRecipe>> INFUSION_ENCHANTING = RECIPE_TYPES.register("infusion_enchanting",
            () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return "thaumaturgicconcilium:infusion_enchanting";
                }
            });
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<InfusionEnchantingRecipe>> INFUSION_ENCHANTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("infusion_enchanting", () -> InfusionEnchantingRecipe.SERIALIZER);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Chameleon.Sets>> CHAMELEON_SETS = COMPONENTS.registerComponentType(
            "chameleon", b -> b.persistent(Chameleon.Sets.CODEC).networkSynchronized(Chameleon.Sets.STREAM_CODEC));

    // ---- phase 5: runic baubles, the verdant band, scribing tools and the warped pickaxe
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RunicBonus>> RUNIC_BONUS = COMPONENTS.registerComponentType(
            "runic_bonus", b -> b.persistent(RunicBonus.CODEC).networkSynchronized(RunicBonus.STREAM_CODEC));

    public static final DeferredItem<Item> PROTECTION_RING = tabbed(runic("protection_ring", 1, Rarity.COMMON, null));
    public static final DeferredItem<Item> RUNIC_RING = tabbed(runic("runic_ring", 5, Rarity.UNCOMMON, null));
    public static final DeferredItem<Item> RUNIC_AMULET = tabbed(runic("runic_amulet", 8, Rarity.UNCOMMON, null));
    public static final DeferredItem<Item> RUNIC_GIRDLE = tabbed(runic("runic_girdle", 10, Rarity.UNCOMMON, null));
    /** NCR: recharges twice as fast. */
    public static final DeferredItem<Item> RUNIC_RING_CHARGED = tabbed(runic("runic_ring_charged", 4, Rarity.RARE,
            new RunicBonus(Optional.empty(), 0.0F, 0, true, Optional.empty())));
    /** NCR: Regeneration II for 6 s when the shield breaks, every 20 s at most. */
    public static final DeferredItem<Item> RUNIC_RING_REGEN = tabbed(runic("runic_ring_regen", 4, Rarity.RARE,
            new RunicBonus(Optional.of(new MobEffectInstance(MobEffects.REGENERATION, 120, 1)), 0.0F, 400, false,
                    Optional.of(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME)))));
    /** NCR: Absorption II for 40 s when the shield breaks, every 40 s at most. */
    public static final DeferredItem<Item> RUNIC_AMULET_EMERGENCY = tabbed(runic("runic_amulet_emergency", 7, Rarity.RARE,
            new RunicBonus(Optional.of(new MobEffectInstance(MobEffects.ABSORPTION, 800, 1)), 0.0F, 800, false,
                    Optional.of(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.TOTEM_USE)))));
    /** NCR: a harmless blast that throws everything near back when the shield breaks, every 20 s at most. */
    public static final DeferredItem<Item> RUNIC_GIRDLE_KINETIC = tabbed(runic("runic_girdle_kinetic", 9, Rarity.RARE,
            new RunicBonus(Optional.empty(), 2.0F, 400, false, Optional.empty())));

    public static final DeferredItem<VerdantCharmItem> VERDANT_BAND = tabbed(ITEMS.registerItem("verdant_band",
            p -> new VerdantCharmItem(p.stacksTo(1).rarity(Rarity.RARE))));

    public static final DeferredItem<ScribingToolsItem> KNOWLEDGE_SCRIBING_TOOLS = tabbed(ITEMS.registerItem("knowledge_scribing_tools",
            p -> new ScribingToolsItem(ScribingToolsItem.Kind.KNOWLEDGE, p.durability(60).rarity(Rarity.UNCOMMON))));
    public static final DeferredItem<ScribingToolsItem> SANITATION_SCRIBING_TOOLS = tabbed(ITEMS.registerItem("sanitation_scribing_tools",
            p -> new ScribingToolsItem(ScribingToolsItem.Kind.SANITATION, p.durability(60).rarity(Rarity.UNCOMMON))));
    public static final DeferredItem<ScribingToolsItem> TECHNOMANCER_SCRIBING_TOOLS = tabbed(ITEMS.registerItem("technomancer_scribing_tools",
            p -> new ScribingToolsItem(ScribingToolsItem.Kind.TECHNOMANCER, p.durability(400).rarity(Rarity.UNCOMMON)
                    .component(TTDataComponents.RECHARGEABLE.get(), new ChargeProfile(400, ChargeDisplay.ALWAYS))
                    .component(TTDataComponents.CHARGE.get(), 0))));
    public static final DeferredItem<ScribingToolsItem> PRIMORDIAL_SCRIBING_TOOLS = tabbed(ITEMS.registerItem("primordial_scribing_tools",
            p -> new ScribingToolsItem(ScribingToolsItem.Kind.PRIMORDIAL, p.durability(200).rarity(Rarity.EPIC))));

    /** Repairs the Pickaxe of Warped Distortion (thaumium, as NCR). */
    public static final TagKey<Item> DISTORTION_PICKAXE_REPAIR = TagKey.create(Registries.ITEM, CultContent.id("repairs_distortion_pickaxe"));
    /** The elemental numbers again, but it can mine anything (NCR gives it harvest level 5). */
    public static final ToolMaterial DISTORTION = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1500, 9.0F, 3.0F, 18, DISTORTION_PICKAXE_REPAIR);
    public static final DeferredItem<DistortionPickaxeItem> DISTORTION_PICKAXE = tabbed(ITEMS.registerItem("distortion_pickaxe",
            p -> new DistortionPickaxeItem(p.pickaxe(DISTORTION, 1.0F, -2.8F).rarity(Rarity.RARE))));

    // ---- phase 7: NCR's finds: three cult armour sets (cult drops, Outer Lands crates) and the Overgrown Taintacle
    public static final DeferredHolder<EntityType<?>, EntityType<OvergrownTaintacle>> OVERGROWN_TAINTACLE = ENTITIES.registerEntityType(
            "overgrown_taintacle", OvergrownTaintacle::new, MobCategory.MONSTER, b -> b.sized(1.0F, 5.5F).clientTrackingRange(10));
    public static final DeferredItem<SpawnEggItem> OVERGROWN_TAINTACLE_SPAWN_EGG = tabbed(ITEMS.registerItem("overgrown_taintacle_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(OVERGROWN_TAINTACLE.get())));

    /** NCR's ANCIENT_CULTIST: 17, {boots 2, legs 5, chest 5, helm 2}, enchantability 13, chain, toughness 1. */
    public static final ArmorMaterial ANCIENT_CRIMSON = cultArmour(17, 2, 5, 5, 2, 13, SoundEvents.ARMOR_EQUIP_CHAIN, 1.0F, "ancient_crimson");
    /** NCR's CULTIST_PALADIN and CULTIST_RANGER: 30, {3, 6, 7, 3}, enchantability 25, iron, toughness 2. */
    public static final ArmorMaterial CRIMSON_PALADIN = cultArmour(30, 3, 6, 7, 3, 25, SoundEvents.ARMOR_EQUIP_IRON, 2.0F, "crimson_paladin");
    public static final ArmorMaterial CRIMSON_RANGER = cultArmour(30, 3, 6, 7, 3, 25, SoundEvents.ARMOR_EQUIP_IRON, 2.0F, "crimson_ranger");
    public static final List<DeferredItem<CultArmorItem>> CULT_ARMOUR = new ArrayList<>();

    static {
        for (var set : List.of(Map.entry("ancient_crimson", ANCIENT_CRIMSON), Map.entry("crimson_paladin", CRIMSON_PALADIN),
                Map.entry("crimson_ranger", CRIMSON_RANGER))) {
            for (var piece : List.of(Map.entry("helmet", ArmorType.HELMET), Map.entry("chestplate", ArmorType.CHESTPLATE),
                    Map.entry("leggings", ArmorType.LEGGINGS))) {
                CULT_ARMOUR.add(tabbed(ITEMS.registerItem(set.getKey() + "_" + piece.getKey(),
                        p -> new CultArmorItem(p.humanoidArmor(set.getValue(), piece.getValue()).rarity(Rarity.RARE)))));
            }
        }
    }

    // ---- the Crimson Alchemist's robes (worn on Thaumaturge's cleric robe model, the satchel left off, and the cult boots)
    /** Light cloth: 15, {boots 1, legs 3, chest 4, helm 2}, enchantability 25, leather sound, no toughness. */
    public static final ArmorMaterial CRIMSON_ALCHEMIST = cultArmour(15, 1, 3, 4, 2, 25, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, "crimson_alchemist");
    public static final ArmorMaterial CRIMSON_ALCHEMIST_BOOTS = cultArmour(15, 1, 3, 4, 2, 25, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, "crimson_alchemist_boots");
    public static final DeferredItem<CultArmorItem> CRIMSON_ALCHEMIST_HELMET = alchemist("helmet", CRIMSON_ALCHEMIST, ArmorType.HELMET);
    public static final DeferredItem<CultArmorItem> CRIMSON_ALCHEMIST_CHESTPLATE = alchemist("chestplate", CRIMSON_ALCHEMIST, ArmorType.CHESTPLATE);
    public static final DeferredItem<CultArmorItem> CRIMSON_ALCHEMIST_LEGGINGS = alchemist("leggings", CRIMSON_ALCHEMIST, ArmorType.LEGGINGS);
    public static final DeferredItem<CultArmorItem> CRIMSON_ALCHEMIST_BOOTS_ITEM = alchemist("boots", CRIMSON_ALCHEMIST_BOOTS, ArmorType.BOOTS);

    private static DeferredItem<CultArmorItem> alchemist(String piece, ArmorMaterial material, ArmorType type) {
        return tabbed(ITEMS.registerItem("crimson_alchemist_" + piece,
                p -> new CultArmorItem(p.humanoidArmor(material, type).rarity(Rarity.RARE))));
    }

    /** Extra stacks for the Concilium creative tab: the Execution Axe as it comes out of the matrix, with Beheading II. */
    public static void tabExtras(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output out) {
        ItemStack axe = new ItemStack(EXECUTION_AXE.get());
        params.holders().lookup(Registries.ENCHANTMENT).flatMap(l -> l.get(CREnchantments.BEHEADING))
                .ifPresent(h -> axe.enchant(h, 2));
        out.accept(axe);
    }

    private CRRegistry() {
    }

    /** A runic bauble: Thaumaturge's runic charge (and NCR's bonus, if any) as default components; slots come from tags. */
    private static DeferredItem<Item> runic(String name, int charge, Rarity rarity, RunicBonus bonus) {
        return ITEMS.registerItem(name, p -> {
            p.stacksTo(1).rarity(rarity).component(TTDataComponents.RUNIC_CHARGE.get(), charge);
            return new Item(bonus == null ? p : p.component(RUNIC_BONUS.get(), bonus));
        });
    }

    private static ArmorMaterial cultArmour(int durability, int boots, int legs, int chest, int helm, int enchant,
                                            net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, float toughness, String asset) {
        return new ArmorMaterial(durability, Map.of(ArmorType.BOOTS, boots, ArmorType.LEGGINGS, legs, ArmorType.CHESTPLATE, chest,
                ArmorType.HELMET, helm), enchant, sound, toughness, 0.0F, CRIMSON_PLATE_REPAIR,
                ResourceKey.create(EquipmentAssets.ROOT_ID, CultContent.id(asset)));
    }

    private static <I extends Item> DeferredItem<I> tabbed(DeferredItem<I> item) {
        com.thaumaturgicconcilium.TCRegistry.addToTab(item);
        return item;
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        COMPONENTS.register(bus);
    }
}
