package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.leclowndu93150.thaumaturge.content.particle.TaintFumeParticleOptions;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson High Priest: a cultist in the Praetor's plates over black-violet vestments (40 HP) with a void flame on
 * each hand, the Summoner's own, and Thaumaturge's taint fumes always seeping off it. It keeps its distance and never
 * fights. When a cult member of the tag {@link TCCrimson#HIGH_PRIEST_REVIVES}
 * falls within {@link #REVIVE_RANGE} blocks, the priest remembers it for {@link #FALLEN_MEMORY} ticks; once it has a
 * target it stands still, raises both arms and chants for {@link #CHANT_TICKS} ticks, with the Summoner's soul-fire
 * ring at its feet, while a column of the Summoner's calling fire and smoke builds where the member fell. A hit breaks the chant ({@link #CANCEL_COOLDOWN} ticks of rest, then it tries again). A
 * finished chant raises the fallen member once ({@link #REVIVES} per priest). The raised member drops no loot or
 * experience and can never be raised again.
 */
public class CrimsonHighPriest extends EntityCultist implements KitingAttackGoal.KitingMob {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_high_priest"));
    private static final EntityDataAccessor<Boolean> CHANTING = SynchedEntityData.defineId(CrimsonHighPriest.class, EntityDataSerializers.BOOLEAN);

    /** Entity tag on a raised member: no drops, never raised again. */
    public static final String REVIVED_TAG = "thaumaturgicconcilium.revived";
    public static final String REVIVES_KEY = "RevivesLeft";

    /** Members one priest raises in its life. */
    public static final int REVIVES = 1;
    /** Ticks of chanting before the fallen rises (8 s). */
    public static final int CHANT_TICKS = 160;
    /** Ticks of rest after a broken chant (5 s). */
    public static final int CANCEL_COOLDOWN = 100;
    /** How far from the priest a fall is noticed. */
    public static final double REVIVE_RANGE = 16.0;
    /** Ticks a fall stays raisable (60 s). */
    public static final int FALLEN_MEMORY = 1200;
    /** Ticks between the chant's sounds. */
    public static final int CHANT_SOUND_EVERY = 40;
    /** Taint miasma off its body (client only): fumes per tick at rest, and while chanting. */
    public static final int MIASMA_PER_TICK = 2;
    public static final int MIASMA_PER_TICK_CHANTING = 3;
    /** Thaumaturge's tainted-land fume colour (TaintEnvironmentEvents) for the dark core puffs. */
    public static final int MIASMA_COLOR = 0xD0751891;
    /** Lighter taint violet for the outer puffs, so the miasma reads against the dark robe. */
    public static final int MIASMA_EDGE_COLOR = 0xFFE4C8FF;
    /** One in this many puffs is a dark core puff; the rest are light edge puffs. */
    public static final int MIASMA_CORE_ONE_IN = 4;
    public static final float MIASMA_SCALE = 4.0F;
    public static final float MIASMA_EDGE_SCALE = 4.0F;
    /** Start speeds; the fume's 0.9 drag carries a puff about ten times this far. */
    public static final double MIASMA_RISE = 0.13;
    public static final double MIASMA_SPILL = 0.05;

    private int revivesLeft = REVIVES;
    private int chanting;
    /** Length of the current chant, for how far the fire column has built. */
    private int chantTotal = 1;
    private int cooldown;
    @Nullable
    private EntityType<?> fallenType;
    @Nullable
    private Vec3 fallenAt;
    private long fallenTime;
    /** Whose body it is: priests that saw the same fall share it. */
    @Nullable
    private UUID fallenBody;
    /** Chants broken and members raised, for the self test. */
    int cancelled;
    @Nullable
    Entity raised;

    public CrimsonHighPriest(EntityType<? extends CrimsonHighPriest> type, Level level) {
        super(type, level);
        revivesLeft = TCDataMaps.cultInt(this, "revives", REVIVES);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** Remembers falls for nearby priests and keeps raised members and the King's called cultists from dropping anything. */
    static void register(IEventBus bus) {
        bus.addListener(LivingDeathEvent.class, CrimsonHighPriest::onDeath);
        // First of all, so other mods' kill rewards that skip cancelled drops are skipped too.
        bus.addListener(EventPriority.HIGHEST, LivingDropsEvent.class, e -> {
            if (givesNothing(e.getEntity())) {
                e.setCanceled(true);
            }
        });
        bus.addListener(EventPriority.HIGHEST, LivingExperienceDropEvent.class, e -> {
            if (givesNothing(e.getEntity())) {
                e.setCanceled(true);
            }
        });
    }

    /** Cultists that can be had over and over leave no loot or experience behind. */
    private static boolean givesNothing(Entity e) {
        return wasRaised(e) || e.getTags().contains(CrimsonKing.SUMMON_TAG);
    }

    public static boolean wasRaised(Entity e) {
        return e.getTags().contains(REVIVED_TAG);
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || wasRaised(dead) || !dead.getType().builtInRegistryHolder().is(TCCrimson.HIGH_PRIEST_REVIVES)) {
            return;
        }
        double range = TCDataMaps.cultTuning(TCCrimson.CRIMSON_HIGH_PRIEST.get(), "revive_radius", REVIVE_RANGE);
        for (CrimsonHighPriest priest : level.getEntitiesOfClass(CrimsonHighPriest.class, dead.getBoundingBox().inflate(range),
                p -> p.isAlive() && p.revivesLeft > 0 && p.distanceToSqr(dead) <= range * range)) {
            priest.remember(dead.getType(), dead.position(), level.getGameTime(), dead.getUUID());
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHANTING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 6.0F, 1.0, 1.3) {
            @Override
            public boolean canUse() {
                return chanting <= 0 && super.canUse();
            }
        });
        goalSelector.addGoal(2, new KitingAttackGoal(this, 20, 12.0F));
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
    public boolean meleeMode() {
        return false;
    }

    /** The goal only keeps the distance; the chant runs on its own. */
    @Override
    public void kiteAttack(ServerLevel level, LivingEntity target) {
    }

    public boolean isChanting() {
        return entityData.get(CHANTING);
    }

    public int revivesLeft() {
        return revivesLeft;
    }

    /** Notes a fallen member to raise (the latest fall wins). */
    void remember(EntityType<?> type, Vec3 at, long gameTime, UUID body) {
        fallenBody = body;
        fallenType = type;
        fallenAt = at;
        fallenTime = gameTime;
    }

    private boolean hasFallen(long now) {
        if (fallenType != null && now - fallenTime > TCDataMaps.cultInt(this, "fallen_memory_ticks", FALLEN_MEMORY)) {
            fallenType = null;
            fallenAt = null;
        }
        return fallenType != null && fallenAt != null;
    }

    /** Begins the chant over the remembered fall (the self test passes a short one). */
    void startChant(int ticks) {
        chanting = Math.max(1, ticks);
        chantTotal = chanting;
        entityData.set(CHANTING, true);
        playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.0F, 0.7F);
    }

    int chantLeft() {
        return chanting;
    }

    private void cancelChant() {
        chanting = 0;
        cooldown = TCDataMaps.cultInt(this, "chant_break_cooldown_ticks", CANCEL_COOLDOWN);
        cancelled++;
        entityData.set(CHANTING, false);
        playSound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.9F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && chanting > 0) {
            cancelChant();
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        super.customServerAiStep();
        if (cooldown > 0) {
            cooldown--;
        }
        long now = level.getGameTime();
        if (chanting <= 0) {
            if (cooldown <= 0 && revivesLeft > 0 && getTarget() != null && hasFallen(now)) {
                startChant(TCDataMaps.cultInt(this, "chant_ticks", CHANT_TICKS));
            }
            return;
        }
        if (!hasFallen(now) || revivesLeft <= 0) {
            chanting = 0;
            entityData.set(CHANTING, false);
            return;
        }
        Vec3 at = fallenAt;
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        getLookControl().setLookAt(at.x, at.y + 1.0, at.z);
        if (chanting % CHANT_SOUND_EVERY == 0) {
            level.playSound(null, getX(), getY(), getZ(), TTSounds.CHANT.get(), SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        if (chanting % 4 == 0) {
            float done = 1.0F - chanting / (float) chantTotal;
            // the Summoner's calling fire (its shade-arrival burst), built up as a column over the chant
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + done, at.z, 3 + (int) (done * 8), 0.3, done, 0.3, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + done, at.z, 1 + (int) (done * 3), 0.25, done * 0.8, 0.25, 0.01);
        }
        if (--chanting == 0) {
            raise(level, at);
        }
    }

    /** Dev-server check: two priests over one body raise one member, and the second keeps its revive. */
    public static boolean selfTestOneBody(ServerLevel level, CrimsonHighPriest one, CrimsonHighPriest two, EntityType<?> type) {
        UUID body = UUID.randomUUID();
        one.remember(type, one.position(), level.getGameTime(), body);
        two.remember(type, one.position(), level.getGameTime(), body);
        int before = two.revivesLeft;
        one.raise(level, one.position());
        boolean first = one.raised != null;
        two.raise(level, one.position());
        boolean only = first && two.raised == null && two.revivesLeft == before;
        if (one.raised != null) {
            one.raised.discard();
        }
        if (two.raised != null) {
            two.raised.discard();
        }
        return only;
    }

    private void raise(ServerLevel level, Vec3 at) {
        EntityType<?> type = fallenType;
        UUID body = fallenBody;
        fallenType = null;
        fallenAt = null;
        fallenBody = null;
        entityData.set(CHANTING, false);
        if (type == null) {
            return;
        }
        Entity e = type.create(level);
        if (e == null) {
            return;
        }
        e.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
        e.addTag(REVIVED_TAG);
        com.thaumaturgicconcilium.TCEvents.keepAsIs(e);
        if (e instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            LivingEntity target = getTarget();
            if (target != null && target.isAlive()) {
                mob.setTarget(target);
            }
        }
        level.addFreshEntity(e);
        revivesLeft--;
        raised = e;
        // One body rises once: any other priest over it stops its chant and keeps its revive
        if (body != null) {
            for (CrimsonHighPriest other : level.getEntities(TCCrimson.CRIMSON_HIGH_PRIEST.get(), p -> body.equals(p.fallenBody))) {
                other.fallenType = null;
                other.fallenAt = null;
                other.fallenBody = null;
            }
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1.0, at.z, 40, 0.4, 0.9, 0.4, 0.03);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.0, at.z, 12, 0.3, 0.6, 0.3, 0.01);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.6F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            return;
        }
        if (isChanting() && tickCount % 2 == 0) {        // the Summoner's chant ring, as CrimsonSummoner.tick draws it
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.TWO_PI / 4.0F + tickCount * 0.3F;
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + Mth.cos(a) * 0.7, getY() + 0.2, getZ() + Mth.sin(a) * 0.7,
                        0.0, 0.04, 0.0);
            }
        }
        if (!isInvisible()) {                    // addParticle thins these out on reduced particle settings
            int n = isChanting() ? MIASMA_PER_TICK_CHANTING : MIASMA_PER_TICK;
            for (int i = 0; i < n; i++) {
                // Puffs start at the robe surface from the waist up, then rise past the shoulders and spill outward.
                float a = getRandom().nextFloat() * Mth.TWO_PI;
                double dx = Mth.cos(a), dz = Mth.sin(a);
                double r = getBbWidth() * (0.45 + getRandom().nextDouble() * 0.2);
                double spill = MIASMA_SPILL * (0.6 + getRandom().nextDouble() * 0.8);
                boolean core = getRandom().nextInt(MIASMA_CORE_ONE_IN) == 0;
                level().addParticle(core ? new TaintFumeParticleOptions(MIASMA_COLOR, MIASMA_SCALE)
                                : new TaintFumeParticleOptions(MIASMA_EDGE_COLOR, MIASMA_EDGE_SCALE),
                        getX() + dx * r,
                        getY() + getBbHeight() * (0.4 + getRandom().nextDouble() * 0.5),
                        getZ() + dz * r,
                        dx * spill, MIASMA_RISE * (0.7 + getRandom().nextDouble() * 0.6), dz * spill);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putInt(REVIVES_KEY, revivesLeft);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        revivesLeft = in.getIntOr(REVIVES_KEY, TCDataMaps.cultInt(this, "revives", REVIVES));
        chanting = 0;
        entityData.set(CHANTING, false);
    }
}
