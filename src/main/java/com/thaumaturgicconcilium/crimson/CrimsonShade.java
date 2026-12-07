package com.thaumaturgicconcilium.crimson;

import com.thaumaturgicconcilium.TCDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Crimson Shade: a hooded wraith called through the veil (8 HP). It flies, claws at players and never at the cult (4
 * damage and a short Weakness), and fades back through the veil on its own timer (20 seconds by default). A Summoner calls it
 * through the veil and owns it; when that Summoner dies or is gone, the shade fades within a second.
 */
public class CrimsonShade extends Monster {
    public static final int DEFAULT_LIFE = 400;
    /** Life left once its Summoner is gone. */
    public static final int FADE_TICKS = 20;
    /** Claw damage. */
    public static final double BITE = 4.0;
    /** Ticks of Weakness a hit leaves (3 s). */
    public static final int WEAKNESS_TICKS = 60;
    /** Ticks of life left, synced so the client can fade it out over the last moments. */
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(CrimsonShade.class, EntityDataSerializers.INT);

    /** The Summoner that called it, or null for a wild shade (spawn egg, command). */
    private @Nullable UUID owner;

    public CrimsonShade(EntityType<? extends CrimsonShade> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, BITE).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LIFE, DEFAULT_LIFE);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getLife() {
        return entityData.get(DATA_LIFE);
    }

    public void setLife(int ticks) {
        entityData.set(DATA_LIFE, ticks);
    }

    public void setOwner(@Nullable Entity summoner) {
        owner = summoner == null ? null : summoner.getUUID();
    }

    public @Nullable UUID getOwnerId() {
        return owner;
    }

    public boolean isOwnedBy(Entity summoner) {
        return owner != null && owner.equals(summoner.getUUID());
    }

    /** Cuts its life short so it fades back through the veil. */
    public void fadeSoon() {
        owner = null;
        if (getLife() > FADE_TICKS) {
            setLife(FADE_TICKS);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (owner != null && tickCount % 10 == 0) {
                Entity summoner = level.getEntity(owner);
                if (summoner == null || !summoner.isAlive()) {
                    fadeSoon();
                }
            }
            int life = getLife() - 1;
            setLife(life);
            if (life <= 0) {
                double y = getY() + getBbHeight() * 0.5;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), y, getZ(), 12, 0.25, 0.4, 0.25, 0.02);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), y, getZ(), 6, 0.2, 0.3, 0.2, 0.01);
                discard();
            }
        }
    }

    /** Never turns on the cult, whatever hurt it. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !TCCrimson.isCultMember(target) && super.canAttack(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target != null && TCCrimson.isCultMember(target) ? null : target);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (TCCrimson.isCultMember(target)) {
            return false;
        }
        // A cold touch of shadow, not a blow: no knockback or weapon enchantments, only the Shade's attack damage.
        if (!target.hurtServer(level, TCDamage.source(level(), TCDamage.SHADE_TOUCH, this, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
            return false;
        }
        setLastHurtMob(target);
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS, 0), this);
        }
        return true;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Life", getLife());
        out.storeNullable("Owner", UUIDUtil.CODEC, owner);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setLife(in.getIntOr("Life", DEFAULT_LIFE));
        owner = in.read("Owner", UUIDUtil.CODEC).orElse(null);
    }
}
