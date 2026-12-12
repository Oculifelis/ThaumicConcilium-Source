package com.thaumaturgicconcilium.cult.compat;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.cult.CultContent;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Caster's Gauntlet compat (optional): crimson finger caps and a crimson focus setting, fitted to a gauntlet as the
 * {@code thaumaturgicconcilium:crimson} cap. Nothing here registers unless Caster's Gauntlet is installed. The gauntlet's
 * trim colour for this cap comes from {@code mixin.compat.GauntletColorMixin}, which applies only with that mod present.
 */
public final class GauntletCaps {
    /** Crimson trim colour on the gauntlet (ARGB). */
    public static final int CRIMSON = 0xFF962028;
    public static final String CAP_PATH = "crimson";

    private static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, CultContent.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CultContent.MODID);

    /** Same costs as gold caps; the crimson perk is the spell bonus. The wand texture is gold's, used only if fitted to a wand. */
    public static final DeferredHolder<WandCap, WandCap> CAP = CAPS.register(CAP_PATH,
            () -> new WandCap(1.0F, List.of(), 0.0F, 3, ResourceLocation.parse("thaumaturge:textures/models/wand_cap_gold.png")));
    public static final DeferredItem<Item> FINGER_CAPS = ITEMS.registerSimpleItem("finger_caps_crimson", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> FOCUS_SETTING = ITEMS.registerSimpleItem("focus_setting_crimson", new Item.Properties().rarity(Rarity.UNCOMMON));

    private GauntletCaps() {
    }

    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded(GauntletBonus.MOD) || !com.thaumaturgicconcilium.TCConfig.group("castersgauntlet")) {
            return;
        }
        CAPS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(GauntletCaps::tab);
        modBus.addListener(GauntletCaps::packs);
    }

    private static void packs(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.CLIENT_RESOURCES) {
            event.addPackFinders(ThaumaturgicConcilium.id("resourcepacks/casters_gauntlet_compat"), PackType.CLIENT_RESOURCES,
                    Component.literal("Thaumaturgic Concilium: Caster's Gauntlet"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(com.thaumaturgicconcilium.TCRegistry.TAB.getKey())) {
            event.accept(FINGER_CAPS.get());
            event.accept(FOCUS_SETTING.get());
        }
    }
}
