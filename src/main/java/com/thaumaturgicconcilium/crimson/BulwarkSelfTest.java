package com.thaumaturgicconcilium.crimson;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Self-test of the Crimson Bulwark's empowering cast, run in one server tick once {@link CrimsonSelfTest} has the
 * chunks around spawn loaded and cleared: Strength reaches a cult member in combat and only that (not an idle member,
 * one out of range, a mob outside the cult, a player or the Bulwark itself), lands after the wind-up, marks the glow
 * time, respects the cooldown, takes at most {@link CrimsonBulwark#EMPOWER_TARGETS} members nearest their targets,
 * keeps its cooldown through a save, and drops the glow when the Strength is removed early. Everything it makes is
 * removed in the same tick.
 */
public final class BulwarkSelfTest {
    private static final int RUN_AT = 25;  // after CrimsonSelfTest's set-up (tick 20) cleared the spot
    private static final String TEST_TAG = "thaumaturgicconcilium_selftest";

    private final ServerLevel level;
    private final CrimsonSelfTest.Check check;
    private final BlockPos origin;
    private final List<Entity> made = new ArrayList<>();
    private int tick;
    private boolean done;
    private int padY = Integer.MIN_VALUE;

    private BulwarkSelfTest(ServerLevel level, CrimsonSelfTest.Check check) {
        this.level = level;
        this.check = check;
        this.origin = level.getRespawnData().pos();
    }

    public static void start(ServerLevel level, CrimsonSelfTest.Check check) {
        BulwarkSelfTest test = new BulwarkSelfTest(level, check);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> test.step());
    }

    private void step() {
        if (done || ++tick < RUN_AT) {
            return;
        }
        done = true;
        try {
            run();
        } catch (Exception ex) {
            check.check("bulwark_selftest_crashed", false, ex.toString());
        } finally {
            made.forEach(Entity::discard);
        }
    }

    private BlockPos at(int dx, int dz) {
        if (padY != Integer.MIN_VALUE) {
            return origin.offset(dx, 0, dz).atY(padY);
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(dx, 0, dz));
    }

    private <T extends Mob> T spawn(EntityType<T> type, int dx, int dz) {
        BlockPos pos = at(dx, dz);
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        if (mob == null) {
            throw new IllegalStateException("could not create " + EntityType.getKey(type));
        }
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
        mob.setPersistenceRequired();
        mob.setNoAi(true);  // stands still while the test drives the cast by hand
        mob.addTag(TEST_TAG);
        level.addFreshEntity(mob);
        made.add(mob);
        return mob;
    }

    private static boolean strong(LivingEntity e) {
        return e.hasEffect(MobEffects.STRENGTH);
    }

    private void run() {
        int bx = 20;
        int bz = -20;
        // on level ground, so a hill between the Bulwark and a member never takes the member out of range
        padY = CrimsonSelfTest.pad(level, origin, bx - 3, bx + 7, bz - 30, bz + 15);  // clear of CrimsonSelfTest's mobs
        CrimsonBulwark bulwark = spawn(TCCrimson.CRIMSON_BULWARK.get(), bx, bz);
        Mob foe = spawn(EntityType.ZOMBIE, bx + 6, bz);
        Mob fighting = spawn(TCCrimson.CRIMSON_PALADIN.get(), bx + 3, bz);
        fighting.setTarget(foe);
        Mob idle = spawn(TCCrimson.CRIMSON_PALADIN.get(), bx - 3, bz);
        Mob outsider = spawn(EntityType.ZOMBIE, bx, bz + 3);
        outsider.setTarget(foe);
        Mob far = spawn(TCCrimson.CRIMSON_PALADIN.get(), bx, bz + 14);
        far.setTarget(foe);
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("thaumaturgicconcilium:bulwark_test".getBytes()), "tc_bulwark_test"));
        player.snapTo(bulwark.getX() + 2.0, bulwark.getY(), bulwark.getZ() + 2.0, 0.0F, 0.0F);

        check.check("bulwark_tunables", CrimsonBulwark.EMPOWER_RANGE == 12.0 && CrimsonBulwark.EMPOWER_COOLDOWN == 240
                        && CrimsonBulwark.EMPOWER_TARGETS == 3 && CrimsonBulwark.EMPOWER_AMPLIFIER == 0
                        && CrimsonBulwark.EMPOWER_DURATION == 300 && CrimsonBulwark.EMPOWER_WINDUP == 20,
                "range " + CrimsonBulwark.EMPOWER_RANGE + ", cooldown " + CrimsonBulwark.EMPOWER_COOLDOWN + ", targets "
                        + CrimsonBulwark.EMPOWER_TARGETS + ", amplifier " + CrimsonBulwark.EMPOWER_AMPLIFIER + ", duration "
                        + CrimsonBulwark.EMPOWER_DURATION + ", windup " + CrimsonBulwark.EMPOWER_WINDUP);
        check.check("bulwark_picks_only_fighting_members", bulwark.empowerTargets().equals(List.of(fighting))
                        && !bulwark.canEmpower(player) && !bulwark.canEmpower(bulwark) && !bulwark.canEmpower(outsider),
                "targets " + bulwark.empowerTargets() + ", player " + bulwark.canEmpower(player) + ", outsider " + bulwark.canEmpower(outsider));

        bulwark.setEmpowerCooldown(0);
        boolean started = bulwark.startEmpower();
        boolean castingAtStart = bulwark.isCasting();
        for (int i = 0; i < CrimsonBulwark.EMPOWER_WINDUP - 1; i++) {
            bulwark.tickEmpower(level);
        }
        boolean earlyStrength = strong(fighting);
        bulwark.tickEmpower(level);
        MobEffectInstance effect = fighting.getEffect(MobEffects.STRENGTH);
        long expectUntil = level.getGameTime() + CrimsonBulwark.EMPOWER_DURATION;
        check.check("bulwark_cast_empowers_fighting_member", started && castingAtStart && !earlyStrength && effect != null
                        && effect.getAmplifier() == CrimsonBulwark.EMPOWER_AMPLIFIER && effect.getDuration() == CrimsonBulwark.EMPOWER_DURATION
                        && !bulwark.isCasting(),
                "started " + started + ", casting " + castingAtStart + ", before wind-up " + earlyStrength + ", effect " + effect
                        + ", casting after " + bulwark.isCasting());
        check.check("bulwark_cast_spares_others", !strong(idle) && !strong(outsider) && !strong(far) && !strong(player) && !strong(bulwark)
                        && !strong(foe),
                "idle " + strong(idle) + ", outsider " + strong(outsider) + ", far " + strong(far) + ", player " + strong(player)
                        + ", bulwark " + strong(bulwark) + ", foe " + strong(foe));
        check.check("bulwark_glow_marked", fighting.getData(TCCrimson.EMPOWERED_UNTIL) == expectUntil && !idle.hasData(TCCrimson.EMPOWERED_UNTIL)
                        && !outsider.hasData(TCCrimson.EMPOWERED_UNTIL),
                "until " + fighting.getData(TCCrimson.EMPOWERED_UNTIL) + " expected " + expectUntil + ", idle marked "
                        + idle.hasData(TCCrimson.EMPOWERED_UNTIL));
        int cooldown = bulwark.empowerCooldown();
        boolean again = bulwark.startEmpower();
        bulwark.tickEmpower(level);
        check.check("bulwark_cooldown_respected", cooldown == CrimsonBulwark.EMPOWER_COOLDOWN && !again && !bulwark.isCasting()
                        && bulwark.empowerCooldown() == CrimsonBulwark.EMPOWER_COOLDOWN - 1,
                "cooldown " + cooldown + ", second cast " + again + ", after a tick " + bulwark.empowerCooldown());

        CompoundTag tag = saved(bulwark);
        CrimsonBulwark loaded = TCCrimson.CRIMSON_BULWARK.get().create(level, EntitySpawnReason.LOAD);
        if (loaded != null) {
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        }
        check.check("bulwark_cooldown_roundtrip", loaded != null && loaded.empowerCooldown() == bulwark.empowerCooldown(),
                "saved " + tag.getIntOr(CrimsonBulwark.EMPOWER_COOLDOWN_KEY, -1) + ", loaded " + (loaded == null ? "none" : loaded.empowerCooldown()));

        fighting.removeEffect(MobEffects.STRENGTH);
        check.check("bulwark_glow_clears_with_strength", !fighting.hasData(TCCrimson.EMPOWERED_UNTIL),
                "still marked " + fighting.hasData(TCCrimson.EMPOWERED_UNTIL));

        // five members fighting: only the three nearest their targets are taken
        List<Mob> crowd = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Mob m = spawn(TCCrimson.CRIMSON_PALADIN.get(), bx + 1 + i, bz - 4);
            Mob target = spawn(EntityType.ZOMBIE, bx + 1 + i, bz - 5 - i);
            m.setTarget(target);
            crowd.add(m);
        }
        fighting.setTarget(null);
        List<Mob> expected = crowd.stream().sorted(Comparator.comparingDouble(m -> m.distanceToSqr(m.getTarget())))
                .limit(CrimsonBulwark.EMPOWER_TARGETS).toList();
        List<Mob> picked = bulwark.empowerTargets();
        bulwark.setEmpowerCooldown(0);
        bulwark.startEmpower();
        for (int i = 0; i < CrimsonBulwark.EMPOWER_WINDUP; i++) {
            bulwark.tickEmpower(level);
        }
        long buffed = crowd.stream().filter(BulwarkSelfTest::strong).count();
        check.check("bulwark_cap_nearest_targets", picked.equals(expected) && buffed == CrimsonBulwark.EMPOWER_TARGETS
                        && expected.stream().allMatch(BulwarkSelfTest::strong),
                "picked " + picked.size() + " expected match " + picked.equals(expected) + ", buffed " + buffed + ", bulwark at "
                        + bulwark.blockPosition().toShortString() + ", crowd " + crowd.stream().map(m -> m.blockPosition().toShortString()
                        + " target " + (m.getTarget() == null ? "none" : m.getTarget().blockPosition().toShortString() + " alive " + m.getTarget().isAlive())
                        + " fit " + bulwark.canEmpower(m)).toList());
    }

    private CompoundTag saved(Entity e) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        e.saveWithoutId(out);
        return out.buildResult();
    }
}
