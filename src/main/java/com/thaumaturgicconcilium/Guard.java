package com.thaumaturgicconcilium;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

/**
 * What a player's magic may do to others: PvP rules for its victims, and the place and break events that let claim and
 * protection mods refuse a block change.
 */
public final class Guard {
    private Guard() {
    }

    /** Whether that owner's magic may hurt, hex or shove the target. No owner, or a creature's, may touch any living survivor. */
    public static boolean mayHarm(@Nullable Entity owner, LivingEntity target) {
        return mayHarm(owner, owner != null, target);
    }

    /** The same for magic that outlives its owner: {@code owned} with a null owner (logged out, elsewhere) spares all players. */
    public static boolean mayHarm(@Nullable Entity owner, boolean owned, LivingEntity target) {
        if (!(target instanceof Player victim)) {
            return true;
        }
        if (victim.isCreative() || victim.isSpectator() || (owned && owner == null)) {
            return false;
        }
        return !(owner instanceof Player attacker) || attacker == victim || attacker.canHarmPlayer(victim);
    }

    /** Whether that creature is {@code owner}'s own pet. */
    public static boolean ownPet(@Nullable Entity owner, Entity e) {
        return owner != null && e instanceof OwnableEntity own && own.getOwner() == owner;
    }

    /**
     * {@link #mayHarm}, and pets are spared too: the caster's own, and those of players the caster may not hurt or who are away.
     */
    public static boolean mayHit(Entity caster, LivingEntity target) {
        if (!mayHarm(caster, target)) {
            return false;
        }
        if (!(target instanceof OwnableEntity own) || own.getOwnerReference() == null) {
            return true;
        }
        LivingEntity owner = own.getOwner();
        return owner != null && owner != caster && owner.level() == target.level() && mayHarm(caster, owner);
    }

    /**
     * Places a block for {@code who} and posts the place event; a refused block is put back.
     *
     * @return whether the block stands
     */
    public static boolean place(ServerLevel level, @Nullable Entity who, BlockPos pos, BlockState state) {
        if (who instanceof Player player && (!player.mayBuild() || !level.mayInteract(player, pos))) {
            return false;
        }
        if (level.captureBlockSnapshots) {
            return level.setBlockAndUpdate(pos, state);
        }
        // As an item placing a block: nothing around it hears of the block until the event has let it through.
        BlockState old = level.getBlockState(pos);
        level.captureBlockSnapshots = true;
        boolean set;
        try {
            set = level.setBlock(pos, state, Block.UPDATE_ALL);
        } finally {
            level.captureBlockSnapshots = false;
        }
        List<BlockSnapshot> taken = List.copyOf(level.capturedBlockSnapshots);
        level.capturedBlockSnapshots.clear();
        if (!set || taken.isEmpty()) {
            return false;
        }
        BlockSnapshot before = taken.getFirst();
        if (EventHooks.onBlockPlace(who, before, Direction.UP)) {
            level.restoringBlockSnapshots = true;
            before.restore(before.getFlags() | Block.UPDATE_CLIENTS);
            level.restoringBlockSnapshots = false;
            return false;
        }
        BlockState now = level.getBlockState(pos);
        now.onPlace(level, pos, old, false);
        level.markAndNotifyBlock(pos, level.getChunkAt(pos), old, now, Block.UPDATE_ALL, 512);
        return true;
    }

    /** Whether that player may build and may break every one of those blocks: asked before a wand turns them into something else. */
    public static boolean mayChange(ServerLevel level, Player player, Iterable<BlockPos> blocks) {
        if (!(player instanceof ServerPlayer builder) || !builder.mayBuild()) {
            return false;
        }
        for (BlockPos pos : blocks) {
            if (!mayBreak(level, builder, pos.immutable())) {
                return false;
            }
        }
        return true;
    }

    /** Whether that player may break the block: spawn protection, game mode and the break event all agree. */
    public static boolean mayBreak(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return level.mayInteract(player, pos)
                && !CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, level.getBlockState(pos)).isCanceled();
    }
}
