package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.thaumaturgicbases.revolver.TBRevolver;
import com.thaumaturgicbases.TBParticles;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicbases.item.LancetItem;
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
import net.minecraft.world.phys.Vec3;

/**
 * A crimson cultist with the Bloodletter musket or the Crimson Lancet. The musket's one heavy shot is followed by a
 * bayonet charge, then it loads with the cultist's own blood. Once that would leave too little, it has to load by hand.
 * With the lancet it only comes closer, and leaps the last blocks.
 */
public class CrimsonBloodletter extends CrimsonGunner {
    public static final ResourceKey<LootTable> EQUIPMENT =
            ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_bloodletter"));

    private static final float SHOT_DAMAGE = 12.0F;
    private static final float BAYONET_DAMAGE = 6.0F;
    private static final float LANCET_DAMAGE = 8.0F;
    private static final float LOAD_COST = 4.0F;
    private static final float PAYS_ABOVE = 1.0F / 3.0F;

    public CrimsonBloodletter(EntityType<? extends CrimsonBloodletter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCultistAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new BleedGoal(this));
        addIdleGoals();
        addTargetGoals();
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    private boolean hasLancet() {
        return getMainHandItem().getItem() instanceof LancetItem;
    }

    private void stab(ServerLevel level, LivingEntity target) {
        swing(InteractionHand.MAIN_HAND);
        boolean lancet = hasLancet();
        if (target.hurtServer(level, damageSources().mobAttack(this), lancet ? LANCET_DAMAGE : BAYONET_DAMAGE) && lancet) {
            LancetItem.strike(level, target, this);
        }
    }

    /** Loads the gun with its own health. False when it has too little left for that. */
    private boolean payForShot(ServerLevel level) {
        if (getHealth() <= getMaxHealth() * PAYS_ABOVE) return false;
        setHealth(getHealth() - LOAD_COST);
        blood(level, position().add(0.0, getBbHeight() * 0.65, 0.0), 10, 0.3);
        level.playSound(null, getX(), getY(), getZ(), TBRevolver.RELOAD.get(), SoundSource.HOSTILE, 1.0F, 0.7F);
        return true;
    }

    private static void blood(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(TBParticles.CRIMSON_MIST.get(), at.x, at.y, at.z, count, spread, spread, spread, 0.0);
        level.sendParticles(TBParticles.BLOOD_FLECK.get(), at.x, at.y, at.z, count / 2 + 1, spread, spread, spread, 0.04);
    }

    private static final class BleedGoal extends GunGoal<CrimsonBloodletter> {
        private enum Step { STRAFE, FLARE, CHARGE, LOAD }

        private static final double NEAR = 8.0;
        private static final double FAR = 14.0;
        private static final double RANGE = 18.0;
        private static final double REACH = 2.4;
        private static final int STRAFE_TICKS = 30;
        private static final int FLARE_TICKS = 20;
        private static final int LOST_TICKS = 10;
        private static final int CHARGE_TICKS = 90;
        private static final int LOAD_TICKS = 60;
        private static final int MELEE_COOLDOWN = 20;
        private static final int LUNGE_COOLDOWN = 60;
        private static final double LUNGE_MIN = 3.0;
        private static final double LUNGE_MAX = 6.0;
        private static final double CHARGE_SPEED = 1.5;

        private Step step = Step.STRAFE;
        private int ticks;
        private int lost;
        private int meleeWait;
        private int lungeWait;

        BleedGoal(CrimsonBloodletter mob) {
            super(mob);
        }

        @Override
        public void start() {
            super.start();
            // A load that was cut short is finished first.
            if (step != Step.LOAD) go(Step.STRAFE);
        }

        @Override
        public void stop() {
            super.stop();
            if (step == Step.CHARGE) go(Step.LOAD);
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null || !(mob.level() instanceof ServerLevel level)) return;
            double distance = mob.distanceTo(target);
            boolean sees = mob.getSensing().hasLineOfSight(target);
            lost = sees ? 0 : lost + 1;
            if (meleeWait > 0) meleeWait--;
            if (lungeWait > 0) lungeWait--;
            mob.getLookControl().setLookAt(target, 60.0F, 60.0F);
            ticks++;
            if (mob.hasLancet()) {
                chase(level, target, distance, sees, 1.2);
                return;
            }
            switch (step) {
                case STRAFE -> {
                    if (distance > FAR || !sees) {
                        mob.setXxa(0.0F);
                        mob.getNavigation().moveTo(target, 1.0);
                    } else {
                        strafe(target, ticks, distance < NEAR);
                    }
                    if (ticks >= STRAFE_TICKS && sees && distance <= RANGE) {
                        mob.getNavigation().stop();
                        go(Step.FLARE);
                    }
                }
                case FLARE -> {
                    stand();
                    face(target);
                    if (lost > LOST_TICKS) {
                        go(Step.STRAFE);
                        return;
                    }
                    mob.aim(AIM_FLARE, target.getId());
                    blood(level, mob.muzzle(mark(target, 1.0F), 1.0F), 1 + ticks / 8, 0.08);
                    if (ticks >= FLARE_TICKS) {
                        mob.fire(level, target, SHOT_DAMAGE, 0.8F);
                        go(Step.CHARGE);
                    }
                }
                case CHARGE -> {
                    if (chase(level, target, distance, sees, CHARGE_SPEED) || ticks >= CHARGE_TICKS) {
                        go(mob.payForShot(level) ? Step.STRAFE : Step.LOAD);
                        if (step == Step.LOAD) {
                            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), TBRevolver.RELOAD.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
                        }
                    }
                }
                case LOAD -> {
                    mob.getNavigation().stop();
                    stand();
                    if (ticks >= LOAD_TICKS) go(Step.STRAFE);
                }
            }
        }

        /** Runs the target down, and says whether it struck this tick. */
        private boolean chase(ServerLevel level, LivingEntity target, double distance, boolean sees, double speed) {
            mob.setXxa(0.0F);
            if (mob.hasLancet() && sees && lungeWait <= 0 && mob.onGround() && distance >= LUNGE_MIN && distance <= LUNGE_MAX) {
                Vec3 leap = new Vec3(target.getX() - mob.getX(), 0.0, target.getZ() - mob.getZ()).normalize().scale(0.35 + distance * 0.13);
                mob.setDeltaMovement(leap.x, 0.32, leap.z);
                mob.needsSync = true;
                lungeWait = LUNGE_COOLDOWN;
            }
            mob.getNavigation().moveTo(target, speed);
            if (meleeWait > 0 || !sees || distance > REACH + target.getBbWidth() / 2.0) return false;
            face(target);
            mob.stab(level, target);
            meleeWait = MELEE_COOLDOWN;
            return true;
        }

        private void go(Step next) {
            step = next;
            ticks = 0;
            if (next != Step.FLARE) mob.aim(AIM_NONE, 0);
            if (next == Step.STRAFE) turn();
        }
    }
}
