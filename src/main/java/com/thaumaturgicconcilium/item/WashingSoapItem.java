package com.thaumaturgicconcilium.item;

import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.thaumaturgicconcilium.TCRegistry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Sanitizing Soap Alpha and Alastor's Soap. Held use scrubs in the shield pose; once the scrub has lasted longer than the
 * stack's {@link SoapStats#scrubTicks()} the use ends by itself, one soap is used up and the player is washed. Letting go
 * sooner does nothing. All numbers come from the stack's {@code thaumaturgicconcilium:soap} component (Alpha's when it
 * has none).
 */
public class WashingSoapItem extends Item {
    private static final DustParticleOptions SCRUB_DUST = new DustParticleOptions(Vec3.fromRGB24(0xFFCCE6).toVector3f(), 0.8F);
    private static final DustParticleOptions RINSE_DUST = new DustParticleOptions(Vec3.fromRGB24(0xFFB3E6).toVector3f(), 0.8F);
    private static final int SCRUB_BUBBLES = 5;
    private static final int RINSE_BUBBLES = 20;
    private static final double SCRUB_SPREAD = 1.0;
    private static final double RINSE_SPREAD = 1.5;
    private static final double RISE = 0.02;
    private static final float SCRUB_SOUND_CHANCE = 0.2F;

    public WashingSoapItem(Properties properties) {
        super(properties);
    }

    public static SoapStats stats(ItemStack stack) {
        return stack.getOrDefault(TCRegistry.SOAP.get(), SoapStats.ALPHA);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return stats(stack).useTicks();
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));  // no arm swing
    }

    /** Ticks the scrub has lasted, for a use with {@code remaining} ticks left. */
    public static int scrubbed(ItemStack stack, LivingEntity entity, int remaining) {
        return stack.getUseDuration(entity) - remaining;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide()) {
            RandomSource random = entity.getRandom();
            if (random.nextFloat() < SCRUB_SOUND_CHANCE) {
                sound(level, entity, SoundEvents.CHORUS_FLOWER_DEATH, 0.1F, 1.5F + random.nextFloat() * 0.2F);
            }
            bubbles(level, entity, SCRUB_DUST, SCRUB_BUBBLES, SCRUB_SPREAD);
        }
        if (scrubbed(stack, entity, remaining) > stats(stack).scrubTicks()) {
            entity.releaseUsingItem();
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        SoapStats stats = stats(stack);
        if (!(entity instanceof Player player) || scrubbed(stack, entity, remaining) <= stats.scrubTicks()) {
            return;
        }
        if (level.isClientSide()) {
            sound(level, player, TTSounds.CRAFTSTART.get(), 0.25F, 1.0F);
            bubbles(level, player, RINSE_DUST, RINSE_BUBBLES, RINSE_SPREAD);
        } else if (player instanceof ServerPlayer serverPlayer) {
            // The server alone knows whether the soap did anything, so it alone uses the soap up
            if (wash(serverPlayer, stats)) {
                if (!player.hasInfiniteMaterials()) {
                    stack.shrink(1);
                }
            } else {
                player.displayClientMessage(Component.translatable("message.thaumaturgicconcilium.soap.no_permanent"), true);
            }
        }
    }

    // ---------------------------------------------------------------- the wash (server)

    public static boolean underWard(ServerPlayer player) {
        return player.hasEffect(TTMobEffects.WARP_WARD);
    }

    public static boolean inPurifyingFluid(ServerPlayer player) {
        return player.level().getBlockState(player.blockPosition()).is(TTBlocks.PURIFYING_FLUID.get());
    }

    /** The roll's chance for this player right now. */
    public static float chance(ServerPlayer player, SoapStats stats) {
        return stats.chanceWith(underWard(player), inPurifyingFluid(player));
    }

    /**
     * Washes the player by the stack's mode, with one roll from the player's random source.
     *
     * @return false when there was nothing for the soap to work on, so it is not used up
     */
    public static boolean wash(ServerPlayer player, SoapStats stats) {
        boolean success = player.getRandom().nextFloat() < chance(player, stats);
        switch (stats.mode()) {
            case CLEANSE -> {
                sanitySoap(player);  // always at least what the Sanity Soap does
                if (success && WarpHelper.getWarp(player).get(WarpType.NORMAL) >= 1) {
                    WarpHelper.addWarp(player, -1, WarpType.NORMAL);
                }
            }
            case TRANSMUTE -> {
                if (WarpHelper.getWarp(player).get(WarpType.PERMANENT) < 1) {
                    return false;
                }
                if (success) {
                    WarpHelper.addWarp(player, -1, WarpType.PERMANENT);
                    WarpHelper.addWarp(player, 2, WarpType.NORMAL);
                } else {
                    WarpHelper.addWarp(player, 2, WarpType.TEMPORARY);
                }
            }
        }
        return true;
    }

    /**
     * What Thaumaturge's Sanitizing Soap does on 1.21.1: one sticky warp off (one more under Warp Ward, one more in
     * Purifying Fluid) and all temporary warp gone.
     */
    public static void sanitySoap(ServerPlayer player) {
        int n = 1 + (underWard(player) ? 1 : 0) + (inPurifyingFluid(player) ? 1 : 0);
        if (WarpHelper.getWarp(player).get(WarpType.NORMAL) > 0) {
            WarpHelper.addWarp(player, -n, WarpType.NORMAL);
        }
        int temporary = WarpHelper.getWarp(player).get(WarpType.TEMPORARY);
        if (temporary > 0) {
            WarpHelper.addWarp(player, -temporary, WarpType.TEMPORARY);
        }
    }

    // ---------------------------------------------------------------- effects (client)

    private static void sound(Level level, LivingEntity entity, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    /** Pink dust over a square of the given width around the feet, anywhere up the body, drifting up. */
    private static void bubbles(Level level, LivingEntity entity, DustParticleOptions dust, int count, double spread) {
        RandomSource random = entity.getRandom();
        AABB box = entity.getBoundingBox();
        double x0 = entity.getX() - spread / 2.0;
        double z0 = entity.getZ() - spread / 2.0;
        for (int i = 0; i < count; i++) {
            level.addParticle(dust, x0 + random.nextDouble() * spread, Mth.nextDouble(random, box.minY, box.maxY),
                    z0 + random.nextDouble() * spread, 0.0, RISE, 0.0);
        }
    }
}
