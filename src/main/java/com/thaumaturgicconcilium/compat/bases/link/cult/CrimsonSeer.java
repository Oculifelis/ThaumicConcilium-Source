package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.thaumaturgicbases.revolver.TBRevolver;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The marksman that guards a ritual obelisk with a Watcher gun. Every hit in a row makes its next shot heavier, and a miss,
 * a shield or time out of sight takes that away again. After four shots the gun's eye shuts and the seer is easier to hurt.
 */
public class CrimsonSeer extends CrimsonGunner {
    public static final ResourceKey<LootTable> EQUIPMENT =
            ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_seer"));

    private static final float BASE_DAMAGE = 5.0F;
    private static final float STREAK_DAMAGE = 2.0F;
    private static final float MAX_DAMAGE = 13.0F;
    private static final float SHUT_MULTIPLIER = 1.5F;
    private static final int SHUT_TICKS = 60;

    private int streak;
    private int streakOn = -1;
    private int shut;

    public CrimsonSeer(EntityType<? extends CrimsonSeer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCultistAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.ARMOR, 6.0).add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new WatchGoal(this));
        addIdleGoals();
        addTargetGoals();
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    @Override
    protected void shotLanded(LivingEntity target, boolean hurt) {
        streak = !hurt ? 0 : streakOn == target.getId() ? streak + 1 : 1;
        streakOn = target.getId();
    }

    @Override
    protected void shotMissed() {
        streak = 0;
    }

    private float damageTo(LivingEntity target) {
        return streakOn == target.getId() ? Math.min(MAX_DAMAGE, BASE_DAMAGE + STREAK_DAMAGE * streak) : BASE_DAMAGE;
    }

    private void shutEye() {
        shut = SHUT_TICKS;
        aim(AIM_SHUT, 0);
        playSound(TBRevolver.RELOAD.get(), 1.0F, 0.6F);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (shut > 0) aim(--shut > 0 ? AIM_SHUT : AIM_NONE, 0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurtServer(level, source, shut > 0 ? amount * SHUT_MULTIPLIER : amount);
    }

    private boolean staysHome(BlockPos pos) {
        return !hasHome() || isWithinHome(pos);
    }

    private static final class WatchGoal extends GunGoal<CrimsonSeer> {
        private static final double NEAR = 16.0;
        private static final double FAR = 24.0;
        private static final double RANGE = 32.0;
        private static final double BLINK_NEAR = 6.0;
        private static final int BLINK_RANGE = 10;
        private static final int BLINK_TRIES = 16;
        private static final int BLINK_COOLDOWN = 160;
        private static final int WATCH_TICKS = 20;
        private static final int AIM_TICKS = 20;
        private static final int LOST_TICKS = 10;
        private static final int FORGET_TICKS = 20;
        private static final int SHOTS = 4;

        private boolean aiming;
        private int ticks;
        private int lost;
        private int shots;
        private int blinkWait;

        WatchGoal(CrimsonSeer mob) {
            super(mob);
        }

        @Override
        public void start() {
            super.start();
            watch();
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null || !(mob.level() instanceof ServerLevel level)) return;
            double distance = mob.distanceTo(target);
            boolean sees = mob.getSensing().hasLineOfSight(target);
            lost = sees ? 0 : lost + 1;
            if (lost > 0 && lost % FORGET_TICKS == 0 && mob.streak > 0) mob.streak--;
            if (blinkWait > 0) blinkWait--;
            mob.getLookControl().setLookAt(target, 60.0F, 60.0F);
            ticks++;
            if (mob.shut > 0) {
                mob.getNavigation().stop();
                stand();
                watchAgain();
                return;
            }
            if (distance < BLINK_NEAR && blinkWait <= 0 && blink(level, target)) {
                blinkWait = BLINK_COOLDOWN;
                watch();
                return;
            }
            if (!aiming) {
                move(target, distance, sees);
                if (ticks >= WATCH_TICKS && sees && distance <= RANGE) {
                    mob.getNavigation().stop();
                    aiming = true;
                    ticks = 0;
                }
                return;
            }
            stand();
            face(target);
            if (lost > LOST_TICKS) {
                watch();
                return;
            }
            mob.aim(AIM_SHOT, target.getId());
            if (ticks < AIM_TICKS) return;
            mob.fire(level, target, mob.damageTo(target), 1.2F);
            watch();
            if (++shots >= SHOTS) {
                shots = 0;
                mob.shutEye();
            }
        }

        private void move(LivingEntity target, double distance, boolean sees) {
            if (!mob.staysHome(mob.blockPosition())) {
                BlockPos home = mob.getHomePosition();
                mob.setXxa(0.0F);
                mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
            } else if ((distance > FAR || !sees) && mob.staysHome(target.blockPosition())) {
                mob.setXxa(0.0F);
                mob.getNavigation().moveTo(target, 1.0);
            } else {
                strafe(target, ticks, distance < NEAR);
            }
        }

        /** Steps away through the air, to somewhere farther from the target and still by its post. */
        private boolean blink(ServerLevel level, LivingEntity target) {
            RandomSource r = mob.getRandom();
            double from = mob.distanceToSqr(target);
            double x = mob.getX(), y = mob.getY(), z = mob.getZ();
            for (int i = 0; i < BLINK_TRIES; i++) {
                double tx = x + r.nextInt(BLINK_RANGE * 2 + 1) - BLINK_RANGE;
                double ty = y + r.nextInt(7) - 2;
                double tz = z + r.nextInt(BLINK_RANGE * 2 + 1) - BLINK_RANGE;
                if (target.distanceToSqr(tx, ty, tz) <= from + 16.0 || !mob.staysHome(BlockPos.containing(tx, ty, tz))) continue;
                if (!mob.randomTeleport(tx, ty, tz, true)) continue;
                level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.8F);
                level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.8F);
                return true;
            }
            return false;
        }

        private void watch() {
            watchAgain();
            if (mob.shut <= 0) mob.aim(AIM_NONE, 0);
            turn();
        }

        private void watchAgain() {
            aiming = false;
            ticks = 0;
        }
    }
}
