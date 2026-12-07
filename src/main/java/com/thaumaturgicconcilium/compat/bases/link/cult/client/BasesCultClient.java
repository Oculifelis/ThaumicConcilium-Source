package com.thaumaturgicconcilium.compat.bases.link.cult.client;

import com.thaumaturgicconcilium.compat.bases.link.cult.BasesCult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client side of the cult's gunners. */
public final class BasesCultClient {
    private BasesCultClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(BasesCult.CRIMSON_DUELIST.get(), c -> new CrimsonGunnerRenderer(c, CrimsonGunnerOutfit.DUELIST));
            e.registerEntityRenderer(BasesCult.CRIMSON_SEER.get(), c -> new CrimsonGunnerRenderer(c, CrimsonGunnerOutfit.SEER));
            e.registerEntityRenderer(BasesCult.CRIMSON_BLOODLETTER.get(), c -> new CrimsonGunnerRenderer(c, CrimsonGunnerOutfit.BLOODLETTER));
        });
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            e.registerLayerDefinition(CrimsonGunnerOutfit.BODY, CrimsonGunnerOutfit::body);
            e.registerLayerDefinition(CrimsonGunnerOutfit.DUELIST.outfit(), CrimsonGunnerOutfit::duelist);
            e.registerLayerDefinition(CrimsonGunnerOutfit.SEER.outfit(), CrimsonGunnerOutfit::seer);
            e.registerLayerDefinition(CrimsonGunnerOutfit.BLOODLETTER.outfit(), CrimsonGunnerOutfit::bloodletter);
            e.registerLayerDefinition(CrimsonGunnerOutfit.HANDS, CrimsonGunnerOutfit::hands);
        });
    }
}
