package com.thaumaturgicconcilium.cult.item;

import com.thaumaturgicconcilium.Guard;
import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.leclowndu93150.thaumaturge.compat.curio.ThaumaturgeCuriosCompat;
import com.leclowndu93150.thaumaturge.content.equipment.runic.RunicShieldState;
import com.leclowndu93150.thaumaturge.content.equipment.runic.RunicShielding;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * NCR's specialised runic baubles, as a data component on the bauble. When a hit breaks the wearer's runic shielding
 * (Thaumaturge's, which counts every worn curio's {@code thaumaturge:runic_charge}), each worn bauble with this
 * component that is off cooldown gives its effect, sets off its blast (knocking back everything within 3 blocks, no
 * block damage) and plays its sound. {@code fast_recharge} halves the wait between recharge steps (the charged ring).
 * <pre>{"effect": {"id": "minecraft:regeneration", "duration": 120, "amplifier": 1}, "cooldown": 400}</pre>
 */
public record RunicBonus(Optional<MobEffectInstance> effect, float blast, int cooldown, boolean fastRecharge,
                         Optional<Holder<SoundEvent>> sound) {
    public static final Codec<RunicBonus> CODEC = RecordCodecBuilder.create(i -> i.group(
            MobEffectInstance.CODEC.optionalFieldOf("effect").forGetter(RunicBonus::effect),
            Codec.floatRange(0.0F, 8.0F).optionalFieldOf("blast", 0.0F).forGetter(RunicBonus::blast),
            Codec.intRange(0, 72000).optionalFieldOf("cooldown", 0).forGetter(RunicBonus::cooldown),
            Codec.BOOL.optionalFieldOf("fast_recharge", false).forGetter(RunicBonus::fastRecharge),
            SoundEvent.CODEC.optionalFieldOf("sound").forGetter(RunicBonus::sound))
            .apply(i, RunicBonus::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, RunicBonus> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(MobEffectInstance.STREAM_CODEC), RunicBonus::effect,
            ByteBufCodecs.FLOAT, RunicBonus::blast,
            ByteBufCodecs.VAR_INT, RunicBonus::cooldown,
            ByteBufCodecs.BOOL, RunicBonus::fastRecharge,
            ByteBufCodecs.optional(SoundEvent.STREAM_CODEC), RunicBonus::sound,
            RunicBonus::new);

    /** A blast that leaves dropped items, the wearer's own pets and players safe from the wearer where they are. */
    static final class SparingBlast extends ExplosionDamageCalculator {
        private final ServerPlayer wearer;

        SparingBlast(ServerPlayer wearer) {
            this.wearer = wearer;
        }

        static boolean spares(ServerPlayer wearer, Entity e) {
            return e instanceof ItemEntity || Guard.ownPet(wearer, e) || (e instanceof LivingEntity l && !Guard.mayHarm(wearer, l));
        }

        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return !spares(wearer, entity);
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return spares(wearer, entity) ? 0.0F : super.getKnockbackMultiplier(entity);
        }
    }

    @EventBusSubscriber(modid = CultContent.MODID)
    static final class Events {
        private Events() {
        }

        /** The hit that breaks the shield: runic charge (absorption) left, and the post-mitigation hit is at least that big. */
        @SubscribeEvent(priority = EventPriority.HIGH)
        static void pierced(LivingDamageEvent.Pre event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof LivingEntity)) {
                return;
            }
            float shield = player.getAbsorptionAmount();
            if (shield <= 0.0F || event.getNewDamage() < shield || RunicShielding.worn(player) <= 0) {
                return;
            }
            ServerLevel level = player.serverLevel();
            for (ItemStack stack : ThaumaturgeCuriosCompat.equippedCurios(player)) {
                RunicBonus bonus = stack.get(CRRegistry.RUNIC_BONUS.get());
                if (bonus == null || player.getCooldowns().isOnCooldown(stack.getItem())) {
                    continue;
                }
                bonus.sound().ifPresent(s -> level.playSound(null, player.getX(), player.getY(), player.getZ(), s, SoundSource.PLAYERS, 1.0F, 1.0F));
                bonus.effect().ifPresent(e -> player.addEffect(new MobEffectInstance(e)));
                if (bonus.blast() > 0.0F) {
                    level.explode(player, null, new SparingBlast(player), player.getX(), player.getY() + player.getBbHeight() / 2.0,
                            player.getZ(), bonus.blast(), false, Level.ExplosionInteraction.NONE);
                    for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(3.0),
                            e -> e != player && !SparingBlast.spares(player, e))) {
                        mob.knockback(2.0, player.getX() - mob.getX(), player.getZ() - mob.getZ());
                    }
                }
                if (bonus.cooldown() > 0) {
                    player.getCooldowns().addCooldown(stack.getItem(), bonus.cooldown());
                }
            }
        }

        /** The charged ring: each tick spent waiting for the next recharge step counts twice. */
        @SubscribeEvent
        static void recharge(PlayerTickEvent.Post event) {
            if (!(event.getEntity() instanceof ServerPlayer player)
                    || !ThaumaturgeCuriosCompat.anyCurioMatches(player, s -> {
                        RunicBonus b = s.get(CRRegistry.RUNIC_BONUS.get());
                        return b != null && b.fastRecharge();
                    })) {
                return;
            }
            RunicShieldState state = player.getData(TTAttachments.RUNIC_SHIELD.get());
            if (state.nextCycle > player.level().getGameTime()) {
                state.nextCycle--;
            }
        }
    }
}
