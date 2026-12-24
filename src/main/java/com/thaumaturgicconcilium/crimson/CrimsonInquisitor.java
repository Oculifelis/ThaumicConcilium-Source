package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.ai.CultistHurtByTargetGoal;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.boss.Ethereal;
import java.util.EnumSet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Crimson Inquisitor: a fast cult duellist (30 HP, quick blade) that hunts the warped. Every second it looks for the
 * player within {@link #HUNT_RANGE} blocks with the most warp (all three kinds added, as the Crimson Raid counts it;
 * the nearest when nobody has any) and goes for them. A player it hunts is marked: Glowing and
 * {@link TCCrimson#INQUISITOR_MARK_UNTIL} for {@link #MARK_DURATION} ticks, renewed while the hunt goes on. Every half
 * second, cult mobs within {@link #RALLY_RADIUS} blocks of the Inquisitor drop their target and turn on a marked player
 * it hunts. All numbers are cult_tuning data (see docs/DATA.md).
 */
public class CrimsonInquisitor extends EntityCultist {
    private static final ResourceKey<LootTable> EQUIPMENT = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("equipment/crimson_inquisitor"));

    /** How far it looks for warped players, in blocks. */
    public static final double HUNT_RANGE = 32.0;
    /** Ticks a mark lasts (20 seconds). */
    public static final int MARK_DURATION = 400;
    /** Cult mobs this close to the Inquisitor turn on its marked quarry. */
    public static final double RALLY_RADIUS = 16.0;
    /** Ticks between looks for a more warped player. */
    public static final int HUNT_INTERVAL = 20;
    private static final DustParticleOptions MARK = new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(0xFF3030).toVector3f(), 1.0F);

    public CrimsonInquisitor(EntityType<? extends CrimsonInquisitor> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCultist.createCultistAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_SPEED, 2.0).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.FOLLOW_RANGE, HUNT_RANGE)
                .add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HuntWarpedGoal());
        targetSelector.addGoal(2, new CultistHurtByTargetGoal(this));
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
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(TCCrimson.CRIMSON_CULT_BLADE.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
        return data;
    }

    private double tuning(String key, double fallback) {
        return TCDataMaps.cultTuning(this, key, fallback);
    }

    /** All the warp a player carries (permanent, sticky and temporary), the way the Crimson Raid reads it. */
    public static int warp(Player player) {
        int sum = 0;
        for (WarpType t : WarpType.values()) {
            sum += WarpHelper.getWarp(player).get(t);
        }
        return sum;
    }

    /** The player in range it would hunt: the most warp first, then the nearest. */
    public @Nullable Player quarry(ServerLevel level) {
        double range = tuning("hunt_range", HUNT_RANGE);
        Player best = null;
        int bestWarp = -1;
        double bestD = Double.MAX_VALUE;
        for (Player p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || Ethereal.isFullSet(p)) {
                continue;
            }
            double d = p.distanceToSqr(this);
            if (d > range * range) {
                continue;
            }
            int w = warp(p);
            if (w > bestWarp || (w == bestWarp && d < bestD)) {
                best = p;
                bestWarp = w;
                bestD = d;
            }
        }
        return best;
    }

    /** Marks a player: Glowing and the mark time, both for mark_duration_ticks. */
    public void mark(ServerLevel level, LivingEntity who) {
        int duration = TCDataMaps.cultInt(this, "mark_duration_ticks", MARK_DURATION);
        who.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0, false, false, true), this);
        who.setData(TCCrimson.INQUISITOR_MARK_UNTIL, level.getGameTime() + duration);
        level.sendParticles(MARK, who.getX(), who.getY() + who.getBbHeight() + 0.4, who.getZ(), 6, 0.2, 0.1, 0.2, 0.0);
    }

    /** True while that entity carries an Inquisitor's mark. */
    public static boolean isMarked(LivingEntity e) {
        return e.hasData(TCCrimson.INQUISITOR_MARK_UNTIL) && e.getData(TCCrimson.INQUISITOR_MARK_UNTIL) > e.level().getGameTime();
    }

    /** Turns the cult mobs near it on its marked quarry; returns how many changed target. */
    public int rally(ServerLevel level) {
        LivingEntity quarry = getTarget();
        if (quarry == null || !quarry.isAlive() || !isMarked(quarry)) {
            return 0;
        }
        int changed = 0;
        double r = tuning("rally_radius", RALLY_RADIUS);
        for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r),
                m -> m != this && m.isAlive() && TCCrimson.isCultMember(m) && m.getTarget() != quarry && m.canAttack(quarry))) {
            m.setTarget(quarry);
            changed++;
        }
        return changed;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (tickCount % 10 == 0) {
            rally(level);
        }
    }

    /** Picks the most warped player in range as its target and keeps them marked. */
    final class HuntWarpedGoal extends TargetGoal {
        private int next;

        HuntWarpedGoal() {
            super(CrimsonInquisitor.this, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (--next > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            next = TCDataMaps.cultInt(CrimsonInquisitor.this, "hunt_interval_ticks", HUNT_INTERVAL);
            Player p = quarry(level);
            return p != null && p != getTarget();
        }

        @Override
        public void start() {
            if (level() instanceof ServerLevel level) {
                Player p = quarry(level);
                if (p != null) {
                    setTarget(p);
                    if (getTarget() == p) {
                        mark(level, p);
                    }
                }
            }
            super.start();
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        /** Keeps the target it set: the hunt is a one-tick pick, the melee goal does the chasing. */
        @Override
        public void stop() {
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && level() instanceof ServerLevel level && tickCount % 40 == 0) {
            LivingEntity t = getTarget();
            if (t instanceof Player p && p.isAlive() && p.distanceToSqr(this) <= HUNT_RANGE * HUNT_RANGE * 4) {
                mark(level, p);  // the mark holds while the hunt goes on
            }
        }
    }
}
