package com.thaumaturgicconcilium.mob;

import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * How often Thaumaturges turn up on their own, and which of them stay. They share the animals' spawns, so a fixed weight
 * made them half of everything in biomes with few animals and all of it where none live. Here they get at most
 * {@code wild_share} of a biome's animal groups, and none where no animals live. Both numbers are the Thaumaturge's
 * {@code cult_tuning}.
 */
public final class ThaumaturgeSpawns {
    /** Structures whose Thaumaturges stay. */
    public static final TagKey<Structure> HAUNTS = TagKey.create(Registries.STRUCTURE, ThaumaturgicConcilium.id("thaumaturge_haunts"));

    private ThaumaturgeSpawns() {
    }

    /** The Thaumaturge's spawn rule: the usual mob rule, then the share for natural groups. */
    static boolean allowed(EntityType<ThaumaturgeEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!Mob.checkMobSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        if (reason == EntitySpawnReason.NATURAL) {
            // Animals need this light too. Without it, dark caves would hold only Thaumaturges.
            return level.getRawBrightness(pos, 0) > 8 && roll(level, pos, level.getLevel().getGameTime()) < chance(type, level.getBiome(pos));
        }
        if (reason == EntitySpawnReason.CHUNK_GENERATION) {
            // The game picks a new chunk's mobs from the biome at the top of its corner, so the share is counted there too.
            BlockPos corner = new BlockPos(pos.getX() & ~15, level.getMaxY(), pos.getZ() & ~15);
            return roll(level, pos, 0L) < chance(type, level.getBiome(corner));
        }
        return true;
    }

    /** One number from 0 to 1 for a whole group: each member asks separately, and all of them must get the same answer. */
    static double roll(ServerLevelAccessor level, BlockPos pos, long time) {
        long chunk = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
        return (HashCommon.mix(HashCommon.mix(chunk ^ level.getLevel().getSeed()) + time) >>> 11) * 0x1.0p-53;
    }

    /** The part of the Thaumaturge groups picked in this biome that may appear. */
    static double chance(EntityType<?> type, Holder<Biome> biome) {
        double own = 0.0;
        double animals = 0.0;
        for (var entry : biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            EntityType<?> each = entry.value().type();
            double weight = entry.weight();
            if (each == type) {
                own += weight;
            } else if (!BuiltInRegistries.ENTITY_TYPE.getKey(each).getNamespace().equals(ThaumaturgicConcilium.MODID)) {
                animals += weight;
            }
        }
        double share = Math.min(1.0, TCDataMaps.cultTuning(type, "wild_share", 0.03));
        if (own <= 0.0 || share * (own + animals) >= own) {
            return 1.0;
        }
        return share * animals / ((1.0 - share) * own);
    }

    /** Whether this place belongs to a structure Thaumaturges live at. */
    static boolean atHaunt(ServerLevel level, BlockPos pos) {
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (Map.Entry<Structure, LongSet> e : level.getChunk(pos).getAllReferences().entrySet()) {
            if (!e.getValue().isEmpty() && structures.wrapAsHolder(e.getKey()).is(HAUNTS)) {
                return true;
            }
        }
        return false;
    }

    /** Whether players have spent long enough near this place to have met what lives here. */
    static boolean frequented(ServerLevel level, BlockPos pos) {
        double ticks = TCDataMaps.cultTuning(TCMobs.THAUMATURGE.get(), "old_stay_ticks", 1200.0);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos at = pos.offset(x * 16, 0, z * 16);
                if (level.hasChunkAt(at) && level.getChunk(at).getInhabitedTime() >= ticks) {
                    return true;
                }
            }
        }
        return false;
    }
}
