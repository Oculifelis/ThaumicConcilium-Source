package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Crimson Summoner (the veil caller): a cultist in layered black-violet vestments (24 HP) that hangs back 10-12 blocks
 * from its enemy, runs from anyone within 6 blocks and never fights hand to hand. It holds a void flame over its raised
 * hand. With a target in reach and no shades out it chants for {@link #CHANT} ticks, the flame burning taller; a hit
 * breaks the chant. A finished chant calls {@link #SHADES_PER_CALL} {@link CrimsonShade}s at once (never more than
 * {@link #MAX_SHADES} alive), each lasting {@link #SHADE_LIFE} ticks, then it rests {@link #COOLDOWN} ticks. Its shades
 * fade when it dies. These are the "interruptible chant" defaults; the numbers live in the constants below.
 */
public class CrimsonSummoner extends EntityCultist implements KitingAttackGoal.KitingMob {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_summoner"));

    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(CrimsonSummoner.class, EntityDataSerializers.BOOLEAN);

    /** Ticks of chanting before the shades come (3 s). */
    public static final int CHANT = 60;
    /** Ticks of rest after a call (25 s). */
    public static final int COOLDOWN = 500;
    /** Ticks of rest after a broken chant (2 s). */
    public static final int CANCEL_COOLDOWN = 40;
    /** Shades one finished chant calls. */
    public static final int SHADES_PER_CALL = 3;
    /** Most of its own shades alive at once. */
    public static final int MAX_SHADES = 3;
    /** Ticks a called shade lasts (20 s). */
    public static final int SHADE_LIFE = 400;
    /** How far away its shades still count toward {@link #MAX_SHADES}. */
    public static final double SHADE_RANGE = 48.0;

    private int casting;
    private int cooldown = CANCEL_COOLDOWN;
    @Nullable
    private LivingEntity castTarget;
    /** Chants finished and chants broken, for the self test. */
    int calls;
    int cancelled;

    public CrimsonSummoner(EntityType<? extends CrimsonSummoner> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CASTING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 6.0F, 1.0, 1.3));
        goalSelector.addGoal(2, new KitingAttackGoal(this, 20, 12.0F));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new CultistHurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true, (t, l) -> TCCrimson.isThaumaturge(t)));
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    @Override
    public boolean meleeMode() {
        return false;
    }

    public boolean isCasting() {
        return entityData.get(CASTING);
    }

    /** Starts a chant when it is rested and none of its shades are out. */
    @Override
    public void kiteAttack(ServerLevel level, LivingEntity target) {
        if (casting > 0 || cooldown > 0 || !ownedShades(level).isEmpty()) {
            return;
        }
        startChant(target);
    }

    /** Begins the chant at the target. */
    void startChant(LivingEntity target) {
        startChant(target, Math.max(1, TCDataMaps.cultInt(this, "chant_ticks", CHANT)));
    }

    /** Begins a chant of the given length (the self test uses a short one). */
    void startChant(LivingEntity target, int ticks) {
        casting = ticks;
        castTarget = target;
        entityData.set(CASTING, true);
        playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.0F, 1.1F);
    }

    private void cancelChant() {
        casting = 0;
        castTarget = null;
        cooldown = TCDataMaps.cultInt(this, "chant_break_cooldown_ticks", CANCEL_COOLDOWN);
        cancelled++;
        entityData.set(CASTING, false);
        playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
    }

    private void finishChant(ServerLevel level, LivingEntity target) {
        casting = 0;
        castTarget = null;
        cooldown = TCDataMaps.cultInt(this, "cooldown_ticks", COOLDOWN);
        calls++;
        entityData.set(CASTING, false);
        for (int i = 0, n = TCDataMaps.cultInt(this, "shades_per_call", SHADES_PER_CALL); i < n; i++) {
            summonShade(level, target, i);
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.8F);
    }

    /** Ticks left of the current chant (0 when not chanting). */
    int chantLeft() {
        return casting;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && casting > 0 && !level().isClientSide()) {
            cancelChant();
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (cooldown > 0) {
            cooldown--;
        }
        if (casting <= 0) {
            return;
        }
        LivingEntity t = castTarget;
        if (t == null || !t.isAlive() || getTarget() == null) {
            cancelChant();
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        if (--casting == 0) {
            finishChant(level, t);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isCasting() && tickCount % 2 == 0) {
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.TWO_PI / 4.0F + tickCount * 0.3F;
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + Mth.cos(a) * 0.7, getY() + 0.2, getZ() + Mth.sin(a) * 0.7,
                        0.0, 0.04, 0.0);
            }
        }
    }

    /** Its own shades still in the world nearby. */
    public List<CrimsonShade> ownedShades(ServerLevel level) {
        return level.getEntitiesOfClass(CrimsonShade.class, getBoundingBox().inflate(SHADE_RANGE), s -> s.isAlive() && s.isOwnedBy(this));
    }

    /** Calls one shade beside it aimed at the target (the i-th of a call), unless {@link #MAX_SHADES} are already out. */
    public boolean summonShade(ServerLevel level, LivingEntity target, int i) {
        if (ownedShades(level).size() >= TCDataMaps.cultInt(this, "max_shades", MAX_SHADES)) {
            return false;
        }
        CrimsonShade shade = TCCrimson.CRIMSON_SHADE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (shade == null) {
            return false;
        }
        double angle = (i + getRandom().nextDouble() * 0.5) * Math.PI * 2.0 / Math.max(1, TCDataMaps.cultInt(this, "shades_per_call", SHADES_PER_CALL));
        double x = getX() + Math.cos(angle) * 1.5;
        double y = getY() + 1.0;
        double z = getZ() + Math.sin(angle) * 1.5;
        shade.snapTo(x, y, z, getYRot(), 0.0F);
        shade.setOwner(this);
        shade.setLife(TCDataMaps.cultInt(this, "shade_lifetime_ticks", SHADE_LIFE));
        shade.setTarget(target);
        level.addFreshEntity(shade);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.8, z, 16, 0.3, 0.5, 0.3, 0.02);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.8, z, 6, 0.25, 0.4, 0.25, 0.01);
        return true;
    }

    /** Test hook: ticks of rest left before it may chant. */
    void setCooldown(int ticks) {
        cooldown = ticks;
    }

    /** Its shades fade back through the veil when it dies. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            ownedShades(level).forEach(CrimsonShade::fadeSoon);
        }
    }
}
