package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.thaumaturgicbases.revolver.TBRevolver;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A crimson cultist with the Executioner revolver, sent through a crimson portal now and then. It strafes 8 to 14 blocks
 * away, aims for a second, fires twice and reloads standing still. A target under a third of its health gets one slower,
 * heavier shot, and one within 4 blocks is hit with the pistol.
 */
public class CrimsonDuelist extends CrimsonGunner {
    public static final ResourceKey<LootTable> EQUIPMENT =
            ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_duelist"));

    private static final float SHOT_DAMAGE = 7.0F;
    private static final float EXECUTE_DAMAGE = 12.0F;
    private static final float EXECUTE_BELOW = 1.0F / 3.0F;

    public CrimsonDuelist(EntityType<? extends CrimsonDuelist> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCultistAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new DuelGoal(this));
        addIdleGoals();
        addTargetGoals();
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    static boolean executes(LivingEntity target) {
        return target.getHealth() < target.getMaxHealth() * EXECUTE_BELOW;
    }

    private static final class DuelGoal extends GunGoal<CrimsonDuelist> {
        private enum Step { STRAFE, AIM, SHOOT, RELOAD }

        private static final double NEAR = 8.0;
        private static final double FAR = 14.0;
        private static final double RANGE = 16.0;
        private static final double MELEE = 4.0;
        private static final double REACH = 2.2;
        private static final int STRAFE_TICKS = 25;
        private static final int AIM_TICKS = 20;
        private static final int EXECUTE_TICKS = 30;
        private static final int SHOT_GAP = 12;
        private static final int RELOAD_TICKS = 50;
        private static final int LOST_TICKS = 10;
        private static final int MELEE_COOLDOWN = 25;

        private Step step = Step.STRAFE;
        private int ticks;
        private int lost;
        private int shots;
        private int meleeWait;
        private boolean execute;

        DuelGoal(CrimsonDuelist mob) {
            super(mob);
        }

        @Override
        public void start() {
            super.start();
            // An interrupted reload is finished first, so losing sight of the target never skips it.
            if (step != Step.RELOAD) go(Step.STRAFE);
        }

        @Override
        public void stop() {
            super.stop();
            if (step == Step.SHOOT) go(Step.RELOAD);
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null || !(mob.level() instanceof ServerLevel level)) return;
            double distance = mob.distanceTo(target);
            boolean sees = mob.getSensing().hasLineOfSight(target);
            lost = sees ? 0 : lost + 1;
            if (meleeWait > 0) meleeWait--;
            mob.getLookControl().setLookAt(target, 60.0F, 60.0F);
            ticks++;
            if (distance < MELEE && sees && (step == Step.STRAFE || step == Step.AIM)) {
                if (step == Step.AIM) go(Step.STRAFE);
                brawl(level, target, distance);
                return;
            }
            switch (step) {
                case STRAFE -> {
                    move(target, distance, sees);
                    if (ticks >= STRAFE_TICKS && sees && distance <= RANGE) {
                        go(Step.AIM);
                        mob.getNavigation().stop();
                    }
                }
                case AIM -> {
                    stand();
                    face(target);
                    if (lost > LOST_TICKS) {
                        go(Step.STRAFE);
                        return;
                    }
                    execute = executes(target);
                    mob.aim(execute ? AIM_EXECUTE : AIM_SHOT, target.getId());
                    if (ticks >= (execute ? EXECUTE_TICKS : AIM_TICKS)) {
                        shots = execute ? 1 : 2;
                        go(Step.SHOOT);
                        shoot(level, target);
                    }
                }
                case SHOOT -> {
                    stand();
                    face(target);
                    if (ticks >= SHOT_GAP) shoot(level, target);
                }
                case RELOAD -> {
                    mob.getNavigation().stop();
                    stand();
                    if (ticks >= RELOAD_TICKS) go(Step.STRAFE);
                }
            }
        }

        private void shoot(ServerLevel level, LivingEntity target) {
            mob.fire(level, target, execute ? EXECUTE_DAMAGE : SHOT_DAMAGE, execute ? 0.8F : 1.0F);
            ticks = 0;
            if (--shots <= 0) {
                go(Step.RELOAD);
                level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), TBRevolver.RELOAD.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            }
        }

        private void brawl(ServerLevel level, LivingEntity target, double distance) {
            if (meleeWait > 0) {
                mob.getNavigation().stop();
                mob.getMoveControl().strafe(-0.6F, 0.0F);
                face(target);
                return;
            }
            mob.setXxa(0.0F);
            mob.getNavigation().moveTo(target, 1.1);
            if (distance <= REACH + target.getBbWidth() / 2.0) {
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(level, target);
                meleeWait = MELEE_COOLDOWN;
            }
        }

        private void move(LivingEntity target, double distance, boolean sees) {
            if (distance > FAR || !sees) {
                mob.setXxa(0.0F);
                mob.getNavigation().moveTo(target, 1.0);
                return;
            }
            strafe(target, ticks, distance < NEAR);
        }

        private void go(Step next) {
            step = next;
            ticks = 0;
            if (next == Step.STRAFE || next == Step.RELOAD) mob.aim(AIM_NONE, 0);
            if (next == Step.STRAFE) turn();
        }
    }
}
