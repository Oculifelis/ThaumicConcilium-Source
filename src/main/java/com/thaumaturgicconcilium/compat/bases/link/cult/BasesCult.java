package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.thaumaturgicconcilium.TCRegistry;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.function.BiFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The cult's gunners, which carry Thaumic Bases guns: the Crimson Duelist, Seer and Bloodletter and their spawn eggs.
 * Reached only from {@code CompatB} when Thaumic Bases is loaded.
 */
public final class BasesCult {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumaturgicConcilium.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonDuelist>> CRIMSON_DUELIST = gunner("crimson_duelist", CrimsonDuelist::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonSeer>> CRIMSON_SEER = gunner("crimson_seer", CrimsonSeer::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonBloodletter>> CRIMSON_BLOODLETTER =
            gunner("crimson_bloodletter", CrimsonBloodletter::new);

    public static final DeferredItem<SpawnEggItem> CRIMSON_DUELIST_EGG = egg("crimson_duelist_spawn_egg", CRIMSON_DUELIST);
    public static final DeferredItem<SpawnEggItem> CRIMSON_SEER_EGG = egg("crimson_seer_spawn_egg", CRIMSON_SEER);
    public static final DeferredItem<SpawnEggItem> CRIMSON_BLOODLETTER_EGG = egg("crimson_bloodletter_spawn_egg", CRIMSON_BLOODLETTER);

    private BasesCult() {
    }

    private static <T extends CrimsonGunner> DeferredHolder<EntityType<?>, EntityType<T>> gunner(String name,
            BiFunction<EntityType<T>, Level, T> factory) {
        return ENTITIES.register(name, () -> EntityType.Builder.<T>of(factory::apply, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F)
                .notInPeaceful().clientTrackingRange(8).updateInterval(3)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id(name))));
    }

    private static DeferredItem<SpawnEggItem> egg(String name, DeferredHolder<EntityType<?>, ? extends EntityType<?>> type) {
        return ITEMS.registerItem(name, SpawnEggItem::new, p -> p.spawnEgg(type.get()));
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        TCRegistry.addToTab(CRIMSON_DUELIST_EGG);
        TCRegistry.addToTab(CRIMSON_SEER_EGG);
        TCRegistry.addToTab(CRIMSON_BLOODLETTER_EGG);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CRIMSON_DUELIST.get(), CrimsonDuelist.createAttributes().build());
            event.put(CRIMSON_SEER.get(), CrimsonSeer.createAttributes().build());
            event.put(CRIMSON_BLOODLETTER.get(), CrimsonBloodletter.createAttributes().build());
        });
    }
}
