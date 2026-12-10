package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Crimson Warden: a robed cult caster with no shield (50 HP, armour 6) that soaks up harm meant for the cult. While it
 * is fighting (it has a target), {@link #REDIRECT_SHARE} of every hit on a cult member within {@link #REDIRECT_RADIUS}
 * blocks lands on the Warden instead, and the member takes the rest. A red thread of light runs from the Warden to each
 * member it protects and a ring of mana turns around it, both drawn client side. Wardens never protect each other, so a
 * hit never bounces between two of them. Hits that ignore invulnerability ({@code /kill}, the void) are never moved.
 *
 * <p>When it spawns (not from an egg or a command), {@code rare_chance} of Wardens are replaced on their first tick by a
 * {@link CrimsonHierarch}, which keeps its place, name, tags and target.
 * All numbers are cult_tuning data (see docs/DATA.md).
 */
public class CrimsonWarden extends EntityCultist {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_warden"));
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(CrimsonWarden.class, EntityDataSerializers.BOOLEAN);
    /** Save key for a Warden still waiting to be replaced by a Hierarch. */
    public static final String ASCEND_KEY = "Ascend";

    /** Chance a spawned Warden is replaced by a Crimson Hierarch. */
    public static final double RARE_CHANCE = 0.1;

    /** Share of a protected member's damage the Warden takes on itself. */
    public static final double REDIRECT_SHARE = 0.75;
    /** How far from the Warden a member is protected, in blocks. */
    public static final double REDIRECT_RADIUS = 10.0;
    /** Health under which it stops protecting and fights for itself, as a fraction of its maximum (0 never stops). */
    public static final double REDIRECT_MIN_HEALTH = 0.0;
    /** Colour of the threads and the aura. */
    public static final int LINK_COLOR = 0xC0203A;
    private static final DustParticleOptions LINK = new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(LINK_COLOR).toVector3f(), 0.7F);

    /** Set while a hit is being moved, so the Warden's own share is never moved again. */
    private static final ThreadLocal<Boolean> MOVING = ThreadLocal.withInitial(() -> false);

    public CrimsonWarden(EntityType<? extends CrimsonWarden> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTIVE, false);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        if (getType() == TCCrimson.CRIMSON_WARDEN.get() && reason != MobSpawnType.SPAWN_EGG && reason != MobSpawnType.COMMAND
                && reason != MobSpawnType.CONVERSION
                && getRandom().nextDouble() < Mth.clamp(tuning("rare_chance", RARE_CHANCE), 0.0, 1.0)) {
            ascend = true;
        }
        return result;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        attackGoals();
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new CultistHurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true, t -> TCCrimson.isThaumaturge(t)));
    }

    /** Its fighting goals: the Warden closes to melee. */
    protected void attackGoals() {
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 0.9, false));
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    protected double tuning(String key, double fallback) {
        return TCDataMaps.cultTuning(this, key, fallback);
    }

    public double redirectShare() {
        return Mth.clamp(tuning("redirect_share", REDIRECT_SHARE), 0.0, 1.0);
    }

    public double redirectRadius() {
        return tuning("redirect_radius", REDIRECT_RADIUS);
    }

    /** True while it protects the cult: it has a living target and enough health left. Synced for the threads. */
    public boolean isProtecting() {
        return entityData.get(ACTIVE);
    }

    boolean computeProtecting() {
        LivingEntity target = getTarget();
        return isAlive() && target != null && target.isAlive()
                && getHealth() > getMaxHealth() * tuning("redirect_min_health", REDIRECT_MIN_HEALTH);
    }

    /** Whether this Warden shields that entity: a living cult mob near it, never a Warden, never itself. */
    public boolean protects(LivingEntity e) {
        double r = redirectRadius();
        return e != this && e.isAlive() && e instanceof Mob && !(e instanceof CrimsonWarden) && TCCrimson.isCultMember(e)
                && e.distanceToSqr(this) <= r * r;
    }

    /** The members it shields right now (client side too, for the threads). */
    public List<LivingEntity> protectedMembers() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(redirectRadius()), this::protects);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean active = computeProtecting();
        if (active != entityData.get(ACTIVE)) {
            entityData.set(ACTIVE, active);
        }
    }

    // ---------------------------------------------------------------- the Hierarch roll
    /** Set at spawn when this Warden is to be replaced by a Hierarch; saved, so a world-gen spawn keeps it. */
    private boolean ascend;

    /** Hook for the Hierarch, which hears who hurt a member it shields. */
    void noteWardAttacker(@Nullable Entity attacker) {
    }

    /** True while it waits to be replaced by a Hierarch. */
    public boolean ascending() {
        return ascend;
    }

    void markAscend() {
        ascend = true;
    }

    /**
     * Replaces this Warden with a Crimson Hierarch in its place, keeping its facing, name, tags, target, home and
     * persistence; returns the Hierarch, or null if it could not be made.
     */
    @Nullable CrimsonHierarch ascend(ServerLevel level) {
        ascend = false;
        CrimsonHierarch h = TCCrimson.CRIMSON_HIERARCH.get().create(level);
        if (h == null) {
            return null;
        }
        h.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
        h.setYHeadRot(getYHeadRot());
        h.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.CONVERSION, null);
        h.setCustomName(getCustomName());
        h.setCustomNameVisible(isCustomNameVisible());
        for (String tag : getTags()) {
            h.addTag(tag);
        }
        if (isPersistenceRequired()) {
            h.setPersistenceRequired();
        }
        if (hasRestriction()) {
            h.restrictTo(getRestrictCenter(), (int) getRestrictRadius());
        }
        h.setTarget(getTarget());
        level.addFreshEntity(h);
        discard();
        return h;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        if (ascend) {
            out.putBoolean(ASCEND_KEY, true);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        ascend = in.getBooleanOr(ASCEND_KEY, false);
    }

    /** Moves a share of each hit on a protected member onto the nearest active Warden. */
    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOW, LivingIncomingDamageEvent.class, CrimsonWarden::redirect);
    }

    private static void redirect(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (MOVING.get() || !(victim.level() instanceof ServerLevel level) || event.getAmount() <= 0.0F
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || victim instanceof CrimsonWarden
                || !TCCrimson.isCultMember(victim)) {
            return;
        }
        CrimsonWarden warden = guardianOf(level, victim);
        if (warden == null) {
            return;
        }
        float moved = (float) (event.getAmount() * warden.redirectShare());
        if (moved <= 0.0F) {
            return;
        }
        event.setAmount(event.getAmount() - moved);
        MOVING.set(true);
        try {
            warden.hurt(event.getSource(), moved);
        } finally {
            MOVING.set(false);
        }
        warden.redirected++;
        warden.noteWardAttacker(event.getSource().getEntity());
        Vec3 from = warden.position().add(0.0, warden.getBbHeight() * 0.7, 0.0);
        Vec3 to = victim.position().add(0.0, victim.getBbHeight() * 0.6, 0.0);
        for (int i = 0; i <= 8; i++) {
            Vec3 p = from.lerp(to, i / 8.0);
            level.sendParticles(LINK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
    }

    /** The nearest Warden that is protecting and covers this member, or null. */
    static @Nullable CrimsonWarden guardianOf(ServerLevel level, LivingEntity victim) {
        CrimsonWarden best = null;
        double bestD = Double.MAX_VALUE;
        for (CrimsonWarden w : level.getEntitiesOfClass(CrimsonWarden.class, victim.getBoundingBox().inflate(32.0),
                w -> w.computeProtecting() && w.protects(victim))) {
            double d = w.distanceToSqr(victim);
            if (d < bestD) {
                bestD = d;
                best = w;
            }
        }
        return best;
    }

    /** Hits it has taken for the cult, for the self test. */
    int redirected;

    @Override
    public void tick() {
        if (ascend && level() instanceof ServerLevel server && isAlive()) {
            ascend(server);
            return;
        }
        super.tick();
        if (level().isClientSide() && entityData.get(ACTIVE)) {
            // the mana aura: a slow ring at the waist
            double angle = tickCount * 0.25;
            for (int k = 0; k < 2; k++) {
                double a = angle + k * Math.PI;
                level().addParticle(ParticleTypes.ENCHANT, getX() + Math.cos(a) * 0.9, getY() + 1.0, getZ() + Math.sin(a) * 0.9, 0.0, 0.05, 0.0);
            }
            if (tickCount % 4 == 0) {
                // the threads to each protected member
                Vec3 from = position().add(0.0, getBbHeight() * 0.7, 0.0);
                for (LivingEntity e : protectedMembers()) {
                    Vec3 to = e.position().add(0.0, e.getBbHeight() * 0.6, 0.0);
                    int steps = Math.max(3, (int) (from.distanceTo(to) * 2.0));
                    for (int i = 0; i <= steps; i++) {
                        Vec3 p = from.lerp(to, i / (double) steps);
                        level().addParticle(LINK, p.x, p.y, p.z, 0.0, 0.0, 0.0);
                    }
                }
            }
        }
    }
}
