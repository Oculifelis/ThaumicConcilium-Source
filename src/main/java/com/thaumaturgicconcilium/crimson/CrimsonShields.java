package com.thaumaturgicconcilium.crimson;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgicconcilium.TCDamage;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * What the Crimson Cult shields do while raised, read from the item data map
 * {@code data/thaumaturgicconcilium/data_maps/item/shield_guard.json} (written by tools/gen_crimson.py).
 *
 * <ul>
 * <li>Core guard: a mob or player that hits the raised shield in melee burns for {@code burn_seconds}.</li>
 * <li>Spikes: the same attacker takes {@code thorn_damage} of the {@code shield_spikes} damage type (Fundamentum's
 * pierce kind), and the shield loses {@code thorn_durability} more durability for it.</li>
 * </ul>
 *
 * <p>The tower shield's provoke of the cult is not here: Fundamentum's faction provoke starts and stops it from
 * {@code data/thaumaturgicconcilium/fundamentum/provoke/crimson_tower_shield.json} (radius, linger, when), against the
 * Crimson Cult faction {@code data/thaumaturgicconcilium/fundamentum/factions/crimson_cult.json}.
 */
public final class CrimsonShields {
    public record ShieldGuard(float burnSeconds, float thornDamage, int thornDurability) {
        public static final Codec<ShieldGuard> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0.0F, 600.0F).optionalFieldOf("burn_seconds", 0.0F).forGetter(ShieldGuard::burnSeconds),
                Codec.floatRange(0.0F, 1000.0F).optionalFieldOf("thorn_damage", 0.0F).forGetter(ShieldGuard::thornDamage),
                Codec.intRange(0, 10000).optionalFieldOf("thorn_durability", 0).forGetter(ShieldGuard::thornDurability))
                .apply(i, ShieldGuard::new));
    }

    public static final DataMapType<Item, ShieldGuard> SHIELD_GUARD = DataMapType.builder(ThaumaturgicConcilium.id("shield_guard"),
            Registries.ITEM, ShieldGuard.CODEC).build();

    private CrimsonShields() {
    }

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterDataMapTypesEvent e) -> e.register(SHIELD_GUARD));
        gameBus.addListener(CrimsonShields::onBlock);
    }

    private static ShieldGuard guardOf(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : stack.typeHolder().getData(SHIELD_GUARD);
    }

    /** A plain melee hit: the attacker struck with its own body or held weapon. */
    private static boolean isMelee(DamageSource source) {
        return source.getEntity() != null && source.getDirectEntity() == source.getEntity()
                && (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO));
    }

    private static void onBlock(LivingShieldBlockEvent event) {
        LivingEntity holder = event.getEntity();
        if (!event.getBlocked() || !(holder.level() instanceof ServerLevel level) || !isMelee(event.getDamageSource())
                || !(event.getDamageSource().getEntity() instanceof LivingEntity attacker) || attacker == holder) {
            return;
        }
        ItemStack shield = holder.getItemBlockingWith();
        ShieldGuard guard = guardOf(shield != null ? shield : holder.getUseItem());
        if (guard == null) {
            return;
        }
        if (guard.burnSeconds() > 0.0F) {
            attacker.igniteForSeconds(guard.burnSeconds());
        }
        if (guard.thornDamage() > 0.0F) {
            attacker.hurtServer(level, TCDamage.source(level, TCDamage.SHIELD_SPIKES, holder, holder), guard.thornDamage());
            if (guard.thornDurability() > 0) {
                event.setShieldDamage(event.shieldDamage() + guard.thornDurability());
            }
        }
    }
}
