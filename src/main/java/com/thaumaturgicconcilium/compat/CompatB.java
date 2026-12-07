package com.thaumaturgicconcilium.compat;

import com.thaumaturgicconcilium.compat.automagy.link.AutomagyLink;
import com.thaumaturgicconcilium.compat.bases.CrimsonRaid;
import com.thaumaturgicconcilium.compat.bases.link.cult.BasesCult;
import com.thaumaturgicconcilium.compat.bases.link.cult.client.BasesCultClient;
import com.thaumaturgicconcilium.compat.golem.TCSeals;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * Compat part B on 1.21.1: the Valet and Assistant seals and the Drainage Syringe (always), and the Crystalline Eye in the
 * Astral Monitor with {@code automagia}. With {@code thaumaturgicbases}: the cult's gunners (Crimson Duelist, Seer and
 * Bloodletter) and the Crimson Raid. Classes that name Bases types sit in {@code bases.link} and are only reached when
 * Bases is loaded. Thaumic Horizons and Gadomancy have no 1.21.1 build, and the Casting Bracelets are not ported, so that
 * content is left out.
 */
public final class CompatB {
    public static final String AUTOMAGY = "automagia";
    public static final String BASES = "thaumaturgicbases";

    private CompatB() {
    }

    private static boolean loaded(String modid) {
        return ModList.get().isLoaded(modid);
    }

    public static void register(IEventBus modBus) {
        CompatBContent.register(modBus);
        TCSeals.register(modBus);
        boolean bases = loaded(BASES);
        CrimsonRaid.register(bases);
        if (bases) {
            BasesCult.register(modBus);
        }
        if (loaded(AUTOMAGY)) {
            AutomagyLink.register();
        }
    }

    public static void initClient(IEventBus modBus) {
        com.thaumaturgicconcilium.compat.client.CompatBClient.init(modBus);
        if (loaded(BASES)) {
            BasesCultClient.init(modBus);
        }
    }
}
