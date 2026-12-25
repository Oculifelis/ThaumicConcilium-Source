package com.thaumaturgicconcilium.compat.bases;

import com.fundamentum.moon.Moons;
import com.fundamentum.moon.NightEvent;
import com.fundamentum.moon.NightEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The crimson raid: a Fundamentum night event in which the cult comes for the players with enough warp, in waves. When it
 * can happen, its fog, title and waves are in {@code data/thaumaturgicconcilium/fundamentum/night_events/crimson_raid.json}:
 * <pre>
 * "first_wave_delay": 200,    // ticks from the start of the event to the first wave
 * "wave_time": 3600,          // the next wave comes after this long, or as soon as the last is gone
 * "spawn_min": 24, "spawn_max": 40,   // blocks from the player a wave comes for
 * "minimum_warp": 30,         // the warp a player needs before the raid comes for them
 * "waves": [[{"entity": "thaumaturge:cultist_knight", "count": 4}, {"entity": "...", "count": 1, "per_player": true, "max": 2}]]
 * </pre>
 * The cult's gunners come with Thaumic Bases, so the raid only happens when Bases is loaded.
 */
public final class CrimsonRaid {
    public static final String EVENT = ThaumaturgicConcilium.id("crimson_raid").toString();
    public static final String CULTIST_SLAIN = ThaumaturgicConcilium.id("cultist_slain").toString();
    /** The outcome of a raid whose last wave was beaten. */
    public static final String BEATEN = "beaten";

    private static final String RAID_TAG = ThaumaturgicConcilium.id("raid").toString();
    private static final int NIGHT_TICKS = 24000;
    private static final int ROOF = 8;
    private static final int PLACE_TRIES = 24;
    private static final int GROUP_SPREAD = 5;
    private static final double CHASE_RANGE = 64.0;

    /** The raid going on now, if any, and whether a player has ever killed a cultist here. */
    static final class State extends SavedData {
        static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("cultist_slain", false).forGetter(s -> s.cultistSlain),
                Codec.BOOL.optionalFieldOf("active", false).forGetter(s -> s.active),
                Codec.LONG.optionalFieldOf("started", 0L).forGetter(s -> s.started),
                Codec.INT.optionalFieldOf("wave", 0).forGetter(s -> s.wave),
                Codec.LONG.optionalFieldOf("wave_at", 0L).forGetter(s -> s.waveAt),
                UUIDUtil.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(s -> List.copyOf(s.members))).apply(i, State::new));
        static final SavedData.Factory<State> FACTORY = new SavedData.Factory<>(State::new, State::load);

        boolean cultistSlain;
        boolean active;
        long started;
        /** Waves that have come. */
        int wave;
        long waveAt;
        final Set<UUID> members = new HashSet<>();

        State() {
        }

        private State(boolean cultistSlain, boolean active, long started, int wave, long waveAt, List<UUID> members) {
            this.cultistSlain = cultistSlain;
            this.active = active;
            this.started = started;
            this.wave = wave;
            this.waveAt = waveAt;
            this.members.addAll(members);
        }

        private static State load(CompoundTag tag, HolderLookup.Provider registries) {
            return CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(State::new);
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CODEC.encodeStart(NbtOps.INSTANCE, this).result().ifPresent(saved -> tag.merge((CompoundTag) saved));
            return tag;
        }
    }

    private CrimsonRaid() {
    }

    static State state(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(State.FACTORY, "thaumaturgicconcilium_crimson_raid");
    }

    /** Always called, so Fundamentum knows the flag. Without Thaumic Bases the raid never starts. */
    public static void register(boolean bases) {
        Moons.registerFlag(CULTIST_SLAIN, level -> bases && state(level).cultistSlain);
        NightEvents.registerChance((level, event, chance) ->
                !event.id().equals(EVENT) || bases && !hunted(level, false, minimumWarp(event.json())).isEmpty() ? chance : 0.0);
        if (!bases) {
            NightEvents.addListener(new NightEvents.Listener() {
                @Override
                public void onStart(ServerLevel level, NightEvent event) {
                    if (event.id().equals(EVENT)) NightEvents.end(level, BEATEN);
                }
            });
            return;
        }
        NightEvents.addListener(new NightEvents.Listener() {
            @Override
            public void onStart(ServerLevel level, NightEvent event) {
                if (event.id().equals(EVENT)) start(level);
            }

            @Override
            public void whileUp(ServerLevel level, NightEvent event) {
                if (event.id().equals(EVENT)) pulse(level, event.json());
            }

            @Override
            public void onEnd(ServerLevel level, NightEvent event, String outcome) {
                if (event.id().equals(EVENT)) stop(level);
            }
        });
        NeoForge.EVENT_BUS.addListener(CrimsonRaid::onDeath);
        NeoForge.EVENT_BUS.addListener(CrimsonRaid::onJoin);
        NeoForge.EVENT_BUS.addListener(CrimsonRaid::onLeave);
    }

    /**
     * For the self-test: starts the raid at {@code pos} at night as if a cultist had been slain, reads whether it is up, ends it,
     * puts the flag and the time back. Returns "up", "not up" or "refused: " and Fundamentum's reason.
     */
    public static String selfTestStart(ServerLevel level, BlockPos pos) {
        State state = state(level);
        boolean was = state.cultistSlain;
        long time = level.getDayTime();
        level.setDayTime(time - Math.floorMod(time, 24000L) + 18000L);
        level.updateSkyBrightness();
        String result = testStart(level, pos);
        if (NightEvents.isUp(level, EVENT)) NightEvents.end(level, BEATEN);
        state.cultistSlain = was;
        level.setDayTime(time);
        level.updateSkyBrightness();
        return result;
    }

    /** For the client autotest: marks a cultist slain and starts the raid at {@code pos}, leaving it up. */
    public static String testStart(ServerLevel level, BlockPos pos) {
        State state = state(level);
        state.cultistSlain = true;
        state.setDirty();
        java.util.Optional<String> refusal = NightEvents.start(level, EVENT, pos);
        return refusal.map(r -> "refused: " + r).orElse(NightEvents.isUp(level, EVENT) ? "up" : "not up");
    }

    /** For the client autotest: the raid's members that are loaded now. */
    public static List<Entity> testMembers(ServerLevel level) {
        List<Entity> out = new ArrayList<>();
        for (UUID id : state(level).members) {
            Entity e = level.getEntity(id);
            if (e != null) out.add(e);
        }
        return out;
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof EntityCultist) || !(event.getEntity().level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer)) return;
        State state = state(level);
        if (state.cultistSlain) return;
        state.cultistSlain = true;
        state.setDirty();
    }

    /** One that was left unloaded when its raid ended does not come back. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.loadedFromDisk()) return;
        if (!event.getEntity().getPersistentData().contains(RAID_TAG)) return;
        long raid = event.getEntity().getPersistentData().getLong(RAID_TAG);
        State state = state(level);
        if (!state.active || state.started != raid) event.setCanceled(true);
    }

    private static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (entity.getRemovalReason() == null || !entity.getRemovalReason().shouldDestroy()) return;
        if (!entity.getPersistentData().contains(RAID_TAG)) return;
        State state = state(level);
        if (state.members.remove(entity.getUUID())) state.setDirty();
    }

    private static void start(ServerLevel level) {
        State state = state(level);
        // The event is announced again when a world is loaded in the middle of it.
        if (state.active && level.getGameTime() - state.started < NIGHT_TICKS) return;
        state.active = true;
        state.started = level.getGameTime();
        state.wave = 0;
        state.waveAt = state.started;
        state.members.clear();
        state.setDirty();
    }

    private static void stop(ServerLevel level) {
        State state = state(level);
        for (UUID id : List.copyOf(state.members)) {
            Entity member = level.getEntity(id);
            if (member == null) continue;
            if (member instanceof EntityCultist cultist) cultist.spawnCultistArrivalParticles();
            member.discard();
        }
        state.members.clear();
        state.active = false;
        state.setDirty();
    }

    private static void pulse(ServerLevel level, JsonObject json) {
        State state = state(level);
        if (!state.active) return;
        List<ServerPlayer> players = hunted(level, true, minimumWarp(json));
        JsonArray waves = json.has("waves") ? json.getAsJsonArray("waves") : new JsonArray();
        long waited = level.getGameTime() - state.waveAt;
        boolean gone = state.wave > 0 && state.members.isEmpty();
        if (state.wave >= waves.size()) {
            if (gone || waves.isEmpty()) NightEvents.end(level, BEATEN);
            else chase(level, state, players);
            return;
        }
        if (gone || waited >= number(json, state.wave == 0 ? "first_wave_delay" : "wave_time", state.wave == 0 ? 200 : 3600)) {
            if (!players.isEmpty() && spawn(level, state, json, waves.get(state.wave).getAsJsonArray(), players)) {
                state.wave++;
                state.waveAt = level.getGameTime();
                state.setDirty();
            }
        }
        chase(level, state, players);
    }

    private static void chase(ServerLevel level, State state, List<ServerPlayer> players) {
        for (UUID id : state.members) {
            if (!(level.getEntity(id) instanceof Mob mob) || mob.getTarget() != null && mob.getTarget().isAlive()) continue;
            ServerPlayer nearest = null;
            for (ServerPlayer p : players) {
                if (mob.distanceTo(p) <= CHASE_RANGE && (nearest == null || mob.distanceToSqr(p) < mob.distanceToSqr(nearest))) nearest = p;
            }
            if (nearest == null) continue;
            mob.setTarget(nearest);
            mob.getNavigation().moveTo(nearest, 1.0);
        }
    }

    private static boolean spawn(ServerLevel level, State state, JsonObject json, JsonArray wave, List<ServerPlayer> players) {
        ServerPlayer player = players.get(level.getRandom().nextInt(players.size()));
        BlockPos middle = place(level, player, number(json, "spawn_min", 24), number(json, "spawn_max", 40));
        if (middle == null) return false;
        boolean any = false;
        for (JsonElement e : wave) {
            JsonObject o = e.getAsJsonObject();
            ResourceLocation id = ResourceLocation.tryParse(o.get("entity").getAsString());
            EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type == null) continue;
            int count = number(o, "count", 1);
            if (o.has("per_player") && o.get("per_player").getAsBoolean()) count *= players.size();
            count = Math.min(count, number(o, "max", count));
            for (int i = 0; i < count; i++) any |= member(level, state, type, beside(level, middle), player);
        }
        return any;
    }

    private static boolean member(ServerLevel level, State state, EntityType<?> type, BlockPos at, ServerPlayer player) {
        if (!(type.create(level) instanceof Mob mob)) return false;
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        mob.setPersistenceRequired();
        mob.getPersistentData().putLong(RAID_TAG, state.started);
        com.thaumaturgicconcilium.TCEvents.keepAsIs(mob);
        if (!level.addFreshEntity(mob)) return false;
        state.members.add(mob.getUUID());
        mob.setTarget(player);
        if (mob instanceof EntityCultist cultist) cultist.spawnCultistArrivalParticles();
        return true;
    }

    private static BlockPos place(ServerLevel level, ServerPlayer player, int min, int max) {
        RandomSource r = level.getRandom();
        for (int i = 0; i < PLACE_TRIES; i++) {
            double angle = r.nextDouble() * Math.PI * 2.0;
            double distance = min + r.nextDouble() * Math.max(0, max - min);
            BlockPos at = ground(level, (int) Math.floor(player.getX() + Math.cos(angle) * distance), (int) Math.floor(player.getZ() + Math.sin(angle) * distance));
            if (at != null) return at;
        }
        return null;
    }

    private static BlockPos beside(ServerLevel level, BlockPos middle) {
        RandomSource r = level.getRandom();
        for (int i = 0; i < PLACE_TRIES; i++) {
            BlockPos at = ground(level, middle.getX() + r.nextInt(GROUP_SPREAD * 2 + 1) - GROUP_SPREAD, middle.getZ() + r.nextInt(GROUP_SPREAD * 2 + 1) - GROUP_SPREAD);
            if (at != null && Math.abs(at.getY() - middle.getY()) <= GROUP_SPREAD) return at;
        }
        return middle;
    }

    private static BlockPos ground(ServerLevel level, int x, int z) {
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return null;
        BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        boolean firm = level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP);
        return firm && level.getFluidState(at).isEmpty() && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty() ? at : null;
    }

    /** The players the raid comes for: those with enough warp, and for a wave also those above ground. */
    static List<ServerPlayer> hunted(ServerLevel level, boolean onSurface, int minimumWarp) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && warp(p) >= minimumWarp && (!onSurface || surface(level, p))) out.add(p);
        }
        return out;
    }

    private static boolean surface(ServerLevel level, Player p) {
        return p.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - ROOF;
    }

    private static int warp(Player player) {
        int sum = 0;
        for (WarpType t : WarpType.values()) sum += WarpHelper.getWarp(player).get(t);
        return sum;
    }

    private static int minimumWarp(JsonObject json) {
        return number(json, "minimum_warp", 30);
    }

    private static int number(JsonObject o, String key, int fallback) {
        return o.has(key) ? o.get(key).getAsInt() : fallback;
    }
}
