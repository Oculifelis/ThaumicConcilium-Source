package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandRod;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.thaumaturgicconcilium.TCRegistry;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Crimson Cult's own gear, earned from the faction: Crimson Cloth, the Crimson Top Hat, and the Crimson Cult wand
 * and staff cores (from Thaumic Revelations' crimsoncloth, crimson top hat and crimsoncult cores). Drops come from loot
 * tables and loot modifiers written by tools/gen_regalia.py; the Rubus aspect is pure data.
 */
public final class CrimsonRegalia {
    private static final String MODID = ThaumaturgicConcilium.MODID;

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, MODID);

    public static final TagKey<Item> CLOTH_REPAIR = TagKey.create(Registries.ITEM, ThaumaturgicConcilium.id("repairs_crimson_cloth"));
    /** Durability 50, {2,3,2,1}, enchantability 15. Only the hat uses it. */
    public static final int CRIMSON_CLOTH_DURABILITY = 50;
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CRIMSON_CLOTH_MATERIAL = MATERIALS.register("crimson_cloth",
            () -> new ArmorMaterial(defense(1, 2, 3, 2), 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(CLOTH_REPAIR),
                    List.of(new ArmorMaterial.Layer(ThaumaturgicConcilium.id("crimson_top_hat"))), 0.0F, 0.0F));

    public static final DeferredItem<Item> CRIMSON_CLOTH = tab(ITEMS.registerSimpleItem("crimson_cloth"));
    public static final DeferredItem<CrimsonTopHatItem> CRIMSON_TOP_HAT = tab(ITEMS.registerItem("crimson_top_hat",
            p -> new CrimsonTopHatItem(CRIMSON_CLOTH_MATERIAL, ArmorItem.Type.HELMET,
                    p.durability(ArmorItem.Type.HELMET.getDurability(CRIMSON_CLOTH_DURABILITY)).rarity(Rarity.UNCOMMON)
                    .component(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE)
                    .component(TTDataComponents.RUNIC_CHARGE.get(), CrimsonTopHatItem.RUNIC_CHARGE)
                    .component(TTDataComponents.STACK_WARP.get(), CrimsonTopHatItem.WARP))));

    /** 100 vis, glowing; craft cost 12 like every wand core. */
    public static final DeferredHolder<WandRod, WandRod> ROD_CRIMSON_CULT = rod("crimson_cult", 100, false, false);
    /** 1000 vis, glowing, with runes; craft cost 32 like every staff core. */
    public static final DeferredHolder<WandRod, WandRod> ROD_CRIMSON_CULT_STAFF = rod("crimson_cult_staff", 1000, true, true);
    public static final DeferredItem<ItemWandRod> WAND_ROD_CRIMSON_CULT = tab(ITEMS.registerItem("wand_rod_crimson_cult",
            p -> new ItemWandRod(p.rarity(Rarity.UNCOMMON), ROD_CRIMSON_CULT)));
    public static final DeferredItem<ItemWandRod> STAFF_ROD_CRIMSON_CULT = tab(ITEMS.registerItem("staff_rod_crimson_cult",
            p -> new ItemWandRod(p.rarity(Rarity.RARE), ROD_CRIMSON_CULT_STAFF)));

    private CrimsonRegalia() {
    }

    private static Map<ArmorItem.Type, Integer> defense(int boots, int legs, int chest, int helmet) {
        Map<ArmorItem.Type, Integer> m = new EnumMap<>(ArmorItem.Type.class);
        m.put(ArmorItem.Type.BOOTS, boots);
        m.put(ArmorItem.Type.LEGGINGS, legs);
        m.put(ArmorItem.Type.CHESTPLATE, chest);
        m.put(ArmorItem.Type.HELMET, helmet);
        m.put(ArmorItem.Type.BODY, chest);
        return m;
    }

    private static DeferredHolder<WandRod, WandRod> rod(String name, int capacity, boolean staff, boolean runes) {
        return RODS.register(name, () -> new WandRod(capacity, staff ? 32 : 12,
                ThaumaturgicConcilium.id("textures/models/wand_rod_crimson_cult.png"), (wand, player) -> { }, true, staff, runes,
                ThaumaturgicConcilium.id("crimson_cult_core")));
    }

    private static <T extends Item> DeferredItem<T> tab(DeferredItem<T> item) {
        TCRegistry.addToTab(item);
        return item;
    }

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        ITEMS.register(modBus);
        RODS.register(modBus);
    }
}
