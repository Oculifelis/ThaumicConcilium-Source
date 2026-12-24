package com.thaumaturgicconcilium.rift;

import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * The Causal Bouillon (TC4 dimension {@code causalBouillonID}): a datapack dimension, a flat sheet of Void Reality in an
 * End-like sky. A player touching an interdimensional rift with an active Gem of Rifts in hand goes in, or, from inside,
 * out to the gem's current cast dimension (the Overworld with no cast) at ten times (or a tenth of, in deflate mode)
 * their coordinates.
 */
public final class CausalBouillon {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, ThaumaturgicConcilium.id("causal_bouillon"));
    /** Top of the Void Reality sheet is y = 3; arrive standing on it (TC4 dropped you from y = 5). */
    private static final double ARRIVAL_Y = 4.0;

    /**
     * How long a warned player must stay in the rift before it takes them, how long out of it starts that over, and how
     * long out of it brings a new warning.
     */
    private static final int WARN_TICKS = 60;
    private static final int CONTACT_GAP = 10;
    private static final int WARN_FORGET = 200;
    /** Since when each warned player has stayed in the rift, and when they were last in it (server thread only). */
    private static final Map<ServerPlayer, long[]> WARNED = new WeakHashMap<>();

    private CausalBouillon() {
    }

    public static void travel(ServerPlayer player, ItemStack gem) {
        ServerLevel here = (ServerLevel) player.level();
        if (!here.dimension().equals(DIMENSION)) {
            ServerLevel bouillon = here.getServer().getLevel(DIMENSION);
            if (bouillon == null || !readyToEnter(player)) {
                return;
            }
            send(player, bouillon, new Vec3(player.getX(), ARRIVAL_Y, player.getZ()));
            player.displayClientMessage(Component.translatable("message.thaumaturgicconcilium.bouillon.enter").withStyle(ChatFormatting.DARK_PURPLE), true);
            return;
        }
        RiftData.Gem data = gem.getOrDefault(TCRifts.RIFT_GEM_DATA.get(), RiftData.Gem.EMPTY);
        ResourceKey<Level> target = data.currentCast().map(RiftData.Cast::dimension).orElse(Level.OVERWORLD);
        ServerLevel dest = here.getServer().getLevel(target);
        if (dest == null || dest == here) {
            return;
        }
        double scale = data.reverse() ? 0.1 : 10.0;
        double x = dest.getWorldBorder().clampToBounds(player.getX() * scale, player.getY(), player.getZ() * scale).getX() + 0.5;
        double z = dest.getWorldBorder().clampToBounds(player.getX() * scale, player.getY(), player.getZ() * scale).getZ() + 0.5;
        send(player, dest, new Vec3(x, safeY(dest, Mth.floor(x), Mth.floor(z)), z));
        player.displayClientMessage(Component.translatable("message.thaumaturgicconcilium.bouillon.leave").withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    /**
     * A player whose wands cannot pay for the rift back out is told so first, and goes in only by staying in the rift for
     * {@link #WARN_TICKS} more without a break.
     */
    private static boolean readyToEnter(ServerPlayer player) {
        if (player.hasInfiniteMaterials() || WandVisHelper.consumeSpecificFromHotbar(player, RiftGemItem.COST, false)) {
            WARNED.remove(player);
            return true;
        }
        long now = player.level().getGameTime();
        long[] seen = WARNED.get(player);
        if (seen == null || now - seen[1] > WARN_FORGET || now < seen[1]) {
            WARNED.put(player, new long[]{now, now});
            player.displayClientMessage(Component.translatable("message.thaumaturgicconcilium.bouillon.no_return").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!stayed(seen, now)) {
            return false;
        }
        WARNED.remove(player);
        return true;
    }

    /**
     * A rift touches one random point of its length a tick, so {@link #travel} comes at uneven intervals; the rift calls
     * this every tick a player is anywhere in it, which keeps a warned player's stay unbroken between those touches.
     */
    static void inRift(ServerPlayer player) {
        long[] seen = WARNED.get(player);
        long now = player.level().getGameTime();
        // after a longer absence the next touch decides between a new count and a new warning
        if (seen != null && now >= seen[1] && now - seen[1] <= CONTACT_GAP) {
            seen[1] = now;
        }
    }

    /** Counts a touch at {@code now} into {since, last}; whether the stay has lasted long enough. */
    public static boolean stayed(long[] seen, long now) {
        if (now - seen[1] > CONTACT_GAP) {
            seen[0] = now;
        }
        seen[1] = now;
        return now - seen[0] >= WARN_TICKS;
    }

    private static void send(ServerPlayer player, ServerLevel dest, Vec3 pos) {
        // TC4 passed pitch and yaw swapped; the look is kept as it was here
        player.changeDimension(new DimensionTransition(dest, pos, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND));
        player.resetFallDistance();
    }

    /**
     * TC4 kept the Bouillon's y (about 5) on the way out, which buried the player. Here: the first standing spot from the
     * top (below the roof in ceilinged dimensions); in a void, a small obsidian platform at sea level.
     */
    private static double safeY(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int top = level.dimensionType().hasCeiling() ? level.getMinBuildHeight() + level.getLogicalHeight() - 2
                : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (int y = top; y > level.getMinBuildHeight(); y--) {
            pos.setY(y);
            if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                    && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                return y;
            }
        }
        int y = Math.max(level.getSeaLevel(), level.getMinBuildHeight() + 1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos floor = new BlockPos(x + dx, y - 1, z + dz);
                if (level.getBlockState(floor).canBeReplaced()) {
                    level.setBlockAndUpdate(floor, Blocks.OBSIDIAN.defaultBlockState());
                }
            }
        }
        return y;
    }
}
