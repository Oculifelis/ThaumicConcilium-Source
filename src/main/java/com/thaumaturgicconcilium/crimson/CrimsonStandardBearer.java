package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Standard-Bearer: a cultist (30 HP) carrying the cult's banner. It stays about three blocks from the nearest
 * cult member within 16 blocks and only jabs at enemies that come close. Every half second the banner gives cult
 * members within 12 blocks Crimson Banner (+25% damage, 20% less damage taken) for two seconds.
 *
 * <p>A hit from an attacker has a 60% chance to knock the banner down for eight seconds. The bearer crouches and
 * scrambles for it, the aura stops, and the effect drops off the cult two seconds later.
 */
public class CrimsonStandardBearer extends EntityCultist {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_standard_bearer"));
    private static final EntityDataAccessor<Boolean> BANNER_DOWN = SynchedEntityData.defineId(CrimsonStandardBearer.class, EntityDataSerializers.BOOLEAN);
    public static final String BANNER_DOWN_KEY = "thaumaturgicconcilium:banner_down";
    private static final String RAISED_AGAIN_KEY = "thaumaturgicconcilium:banner_raised_again";
    static final double AURA_RANGE = 12.0;
    static final int AURA_PERIOD = 10;
    static final int AURA_DURATION = 40;
    static final int DOWN_TICKS = 160;
    static final float KNOCKDOWN_CHANCE = 0.6F;

    /** Ticks left until the banner is back up; 0 while it is held. */
    private int bannerDown;
    /** Whether it holds, or has held, a banner after its first. */
    private boolean raisedAgain;

    public CrimsonStandardBearer(EntityType<? extends CrimsonStandardBearer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BANNER_DOWN, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ScrambleGoal());
        goalSelector.addGoal(2, new JabGoal());
        goalSelector.addGoal(3, new FollowCultGoal());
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
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        raiseBanner();
        return result;
    }

    public boolean isBannerDown() {
        return entityData.get(BANNER_DOWN);
    }

    /** True once a banner was knocked down and raised anew: an aura that disarms takes only the first. */
    public boolean bannerRaisedAgain() {
        return raisedAgain;
    }

    private void raiseBanner() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.RED_BANNER));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        bannerDown = 0;
        entityData.set(BANNER_DOWN, false);
    }

    private void knockDown() {
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        bannerDown = DOWN_TICKS;
        entityData.set(BANNER_DOWN, true);
        playSound(SoundEvents.WOOL_FALL, 1.0F, 0.8F);
    }

    /** The dev-server self test knocks the banner down without the 60% roll. */
    public void selfTestKnockDown() {
        knockDown();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive() && bannerDown == 0 && source.getEntity() != null
                && getRandom().nextFloat() < KNOCKDOWN_CHANCE) {
            knockDown();
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (bannerDown > 0) {
            if (--bannerDown == 0) {
                raiseBanner();
                raisedAgain = true;
                playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.2F);
            }
            return;
        }
        if (tickCount % AURA_PERIOD == 0) {
            List<LivingEntity> cult = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(AURA_RANGE),
                    e -> e != this && e.isAlive() && TCCrimson.isCultMember(e) && e.distanceToSqr(this) <= AURA_RANGE * AURA_RANGE);
            for (LivingEntity member : cult) {
                member.addEffect(new MobEffectInstance(TCCrimson.CRIMSON_BANNER, AURA_DURATION, 0, false, true), this);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putInt(BANNER_DOWN_KEY, bannerDown);
        out.putBoolean(RAISED_AGAIN_KEY, raisedAgain);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        bannerDown = Math.max(0, in.getIntOr(BANNER_DOWN_KEY, 0));
        raisedAgain = in.getBooleanOr(RAISED_AGAIN_KEY, false);
        entityData.set(BANNER_DOWN, bannerDown > 0);
    }

    /** While the banner is down: stand, look about and grab for it. */
    private final class ScrambleGoal extends Goal {
        ScrambleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isBannerDown();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            setXRot(40.0F);
            if (getRandom().nextInt(15) == 0) {
                setYHeadRot(getYHeadRot() + (getRandom().nextFloat() - 0.5F) * 90.0F);
            }
        }
    }

    /** A melee jab only at enemies that come within 5 blocks; it gives up past 7. */
    private final class JabGoal extends MeleeAttackGoal {
        JabGoal() {
            super(CrimsonStandardBearer.this, 1.0, false);
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return !isBannerDown() && t != null && distanceToSqr(t) < 25.0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = getTarget();
            return !isBannerDown() && t != null && distanceToSqr(t) < 49.0 && super.canContinueToUse();
        }
    }

    /** Keep about three blocks from the nearest cult member within 16 blocks. */
    private final class FollowCultGoal extends Goal {
        private @Nullable LivingEntity leader;
        private int repath;

        FollowCultGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isBannerDown() || tickCount % 10 != 0) {
                return false;
            }
            leader = level().getNearestEntity(LivingEntity.class, TargetingConditions.forNonCombat().ignoreLineOfSight()
                    .selector(e -> !(e instanceof CrimsonStandardBearer) && TCCrimson.isCultMember(e)),
                    CrimsonStandardBearer.this, getX(), getY(), getZ(), getBoundingBox().inflate(16.0));
            return leader != null && distanceToSqr(leader) > 9.0;
        }

        @Override
        public boolean canContinueToUse() {
            return !isBannerDown() && leader != null && leader.isAlive() && distanceToSqr(leader) > 9.0 && distanceToSqr(leader) < 400.0;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            leader = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (leader != null && --repath <= 0) {
                repath = 10;
                getNavigation().moveTo(leader, 1.0);
            }
        }
    }
}
