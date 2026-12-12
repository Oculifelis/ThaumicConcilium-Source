package com.thaumaturgicconcilium.compat;

import com.thaumaturgicconcilium.compat.automagy.link.AutomagyLink;
import com.thaumaturgicconcilium.compat.bases.BasesContent;
import com.thaumaturgicconcilium.compat.bases.CrimsonRaid;
import com.thaumaturgicconcilium.compat.bases.link.BasesLink;
import com.thaumaturgicconcilium.compat.bases.link.client.BasesLinkClient;
import com.thaumaturgicconcilium.compat.bases.link.cult.BasesCult;
import com.thaumaturgicconcilium.compat.bases.link.cult.client.BasesCultClient;
import com.thaumaturgicconcilium.compat.gadomancy.SinAuras;
import com.thaumaturgicconcilium.compat.gadomancy.link.GadomancyLink;
import com.thaumaturgicconcilium.compat.golem.TCSeals;
import com.thaumaturgicconcilium.compat.horizons.HorizonsContent;
import com.thaumaturgicconcilium.compat.horizons.client.HorizonsClient;
import com.thaumaturgicconcilium.compat.horizons.link.HorizonsLink;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * Compat part B on 1.21.1: the Valet and Assistant seals and the Drainage Syringe (always), and the Crystalline Eye in the
 * Astral Monitor with {@code automagia}. With {@code thaumaturgicbases}: the Casting Bracelets (warpwood also needs
 * {@code taintedmagic}), the cult's gunners (Crimson Duelist, Seer and Bloodletter) and the Crimson Raid. With
 * {@code gadomancyawakened}: the sin auras on Aura Pylons. With {@code thaumichorizons}: the Golem Bydlo, the Red-Powered
 * Mind (also needs {@code automagia}), the Doped Squid (also needs {@code thaumaturgicbases}), their creature infusions
 * (datapack recipes) and the Stasis Jar the Assistant seal fills. Classes that name partner types sit in {@code link}
 * packages and are only reached when that partner is loaded.
 */
public final class CompatB {
    public static final String AUTOMAGY = "automagia";
    public static final String BASES = "thaumaturgicbases";
    public static final String GADOMANCY = "gadomancyawakened";
    public static final String HORIZONS = "thaumichorizons";
    public static final String TAINTED_MAGIC = "taintedmagic";

    private CompatB() {
    }

    private static boolean loaded(String modid) {
        return ModList.get().isLoaded(modid) && com.thaumaturgicconcilium.TCConfig.compat(modid);
    }

    public static void register(IEventBus modBus) {
        CompatBContent.register(modBus);
        TCSeals.register(modBus);
        boolean bases = loaded(BASES);
        boolean horizons = loaded(HORIZONS);
        boolean automagy = loaded(AUTOMAGY);
        CrimsonRaid.register(bases);
        if (horizons) {
            HorizonsContent.register(modBus, automagy);
            HorizonsLink.register();
        }
        if (bases) {
            BasesContent.register(modBus, loaded(TAINTED_MAGIC));
            BasesCult.register(modBus);
            if (horizons) {
                BasesLink.register(modBus);
            }
        }
        if (loaded(GADOMANCY)) {
            SinAuras.register(modBus);
            GadomancyLink.register();
        }
        if (automagy) {
            AutomagyLink.register();
        }
    }

    public static void initClient(IEventBus modBus) {
        com.thaumaturgicconcilium.compat.client.CompatBClient.init(modBus);
        if (loaded(BASES)) {
            BasesCultClient.init(modBus);
        }
        if (loaded(HORIZONS)) {
            HorizonsClient.init(modBus, loaded(AUTOMAGY));
            if (loaded(BASES)) {
                BasesLinkClient.init(modBus);
            }
        }
    }
}
