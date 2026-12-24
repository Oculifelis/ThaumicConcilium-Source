package com.thaumaturgicconcilium.entity;

import com.fundamentum.thrown.ThrownWeapon;
import com.thaumaturgicconcilium.Guard;
import com.thaumaturgicconcilium.TCDamage;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.entity.EntityTaintacleSmall;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.thaumaturgicconcilium.TCRegistry;
import com.thaumaturgicconcilium.TCUtil;
import com.thaumaturgicconcilium.boss.Ethereal;
import com.thaumaturgicconcilium.crimson.CrimsonFlask;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.thaumaturgicconcilium.util.ValueInput;
import com.thaumaturgicconcilium.util.ValueOutput;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A mote of ground vis crystal (the original's shard powder): it falls and bounces like an experience orb, and after 40
 * ticks does its aspect's trick and is gone. Taint motes seek out players; gluttony motes are eaten on touch.
 */
public class ShardPowderEntity extends Entity {
    private static final EntityDataAccessor<String> ASPECT = SynchedEntityData.defineId(ShardPowderEntity.class, EntityDataSerializers.STRING);
    public static final int MAX_AGE = 40;
    private static final String BURN_BY = "thaumaturgicconcilium_burn_by";
    private static final String BURN_UNTIL = "thaumaturgicconcilium_burn_until";

    /** The creature being struck and by whom, for the length of one hit (server thread only). */
    private static @Nullable LivingEntity struck;
    private static @Nullable Entity striker;

    private int age;
    private int chain;
    private @Nullable UUID casterId;

    public ShardPowderEntity(EntityType<? extends ShardPowderEntity> type, Level level) {
        super(type, level);
    }

    public ShardPowderEntity(Level level, double x, double y, double z, ResourceKey<IAspect> aspect, @Nullable Entity caster, int startAge) {
        this(TCRegistry.SHARD_POWDER.get(), level);
        setPos(x, y, z);
        entityData.set(ASPECT, aspect.location().toString());
        casterId = caster == null ? null : caster.getUUID();
        age = startAge;
    }

    /** A powder mote makes no step sounds or vibrations as it drifts (the original's canTriggerWalking was false). */
    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ASPECT, TTAspects.AER.location().toString());
    }

    public ResourceKey<IAspect> aspect() {
        return ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(entityData.get(ASPECT)));
    }

    private String name() {
        return aspect().location().getPath();
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement().add(0, -0.03, 0);
        if (name().equals("vitium") && level() instanceof ServerLevel) {
            Player p = nearestPlayer(8);
            if (p != null) {
                v = v.add(p.getEyePosition().subtract(position()).normalize().scale(0.05));
            }
        }
        setDeltaMovement(v);
        move(MoverType.SELF, getDeltaMovement());
        float friction = onGround() ? 0.588F : 0.98F;
        setDeltaMovement(getDeltaMovement().multiply(friction, 0.98, friction));
        if (onGround()) {
            setDeltaMovement(getDeltaMovement().multiply(1, -0.9, 1));
        }
        if (level() instanceof ServerLevel server) {
            touchPlayers(server);
            if (isRemoved()) {
                return;
            }
            if (++age >= MAX_AGE) {
                perform(server);
                discard();
            }
        } else if (random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    private @Nullable Entity caster() {
        return casterId != null && level() instanceof ServerLevel server ? server.getEntity(casterId) : null;
    }

    /** Whether this mote may trouble that creature on its caster's behalf. */
    private boolean mayTrouble(LivingEntity l) {
        return Guard.mayHarm(caster(), casterId != null, l);
    }

    private @Nullable Player nearestPlayer(double range) {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(range), p -> !p.getUUID().equals(casterId) && mayTrouble(p))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private Optional<LivingEntity> nearestLiving(double range) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), l -> l.isAlive() && !l.getUUID().equals(casterId) && mayTrouble(l))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr));
    }

    private void touchPlayers(ServerLevel server) {
        String n = name();
        if (!n.equals("vitium") && !n.equals("gula")) {
            return;
        }
        for (ServerPlayer p : server.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(0.3), p -> !p.getUUID().equals(casterId))) {
            if (n.equals("gula")) {
                p.getFoodData().eat(1, 1.0F);
            } else if (!mayTrouble(p)) {
                continue;
            } else {
                for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
                    for (ItemStack s : com.thaumaturgicconcilium.util.Inv.all(p.getInventory())) {
                        if (WandVisHelper.getMaxVis(s) > 0) {
                            WandVisHelper.storeVis(s, primal, Math.max(0, WandVisHelper.getVis(s, primal) - 10000));
                        }
                    }
                }
            }
            discard();
            return;
        }
    }

    /** A thrown weapon its owner gets back, such as a trident; arrows and other spent shots are not. */
    public static boolean isThrownGear(Projectile pr) {
        if (pr instanceof AbstractArrow a) {
            return a.pickup == AbstractArrow.Pickup.ALLOWED && !a.getPickupItemStackOrigin().is(ItemTags.ARROWS);
        }
        return pr instanceof ThrownWeapon && !(pr instanceof CrimsonFlask);
    }

    /** False once the caster has logged out or left: nobody is there to ask whether the ground may be changed. */
    private boolean casterKnown() {
        return casterId == null || caster() != null;
    }

    /** Whether this mote may start fires here: a player where they may build, anything else by mob griefing. */
    private boolean mayBurn(ServerLevel server, BlockPos pos) {
        Entity caster = caster();
        return casterKnown() && (caster instanceof Player p ? p.mayBuild() && server.mayInteract(p, pos)
                : EventHooks.canEntityGrief(server, caster == null ? this : caster));
    }

    private void light(ServerLevel server, BlockPos pos) {
        BlockState fire = BaseFireBlock.getState(server, pos);
        if (server.getBlockState(pos).isAir() && fire.canSurvive(server, pos)) {
            Guard.place(server, caster(), pos, fire);
        }
    }

    /** What a lightning bolt does where it lands, sparing players the caster may not harm and ground they may not burn. */
    private void strike(ServerLevel server, LightningBolt bolt, BlockPos pos) {
        AABB reach = new AABB(getX() - 3.0, getY() - 3.0, getZ() - 3.0, getX() + 3.0, getY() + 9.0, getZ() + 3.0);
        for (Entity e : server.getEntities(this, reach, e -> e.isAlive() && e != bolt && !(e instanceof Player p && !mayTrouble(p)))) {
            if (!EventHooks.onEntityStruckByLightning(e, bolt)) {
                Entity caster = caster();
                if (e instanceof LivingEntity l) {
                    creditIfHurt(l, caster, () -> l.thunderHit(server, bolt));
                } else {
                    e.thunderHit(server, bolt);
                }
                // Vanilla's lightning names nobody, and an ethereal player only feels what another player did.
                if (e instanceof Player p && caster instanceof Player && caster != p && Ethereal.isEthereal(p)) {
                    p.hurt(damageSources().source(DamageTypes.LIGHTNING_BOLT, this, caster), bolt.getDamage());
                }
            }
        }
        boolean hot = server.getDifficulty() == Difficulty.NORMAL || server.getDifficulty() == Difficulty.HARD;
        if (hot && server.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK) && mayBurn(server, pos)) {
            light(server, pos);
            for (int i = 0; i < 4; i++) {
                light(server, pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1));
            }
        }
    }

    /** Runs a hit that names no attacker; if it hurts the creature, a death from it or soon after is the caster's kill. */
    public static void creditIfHurt(LivingEntity l, @Nullable Entity caster, Runnable hit) {
        struck = l;
        striker = caster;
        try {
            hit.run();
        } finally {
            struck = null;
            striker = null;
        }
    }

    /** The hit has got through every block and is about to take health, so a killing blow is credited in time. */
    public static void onHurt(LivingDamageEvent.Pre event) {
        if (struck != null && event.getEntity() == struck && striker != struck && event.getNewDamage() > 0.0F) {
            credit(struck, striker);
        }
    }

    /** Makes a death in the next five seconds the caster's kill. */
    private static void credit(LivingEntity l, @Nullable Entity caster) {
        if (caster instanceof Player player) {
            // 1.21.1 takes the credit timer from tickCount; make it five seconds.
            int age = l.tickCount;
            l.tickCount = 100;
            l.setLastHurtByPlayer(player);
            l.tickCount = age;
        }
    }

    /** Wrath burns far longer than five seconds, so the burning creature remembers who lit it. */
    private void creditBurn(LivingEntity l) {
        if (caster() instanceof Player player) {
            credit(l, player);
            l.getPersistentData().putString(BURN_BY, player.getUUID().toString());
            l.getPersistentData().putLong(BURN_UNTIL, l.level().getGameTime() + l.getRemainingFireTicks());
        }
    }

    /** A creature that dies of a Wrath mote's fire is its caster's kill; a fire put out or lit since is not. */
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity l = event.getEntity();
        if (!(l.level() instanceof ServerLevel server) || !event.getSource().is(DamageTypeTags.IS_FIRE) || !l.getPersistentData().contains(BURN_BY)) {
            return;
        }
        long left = l.getPersistentData().getLong(BURN_UNTIL) - server.getGameTime();
        if (left > 0 && l.getRemainingFireTicks() >= left - 100) {
            credit(l, server.getServer().getPlayerList().getPlayer(UUID.fromString(l.getPersistentData().getString(BURN_BY))));
        }
    }

    private void perform(ServerLevel server) {
        BlockPos pos = blockPosition();
        switch (name()) {
            case "aer" -> {
                if (random.nextInt(10) == 0) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(server);
                    if (bolt != null) {
                        bolt.moveTo(position());
                        // only the flash: the bolt itself would burn and hurt with no regard for the thrower's rights
                        bolt.setVisualOnly(true);
                        server.addFreshEntity(bolt);
                        strike(server, bolt, pos);
                    }
                }
            }
            case "ignis" -> {
                // With its thrower gone the blast would name nobody and hurt players the thrower may not harm.
                if (casterKnown() && random.nextInt(10) == 0) {
                    server.explode(this, damageSources().explosion(this, caster()), null, position(), 1.5F, false, Level.ExplosionInteraction.NONE);
                    if (mayBurn(server, pos)) {
                        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                            if (random.nextInt(3) == 0) {
                                light(server, p.immutable());
                            }
                        }
                    }
                }
            }
            case "aqua" -> {
                BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), server, pos.below());
                BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), server, pos);
            }
            case "terra" -> {
                if (server.getBlockState(pos).canBeReplaced() && casterKnown()) {
                    Guard.place(server, caster(), pos, Blocks.DIRT.defaultBlockState());
                }
            }
            case "ordo" -> nearestLiving(1.5).ifPresent(l -> {
                double dmg = l.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? l.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1;
                l.hurt(TCDamage.source(server, TCDamage.THAUMATURGY, this, caster()), (float) dmg);
            });
            case "perditio" -> nearestLiving(1.5).ifPresent(l -> {
                if (l.addEffect(new MobEffectInstance(MobEffects.WITHER, 90, 50))) {
                    credit(l, caster());
                }
            });
            case "ira" -> nearestLiving(1.5).ifPresent(l -> {
                l.igniteForTicks(50000);
                creditBurn(l);
                l.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 5));
                TCUtil.giveEffect(l, "thaumaturge:infectious_vis_exhaust", 200, 10);
            });
            case "invidia" -> {
                if (chain < 5) {
                    for (Projectile pr : server.getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(10), pr -> !isThrownGear(pr))) {
                        ShardPowderEntity next = new ShardPowderEntity(server, pr.getX(), pr.getY(), pr.getZ(), aspect(), null, 0);
                        next.casterId = casterId;
                        next.chain = chain + 1;
                        pr.discard();
                        server.addFreshEntity(next);
                    }
                }
            }
            case "vitium" -> nearestLiving(1.5).ifPresent(l -> {
                if (l instanceof ServerPlayer p) {
                    WarpHelper.addWarp(p, 20, WarpType.TEMPORARY);
                } else {
                    TCUtil.giveEffect(l, "thaumaturge:flux_taint", 80, 50);
                }
            });
            case "superbia" -> nearestLiving(1.5).ifPresent(l -> {
                Vec3 away = l.position().subtract(position()).normalize().scale(3);
                l.push(away.x, 0.5, away.z);
                l.hurtMarked = true;
            });
            case "luxuria" -> {
                if (random.nextInt(10) == 0) {
                    server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20),
                                    l -> !l.getType().builtInRegistryHolder().is(com.leclowndu93150.thaumaturge.api.entity.ThaumaturgeEntityTypeTags.TAINTED))
                            .stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(target -> {
                                EntityTaintacleSmall t = TTEntities.TAINTACLE_SMALL.get().create(server);
                                if (t != null) {
                                    t.setPos(getX(), getY(), getZ());
                                    t.setTarget(target);
                                    server.addFreshEntity(t);
                                }
                            });
                }
            }
            case "desidia" -> nearestLiving(1.5).ifPresent(l -> {
                l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 15));
                TCUtil.giveEffect(l, "thaumaturge:infectious_vis_exhaust", 60, 20);
            });
            case "desiderium" -> nearestLiving(1.5).ifPresent(l -> {
                Vec3 in = position().subtract(l.position()).normalize().scale(3);
                l.push(in.x, 0.3, in.z);
                l.hurtMarked = true;
            });
            case "gula" -> {
            }
            default -> {
                // Any other aspect (the old balanced shard): an aspect orb of the ground crystal's aspect.
                server.addFreshEntity(new EntityAspectOrb(server, getX(), getY(), getZ(), aspect(), 1));
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueInput in = new ValueInput(tag$, registryAccess());
        entityData.set(ASPECT, in.getStringOr("aspect", TTAspects.AER.location().toString()));
        age = in.getIntOr("age", 0);
        chain = in.getIntOr("chain", 0);
        casterId = in.read("caster", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag$) {
        ValueOutput out = new ValueOutput(tag$, registryAccess());
        out.putString("aspect", entityData.get(ASPECT));
        out.putInt("age", age);
        out.putInt("chain", chain);
        if (casterId != null) {
            out.store("caster", UUIDUtil.CODEC, casterId);
        }
    }
}
