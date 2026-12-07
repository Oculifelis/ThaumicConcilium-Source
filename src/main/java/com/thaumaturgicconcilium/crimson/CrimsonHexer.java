package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Hexer: a cultist (24 HP) that keeps its distance and curses. Each curse takes a 1.5 second wind-up with a
 * red sigil over its head while it stands still. Hurting it or breaking its line of sight cancels the curse. A curse
 * that lands gives slowness II for 5 s, weakness for 5 s or blindness for 2 s.
 */
public class CrimsonHexer extends EntityCultist implements KitingAttackGoal.KitingMob {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_hexer"));
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(CrimsonHexer.class, EntityDataSerializers.BOOLEAN);
    public static final String CASTING_KEY = "thaumaturgicconcilium:casting";
    public static final String LANDED_KEY = "thaumaturgicconcilium:landed_casts";
    public static final String CANCELLED_KEY = "thaumaturgicconcilium:cancelled_casts";
    static final int WIND_UP = 30;
    static final int COOLDOWN = 80;
    static final int CANCEL_COOLDOWN = 40;

    /** Ticks of wind-up left; 0 when not casting. */
    private int casting;
    private int cooldown;
    private @Nullable LivingEntity castTarget;
    private int landed;
    private int cancelled;

    public CrimsonHexer(EntityType<? extends CrimsonHexer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CASTING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new KitingAttackGoal(this, 20, 16.0F));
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

    public boolean isCasting() {
        return entityData.get(CASTING);
    }

    @Override
    public boolean meleeMode() {
        return false;
    }

    /** Starts a wind-up when the curse is ready. */
    @Override
    public void kiteAttack(ServerLevel level, LivingEntity target) {
        if (casting > 0 || cooldown > 0) {
            return;
        }
        casting = WIND_UP;
        castTarget = target;
        entityData.set(CASTING, true);
        playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 1.3F);
    }

    private void cancelCast() {
        casting = 0;
        castTarget = null;
        cooldown = CANCEL_COOLDOWN;
        cancelled++;
        entityData.set(CASTING, false);
        playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
    }

    private void landCast(LivingEntity target) {
        casting = 0;
        castTarget = null;
        cooldown = COOLDOWN;
        landed++;
        entityData.set(CASTING, false);
        MobEffectInstance curse = switch (getRandom().nextInt(3)) {
            case 0 -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1);
            case 1 -> new MobEffectInstance(MobEffects.WEAKNESS, 100, 0);
            default -> new MobEffectInstance(MobEffects.BLINDNESS, 40, 0);
        };
        target.addEffect(curse, this);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.8F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(CrimsonEffects.WARD_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 20, 0.3, 0.4, 0.3, 0.0);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && casting > 0 && !level().isClientSide) {
            cancelCast();
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) {
            cooldown--;
        }
        if (casting <= 0) {
            return;
        }
        LivingEntity t = castTarget;
        if (t == null || !t.isAlive() || t != getTarget() || !getSensing().hasLineOfSight(t)) {
            cancelCast();
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        if (--casting == 0) {
            landCast(t);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && isCasting() && tickCount % 2 == 0) {
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6.0F + tickCount * 0.25F;
                level().addParticle(CrimsonEffects.WARD_DUST, getX() + Mth.cos(a) * 0.6, getY() + getBbHeight() + 0.35, getZ() + Mth.sin(a) * 0.6,
                        0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putInt(CASTING_KEY, casting);
        out.putInt(LANDED_KEY, landed);
        out.putInt(CANCELLED_KEY, cancelled);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        landed = in.getIntOr(LANDED_KEY, 0);
        cancelled = in.getIntOr(CANCELLED_KEY, 0);
        // A wind-up has no target after a reload; it starts over.
        casting = 0;
        entityData.set(CASTING, false);
    }
}
