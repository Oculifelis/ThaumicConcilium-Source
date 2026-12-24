package com.thaumaturgicconcilium.compat.witchery;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * Witchery compat (TC4 {@code WitcheryIntegration} and the {@code TCWITCHERY} mobs): the Chort, Sloppy Alchemist and
 * Burned Witch with the witch's brew data, the crimson symbology spells.
 * The imp deal ({@link ImpPact}) catches offerings given to Witchery's imp.
 * Spawns, loot, research, the Burning Site, the Pontifex's hint for Crimson Spells and the mobs' scan aspects are ordinary
 * data with a {@code neoforge:mod_loaded} condition, so a world's own datapack can change them.
 */
public final class WitcheryCompat {
    private WitcheryCompat() {
    }

    public static void register(IEventBus modBus) {
        WitcheryMobs.register(modBus);
        WitcherySpells.register(modBus);
        ImpPact.register(modBus);
        modBus.addListener((DataPackRegistryEvent.NewRegistry e) -> e.dataPackRegistry(BurnedWitchBrew.REGISTRY_KEY, BurnedWitchBrew.CODEC));
    }
}
