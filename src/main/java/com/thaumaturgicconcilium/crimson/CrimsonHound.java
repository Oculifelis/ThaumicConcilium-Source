package com.thaumaturgicconcilium.crimson;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crimson Hound: a fast cult war-dog (14 HP) that runs in packs. The first time one is hurt by an enemy it howls,
 * and every hound within 24 blocks turns on that enemy. Hounds never fight the cult.
 */
public class CrimsonHound extends Monster {
    public static final String HOWLED_KEY = "thaumaturgicconcilium:howled";
    static final double PACK_RANGE = 24.0;
    /** The plain wolf's sounds (26.1 has sound variants and no howl; the pack call is a low growl). */
    private static final net.minecraft.world.entity.animal.wolf.WolfSoundVariant.WolfSoundSet SOUNDS =
            SoundEvents.WOLF_SOUNDS.get(net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet.CLASSIC).adultSounds();

    private boolean howled;

    public CrimsonHound(EntityType<? extends CrimsonHound> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(CrimsonHound.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true, (t, l) -> TCCrimson.isThaumaturge(t)));
    }

    public boolean hasHowled() {
        return howled;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && !level().isClientSide() && !howled && source.getEntity() instanceof LivingEntity attacker
                && !TCCrimson.isCultMember(attacker) && !(attacker instanceof CrimsonHound)) {
            howl(attacker);
        }
        return hurt;
    }

    /** Call the pack: every hound within 24 blocks turns on the attacker. */
    private void howl(LivingEntity attacker) {
        howled = true;
        playSound(SOUNDS.growlSound().value(), 2.0F, 0.6F + getRandom().nextFloat() * 0.1F);
        for (CrimsonHound hound : level().getEntitiesOfClass(CrimsonHound.class, getBoundingBox().inflate(PACK_RANGE))) {
            if (hound.isAlive() && hound.canAttack(attacker)) {
                hound.setTarget(attacker);
            }
        }
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return super.considersEntityAsAlly(other) || other instanceof CrimsonHound || TCCrimson.isCultMember(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof CrimsonHound) && !TCCrimson.isCultMember(target) && super.canAttack(target);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return (getTarget() != null ? SOUNDS.growlSound() : SOUNDS.ambientSound()).value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SOUNDS.hurtSound().value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SOUNDS.deathSound().value();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SOUNDS.stepSound().value(), 0.15F, 1.0F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean(HOWLED_KEY, howled);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        howled = in.getBooleanOr(HOWLED_KEY, false);
    }
}
