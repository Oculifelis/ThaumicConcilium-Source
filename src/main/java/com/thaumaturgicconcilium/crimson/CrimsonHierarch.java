package com.thaumaturgicconcilium.crimson;

import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Hierarch: the Warden's rarer, stronger-willed elder (a tenth of Warden spawns, see {@code rare_chance} on the
 * Warden). It shields the cult like a Warden but takes a smaller share of each hit ({@code redirect_share}), keeps its
 * distance ({@code keep_distance}) instead of closing to melee, and every {@code bolt_interval_ticks} fires a crimson
 * orb at whoever last hurt a member it shields, or else at its own target. Six ward orbs circle its waist.
 * All numbers are cult_tuning data under {@code thaumaturgicconcilium:crimson_hierarch} (see docs/DATA.md).
 */
public class CrimsonHierarch extends CrimsonWarden implements KitingAttackGoal.KitingMob {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_hierarch"));
    /** Its share of a protected member's damage. */
    public static final double REDIRECT_SHARE = 0.5;
    /** Ticks between its bolts. */
    public static final int BOLT_INTERVAL = 60;
    /** Damage of one bolt. */
    public static final int BOLT_DAMAGE = 6;
    /** How far it fires, in blocks. */
    public static final double BOLT_RANGE = 20.0;
    /** How far it stays from its target, in blocks. */
    public static final double KEEP_DISTANCE = 8.0;

    /** Ticks since its last bolt. */
    private int boltClock;
    /** Who last hurt a member it protects. */
    private @Nullable UUID wardAttacker;
    /** Bolts fired, for the self test. */
    int bolts;

    public CrimsonHierarch(EntityType<? extends CrimsonHierarch> type, Level level) {
        super(type, level);
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    @Override
    protected void attackGoals() {
        goalSelector.addGoal(2, new KitingAttackGoal(this, 20, (float) tuning("keep_distance", KEEP_DISTANCE)));
    }

    @Override
    public double redirectShare() {
        return Mth.clamp(tuning("redirect_share", REDIRECT_SHARE), 0.0, 1.0);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (++boltClock >= Math.max(1, TCDataMaps.cultInt(this, "bolt_interval_ticks", BOLT_INTERVAL))) {
            LivingEntity at = boltTarget(level);
            if (at != null) {
                bolt(level, at);
                boltClock = 0;
            }
        }
    }

    @Override
    public boolean meleeMode() {
        return false;
    }

    /** Its bolts run on their own clock (customServerAiStep); the goal only keeps it at range. */
    @Override
    public void kiteAttack(ServerLevel level, LivingEntity target) {
    }

    /** Whoever last hurt a protected member if still near and seen, else its own target; null for none. */
    @Nullable LivingEntity boltTarget(ServerLevel level) {
        double range = tuning("bolt_range", BOLT_RANGE);
        Entity attacker = wardAttacker == null ? null : level.getEntity(wardAttacker);
        for (Entity e : new Entity[]{attacker, getTarget()}) {
            if (e instanceof LivingEntity l && l.isAlive() && l != this && !TCCrimson.isCultMember(l)
                    && l.distanceToSqr(this) <= range * range && hasLineOfSight(l)) {
                return l;
            }
        }
        return null;
    }

    /** One crimson orb at that target. */
    public void bolt(ServerLevel level, LivingEntity target) {
        Vec3 dir = target.getEyePosition().subtract(getEyePosition()).normalize();
        lookAt(target, 100.0F, 100.0F);
        level.addFreshEntity(new CrimsonOrbEntity(level, getX() + dir.x, getEyeY(), getZ() + dir.z, dir, this)
                .withDamage(TCDataMaps.cultInt(this, "bolt_damage", BOLT_DAMAGE)));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.8F, 1.3F);
        bolts++;
    }

    @Override
    void noteWardAttacker(@Nullable Entity attacker) {
        if (attacker instanceof LivingEntity && !TCCrimson.isCultMember(attacker)) {
            wardAttacker = attacker.getUUID();
        }
    }
}
