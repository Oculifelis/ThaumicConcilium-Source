package com.thaumaturgicconcilium.crimson;

import com.fundamentum.faction.Factions;
import com.mojang.authlib.GameProfile;
import com.fundamentum.faction.Provoke;
import com.fundamentum.port.FId;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Dev-server self test of the Crimson Tower Shield's provoke (part of com.thaumaturgicconcilium.SelfTest): the Crimson
 * Cult faction and the tower shield's provoke entry load, a Concilium cultist and a Thaumaturge cultist count as members,
 * a provoke of the faction around a player turns both on that player while a plain zombie stays put, and both let go once
 * the provoke has stopped and its linger is over. A fake player stands in for the shield holder (Fundamentum's data entry
 * only polls real players, so the test calls the same provoke the entry does, with the same source id).
 * It runs over about 90 ticks around a spot 120 blocks east and 40 south of the world spawn and removes everything after.
 */
public final class CrimsonProvokeSelfTest {
    static final FId CULT = FId.of("thaumaturgicconcilium", "crimson_cult");
    static final FId SOURCE = FId.of("thaumaturgicconcilium", "crimson_tower_shield");
    private static final int SETUP = 25;
    private static final int DRAWN = SETUP + 30;
    private static final int LINGER = 20;
    private static final int RELEASED = DRAWN + LINGER + 25;

    private final ServerLevel level;
    private final CrimsonSelfTest.Check check;
    private final BlockPos centre;
    private final List<Entity> made = new ArrayList<>();
    private FakePlayer holder;
    private Mob paladin;
    private Mob knight;
    private Mob zombie;
    private int tick;
    private int waited;
    private static final int WAIT_LIMIT = 600;
    private boolean done;
    private boolean halted;
    /** Each tick the paladin's state changed between set-up and the drawn check, for a failed check. */
    private final StringBuilder trace = new StringBuilder();
    private String lastState = "";

    private CrimsonProvokeSelfTest(ServerLevel level, CrimsonSelfTest.Check check) {
        this.level = level;
        this.check = check;
        this.centre = level.getSharedSpawnPos().offset(120, 0, 40);  // well clear of the other Crimson self tests, so no cultist there helps or targets these
    }

    public static void start(ServerLevel level, CrimsonSelfTest.Check check) {
        CrimsonProvokeSelfTest test = new CrimsonProvokeSelfTest(level, check);
        test.forceChunks(true);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> test.step());
    }

    private void forceChunks(boolean force) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setChunkForced((centre.getX() >> 4) + dx, (centre.getZ() >> 4) + dz, force);
            }
        }
    }

    private boolean ready() {
        for (int dx = -16; dx <= 16; dx += 16) {
            if (!level.isPositionEntityTicking(centre.offset(dx, 0, 0)) || !level.isPositionEntityTicking(centre.offset(0, 0, dx))) {
                return false;
            }
        }
        return true;
    }

    private BlockPos at(int dx, int dz) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.offset(dx, 0, dz));
    }

    /**
     * Spawns a test mob. The spawn_replacement data map turns some fresh Thaumaturge cultist knights into Crimson Paladins by
     * cancelling their join, so a refused join is tried again; the knight kept is then really in the level.
     */
    private Mob spawn(EntityType<?> type, BlockPos pos) {
        for (int attempt = 0; attempt < 32; attempt++) {
            if (!(type.create(level) instanceof Mob mob)) {
                return null;
            }
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            mob.setPersistenceRequired();
            mob.setNoAi(true);  // nothing of its own picks or drops a target, so only the provoke moves it
            mob.addTag(CrimsonSelfTest.TEST_TAG);
            if (level.addFreshEntity(mob)) {
                made.add(mob);
                return mob;
            }
        }
        return null;
    }

    private static String targetOf(Mob mob) {
        return mob == null ? "missing" : String.valueOf(mob.getTarget());
    }

    private String where(Mob mob) {
        return mob == null ? "missing" : "alive " + mob.isAlive() + " at " + mob.blockPosition() + " can attack " + mob.canAttack(holder);
    }

    /** What a provoke needs from the holder and the level, and whether anything refuses the target, for a failed check. */
    private String diagnose() {
        boolean refused = paladin != null && net.neoforged.neoforge.common.CommonHooks.onLivingChangeTarget(paladin, holder,
                net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent.LivingTargetType.MOB_TARGET).isCanceled();
        List<String> others = level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(centre).inflate(20.0),
                m -> m != paladin && m != knight && m != zombie).stream()
                .map(m -> EntityType.getKey(m.getType()).getPath() + "@" + m.blockPosition().toShortString() + " target " + m.getTarget()).toList();
        return "holder alive " + holder.isAlive() + " health " + holder.getHealth() + " removed " + holder.isRemoved()
                + " creative " + holder.isCreative() + " spectator " + holder.isSpectator() + " disconnected " + holder.hasDisconnected()
                + ", difficulty " + level.getDifficulty() + ", target change refused " + refused + ", paladin frozen " + (paladin != null && paladin.isNoAi())
                + ", other mobs " + others + ", query sees paladin " + (paladin != null && holder.level().getEntitiesOfClass(Mob.class,
                        holder.getBoundingBox().inflate(16.0), m -> m == paladin).size() == 1)
                + ", entity ticking at paladin " + (paladin != null && level.isPositionEntityTicking(paladin.blockPosition()))
                + ", at holder " + level.isPositionEntityTicking(holder.blockPosition()) + ", waited " + waited + ", trace" + trace;
    }

    private void setup() {
        CrimsonSelfTest.clearLeftovers(level, centre, 32.0);
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);  // a provoke draws no one on Peaceful
        }
        boolean faction = Factions.get(CULT) != null;
        boolean entry = level.getServer().getResourceManager()
                .getResource(ResourceLocation.fromNamespaceAndPath("thaumaturgicconcilium", "fundamentum/provoke/crimson_tower_shield.json")).isPresent();
        check.check("crimson_provoke_data_loads", faction && entry, "faction " + faction + ", tower shield entry " + entry);

        paladin = spawn(TCCrimson.CRIMSON_PALADIN.get(), at(5, 0));
        EntityType<?> knightType = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath("thaumaturge", "cultist_knight")).orElse(null);
        knight = knightType == null ? null : spawn(knightType, at(-5, 0));
        zombie = spawn(EntityType.ZOMBIE, at(0, 5));
        boolean members = paladin != null && knight != null && Factions.isMember(paladin, CULT) && Factions.isMember(knight, CULT)
                && zombie != null && !Factions.isMember(zombie, CULT);
        check.check("crimson_provoke_members", members, "paladin " + (paladin != null && Factions.isMember(paladin, CULT))
                + ", thaumaturge knight " + (knight != null && Factions.isMember(knight, CULT))
                + ", zombie " + (zombie != null && Factions.isMember(zombie, CULT)));

        holder = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("thaumaturgicconcilium:provoke_test".getBytes()), "tc_provoke_test"));
        holder.setGameMode(GameType.SURVIVAL);
        holder.getAbilities().invulnerable = false;  // a target a mob may attack, as a survival player is
        holder.setInvulnerable(false);
        BlockPos stand = at(0, 0);
        holder.setPos(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
        boolean started = Provoke.start(holder, CULT, SOURCE, 16.0, LINGER);
        check.check("crimson_provoke_starts", started, "start returned " + started);
    }

    private void step() {
        if (done) {
            // -Pselftesthalt: stop the dev server once both timed Crimson tests have cleaned up after themselves
            if (!halted && CrimsonSelfTest.finished && Boolean.getBoolean("thaumaturgicconcilium.selftest.halt")) {
                halted = true;
                ThaumaturgicConcilium.LOG.info("SELFTEST timed checks over, stopping the server");
                level.getServer().halt(false);
            }
            return;
        }
        if (tick == 0 && waited < WAIT_LIMIT && !ready()) {
            waited++;  // a mob in a chunk that is not ticking entities yet is out of every search, so a provoke could not find it
            return;
        }
        tick++;
        try {
            if (tick == SETUP) {
                setup();
            }
            if (tick > SETUP && tick < DRAWN && paladin != null) {
                String state = (paladin.getTarget() == holder ? "T" : "-") + (Provoke.provokedBy(paladin) == holder ? "C" : "-")
                        + (Provoke.isProvoking(holder, CULT) ? "P" : "-");
                if (!state.equals(lastState)) {
                    trace.append(' ').append(tick).append(':').append(state);
                    lastState = state;
                }
            }
            if (tick == DRAWN) {
                boolean drawn = paladin != null && knight != null && paladin.getTarget() == holder && knight.getTarget() == holder
                        && Provoke.provokedBy(paladin) == holder && Provoke.provokedBy(knight) == holder;
                check.check("crimson_provoke_retargets_holder", drawn,
                        "paladin target " + targetOf(paladin) + ", knight target " + targetOf(knight) + "; holder at " + holder.blockPosition()
                        + ", paladin " + where(paladin) + ", knight " + where(knight)
                        + ", provoking " + Provoke.isProvoking(holder, CULT) + (drawn ? ", trace" + trace : "; " + diagnose()));
                check.check("crimson_provoke_skips_non_members", zombie != null && zombie.getTarget() == null,
                        "zombie target " + targetOf(zombie));
                Provoke.stop(holder, CULT, SOURCE);
                check.check("crimson_provoke_lingers", Provoke.isProvoking(holder, CULT) && paladin != null && paladin.getTarget() == holder,
                        "provoking " + Provoke.isProvoking(holder, CULT) + ", paladin target " + targetOf(paladin));
            }
            if (tick == RELEASED) {
                boolean released = !Provoke.isProvoking(holder, CULT) && paladin != null && paladin.getTarget() == null
                        && Provoke.provokedBy(paladin) == null && knight != null && knight.getTarget() == null;
                check.check("crimson_provoke_releases_after_linger", released, "provoking " + Provoke.isProvoking(holder, CULT)
                        + ", paladin target " + targetOf(paladin) + ", knight target " + targetOf(knight));
                finish();
            }
        } catch (Exception ex) {
            check.check("crimson_provoke_crashed", false, String.valueOf(ex));
            finish();
        }
    }

    private void finish() {
        if (holder != null) {
            Provoke.end(holder);
        }
        made.forEach(Entity::discard);
        CrimsonSelfTest.clearLeftovers(level, centre, 32.0);  // also the paladins a replaced knight spawn turned into
        forceChunks(false);
        done = true;
    }
}
