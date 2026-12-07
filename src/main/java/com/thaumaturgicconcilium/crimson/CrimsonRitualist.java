package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Ritualist: a frail cultist (22 HP) that hangs back 10-12 blocks from its enemy and runs from anyone within
 * 6 blocks. Every six seconds it wards the cult member nearest its enemy (within 16 blocks of itself) with Crimson
 * Ward II, an 8-health absorption shield. Its wards break when it dies.
 */
public class CrimsonRitualist extends EntityCultist implements KitingAttackGoal.KitingMob {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_ritualist"));
    /** Persistent-data key on a warded mob naming the Ritualist that warded it. */
    public static final String WARD_BY_KEY = "thaumaturgicconcilium:ward_by";
    public static final String WARDS_KEY = "thaumaturgicconcilium:wards_cast";
    static final int WARD_PERIOD = 120;
    static final int WARD_DURATION = 400;
    static final int WARD_LEVEL = 1;
    static final double WARD_RANGE = 16.0;

    private int wardCooldown = 40;
    private int wardsCast;

    public CrimsonRitualist(EntityType<? extends CrimsonRitualist> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0);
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
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true, t -> TCCrimson.isThaumaturge(t)));
    }

    @Override
    protected ResourceKey<LootTable> equipmentTable() {
        return EQUIPMENT;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        if (getMainHandItem().isEmpty()) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOOK));
            setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return result;
    }

    @Override
    public boolean meleeMode() {
        return false;
    }

    /** The goal only keeps the distance; the ward is cast on its own timer. */
    @Override
    public void kiteAttack(ServerLevel level, LivingEntity target) {
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (wardCooldown > 0) {
            wardCooldown--;
            return;
        }
        LivingEntity enemy = getTarget();
        if (enemy == null || !enemy.isAlive()) {
            return;
        }
        LivingEntity ward = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WARD_RANGE),
                e -> e != this && e.isAlive() && TCCrimson.isCultMember(e) && e.distanceToSqr(this) <= WARD_RANGE * WARD_RANGE)) {
            double d = e.distanceToSqr(enemy);
            if (d < best) {
                best = d;
                ward = e;
            }
        }
        if (ward != null) {
            castWard((ServerLevel) level(), ward);
        }
        wardCooldown = WARD_PERIOD;
    }

    private void castWard(ServerLevel level, LivingEntity member) {
        member.addEffect(new MobEffectInstance(TCCrimson.CRIMSON_WARD, WARD_DURATION, WARD_LEVEL), this);
        member.setAbsorptionAmount(Math.max(member.getAbsorptionAmount(), 4.0F * (1 + WARD_LEVEL)));
        member.getPersistentData().putUUID(WARD_BY_KEY, getUUID());
        wardsCast++;
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.2F);
        Vec3 from = getEyePosition();
        Vec3 to = member.position().add(0.0, member.getBbHeight() * 0.5, 0.0);
        for (int i = 0; i <= 16; i++) {
            Vec3 p = from.lerp(to, i / 16.0);
            level.sendParticles(CrimsonEffects.WARD_DUST, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            breakWards(level);
        }
    }

    /** Every ward this Ritualist cast ends with it. */
    private void breakWards(ServerLevel level) {
        UUID me = getUUID();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(64.0),
                e -> e.getPersistentData().hasUUID(WARD_BY_KEY) && me.equals(e.getPersistentData().getUUID(WARD_BY_KEY)))) {
            e.getPersistentData().remove(WARD_BY_KEY);
            e.removeEffect(TCCrimson.CRIMSON_WARD);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putInt(WARDS_KEY, wardsCast);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        wardsCast = in.getIntOr(WARDS_KEY, 0);
    }
}
