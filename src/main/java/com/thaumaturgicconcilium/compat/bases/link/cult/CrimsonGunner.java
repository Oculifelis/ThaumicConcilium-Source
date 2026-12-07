package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.thaumaturgicbases.revolver.TBRevolver;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import java.util.EnumSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A crimson cultist that fights with one of the guns. What it aims at is known on both sides, for the line and the pose. */
public abstract class CrimsonGunner extends EntityCultist {
    public static final int AIM_NONE = 0;
    public static final int AIM_SHOT = 1;
    public static final int AIM_EXECUTE = 2;
    /** The gun is up, with no line. */
    public static final int AIM_FLARE = 3;
    /** The gun is down and the eye on it is shut. */
    public static final int AIM_SHUT = 4;

    private static final EntityDataAccessor<Byte> AIM = SynchedEntityData.defineId(CrimsonGunner.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> AIM_AT = SynchedEntityData.defineId(CrimsonGunner.class, EntityDataSerializers.INT);
    private static final double SHOULDER_HEIGHT = 1.375;
    private static final double SHOULDER_SIDE = 0.35;
    private static final double BARREL = 0.9;

    protected CrimsonGunner(EntityType<? extends CrimsonGunner> type, Level level) {
        super(type, level);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AIM, (byte) AIM_NONE);
        builder.define(AIM_AT, 0);
    }

    public int aim() {
        return entityData.get(AIM);
    }

    protected final void aim(int aim, int target) {
        entityData.set(AIM, (byte) aim);
        entityData.set(AIM_AT, target);
    }

    /** What the gun points at, or null when it is down. */
    public LivingEntity aimTarget() {
        return aim() != AIM_NONE && level().getEntity(entityData.get(AIM_AT)) instanceof LivingEntity e ? e : null;
    }

    /** The middle of a target at a point between ticks, where the line ends and the shot goes. */
    public static Vec3 mark(LivingEntity target, float partial) {
        return target.getPosition(partial).add(0.0, target.getBbHeight() * 0.65, 0.0);
    }

    /** The gun's muzzle when it points at {@code mark}. */
    public Vec3 muzzle(Vec3 mark, float partial) {
        Vec3 feet = getPosition(partial);
        Vec3 flat = new Vec3(mark.x - feet.x, 0.0, mark.z - feet.z).normalize();
        double side = getMainArm() == HumanoidArm.RIGHT ? SHOULDER_SIDE : -SHOULDER_SIDE;
        Vec3 shoulder = feet.add(-flat.z * side, SHOULDER_HEIGHT, flat.x * side);
        return shoulder.add(mark.subtract(shoulder).normalize().scale(BARREL));
    }

    protected final void fire(ServerLevel level, LivingEntity target, float damage, float pitch) {
        Vec3 mark = mark(target, 1.0F);
        level.addFreshEntity(new GunnerBullet(level, this, muzzle(mark, 1.0F), mark, damage));
        level.playSound(null, getX(), getY(), getZ(), TBRevolver.SHOT.get(), SoundSource.HOSTILE, 1.0F, pitch);
    }

    /** One of its bullets reached a living thing. {@code hurt} is false when a shield or anything else stopped it. */
    protected void shotLanded(LivingEntity target, boolean hurt) {
    }

    /** One of its bullets hit nothing that lives. */
    protected void shotMissed() {
    }

    protected abstract static class GunGoal<T extends CrimsonGunner> extends Goal {
        protected final T mob;
        private boolean clockwise;

        protected GunGoal(T mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return target != null && target.isAlive() && mob.canAttack(target);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            mob.setAggressive(true);
        }

        @Override
        public void stop() {
            mob.setAggressive(false);
            mob.aim(AIM_NONE, 0);
            mob.getNavigation().stop();
            stand();
        }

        /** Circles the target, backing off when it is too near. */
        protected final void strafe(LivingEntity target, int ticks, boolean back) {
            mob.getNavigation().stop();
            if (ticks % 20 == 0 && mob.getRandom().nextFloat() < 0.4F) clockwise = !clockwise;
            mob.getMoveControl().strafe(back ? -0.5F : 0.0F, clockwise ? 0.5F : -0.5F);
            face(target);
        }

        protected final void turn() {
            clockwise = mob.getRandom().nextBoolean();
        }

        protected final void face(LivingEntity target) {
            mob.lookAt(target, 30.0F, 30.0F);
            mob.setYBodyRot(mob.getYRot());
        }

        protected final void stand() {
            mob.setXxa(0.0F);
            mob.setZza(0.0F);
        }
    }
}
