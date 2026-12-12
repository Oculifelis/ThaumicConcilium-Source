package com.thaumaturgicconcilium.compat.horizons.link;

import com.thaumichorizons.item.StasisJarItem;
import com.thaumaturgicconcilium.compat.golem.AssistantCapture;
import net.neoforged.bus.api.IEventBus;

/**
 * Thaumic Horizons link (TC4 Concilium {@code HorizonsIntegration}): the Stasis Jar capture the Assistant seal uses.
 * The four creature infusions of the vat are datapack entries under
 * {@code data/thaumaturgicconcilium/thaumichorizons/vat_infusion}; their research keys resolve in Horizons' namespace,
 * so the entries are created under {@code data/thaumichorizons/thaumaturge/research_entry}. The Nether Explorer,
 * Sloppy Alchemist, Withered Botanist and Protolimb sit in the Horizons vat ban tag.
 */
public final class HorizonsLink {
    private HorizonsLink() {
    }

    public static void register(IEventBus modBus, boolean automagy, boolean bases) {
        AssistantCapture.setCapturer(StasisJarItem::capture);
    }
}
