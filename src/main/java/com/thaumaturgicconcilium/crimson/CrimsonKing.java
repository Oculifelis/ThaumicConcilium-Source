package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.leclowndu93150.thaumaturge.content.entity.boss.EntityThaumaturgeBoss;
import com.thaumaturgicconcilium.TCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Crimson King, the cult's true master, called by a Crimson Offering at a cult ritual site. A Thaumaturge boss
 * (boss bar, no despawning) in three forms, synced as {@link #form()} so the renderer can pick the look:
 * <ol>
 * <li>{@link #ROBED}: a robed arch wizard. Every {@link #SPELL_INTERVAL} ticks with sight of its target it casts a
 * volley of crimson orbs or calls cultists from {@code #thaumaturgicconcilium:crimson_king_summons} (at most
 * {@link #MAX_SUMMONS} of its own at once).</li>
 * <li>{@link #ELDRITCH}: below {@link #PHASE2} of its health the robes split and it becomes a tentacled horror that
 * sweeps everything within {@link #TENTACLE_REACH} blocks that is not of the cult every {@link #TENTACLE_INTERVAL}
 * ticks.</li>
 * <li>{@link #ENRAGED}: below {@link #PHASE3} it keeps the tentacles, gains Strength and Speed and casts and sweeps
 * twice as often.</li>
 * </ol>
 * It never harms the cult and the cult cannot harm it. The ritual that calls it lasts {@link #RITUAL_TICKS} ticks, during
 * which it stands still and nothing can hurt it. Its drops (the Red Crown) are the loot table
 * {@code thaumaturgicconcilium:entities/crimson_king}. All numbers are cult_tuning data (see docs/DATA.md).
 */
public class CrimsonKing extends EntityThaumaturgeBoss {
    public static final int ROBED = 0;
    public static final int ELDRITCH = 1;
    public static final int ENRAGED = 2;

    /** Health fraction under which it takes its eldritch form. */
    public static final double PHASE2 = 0.66;
    /** Health fraction under which it is enraged. */
    public static final double PHASE3 = 0.33;
    /** Ticks the calling ritual lasts (6 seconds). */
    public static final int RITUAL_TICKS = 120;
    /** Ticks between spells in the robed form. */
    public static final int SPELL_INTERVAL = 50;
    /** Crimson orbs in one volley. */
    public static final int ORBS_PER_VOLLEY = 3;
    /** Cultists called per summoning. */
    public static final int SUMMONS_PER_CALL = 2;
    /** Most of its own summoned cultists alive at once. */
    public static final int MAX_SUMMONS = 4;
    /** Cultists one King calls in its whole life, saved with it, so ones lured away or unloaded cannot pile up without end. */
    public static final int TOTAL_SUMMONS = 24;
    /** Ticks between tentacle sweeps. */
    public static final int TENTACLE_INTERVAL = 40;
    /** Reach of a tentacle sweep, in blocks. */
    public static final double TENTACLE_REACH = 5.0;
    /** Damage of a tentacle sweep. */
    public static final double TENTACLE_DAMAGE = 10.0;
    /** How far it sees and hunts, in blocks. */
    public static final double SPELL_RANGE = 24.0;

    /** Entity tag every summoned cultist carries, to count its own. */
    public static final String SUMMON_TAG = "thaumaturgicconcilium_king_summon";
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(CrimsonKing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RITUAL = SynchedEntityData.defineId(CrimsonKing.class, EntityDataSerializers.INT);
    private static final DustParticleOptions BLOOD = new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(0xB01020).toVector3f(), 1.4F);
    private static final DustParticleOptions VOID = new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(0x2A0A30).toVector3f(), 1.6F);

    private int spellTimer = 40;
    private int tentacleTimer = 20;
    /** Client only: the tentacle wave clock and the age it was last advanced at, kept by the renderer. */
    public float tentacleClock;
    public float tentacleClockAge = -1.0F;
    /** Spells, summons and sweeps it has made, for the self test. */
    int volleys;
    int summonings;
    /** Cultists called so far. */
    private int called;
    int sweeps;

    public CrimsonKing(EntityType<? extends CrimsonKing> type, Level level) {
        super(type, level);
        xpReward = 80;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBossAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 14.0).add(Attributes.ARMOR, 8.0).add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FORM, ROBED);
        builder.define(RITUAL, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 0.9, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new CultistHurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // ---------------------------------------------------------------- form and ritual
    /** {@link #ROBED}, {@link #ELDRITCH} or {@link #ENRAGED}; synced, the renderer reads it. */
    public int form() {
        return entityData.get(FORM);
    }

    public void setForm(int form) {
        entityData.set(FORM, Math.max(ROBED, Math.min(ENRAGED, form)));
    }

    /** Ticks left of the calling ritual; 0 once it is awake. */
    public int ritualTicks() {
        return entityData.get(RITUAL);
    }

    /** Starts the calling ritual: it stands still and cannot be hurt until the ritual ends. */
    public void beginRitual() {
        entityData.set(RITUAL, Math.max(1, TCDataMaps.cultInt(this, "ritual_ticks", RITUAL_TICKS)));
    }

    /** Test hook: ends the ritual at once. */
    void endRitual() {
        entityData.set(RITUAL, 0);
    }

    /** The form its health calls for (forms never go back). */
    int formFor(float health) {
        double f = health / getMaxHealth();
        if (f <= TCDataMaps.cultTuning(this, "phase3_health_fraction", PHASE3)) {
            return ENRAGED;
        }
        if (f <= TCDataMaps.cultTuning(this, "phase2_health_fraction", PHASE2)) {
            return ELDRITCH;
        }
        return ROBED;
    }

    @Override
    public void generateName() {
        setCustomName(Component.translatable("entity.thaumaturgicconcilium.crimson_king").withStyle(ChatFormatting.DARK_RED));
    }

    @Override
    public boolean isImmobile() {
        return super.isImmobile() || ritualTicks() > 0;
    }

    // ---------------------------------------------------------------- the cult
    @Override
    public boolean isAlliedTo(Entity other) {
        return TCCrimson.isCultMember(other) || super.isAlliedTo(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !TCCrimson.isCultMember(target) && super.canAttack(target);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return ritualTicks() > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        Entity by = source.getEntity();
        if (by != null && by != this && TCCrimson.isCultMember(by)) {
            return false;
        }
        boolean hurt = super.hurt(source, damage);
        if (hurt && isAlive()) {
            int next = formFor(getHealth());
            if (next > form()) {
                changeForm((ServerLevel) level(), next);
            }
        }
        return hurt;
    }

    private void changeForm(ServerLevel level, int next) {
        setForm(next);
        level.sendParticles(VOID, getX(), getY() + 1.4, getZ(), 80, 0.8, 1.2, 0.8, 0.0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 30, 0.6, 1.0, 0.6, 0.02);
        level.playSound(null, getX(), getY(), getZ(), next == ENRAGED ? SoundEvents.RAVAGER_ROAR : SoundEvents.ELDER_GUARDIAN_CURSE,
                SoundSource.HOSTILE, 1.5F, 0.6F);
        spellTimer = 20;
        tentacleTimer = 20;
    }

    // ---------------------------------------------------------------- behaviour
    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && ritualTicks() > 0) {
            int left = ritualTicks() - 1;
            entityData.set(RITUAL, left);
            setDeltaMovement(Vec3.ZERO);
            double h = (RITUAL_TICKS - Math.min(left, RITUAL_TICKS)) / (double) RITUAL_TICKS * 3.0;
            level.sendParticles(BLOOD, getX(), getY() + h, getZ(), 6, 0.5, 0.2, 0.5, 0.0);
            if (left % 20 == 0) {
                level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.2, getZ(), 12, 1.5, 0.1, 1.5, 0.01);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
            if (left == 0) {
                level.sendParticles(BLOOD, getX(), getY() + 1.4, getZ(), 120, 1.2, 1.4, 1.2, 0.0);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        int form = form();
        if (form == ENRAGED && tickCount % 40 == 0) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        int pace = form == ENRAGED ? 2 : 1;
        if (form == ROBED) {
            spellTimer -= pace;
            double range = TCDataMaps.cultTuning(this, "spell_range", SPELL_RANGE);
            if (spellTimer <= 0 && distanceToSqr(target) <= range * range && hasLineOfSight(target)) {
                spellTimer = TCDataMaps.cultInt(this, "spell_interval_ticks", SPELL_INTERVAL);
                if (random.nextInt(3) == 0 && summon(level, target) > 0) {
                    return;
                }
                volley(level, target);
            }
        } else {
            tentacleTimer -= pace;
            if (tentacleTimer <= 0 && distanceToSqr(target) <= sq(TCDataMaps.cultTuning(this, "tentacle_reach", TENTACLE_REACH) + 1.5)) {
                tentacleTimer = TCDataMaps.cultInt(this, "tentacle_interval_ticks", TENTACLE_INTERVAL);
                sweep(level);
            }
            if (form == ENRAGED) {
                spellTimer -= 1;
                if (spellTimer <= 0 && hasLineOfSight(target)) {
                    spellTimer = TCDataMaps.cultInt(this, "spell_interval_ticks", SPELL_INTERVAL) * 2;
                    volley(level, target);
                }
            }
        }
    }

    private static double sq(double d) {
        return d * d;
    }

    /** A fan of crimson orbs at the target. */
    public void volley(ServerLevel level, LivingEntity target) {
        int orbs = Math.max(1, TCDataMaps.cultInt(this, "orbs_per_volley", ORBS_PER_VOLLEY));
        Vec3 look = target.getEyePosition().subtract(getEyePosition()).normalize();
        lookAt(target, 100.0F, 100.0F);
        for (int i = 0; i < orbs; i++) {
            double spread = (i - (orbs - 1) / 2.0) * 0.18;
            Vec3 dir = look.yRot((float) spread);
            level.addFreshEntity(new CrimsonOrbEntity(level, getX() + dir.x, getEyeY(), getZ() + dir.z, dir, this));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 0.7F);
        volleys++;
    }

    /** Its own summoned cultists still alive nearby. */
    public int ownSummons(ServerLevel level) {
        return level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(32.0), m -> m.isAlive() && m.getTags().contains(SUMMON_TAG)).size();
    }

    /** Calls cultists from the summon tag beside it, up to the cap; returns how many came. */
    public int summon(ServerLevel level, LivingEntity target) {
        int room = TCDataMaps.cultInt(this, "max_summons", MAX_SUMMONS) - ownSummons(level);
        room = Math.min(room, TCDataMaps.cultInt(this, "total_summons", TOTAL_SUMMONS) - called);
        int count = Math.min(room, TCDataMaps.cultInt(this, "summons_per_call", SUMMONS_PER_CALL));
        int made = 0;
        for (int i = 0; i < count; i++) {
            var pick = BuiltInRegistries.ENTITY_TYPE.getRandomElementOf(TCCrimson.CRIMSON_KING_SUMMONS, random);
            if (pick.isEmpty()) {
                break;
            }
            Entity e = pick.get().value().create(level);
            if (!(e instanceof Mob mob)) {
                if (e != null) {
                    e.discard();
                }
                continue;
            }
            double angle = (i + random.nextDouble() * 0.5) * Math.PI * 2.0 / Math.max(1, count);
            double x = 0.0;
            double z = 0.0;
            boolean clear = false;
            // Its own side of the ring first, then round it: none clear means none comes.
            for (int turn = 0; turn < 8 && !clear; turn++) {
                x = getX() + Math.cos(angle + turn * Math.PI / 4.0) * 2.0;
                z = getZ() + Math.sin(angle + turn * Math.PI / 4.0) * 2.0;
                mob.moveTo(x, getY(), z, getYRot(), 0.0F);
                clear = level.noCollision(mob);
            }
            if (!clear) {
                mob.discard();
                continue;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, getY(), z)), MobSpawnType.MOB_SUMMONED, null);
            mob.addTag(SUMMON_TAG);
            // It leaves nothing behind, so it must not take anything a player dropped.
            mob.setCanPickUpLoot(false);
            called++;
            mob.setTarget(target);
            level.addFreshEntity(mob);
            level.sendParticles(BLOOD, x, getY() + 1.0, z, 20, 0.3, 0.6, 0.3, 0.0);
            made++;
        }
        if (made > 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.0F, 0.8F);
            summonings++;
        }
        return made;
    }

    /** The tentacles lash out: every living thing near it that is not of the cult is struck and thrown back. */
    public int sweep(ServerLevel level) {
        double reach = TCDataMaps.cultTuning(this, "tentacle_reach", TENTACLE_REACH);
        float damage = (float) TCDataMaps.cultTuning(this, "tentacle_damage", TENTACLE_DAMAGE);
        if (form() == ENRAGED) {
            damage *= 1.5F;
        }
        int hit = 0;
        Vec3 from = position().add(0.0, getBbHeight() * 0.5, 0.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach),
                e -> e != this && e.isAlive() && !TCCrimson.isCultMember(e) && e.distanceToSqr(this) <= reach * reach
                        && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (e.hurt(damageSources().mobAttack(this), damage)) {
                Vec3 push = e.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                e.push(push.x * 0.9, 0.35, push.z * 0.9);
                hit++;
            }
            Vec3 to = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
            for (int i = 0; i <= 8; i++) {
                Vec3 p = from.lerp(to, i / 8.0);
                level.sendParticles(VOID, p.x, p.y + Math.sin(i * 0.8) * 0.3, p.z, 2, 0.05, 0.05, 0.05, 0.0);
            }
        }
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8.0;
            level.sendParticles(VOID, getX() + Math.cos(a) * reach * 0.7, getY() + 0.6, getZ() + Math.sin(a) * reach * 0.7, 2, 0.2, 0.2, 0.2, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1.0F, 0.6F);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        sweeps++;
        return hit;
    }

    // ---------------------------------------------------------------- save
    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putInt("Form", form());
        out.putInt("Ritual", ritualTicks());
        out.putInt("Summoned", called);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        setForm(in.getIntOr("Form", ROBED));
        entityData.set(RITUAL, Math.max(0, in.getIntOr("Ritual", 0)));
        called = Math.max(0, in.getIntOr("Summoned", 0));
    }
}
