package com.thaumaturgicconcilium.crimson;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The cult expansion's part of the dev-server self test (com.thaumaturgicconcilium.SelfTest): each new mob spawns and
 * ticks, the Crimson Archer looses an arrow from its bow and draws the bow before it shoots, the Standard-Bearer's aura applies and drops when the banner
 * goes down, the Ritualist wards a cultist, a Hexer's curse is cancelled by a hit, and each saves and loads its state.
 * The Summoner and the Shade are registered with their eggs and health, the Summoner never melees, a Shade never
 * harms a cult member beside it, and a Shade leaves when its timer runs out. A Summoner's finished chant calls three
 * shades, a hit breaks the chant, it never has more than three out, and its shades fade when it dies.
 * It runs over about 130 ticks in the force-loaded chunks around the world spawn and removes everything after.
 */
public final class CrimsonSelfTest {
    public interface Check {
        void check(String name, boolean ok, String detail);
    }

    private final ServerLevel level;
    private final Check check;
    private final BlockPos origin;
    private final List<Entity> made = new ArrayList<>();
    private static final int SETUP = 20;
    /** Entity tag on everything the Crimson self tests place, so a run that was stopped early leaves nothing in their way. */
    static final String TEST_TAG = "thaumaturgicconcilium_selftest";
    /** Set once this test has removed its entities (the provoke test waits for it before it may stop the server). */
    static volatile boolean finished;
    private int tick;
    private boolean done;
    private Mob bearer;
    private Mob bannered;
    private Mob ritualist;
    private Mob warded;
    private CrimsonHexer hexer;
    private CrimsonShade shade;
    private Mob shadePaladin;
    private CrimsonShade fading;
    private List<CrimsonShade> called = List.of();
    private CrimsonSummoner chanter;
    private CrimsonArcher drawer;
    private int drawnTicks;
    private ArmorStand drawTarget;
    private BlockPos drawerHome;
    private ArmorStand chantMarkKeep;
    private final List<Mob> fresh = new ArrayList<>();

    private CrimsonSelfTest(ServerLevel level, Check check) {
        this.level = level;
        this.check = check;
        this.origin = level.getSharedSpawnPos();
    }

    public static void start(ServerLevel level, Check check) {
        CrimsonSelfTest test = new CrimsonSelfTest(level, check);
        test.forceChunks(true);  // the mobs go in once the chunks tick (step, tick 20)
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> test.step());
    }

    private void forceChunks(boolean force) {
        int cx = origin.getX() >> 4;
        int cz = origin.getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setChunkForced(cx + dx, cz + dz, force);
            }
        }
    }

    private BlockPos at(int dx, int dz) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(dx, 0, dz));
    }

    /**
     * Lays a level stone floor with three blocks of air above it over the given square around {@code around}, at the
     * height of the highest ground there, and returns the height a mob stands at on it. Self tests that measure distance
     * or sight use it so hills, trees and water in a new world never change the result.
     */
    static int pad(ServerLevel level, BlockPos around, int x0, int x1, int z0, int z1) {
        int y = Integer.MIN_VALUE;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                y = Math.max(y, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around.offset(dx, 0, dz)).getY());
            }
        }
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                BlockPos floor = new BlockPos(around.getX() + dx, y - 1, around.getZ() + dz);
                level.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
                for (int dy = 1; dy <= 3; dy++) {
                    level.setBlock(floor.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        return y;
    }

    private <T extends Mob> T spawn(EntityType<T> type, BlockPos pos) {
        T mob = type.create(level);
        if (mob == null) {
            throw new IllegalStateException("could not create " + EntityType.getKey(type));
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, null);
        mob.setPersistenceRequired();
        mob.addTag(TEST_TAG);
        level.addFreshEntity(mob);
        made.add(mob);
        return mob;
    }

    /** The mobs carrying a ward this Ritualist cast, with where they stand. */
    private String wardedBy(Mob caster) {
        java.util.UUID id = caster.getUUID();
        return level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, caster.getBoundingBox().inflate(64.0),
                e -> e.getPersistentData().hasUUID(CrimsonRitualist.WARD_BY_KEY) && id.equals(e.getPersistentData().getUUID(CrimsonRitualist.WARD_BY_KEY)))
                .stream().map(e -> EntityType.getKey(e.getType()).getPath() + "@" + e.blockPosition().toShortString()
                        + " ward " + e.hasEffect(TCCrimson.CRIMSON_WARD) + " abs " + e.getAbsorptionAmount()).toList().toString();
    }

    private ArmorStand stand(BlockPos pos) {
        ArmorStand stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        stand.addTag(TEST_TAG);
        level.addFreshEntity(stand);
        made.add(stand);
        return stand;
    }

    /**
     * Clears a test spot: what an earlier run that stopped before its clean-up left there, and any mob of the world
     * (a wandering Thaumaturge, say) that the cultists under test would turn on or ward around instead.
     */
    static void clearLeftovers(ServerLevel level, BlockPos around, double radius) {
        level.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(around).inflate(radius),
                e -> e.getTags().contains(TEST_TAG) || e instanceof Mob).forEach(Entity::discard);
    }

    private void setup() {
        clearLeftovers(level, origin, 64.0);
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);  // Peaceful removes monsters at once
        }
        // spawn and tick: the four new mobs side by side
        fresh.add(spawn(TCCrimson.CRIMSON_STANDARD_BEARER.get(), at(-3, -6)));
        fresh.add(spawn(TCCrimson.CRIMSON_HOUND.get(), at(-1, -6)));
        fresh.add(spawn(TCCrimson.CRIMSON_RITUALIST.get(), at(1, -6)));
        fresh.add(spawn(TCCrimson.CRIMSON_HEXER.get(), at(3, -6)));
        fresh.add(spawn(TCCrimson.CRIMSON_SUMMONER.get(), at(5, -6)));
        fresh.add(spawn(TCCrimson.CRIMSON_SHADE.get(), at(7, -6).above()));
        fresh.forEach(m -> m.setNoAi(true));

        summonerAndShade();

        // the Crimson Archer's arrow, from its bow
        CrimsonArcher archer = spawn(TCCrimson.CRIMSON_ARCHER.get(), at(16, 0));
        archer.setNoAi(true);
        ArmorStand mark = stand(at(22, 0));
        boolean bow = archer.getMainHandItem().getItem() instanceof BowItem;
        archer.kiteAttack(level, mark);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, archer.getBoundingBox().inflate(4.0),
                a -> a.getOwner() == archer);
        boolean fromBow = !arrows.isEmpty() && arrows.get(0).getWeaponItem() != null
                && arrows.get(0).getWeaponItem().getItem() instanceof BowItem;
        check.check("crimson_archer_bow_arrow", bow && arrows.size() == 1 && fromBow,
                "holds " + archer.getMainHandItem() + ", arrows " + arrows.size() + (arrows.isEmpty() ? "" : ", weapon " + arrows.get(0).getWeaponItem()));
        // a second archer with its behaviour on draws the bow (item in use, synced to clients) before it shoots
        // on a level, open lane so a hill or tree in a new world never blocks its sight of the stand
        int laneY = pad(level, origin, 15, 23, 7, 9);
        drawerHome = new BlockPos(origin.getX() + 16, laneY, origin.getZ() + 8);
        drawer = spawn(TCCrimson.CRIMSON_ARCHER.get(), drawerHome);
        drawTarget = stand(new BlockPos(origin.getX() + 22, laneY, origin.getZ() + 8));
        drawer.setTarget(drawTarget);

        // the Hexer's curse, cancelled by a hit
        hexer = spawn(TCCrimson.CRIMSON_HEXER.get(), at(-16, 0));
        ArmorStand victim = stand(at(-12, 0));
        hexer.setTarget(victim);
        hexer.kiteAttack(level, victim);
        boolean casting = hexer.isCasting();
        hexer.hurt(level.damageSources().generic(), 1.0F);
        int cancelled = saved(hexer).getInt(CrimsonHexer.CANCELLED_KEY);
        check.check("crimson_hexer_cast_cancels", casting && !hexer.isCasting() && cancelled == 1,
                "casting before hit " + casting + ", after " + hexer.isCasting() + ", cancelled " + cancelled);

        // the Standard-Bearer's aura on a Paladin
        bearer = spawn(TCCrimson.CRIMSON_STANDARD_BEARER.get(), at(0, 16));
        bannered = spawn(TCCrimson.CRIMSON_PALADIN.get(), at(3, 16));
        bearer.setNoAi(false);
        bannered.setNoAi(true);

        // the Ritualist's ward on a Paladin nearer the enemy
        ritualist = spawn(TCCrimson.CRIMSON_RITUALIST.get(), at(-16, 16));
        warded = spawn(TCCrimson.CRIMSON_PALADIN.get(), at(-12, 16));
        warded.setNoAi(true);
        ritualist.setTarget(stand(at(-9, 16)));
    }

    /** The Summoner and the Shade: ids, eggs, health, no melee, no friendly fire, and the Shade's timer. */
    private void summonerAndShade() {
        String summonerId = EntityType.getKey(TCCrimson.CRIMSON_SUMMONER.get()).toString();
        String shadeId = EntityType.getKey(TCCrimson.CRIMSON_SHADE.get()).toString();
        String summonerEgg = BuiltInRegistries.ITEM.getKey(TCCrimson.CRIMSON_SUMMONER_SPAWN_EGG.get()).toString();
        String shadeEgg = BuiltInRegistries.ITEM.getKey(TCCrimson.CRIMSON_SHADE_SPAWN_EGG.get()).toString();
        check.check("crimson_summoner_shade_registered", summonerId.equals("thaumaturgicconcilium:crimson_summoner")
                        && shadeId.equals("thaumaturgicconcilium:crimson_shade")
                        && summonerEgg.equals("thaumaturgicconcilium:crimson_summoner_spawn_egg")
                        && shadeEgg.equals("thaumaturgicconcilium:crimson_shade_spawn_egg"),
                summonerId + ", " + shadeId + ", " + summonerEgg + ", " + shadeEgg);
        CrimsonSummoner summoner = spawn(TCCrimson.CRIMSON_SUMMONER.get(), at(-6, -16));
        summoner.setNoAi(true);
        check.check("crimson_summoner_attributes", summoner.getMaxHealth() == 24.0F && !summoner.meleeMode()
                        && TCCrimson.isCultMember(summoner),
                "max health " + summoner.getMaxHealth() + ", melee " + summoner.meleeMode() + ", cult " + TCCrimson.isCultMember(summoner));

        shade = spawn(TCCrimson.CRIMSON_SHADE.get(), at(0, -16).above());
        shadePaladin = spawn(TCCrimson.CRIMSON_PALADIN.get(), at(1, -16));
        shadePaladin.setNoAi(true);
        var villager = EntityType.VILLAGER.create(level);
        boolean attacksOthers = villager != null && shade.canAttack(villager);
        boolean attacksCult = shade.canAttack(shadePaladin);
        shade.setTarget(shadePaladin);
        boolean targetsCult = shade.getTarget() != null;
        boolean hurtCult = shade.doHurtTarget(shadePaladin);
        check.check("crimson_shade_attributes", shade.getMaxHealth() == 8.0F && shade.isNoGravity()
                        && shade.getLife() == CrimsonShade.DEFAULT_LIFE,
                "max health " + shade.getMaxHealth() + ", no gravity " + shade.isNoGravity() + ", life " + shade.getLife());
        check.check("crimson_shade_no_friendly_fire", attacksOthers && !attacksCult && !targetsCult && !hurtCult,
                "attacks villager " + attacksOthers + ", attacks paladin " + attacksCult + ", targets paladin " + targetsCult
                        + ", hit paladin " + hurtCult);

        fading = spawn(TCCrimson.CRIMSON_SHADE.get(), at(6, -16).above());
        fading.setLife(20);

        // option B, the interruptible chant: three shades at most, aimed at the target, and they fade when the caller dies
        CrimsonSummoner caller = spawn(TCCrimson.CRIMSON_SUMMONER.get(), at(-6, -24));
        caller.setNoAi(true);
        ArmorStand callMark = stand(at(-6, -34));
        int calls = 0;
        for (int i = 0; i < CrimsonSummoner.MAX_SHADES + 2; i++) {
            calls += caller.summonShade(level, callMark, i) ? 1 : 0;
        }
        called = caller.ownedShades(level);
        made.addAll(called);
        boolean lives = called.stream().allMatch(s -> s.getLife() == CrimsonSummoner.SHADE_LIFE && s.isOwnedBy(caller));
        check.check("crimson_summoner_calls_capped", calls == CrimsonSummoner.MAX_SHADES && called.size() == CrimsonSummoner.MAX_SHADES && lives,
                "calls " + calls + ", owned " + called.size() + ", lives and owner right " + lives);
        caller.die(level.damageSources().generic());
        boolean fadeOnDeath = called.stream().allMatch(s -> s.getLife() <= CrimsonShade.FADE_TICKS && s.getOwnerId() == null);
        check.check("crimson_summoner_death_fades_shades", fadeOnDeath,
                "lives " + called.stream().map(CrimsonShade::getLife).toList());

        CrimsonSummoner breaker = spawn(TCCrimson.CRIMSON_SUMMONER.get(), at(0, -24));
        ArmorStand breakMark = stand(at(0, -34));
        breaker.setTarget(breakMark);
        breaker.startChant(breakMark);
        boolean wasCasting = breaker.isCasting() && breaker.chantLeft() == CrimsonSummoner.CHANT;
        breaker.hurt(level.damageSources().generic(), 1.0F);
        check.check("crimson_summoner_hit_breaks_chant", wasCasting && !breaker.isCasting() && breaker.chantLeft() == 0
                        && breaker.cancelled == 1 && breaker.calls == 0,
                "was casting " + wasCasting + ", casting " + breaker.isCasting() + ", cancelled " + breaker.cancelled + ", calls " + breaker.calls);
        breaker.discard();

        chanter = spawn(TCCrimson.CRIMSON_SUMMONER.get(), at(6, -24));
        ArmorStand chantMark = stand(at(6, -34));
        chanter.setTarget(chantMark);
        chanter.setCooldown(100000);
        chantMarkKeep = chantMark;
    }

    private CompoundTag saved(Entity e) {
        return e.saveWithoutId(new CompoundTag());
    }

    private void step() {
        if (done) {
            return;
        }
        tick++;
        if (tick == SETUP) {
            setup();
        }
        if (bearer != null && bannered != null && tick < SETUP + 60) {
            // the Standard-Bearer needs its behaviour for the aura, so it may wander or drop into a hole on a normal world;
            // the Paladin it should reach is kept beside it
            bannered.moveTo(bearer.getX() + 3.0, bearer.getY(), bearer.getZ(), 0.0F, 0.0F);
        }
        if (drawer != null && drawerHome != null && tick < SETUP + 60) {
            // the archer strafes and backs off while it shoots, which can take it off the lane and out of sight of the
            // stand on a hilly world; it is kept on its spot (facing kept) so only the draw and the shot are measured
            drawer.moveTo(drawerHome.getX() + 0.5, drawerHome.getY(), drawerHome.getZ() + 0.5, drawer.getYRot(), drawer.getXRot());
            drawer.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        }
        if (drawer != null && tick < SETUP + 60 && drawer.isUsingItem() && drawer.getUseItem().getItem() instanceof BowItem) {
            drawnTicks = Math.max(drawnTicks, drawer.getTicksUsingItem());
        }
        if (tick == SETUP + 60) {
            int shot = level.getEntitiesOfClass(AbstractArrow.class, drawer.getBoundingBox().inflate(32.0), a -> a.getOwner() == drawer).size();
            // an arrow that hits the stand is used up and breaks it, so a broken stand also counts as a shot
            boolean hit = drawTarget != null && !drawTarget.isAlive();
            check.check("crimson_archer_draws_bow", drawnTicks >= CrimsonArcher.DRAW_TICKS - 2 && (shot >= 1 || hit),
                    "longest draw " + drawnTicks + " ticks, arrows in flight " + shot + ", target hit " + hit + ", holds " + drawer.getMainHandItem()
                            + ", archer at " + drawer.blockPosition() + " target " + drawer.getTarget() + " sees it "
                            + (drawTarget != null && drawer.getSensing().hasLineOfSight(drawTarget)));
            for (Mob m : fresh) {
                check.check("crimson_spawns_ticks " + EntityType.getKey(m.getType()).getPath(), m.isAlive() && !m.isRemoved() && m.tickCount >= 50,
                        "alive " + m.isAlive() + ", ticks " + m.tickCount + ", at " + m.blockPosition());
            }
            check.check("crimson_banner_aura_applies", bannered.hasEffect(TCCrimson.CRIMSON_BANNER),
                    "paladin effects " + bannered.getActiveEffects() + ", bearer at " + bearer.blockPosition() + " paladin at "
                            + bannered.blockPosition() + " distance " + Math.sqrt(bearer.distanceToSqr(bannered)) + ", bearer no ai " + bearer.isNoAi()
                            + " alive " + bearer.isAlive() + " banner down " + ((CrimsonStandardBearer) bearer).isBannerDown());
            check.check("crimson_ritualist_ward_applies", warded.hasEffect(TCCrimson.CRIMSON_WARD) && warded.getAbsorptionAmount() >= 8.0F,
                    "absorption " + warded.getAbsorptionAmount() + ", ritualist target " + ritualist.getTarget()
                            + ", wards cast " + saved(ritualist).getInt(CrimsonRitualist.WARDS_KEY)
                            + ", ritualist " + ritualist.isAlive() + " at " + ritualist.blockPosition() + " ticks " + ritualist.tickCount
                            + ", paladin " + warded.isAlive() + " at " + warded.blockPosition()
                            + ", member " + TCCrimson.isCultMember(warded) + ", warded " + wardedBy(ritualist));
            check.check("crimson_shade_spares_cult", shade.isAlive() && shadePaladin.getHealth() == shadePaladin.getMaxHealth()
                            && (shade.getTarget() == null || !TCCrimson.isCultMember(shade.getTarget())),
                    "shade alive " + shade.isAlive() + ", paladin health " + shadePaladin.getHealth() + ", shade target " + shade.getTarget());
            check.check("crimson_shade_fades", fading.isRemoved(), "removed " + fading.isRemoved() + ", life " + fading.getLife());
            ((CrimsonStandardBearer) bearer).selfTestKnockDown();
            // entities are ticking by now, so a short chant has time to finish before the next check
            chanter.startChant(chantMarkKeep, 30);
        }
        if (tick == SETUP + 110) {
            check.check("crimson_summoner_shades_gone", called.stream().allMatch(Entity::isRemoved),
                    "removed " + called.stream().map(Entity::isRemoved).toList());
            List<CrimsonShade> chanted = chanter.ownedShades(level);
            made.addAll(chanted);
            check.check("crimson_summoner_chant_calls_three", chanter.calls == 1 && !chanter.isCasting()
                            && chanted.size() == CrimsonSummoner.SHADES_PER_CALL
                            && chanted.stream().allMatch(s -> s.getLife() <= CrimsonSummoner.SHADE_LIFE && s.isOwnedBy(chanter)),
                    "calls " + chanter.calls + ", casting " + chanter.isCasting() + ", owned " + chanted.size()
                            + ", lives " + chanted.stream().map(CrimsonShade::getLife).toList());
            check.check("crimson_banner_aura_drops", ((CrimsonStandardBearer) bearer).isBannerDown() && !bannered.hasEffect(TCCrimson.CRIMSON_BANNER),
                    "banner down " + ((CrimsonStandardBearer) bearer).isBannerDown() + ", paladin effects " + bannered.getActiveEffects());
            roundTrip("crimson_bearer_roundtrip", bearer, t -> t.getInt(CrimsonStandardBearer.BANNER_DOWN_KEY), TCCrimson.CRIMSON_STANDARD_BEARER.get());
            roundTrip("crimson_ritualist_roundtrip", ritualist, t -> t.getInt(CrimsonRitualist.WARDS_KEY), TCCrimson.CRIMSON_RITUALIST.get());
            roundTrip("crimson_hexer_roundtrip", hexer, t -> t.getInt(CrimsonHexer.CANCELLED_KEY), TCCrimson.CRIMSON_HEXER.get());
            made.forEach(Entity::discard);
            level.getEntitiesOfClass(AbstractArrow.class, new net.minecraft.world.phys.AABB(origin).inflate(48.0)).forEach(Entity::discard);
            forceChunks(false);
            done = true;
            finished = true;
            check.check("crimson_selftest_done", true, made.size() + " test entities removed");
        }
    }

    private <T extends Mob> void roundTrip(String name, Mob mob, Function<CompoundTag, Integer> key, EntityType<T> type) {
        CompoundTag tag = saved(mob);
        T loaded = type.create(level);
        if (loaded == null) {
            check.check(name, false, "could not create");
            return;
        }
        loaded.load(tag);
        int before = key.apply(tag);
        int after = key.apply(saved(loaded));
        check.check(name, before == after && before > 0, "saved " + before + ", loaded " + after);
    }
}
