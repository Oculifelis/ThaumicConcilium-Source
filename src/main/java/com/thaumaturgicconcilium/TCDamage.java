package com.thaumaturgicconcilium;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's own damage types (data/thaumaturgicconcilium/damage_type). Their vanilla tags give them the behaviour of the
 * source they replace; data/fundamentum/tags/damage_type gives them a Fundamentum element and class, which only matter
 * when Fundamentum is installed.
 */
public final class TCDamage {
    public static final ResourceKey<DamageType> THAUMATURGY = key("thaumaturgy");
    public static final ResourceKey<DamageType> VIS_DISCHARGE = key("vis_discharge");
    public static final ResourceKey<DamageType> SHADOWBEAM = key("shadowbeam");
    public static final ResourceKey<DamageType> CRIMSON_RITE = key("crimson_rite");
    public static final ResourceKey<DamageType> SMITE = key("smite");
    public static final ResourceKey<DamageType> EMBER = key("ember");
    public static final ResourceKey<DamageType> VOID_TOUCH = key("void_touch");
    public static final ResourceKey<DamageType> ARC_BOLT = key("arc_bolt");
    public static final ResourceKey<DamageType> SHADE_TOUCH = key("shade_touch");
    public static final ResourceKey<DamageType> QUICKSILVER_CRUSH = key("quicksilver_crush");
    public static final ResourceKey<DamageType> CHORT_SPIT = key("chort_spit");
    public static final ResourceKey<DamageType> QUENCHING_SPLASH = key("quenching_splash");
    public static final ResourceKey<DamageType> SHIELD_SPIKES = key("shield_spikes");

    private TCDamage() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ThaumaturgicConcilium.id(name));
    }

    /** A source with no attacker. */
    public static DamageSource source(Level level, ResourceKey<DamageType> type) {
        return level.damageSources().source(type);
    }

    /** A source from {@code direct} (the entity that touched the victim), credited to {@code owner} when known. */
    public static DamageSource source(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity owner) {
        return level.damageSources().source(type, direct, owner);
    }
}
