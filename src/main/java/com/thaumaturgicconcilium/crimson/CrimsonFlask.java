package com.thaumaturgicconcilium.crimson;

import com.fundamentum.thrown.ThrownWeapon;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.thaumaturgicconcilium.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A thrown Crimson Flask (Fundamentum thrown weapon). It shatters on the first creature or block it meets.
 * The taint flask leaves a cloud of Poison and Flux Taint. The fire flask sets the ground around it alight and
 * burns everything close by, sparing the thrower's fellow cultists when a cultist threw it.
 */
public class CrimsonFlask extends ThrownWeapon {
    static final float TAINT_RADIUS = 3.0F;
    static final int TAINT_DURATION = 100;
    static final int TAINT_EFFECT_TICKS = 100;
    static final double FIRE_RADIUS = 2.5;
    static final int FIRE_SPREAD = 2;
    static final float FIRE_DAMAGE = 3.0F;
    static final int FIRE_SECONDS = 4;

    public CrimsonFlask(EntityType<? extends CrimsonFlask> type, Level level) {
        super(type, level);
    }

    private boolean fire() {
        return getType() == TCCrimson.CRIMSON_FIRE_FLASK_ENTITY.get();
    }

    @Override
    protected Item getDefaultItem() {
        return fire() ? TCCrimson.CRIMSON_FIRE_FLASK.get() : TCCrimson.CRIMSON_TAINT_FLASK.get();
    }

    /** A cultist's flask flies through its own side. */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (owner != null && TCCrimson.isCultMember(owner) && TCCrimson.isCultMember(target)) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    protected void onBreak(ServerLevel level) {
        level.playSound(null, blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1.0F, 0.9F + random.nextFloat() * 0.2F);
        if (fire()) {
            burst(level);
        } else {
            cloud(level);
        }
    }

    private void cloud(ServerLevel level) {
        AreaEffectCloud cloud = new AreaEffectCloud(level, getX(), getY(), getZ());
        if (getOwner() instanceof LivingEntity owner) {
            cloud.setOwner(owner);
        }
        cloud.setRadius(TAINT_RADIUS);
        cloud.setRadiusOnUse(-0.25F);
        cloud.setWaitTime(10);
        cloud.setDuration(TAINT_DURATION);
        cloud.setRadiusPerTick(-TAINT_RADIUS / TAINT_DURATION);
        cloud.setCustomParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF6B2D6E));
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, TAINT_EFFECT_TICKS, 0));
        cloud.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, TAINT_EFFECT_TICKS, 0));
        level.addFreshEntity(cloud);
        level.sendParticles(ParticleTypes.WITCH, getX(), getY() + 0.2, getZ(), 24, 0.6, 0.3, 0.6, 0.05);
    }

    private void burst(ServerLevel level) {
        Entity owner = getOwner();
        boolean cultThrow = owner != null && TCCrimson.isCultMember(owner);
        level.playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), 30, 0.8, 0.3, 0.8, 0.04);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.3, getZ(), 8, 0.5, 0.2, 0.5, 0.02);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FIRE_RADIUS),
                e -> e.isAlive() && !e.fireImmune() && e.distanceToSqr(this) <= FIRE_RADIUS * FIRE_RADIUS
                        && !(cultThrow && TCCrimson.isCultMember(e)) && (e == owner || Guard.mayHarm(owner, e)))) {
            e.igniteForSeconds(FIRE_SECONDS);
            e.hurtServer(level, damageSources().source(DamageTypes.IN_FIRE, this, owner), FIRE_DAMAGE);
        }
        // a mob's throw follows mob griefing; a player's always lights the ground, as a fire charge does
        if (!(owner instanceof Player) && !EventHooks.canEntityGrief(level, owner == null ? this : owner)) {
            return;
        }
        BlockPos centre = blockPosition();
        for (int dx = -FIRE_SPREAD; dx <= FIRE_SPREAD; dx++) {
            for (int dz = -FIRE_SPREAD; dz <= FIRE_SPREAD; dz++) {
                if (dx * dx + dz * dz > FIRE_SPREAD * FIRE_SPREAD + 1 || random.nextFloat() > 0.6F) {
                    continue;
                }
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos pos = centre.offset(dx, dy, dz);
                    if (BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)) {
                        Guard.place(level, owner, pos, BaseFireBlock.getState(level, pos));
                        break;
                    }
                }
            }
        }
    }
}
