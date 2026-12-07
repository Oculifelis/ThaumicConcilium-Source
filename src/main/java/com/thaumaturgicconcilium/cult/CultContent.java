package com.thaumaturgicconcilium.cult;

import com.thaumaturgicconcilium.cult.enchant.CREnchantments;
import com.thaumaturgicconcilium.cult.enchant.Chameleon;
import com.thaumaturgicconcilium.cult.entity.OvergrownTaintacle;
import com.leclowndu93150.thaumaturge.content.entity.AbstractTaintacle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import com.thaumaturgicconcilium.cult.golem.CRGolems;
import com.thaumaturgicconcilium.cult.item.VerdantBand;
import com.thaumaturgicconcilium.cult.spell.CRSpells;
import com.thaumaturgicconcilium.cult.village.CRVillagers;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import org.slf4j.Logger;

/**
 * The cult content: Crimson Cult gear, archers, enchantments, dark foci, golem materials, runic baubles and scribing tools,
 * ported from New Crimson Revelations (Thaumcraft 6; IcarussOne and the Thaumic Modding Team, after MobiusFlip's Crimson
 * Revelations). Registered from {@link ThaumaturgicConcilium}.
 */
public final class CultContent {
    public static final String MODID = ThaumaturgicConcilium.MODID;
    public static final Logger LOG = ThaumaturgicConcilium.LOG;

    private CultContent() {
    }

    public static void init(IEventBus modBus) {
        CRRegistry.register(modBus);
        CRSpells.register(modBus);
        CRGolems.register(modBus);
        CRVillagers.register(modBus);
        modBus.addListener(CultContent::attributes);
        modBus.addListener(CultContent::spawnPlacements);
        modBus.addListener(CREnchantments::registerDataMaps);
        modBus.addListener(com.thaumaturgicconcilium.cult.compat.GauntletBonus::registerDataMaps);
        com.thaumaturgicconcilium.cult.compat.GauntletBonus.init();
        com.thaumaturgicconcilium.cult.compat.GauntletCaps.register(modBus);
        modBus.addListener(Chameleon::registerPayloads);
        modBus.addListener(VerdantBand::capabilities);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.OnDatapackSyncEvent e) ->
                e.sendRecipes(CRRegistry.INFUSION_ENCHANTING.get()));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(CRRegistry.OVERGROWN_TAINTACLE.get(), OvergrownTaintacle.createAttributes().build());
    }

    /** The Overgrown Taintacle spawns as Thaumaturge's taintacles do (biome spawn: Thaumaturge's Tainted Lands, by biome tag). */
    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(CRRegistry.OVERGROWN_TAINTACLE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AbstractTaintacle::checkTaintacleSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // the extra Tainted Lands spawns also add Thaumaturge's taint seeds and swarms, which have no placement of their own
        for (String name : new String[] {"taint_seed", "taint_swarm"}) {
            BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath("thaumaturge", name))
                    .ifPresent(type -> groundPlacement(event, type));
        }
    }

    @SuppressWarnings("unchecked")
    private static void groundPlacement(RegisterSpawnPlacementsEvent event, EntityType<?> type) {
        event.register((EntityType<Mob>) type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
