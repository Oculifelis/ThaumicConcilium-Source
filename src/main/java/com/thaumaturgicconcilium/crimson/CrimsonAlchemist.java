package com.thaumaturgicconcilium.crimson;

import com.fundamentum.thrown.ThrownStats;
import com.fundamentum.thrown.ThrownWeapons;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Alchemist: the cult's medic (16 HP). The numbers below are defaults; the {@code cult_tuning} data map can
 * change them. It keeps 10-12 blocks from its enemy, runs from any player within
 * 8 blocks, lobs a Crimson Fire Flask every 2.5 seconds, and every 5 seconds heals each hurt cult member within
 * 16 blocks of itself by 4 health.
 */
public class CrimsonAlchemist extends EntityCultist implements KitingAttackGoal.KitingMob {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_alchemist"));
    public static final String HEALS_KEY = "thaumaturgicconcilium:heals_cast";
    static final int THROW_PERIOD = 50;
    static final float THROW_RANGE = 12.0F;
    static final float FLEE_RANGE = 8.0F;
    static final int HEAL_PERIOD = 100;
    static final float HEAL_AMOUNT = 4.0F;
    static final double HEAL_RANGE = 16.0;
    /** Each worn robe piece drops on 5% of kills. */
    static final float ARMOUR_DROP_CHANCE = 0.05F;
    private static final EquipmentSlot[] ARMOUR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private int healCooldown = 40;
    private int healsCast;

    public CrimsonAlchemist(EntityType<? extends CrimsonAlchemist> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class,
                (float) TCDataMaps.cultTuning(this, "flee_distance", FLEE_RANGE), 1.0, 1.4));
        goalSelector.addGoal(2, new KitingAttackGoal(this, Math.max(1, TCDataMaps.cultInt(this, "throw_interval_ticks", THROW_PERIOD)),
                (float) TCDataMaps.cultTuning(this, "throw_range", THROW_RANGE)));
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
        for (EquipmentSlot slot : ARMOUR_SLOTS) {
            setDropChance(slot, ARMOUR_DROP_CHANCE);
        }
        if (getMainHandItem().isEmpty()) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(TCCrimson.CRIMSON_FIRE_FLASK.get()));
            setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return result;
    }

    @Override
    public boolean meleeMode() {
        return false;
    }

    /** Air drag shortens a throw by about this much over the Alchemist's range, so the aim reaches a little past the target. */
    static final double DRAG_ALLOWANCE = 1.08;

    /**
     * The lower launch angle (radians above level) at which a throw at {@code speed} with {@code gravity} per tick lands
     * {@code horizontal} blocks away and {@code rise} blocks higher, or 45 degrees when the target is out of reach.
     */
    static double lobAngle(double horizontal, double rise, double speed, double gravity) {
        if (gravity <= 0) {
            return Math.atan2(rise, horizontal);
        }
        double v2 = speed * speed;
        double root = v2 * v2 - gravity * (gravity * horizontal * horizontal + 2 * rise * v2);
        if (root < 0) {
            return Math.PI / 4;
        }
        return Math.atan((v2 - Math.sqrt(root)) / (gravity * horizontal));
    }

    /** Lobs a fire flask so it lands on the target, on the lower arc that reaches it. */
    @Override
    public void kiteAttack(ServerLevel level, LivingEntity target) {
        ItemStack stack = new ItemStack(TCCrimson.CRIMSON_FIRE_FLASK.get());
        ThrownStats stats = ThrownWeapons.stats(stack, this);
        CrimsonFlask flask = new CrimsonFlask(TCCrimson.CRIMSON_FIRE_FLASK_ENTITY.get(), level);
        flask.launch(this, stack, stats, ThrownWeapons.NO_SLOT);
        flask.pickup = false;
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double horizontal = Math.max(Math.sqrt(dx * dx + dz * dz), 1.0E-4);
        double up = lobAngle(horizontal * DRAG_ALLOWANCE, target.getY() + 0.5 - flask.getY(), stats.throwSpeed(), stats.gravity());
        flask.shoot(dx, Math.tan(up) * horizontal, dz, (float) stats.throwSpeed(), 2.0F);
        level.addFreshEntity(flask);
        flask.onThrown(level);
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.WITCH_THROW, 1.0F, 0.8F + getRandom().nextFloat() * 0.4F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (healCooldown > 0) {
            healCooldown--;
            return;
        }
        healCooldown = Math.max(1, TCDataMaps.cultInt(this, "heal_interval_ticks", HEAL_PERIOD));
        double radius = TCDataMaps.cultTuning(this, "heal_radius", HEAL_RANGE);
        float amount = (float) TCDataMaps.cultTuning(this, "heal_amount", HEAL_AMOUNT);
        ServerLevel level = (ServerLevel) level();
        var hurt = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                e -> e != this && e.isAlive() && TCCrimson.isCultMember(e) && e.getHealth() < e.getMaxHealth()
                        && e.distanceToSqr(this) <= radius * radius);
        if (hurt.isEmpty()) {
            return;
        }
        for (LivingEntity member : hurt) {
            member.heal(amount);
            level.sendParticles(ParticleTypes.HEART, member.getX(), member.getY() + member.getBbHeight() + 0.3, member.getZ(),
                    2, 0.3, 0.1, 0.3, 0.0);
        }
        healsCast++;
        swing(InteractionHand.OFF_HAND);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.5F);
        for (int i = 0; i < 24; i++) {
            float a = i * (float) (Math.PI * 2.0) / 24.0F;
            level.sendParticles(CrimsonEffects.WARD_DUST, getX() + Mth.cos(a) * 1.5, getY() + 0.2, getZ() + Mth.sin(a) * 1.5,
                    1, 0.0, 0.05, 0.0, 0.0);
        }
    }

    public int healsCast() {
        return healsCast;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        super.addAdditionalSaveData(out.tag());
        out.putInt(HEALS_KEY, healsCast);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        super.readAdditionalSaveData(in.tag());
        healsCast = in.getIntOr(HEALS_KEY, 0);
    }
}
