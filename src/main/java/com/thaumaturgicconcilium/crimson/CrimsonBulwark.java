package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.config.ThaumaturgeCommonConfig;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Bulwark: a cultist in Knight plates with the Crimson Cult Shield and no weapon (40 HP). It keeps to the
 * nearest cult caster (the tag {@link TCCrimson#BULWARK_CHARGES}) within {@link #GUARD_RANGE} blocks and stands
 * {@link #GUARD_DISTANCE} blocks out from it toward the enemy, shield raised and facing the enemy, so arrows and spells
 * from the front hit the shield. It lowers the shield and fights bare-handed once the enemy is within
 * {@link #SHIELD_DROP_RANGE} blocks, and only leaves its caster for enemies within {@link #ENGAGE_RANGE} blocks of it.
 * It wears Thaumaturge runic shielding: {@link #RUNIC_CHARGE} points of absorption that recharge one at a time from the
 * local aura, on Thaumaturge's own timings and vis cost (common config shieldRecharge, shieldWait, shieldCost).
 * <p>
 * It also empowers the cult: every {@link #EMPOWER_COOLDOWN} ticks, while a fellow cult member within
 * {@link #EMPOWER_RANGE} blocks is fighting a target, it raises a red spirit flame in its empty hand for
 * {@link #EMPOWER_WINDUP} ticks and then gives Strength ({@link #EMPOWER_AMPLIFIER}, {@link #EMPOWER_DURATION} ticks)
 * to up to {@link #EMPOWER_TARGETS} of those members, the ones nearest their targets, and the red flame pours out of
 * its hand along an arc to each ({@link BulwarkCastPayload}, drawn client side). Empowered members glow faintly red while the Strength lasts ({@link TCCrimson#EMPOWERED_UNTIL}).
 * Only cult members ({@link TCCrimson#isCultMember}) that are mobs ever qualify, never players and never itself.
 */
public class CrimsonBulwark extends EntityCultist {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_bulwark"));
    public static final String NEXT_CYCLE_KEY = "RunicNextCycle";
    public static final String EMPOWER_COOLDOWN_KEY = "EmpowerCooldown";
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(CrimsonBulwark.class, EntityDataSerializers.BOOLEAN);

    /** How far its empowering reaches, in blocks. */
    public static final double EMPOWER_RANGE = 12.0;
    /** Ticks between empowering casts (12 seconds). */
    public static final int EMPOWER_COOLDOWN = 240;
    /** Ticks before it tries again when a cast found nobody left to empower. */
    public static final int EMPOWER_RETRY = 40;
    /** Most cult members one cast empowers. */
    public static final int EMPOWER_TARGETS = 3;
    /** Strength level given, 0 for Strength I. */
    public static final int EMPOWER_AMPLIFIER = 0;
    /** Ticks the Strength lasts (15 seconds). */
    public static final int EMPOWER_DURATION = 300;
    /** Ticks the flame burns in its hand before the Strength lands (1 second). */
    public static final int EMPOWER_WINDUP = 20;
    /** Colour of the embers that rise off its flame and off each empowered member. */
    public static final int EMPOWER_SPARK_COLOR = 0xE0201C;
    /** Client side: ticks the flame stream from its hand to the members stays drawn (FlameTrail.LIFE). */
    public static final int TRAIL_TICKS = 16;
    /** Client side: tick the flame stream reaches the members (FlameTrail.TRAVEL). */
    public static final int TRAIL_ARRIVE = 5;

    /** Points of runic shielding (absorption) it wears. */
    public static final int RUNIC_CHARGE = 6;
    /** How far it looks for a caster to guard. */
    public static final double GUARD_RANGE = 16.0;
    /** How far out from its caster it stands, toward the enemy. */
    public static final double GUARD_DISTANCE = 2.0;
    /** Enemies this close to its caster (or to it, with no caster) are fought in melee. */
    public static final double ENGAGE_RANGE = 6.0;
    /** The shield comes down for melee once the enemy is this close. */
    public static final double SHIELD_DROP_RANGE = 4.0;
    /** Ticks between melee swings. */
    public static final int ATTACK_INTERVAL = 20;

    private long nextCycle;
    private int lastShield;
    private int castTicks;
    private int empowerCooldown;
    /** Client only: ticks since the current cast began, for the arm rising and the flame growing. */
    private int castAge;
    /** Client only: tickCount when the last cast landed, or -1; and the members it landed on. */
    private int trailStart = -1;
    private int[] trailTargets = new int[0];

    public CrimsonBulwark(EntityType<? extends CrimsonBulwark> type, Level level) {
        super(type, level);
    }

    /**
     * Melee damage: the 6 it had plus the Crimson Blade's 6.5 (3 for a sword, 3.5 for the crimson void tier), which it
     * used to hold. It holds only its shield now, so the blade's damage lives here.
     */
    public static final double ATTACK_DAMAGE = 12.5;

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.MAX_ABSORPTION, RUNIC_CHARGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CASTING, false);
    }

    /** Clears the red glow when an empowered member loses its Strength early (milk, a totem, a command). */
    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, MobEffectEvent.Remove.class, e -> {
            if (!e.isCanceled() && e.getEffect().is(MobEffects.DAMAGE_BOOST) && !e.getEntity().level().isClientSide()
                    && e.getEntity().hasData(TCCrimson.EMPOWERED_UNTIL)) {
                e.getEntity().removeData(TCCrimson.EMPOWERED_UNTIL);
            }
        });
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new GuardGoal());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new CultistHurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true, t -> TCCrimson.isThaumaturge(t)));
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                                  @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(TCCrimson.CRIMSON_CULT_SHIELD.get()));
        int charge = runicCharge();
        var maxAbsorption = getAttribute(Attributes.MAX_ABSORPTION);
        if (maxAbsorption != null) {
            maxAbsorption.setBaseValue(charge);
        }
        setAbsorptionAmount(charge);
        lastShield = charge;
        return data;
    }

    /** Points of runic shielding it wears (cult_tuning {@code runic_shielding}, default {@link #RUNIC_CHARGE}). */
    public int runicCharge() {
        return TCDataMaps.cultInt(this, "runic_shielding", RUNIC_CHARGE);
    }

    private double tuning(String key, double fallback) {
        return TCDataMaps.cultTuning(this, key, fallback);
    }

    /** Raises the off-hand shield if it holds one. */
    public void raiseShield() {
        if (!isUsingItem() && getOffhandItem().canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK)) {
            startUsingItem(InteractionHand.OFF_HAND);
        }
    }

    public void lowerShield() {
        if (isUsingItem() && getUsedItemHand() == InteractionHand.OFF_HAND) {
            stopUsingItem();
        }
    }

    public boolean isShieldRaised() {
        return isUsingItem() && getUsedItemHand() == InteractionHand.OFF_HAND;
    }

    /** The nearest living caster it guards, or null. */
    public @Nullable LivingEntity findCharge() {
        LivingEntity best = null;
        double range = tuning("guard_radius", GUARD_RANGE);
        double bestD = range * range;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
                e -> e != this && e.isAlive() && e.getType().builtInRegistryHolder().is(TCCrimson.BULWARK_CHARGES))) {
            double d = e.distanceToSqr(this);
            if (d <= bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        boolean shielded = getAbsorptionAmount() > 0.0F;
        boolean hurt = super.hurt(source, amount);
        if (hurt && shielded) {
            float pitch = 1.1F + getRandom().nextFloat() * 0.1F;
            level.playSound(null, blockPosition(), TTSounds.RUNICSHIELDEFFECT.get(), SoundSource.HOSTILE, 0.66F, pitch);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        super.customServerAiStep();
        tickRunicShield(level);
        tickEmpower(level);
    }

    /** Whether it is casting (the red flame burns in its hand); synced to the client. */
    public boolean isCasting() {
        return entityData.get(CASTING);
    }

    /** Client side: ticks since the current cast began (0 when not casting). */
    public int castAge() {
        return castAge;
    }

    public int empowerCooldown() {
        return empowerCooldown;
    }

    public void setEmpowerCooldown(int ticks) {
        empowerCooldown = Math.max(0, ticks);
    }

    /** True for a cult member other than itself, a mob (never a player), alive and fighting a target outside the cult. */
    public boolean canEmpower(Entity e) {
        if (e == this || !(e instanceof Mob mob) || !mob.isAlive() || !TCCrimson.isCultMember(mob)) {
            return false;
        }
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && !TCCrimson.isCultMember(target);
    }

    /** The cult members a cast would empower now: in range and fighting, nearest their targets first, at most {@link #EMPOWER_TARGETS}. */
    public List<Mob> empowerTargets() {
        double range = tuning("empower_radius", EMPOWER_RANGE);
        int most = TCDataMaps.cultInt(this, "empower_targets", EMPOWER_TARGETS);
        List<Mob> found = new ArrayList<>(level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(range),
                e -> canEmpower(e) && e.distanceToSqr(this) <= range * range));
        found.sort(Comparator.comparingDouble(m -> m.distanceToSqr(m.getTarget())));
        return found.size() > most ? new ArrayList<>(found.subList(0, most)) : found;
    }

    /** Starts a cast if it is off cooldown, not already casting, and a fellow member is fighting nearby. */
    public boolean startEmpower() {
        if (castTicks > 0 || empowerCooldown > 0 || empowerTargets().isEmpty()) {
            return false;
        }
        castTicks = EMPOWER_WINDUP;
        entityData.set(CASTING, true);
        return true;
    }

    /** One server tick of the cast: counts the cooldown down, starts a cast when it can, and lands it when the wind-up ends. */
    public void tickEmpower(ServerLevel level) {
        if (empowerCooldown > 0) {
            empowerCooldown--;
        }
        if (castTicks > 0) {
            List<Mob> targets = empowerTargets();
            if (!targets.isEmpty()) {
                getLookControl().setLookAt(targets.get(0), 30.0F, 30.0F);
            }
            if (--castTicks == 0) {
                finishEmpower(level, targets);
            }
            return;
        }
        if (tickCount % 5 == 0) {
            startEmpower();
        }
    }

    private void finishEmpower(ServerLevel level, List<Mob> targets) {
        entityData.set(CASTING, false);
        if (targets.isEmpty()) {
            empowerCooldown = EMPOWER_RETRY;
            return;
        }
        empowerCooldown = TCDataMaps.cultInt(this, "empower_cooldown_ticks", EMPOWER_COOLDOWN);
        int duration = TCDataMaps.cultInt(this, "empower_duration_ticks", EMPOWER_DURATION);
        int amplifier = TCDataMaps.cultInt(this, "empower_amplifier", EMPOWER_AMPLIFIER);
        long until = level.getGameTime() + duration;
        List<Integer> ids = new ArrayList<>(targets.size());
        for (Mob m : targets) {
            m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, amplifier), this);
            m.setData(TCCrimson.EMPOWERED_UNTIL, until);
            ids.add(m.getId());
        }
        // The packet holds 16 at most; a pack that strengthens more still does, with that many arcs drawn.
        PacketDistributor.sendToPlayersTrackingEntity(this,
                new BulwarkCastPayload(getId(), ids.size() > 16 ? ids.subList(0, 16) : ids));
    }

    /** Client side: the cast landed on these members; starts the flame stream to each. */
    public void landCast(List<Integer> targets) {
        trailStart = tickCount;
        trailTargets = targets.stream().mapToInt(Integer::intValue).toArray();
    }

    /** While its flame stream may be on screen it stays drawn (1.21.1 culls by the entity's own box). */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling();
        return level().isClientSide() && trailAge(0.0F) >= 0.0F ? box.inflate(EMPOWER_RANGE + 1.0) : box;
    }

    /** Client side: ticks since the last cast landed (with the partial tick), or -1 once its flame stream is gone. */
    public float trailAge(float partialTick) {
        return trailStart < 0 ? -1.0F : tickCount - trailStart + partialTick;
    }

    /** Client side: the members the last cast landed on, while its flame stream is drawn. */
    public int[] trailTargets() {
        return trailTargets;
    }

    /** Where its raised casting hand is, in the world. */
    public Vec3 handPos() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double side = getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
        double rx = -Mth.cos(yaw) * side;
        double rz = -Mth.sin(yaw) * side;
        double fx = -Mth.sin(yaw);
        double fz = Mth.cos(yaw);
        return new Vec3(getX() + rx * 0.36 + fx * 0.1, getY() + getBbHeight() * 1.18, getZ() + rz * 0.36 + fz * 0.1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            return;
        }
        castAge = isCasting() ? castAge + 1 : 0;
        if (isCasting() && tickCount % 3 == 0) {
            Vec3 hand = handPos();
            level().addParticle(new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(EMPOWER_SPARK_COLOR).toVector3f(), 0.7F), hand.x + (getRandom().nextDouble() - 0.5) * 0.3,
                    hand.y + 0.3 + getRandom().nextDouble() * 0.3, hand.z + (getRandom().nextDouble() - 0.5) * 0.3, 0.0, 0.03, 0.0);
        }
        if (trailStart >= 0) {
            int age = tickCount - trailStart;
            if (age > TRAIL_TICKS) {
                trailStart = -1;
                trailTargets = new int[0];
            } else if (age >= TRAIL_ARRIVE && age < TRAIL_ARRIVE + 6) {
                // a few embers rise off each member as the flame catches on it
                for (int id : trailTargets) {
                    Entity e = level().getEntity(id);
                    if (e != null && getRandom().nextInt(2) == 0) {
                        level().addParticle(new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(EMPOWER_SPARK_COLOR).toVector3f(), 0.6F), e.getRandomX(0.6),
                                e.getY() + e.getBbHeight() * (0.4 + getRandom().nextDouble() * 0.6), e.getRandomZ(0.6), 0.0, 0.05, 0.0);
                    }
                }
            }
        }
    }

    /** Thaumaturge's runic shielding rules (RunicShielding.tick), for a mob with a fixed charge. */
    void tickRunicShield(ServerLevel level) {
        long now = level.getGameTime();
        int shield = (int) getAbsorptionAmount();
        if (shield <= 0 && lastShield > 0) {
            nextCycle = now + ThaumaturgeCommonConfig.SHIELD_WAIT.get();
        }
        lastShield = shield;
        if (shield >= runicCharge() || now < nextCycle) {
            return;
        }
        BlockPos pos = blockPosition();
        float cost = ThaumaturgeCommonConfig.SHIELD_COST.get().floatValue();
        if (cost > 0.0F && AuraHelper.getVis(level, pos) < cost) {
            return;
        }
        setAbsorptionAmount(shield + 1);
        lastShield = shield + 1;
        nextCycle = now + ThaumaturgeCommonConfig.SHIELD_RECHARGE.get();
        if (cost > 0.0F) {
            AuraHelper.drainVis(level, pos, cost, false);
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putLong(NEXT_CYCLE_KEY, nextCycle);
        out.putInt(EMPOWER_COOLDOWN_KEY, empowerCooldown);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        nextCycle = in.getLongOr(NEXT_CYCLE_KEY, 0L);
        empowerCooldown = Math.max(0, in.getIntOr(EMPOWER_COOLDOWN_KEY, 0));
        lastShield = (int) getAbsorptionAmount();
    }

    /**
     * Guards the nearest caster: stands between it and the enemy with the shield raised toward the enemy, and fights
     * in melee when the enemy comes close to the caster or to itself.
     */
    final class GuardGoal extends Goal {
        @Nullable
        private LivingEntity charge;
        private int rescan;
        private int attackCooldown;
        private int repath;

        GuardGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private void refresh() {
            if (--rescan <= 0 || charge == null || !charge.isAlive()) {
                charge = findCharge();
                rescan = 10;
            }
        }

        @Override
        public boolean canUse() {
            refresh();
            return charge != null || liveTarget() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            lowerShield();
            getNavigation().stop();
        }

        private @Nullable LivingEntity liveTarget() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() ? t : null;
        }

        @Override
        public void tick() {
            if (attackCooldown > 0) {
                attackCooldown--;
            }
            LivingEntity c = charge;
            LivingEntity threat = liveTarget();
            if (threat == null && c instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null && m.getTarget().isAlive()
                    && !TCCrimson.isCultMember(m.getTarget())) {
                setTarget(m.getTarget());
                threat = liveTarget();
            }
            double engageRange = tuning("engage_range", ENGAGE_RANGE);
            double dropRange = tuning("shield_drop_range", SHIELD_DROP_RANGE);
            double guardDistance = tuning("guard_distance", GUARD_DISTANCE);
            boolean engage = threat != null && (c == null
                    || threat.distanceToSqr(c) <= engageRange * engageRange || distanceToSqr(threat) <= dropRange * dropRange);
            if (threat != null) {
                getLookControl().setLookAt(threat, 30.0F, 30.0F);
                if (distanceToSqr(threat) > dropRange * dropRange) {
                    raiseShield();
                } else {
                    lowerShield();
                }
            } else {
                lowerShield();
            }
            if (engage) {
                if (--repath <= 0) {
                    getNavigation().moveTo(threat, 1.0);
                    repath = 10;
                }
                if (attackCooldown <= 0 && castTicks <= 0 && isWithinMeleeAttackRange(threat) && getSensing().hasLineOfSight(threat)) {
                    lowerShield();
                    swing(InteractionHand.MAIN_HAND);
                    doHurtTarget(threat);
                    attackCooldown = TCDataMaps.cultInt(CrimsonBulwark.this, "attack_interval_ticks", ATTACK_INTERVAL);
                }
                return;
            }
            if (c == null) {
                return;
            }
            Vec3 spot;
            if (threat != null) {
                Vec3 dir = new Vec3(threat.getX() - c.getX(), 0.0, threat.getZ() - c.getZ());
                spot = dir.lengthSqr() < 1.0E-4 ? c.position() : c.position().add(dir.normalize().scale(guardDistance));
            } else {
                spot = c.position();
            }
            double away = distanceToSqr(spot);
            double near = threat != null ? 1.0 : (guardDistance + 1.0) * (guardDistance + 1.0);
            if (away > near) {
                if (--repath <= 0) {
                    getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
                    repath = 10;
                }
            } else {
                getNavigation().stop();
            }
        }
    }
}
