package com.thaumaturgicconcilium.cult.village;

import static com.thaumaturgicconcilium.cult.CultContent.MODID;

import com.google.common.collect.ImmutableSet;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NCR's Thaumaturge villager. Its job site is Thaumaturge's arcane workbench; its trades are datapack files
 * ({@code villager_trade/thaumaturge/<level>/}, read by {@link CRTrades}), and its tower is added to the vanilla
 * villages by lithostitched pool modifiers, all in data.
 */
public final class CRVillagers {
    public static final DeferredRegister<PoiType> POI = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, MODID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, MODID);

    public static final DeferredHolder<PoiType, PoiType> THAUMATURGE_POI = POI.register("thaumaturge",
            () -> new PoiType(ImmutableSet.copyOf(TTBlocks.ARCANE_WORKBENCH.get().getStateDefinition().getPossibleStates()), 1, 1));
    public static final DeferredHolder<VillagerProfession, VillagerProfession> THAUMATURGE = PROFESSIONS.register("thaumaturge", () -> {
        ResourceKey<PoiType> poi = THAUMATURGE_POI.getKey();
        return new VillagerProfession(MODID + ":thaumaturge", h -> h.is(poi), h -> h.is(poi), ImmutableSet.of(), ImmutableSet.of(),
                SoundEvents.VILLAGER_WORK_LIBRARIAN);
    });

    private CRVillagers() {
    }

    public static void register(IEventBus bus) {
        POI.register(bus);
        PROFESSIONS.register(bus);
    }
}
