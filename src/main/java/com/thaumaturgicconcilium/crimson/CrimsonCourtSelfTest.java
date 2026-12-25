package com.thaumaturgicconcilium.crimson;

import com.mojang.authlib.GameProfile;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Self-test of the Crimson Warden, Inquisitor and King, run in one server tick once {@link CrimsonSelfTest} has the
 * chunks around spawn loaded: the Warden takes its share of a hit on a member near it while fighting and none while
 * idle; the Inquisitor's mark sets Glowing and the mark time, and a marked quarry turns the cult near it; the King
 * rises through a ritual that nothing can hurt him in, ignores harm from the cult, changes form at the health
 * thresholds, keeps his form through a save, calls only up to his cap of cultists, sweeps foes but not the cult, and
 * drops the Red Crown. Everything it makes is removed in the same tick.
 */
public final class CrimsonCourtSelfTest {
    private static final int RUN_AT = 27;  // after CrimsonSelfTest's set-up (tick 20) and the Bulwark test (tick 25)
    private static final String TEST_TAG = "thaumaturgicconcilium_selftest";

    private final ServerLevel level;
    private final CrimsonSelfTest.Check check;
    private final BlockPos origin;
    private final List<Entity> made = new ArrayList<>();
    private int tick;
    private boolean done;

    private CrimsonCourtSelfTest(ServerLevel level, CrimsonSelfTest.Check check) {
        this.level = level;
        this.check = check;
        this.origin = level.getSharedSpawnPos();
    }

    public static void start(ServerLevel level, CrimsonSelfTest.Check check) {
        CrimsonCourtSelfTest test = new CrimsonCourtSelfTest(level, check);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> test.step());
    }

    private void step() {
        if (done || ++tick < RUN_AT) {
            return;
        }
        // on a fresh world the widened spawn area loads its entities over a few ticks; wait for the farthest spots,
        // but never past tick 80 so the court still runs before the provoke test stops the server
        if (tick < 80 && !(level.isPositionEntityTicking(at(60, -60)) && level.isPositionEntityTicking(at(-34, 25)))) {
            return;
        }
        done = true;
        try {
            warden();
            inquisitor();
            offering();
            king();
        } catch (Exception ex) {
            check.check("crimson_court_selftest_crashed", false, ex.toString());
        } finally {
            made.forEach(Entity::discard);
            for (Mob m : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(at(28, 28)).inflate(16.0),
                    m -> m.getTags().contains(CrimsonKing.SUMMON_TAG))) {
                m.discard();
            }
        }
    }

    private BlockPos at(int dx, int dz) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(dx, 0, dz));
    }

    private <T extends Mob> T spawn(EntityType<T> type, int dx, int dz) {
        BlockPos pos = at(dx, dz);
        T mob = type.create(level);
        if (mob == null) {
            throw new IllegalStateException("could not create " + EntityType.getKey(type));
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, null);
        mob.setPersistenceRequired();
        mob.setNoAi(true);
        mob.addTag(TEST_TAG);
        level.addFreshEntity(mob);
        made.add(mob);
        return mob;
    }

    private void warden() {
        int x = -28;
        int z = 28;
        CrimsonWarden warden = spawn(TCCrimson.CRIMSON_WARDEN.get(), x, z);
        Mob foe = spawn(EntityType.ZOMBIE, x + 6, z);
        Mob member = spawn(TCCrimson.CRIMSON_PALADIN.get(), x + 3, z);
        Mob far = spawn(TCCrimson.CRIMSON_PALADIN.get(), x + 12, z);
        check.check("warden_tunables", CrimsonWarden.REDIRECT_SHARE == 0.75 && CrimsonWarden.REDIRECT_RADIUS == 10.0
                        && warden.redirectShare() == 0.75,
                "share " + warden.redirectShare() + ", radius " + warden.redirectRadius());

        // idle: no target, so no share is taken
        float before = member.getHealth();
        member.hurt(level.damageSources().magic(), 8.0F);
        boolean idleFull = Math.abs(before - member.getHealth() - 8.0F) < 0.01F && warden.redirected == 0;

        warden.setTarget(foe);
        member.invulnerableTime = 0;
        float memberBefore = member.getHealth();
        float wardenBefore = warden.getHealth();
        member.hurt(level.damageSources().magic(), 8.0F);
        float memberLost = memberBefore - member.getHealth();
        float wardenLost = wardenBefore - warden.getHealth();
        float farBefore = far.getHealth();
        far.hurt(level.damageSources().magic(), 4.0F);
        boolean farFull = Math.abs(farBefore - far.getHealth() - 4.0F) < 0.01F;
        check.check("warden_takes_share", idleFull && Math.abs(memberLost - 2.0F) < 0.01F && Math.abs(wardenLost - 6.0F) < 0.01F
                        && warden.redirected == 1 && farFull && !warden.protects(warden) && !warden.protects(foe),
                "idle full " + idleFull + ", member lost " + memberLost + ", warden lost " + wardenLost + ", far full " + farFull
                        + ", redirected " + warden.redirected);

        // the Hierarch: a smaller share, keeps its distance, a bolt at whoever hurt a ward
        CrimsonHierarch hierarch = spawn(TCCrimson.CRIMSON_HIERARCH.get(), x - 3, z + 3);
        // in open air, level with each other, so hills or trees between two heightmap spots on a normal world
        // cannot block the sight line the bolt needs
        hierarch.moveTo(hierarch.getX(), foe.getY() + 40.0, hierarch.getZ(), 0.0F, 0.0F);
        foe.moveTo(hierarch.getX() + 6.0, hierarch.getY(), hierarch.getZ(), 0.0F, 0.0F);
        hierarch.noteWardAttacker(foe);
        net.minecraft.world.entity.LivingEntity aim = hierarch.boltTarget(level);
        int boltsBefore = hierarch.bolts;
        if (aim != null) {
            hierarch.bolt(level, aim);
        }
        check.check("hierarch_caster", hierarch.redirectShare() == CrimsonHierarch.REDIRECT_SHARE && aim == foe
                        && hierarch.bolts == boltsBefore + 1 && !hierarch.meleeMode() && TCCrimson.isCultMember(hierarch)
                        && hierarch.getName().getString().equals(net.minecraft.network.chat.Component.translatable(
                                "entity.thaumaturgicconcilium.crimson_hierarch").getString()),
                "share " + hierarch.redirectShare() + ", aim " + aim + ", bolts " + hierarch.bolts + ", name " + hierarch.getName().getString());
        hierarch.discard();

        // a Warden rolled at spawn becomes a Hierarch on its first tick, in its place, keeping its tags; the roll survives a save
        CrimsonWarden rolled = spawn(TCCrimson.CRIMSON_WARDEN.get(), x - 6, z - 3);
        rolled.markAscend();
        rolled.addTag("tc_selftest_mark");
        CrimsonWarden reloaded = TCCrimson.CRIMSON_WARDEN.get().create(level);
        boolean kept = false;
        if (reloaded != null) {
            net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
            rolled.saveWithoutId(saved);
            reloaded.load(saved);
            kept = reloaded.ascending();
            reloaded.discard();
        }
        net.minecraft.world.phys.Vec3 at = rolled.position();
        rolled.tick();
        java.util.List<CrimsonHierarch> made = level.getEntitiesOfClass(CrimsonHierarch.class, rolled.getBoundingBox().inflate(0.5),
                h -> h.getTags().contains("tc_selftest_mark"));
        boolean replaced = rolled.isRemoved() && made.size() == 1 && made.get(0).position().distanceTo(at) < 0.01;
        check.check("warden_becomes_hierarch", kept && replaced && CrimsonWarden.RARE_CHANCE == 0.1,
                "kept " + kept + ", warden removed " + rolled.isRemoved() + ", hierarchs " + made.size()
                        + ", all hierarchs " + level.getEntities(TCCrimson.CRIMSON_HIERARCH.get(), e -> true).stream()
                                .map(e -> e.blockPosition() + " " + e.getTags()).toList()
                        + ", warden at " + rolled.blockPosition() + " entity ticking " + level.isPositionEntityTicking(rolled.blockPosition()));
        made.forEach(Mob::discard);
    }

    private void inquisitor() {
        int x = -28;
        int z = -28;
        CrimsonInquisitor inq = spawn(TCCrimson.CRIMSON_INQUISITOR.get(), x, z);
        Mob quarry = spawn(EntityType.ZOMBIE, x + 4, z);
        Mob other = spawn(EntityType.ZOMBIE, x - 4, z);
        Mob member = spawn(TCCrimson.CRIMSON_PALADIN.get(), x + 2, z + 2);
        Mob outsider = spawn(EntityType.SKELETON, x - 2, z + 2);
        member.setTarget(other);
        outsider.setTarget(other);
        boolean blade = inq.getMainHandItem().is(TCCrimson.CRIMSON_CULT_BLADE.get());

        inq.setTarget(quarry);
        int unmarked = inq.rally(level);
        inq.mark(level, quarry);
        boolean marked = CrimsonInquisitor.isMarked(quarry) && quarry.hasEffect(MobEffects.GLOWING)
                && quarry.getData(TCCrimson.INQUISITOR_MARK_UNTIL) == level.getGameTime() + CrimsonInquisitor.MARK_DURATION;
        int turned = inq.rally(level);
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("thaumaturgicconcilium:inquisitor_test".getBytes()),
                "tc_inquisitor_test"));
        int warp = CrimsonInquisitor.warp(player);
        check.check("inquisitor_marks_and_rallies", blade && unmarked == 0 && marked && turned == 1 && member.getTarget() == quarry
                        && outsider.getTarget() == other && warp >= 0,
                "blade " + blade + ", unmarked rally " + unmarked + ", marked " + marked + ", turned " + turned + ", member target "
                        + member.getTarget() + ", outsider target " + outsider.getTarget() + ", warp " + warp);
    }

    /**
     * The offering calls the King only inside a cult ritual site. The site start is put in the chunk the way world
     * generation records one (a placed structure records none), then the real item use is run by a survival player.
     */
    private void offering() {
        BlockPos pos = at(60, -60);
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumaturge", "eldritch_obelisk"));
        ResourceKey<com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSite> siteKey = ResourceKey.create(
                com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSite.REGISTRY_KEY,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumaturge", "cult_ritual"));
        var site = com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSite.lookup(level.registryAccess(), siteKey);
        if (structure == null || site.isEmpty()) {
            check.check("offering_calls_king", false, "structure " + structure + ", site " + site);
            return;
        }
        var templates = level.getStructureManager();
        net.minecraft.core.Vec3i size = templates.getOrCreate(site.get().template()).getSize();
        BlockPos corner = pos.offset(-size.getX() / 2, 0, -size.getZ() / 2);
        var piece = new com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSitePiece(templates, site.get().template(), corner,
                net.minecraft.world.level.block.Rotation.NONE, siteKey);
        int hx = pos.getX() >> 4;
        int hz = pos.getZ() >> 4;
        var start = new net.minecraft.world.level.levelgen.structure.StructureStart(structure, new net.minecraft.world.level.ChunkPos(hx, hz), 0,
                new net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer(List.of(piece)));
        var box = piece.getBoundingBox();
        List<CrimsonKing> kings = new ArrayList<>();
        try {
            level.getChunk(hx, hz).setStartForStructure(structure, start);
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                    level.getChunk(cx, cz).addReferenceForStructure(structure, start.getChunkPos().toLong());
                }
            }
            boolean atSite = CrimsonOfferingItem.atRitualSite(level, pos);
            boolean offSite = !CrimsonOfferingItem.atRitualSite(level, pos.offset(size.getX() + 8, 0, 0));
            FakePlayer player = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("thaumaturgicconcilium:offering_test".getBytes()),
                    "tc_offering_test"));
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(TCCrimson.CRIMSON_OFFERING.get(), 2);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
            stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
            kings.addAll(level.getEntitiesOfClass(CrimsonKing.class, new net.minecraft.world.phys.AABB(pos).inflate(4.0), CrimsonKing::isAlive));
            int afterFirst = stack.getCount();
            stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
            int calledAgain = level.getEntitiesOfClass(CrimsonKing.class, new net.minecraft.world.phys.AABB(pos).inflate(4.0), CrimsonKing::isAlive).size();
            boolean robed = kings.size() == 1 && kings.get(0).form() == CrimsonKing.ROBED && kings.get(0).isImmobile();
            check.check("offering_calls_king", atSite && offSite && robed && afterFirst == 1 && calledAgain == 1 && stack.getCount() == 1,
                    "at site " + atSite + ", off site refused " + offSite + ", kings " + kings.size() + ", robed in ritual " + robed
                            + ", offerings 2 -> " + afterFirst + " -> " + stack.getCount() + ", kings after second use " + calledAgain
                            + ", all kings " + level.getEntities(TCCrimson.CRIMSON_KING.get(), e -> true).stream().map(e -> e.blockPosition().toShortString()).toList()
                            + ", site at " + pos + " entity ticking " + level.isPositionEntityTicking(pos));
        } finally {
            kings.forEach(Entity::discard);
            level.getChunk(hx, hz).setStartForStructure(structure, net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START);
        }
    }

    private void king() {
        int x = 28;
        int z = 28;
        BlockPos pos = at(x, z);
        CrimsonKing king = CrimsonOfferingItem.call(level, pos);
        if (king == null) {
            check.check("king_ritual", false, "no king");
            return;
        }
        made.add(king);
        king.addTag(TEST_TAG);
        boolean site = CrimsonOfferingItem.atRitualSite(level, pos);
        boolean near = CrimsonOfferingItem.kingNear(level, pos);
        float max = king.getMaxHealth();
        boolean ritual = king.ritualTicks() == CrimsonKing.RITUAL_TICKS && king.isImmobile();
        boolean ritualSafe = !king.hurt(level.damageSources().magic(), 50.0F) && king.getHealth() == max;
        check.check("king_ritual", ritual && ritualSafe && near && !site && king.form() == CrimsonKing.ROBED,
                "ritual " + king.ritualTicks() + ", safe " + ritualSafe + ", king near " + near + ", spawn is a site " + site);

        king.endRitual();
        Mob cultist = spawn(TCCrimson.CRIMSON_PALADIN.get(), x + 3, z);
        boolean cultHarmless = !king.hurt(level.damageSources().mobAttack(cultist), 20.0F) && king.getHealth() == max
                && !king.canAttack(cultist) && king.isAlliedTo(cultist);
        king.setHealth(max * 0.6F);
        king.invulnerableTime = 0;
        king.hurt(level.damageSources().magic(), 1.0F);
        int second = king.form();
        king.setHealth(max * 0.3F);
        king.invulnerableTime = 0;
        king.hurt(level.damageSources().magic(), 1.0F);
        int third = king.form();
        king.setHealth(max);
        king.invulnerableTime = 0;
        king.hurt(level.damageSources().magic(), 1.0F);
        boolean stays = king.form() == CrimsonKing.ENRAGED;
        check.check("king_forms", cultHarmless && second == CrimsonKing.ELDRITCH && third == CrimsonKing.ENRAGED && stays,
                "cult harmless " + cultHarmless + ", second " + second + ", third " + third + ", stays enraged " + stays);

        CompoundTag tag = new CompoundTag();
        king.saveWithoutId(tag);
        CrimsonKing loaded = TCCrimson.CRIMSON_KING.get().create(level);
        boolean saved = loaded != null;
        if (loaded != null) {
            loaded.load(tag);
            saved = loaded.form() == CrimsonKing.ENRAGED && loaded.ritualTicks() == 0;
            loaded.discard();
        }
        check.check("king_form_saved", saved, "loaded form " + (loaded == null ? "none" : loaded.form()));

        Mob foe = spawn(EntityType.ZOMBIE, x - 2, z);
        // Shut in stone on every side, high above the test ground: nobody comes, and the call is not counted.
        Vec3 stood = king.position();
        king.moveTo(stood.x, stood.y + 40.0, stood.z, 0.0F, 0.0F);
        List<BlockPos> walls = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(king.blockPosition().offset(-4, 0, -4), king.blockPosition().offset(4, 3, 4))) {
            if (level.getBlockState(p).isAir()) {
                walls.add(p.immutable());
                level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
        }
        int walled = king.summon(level, foe);
        walls.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
        king.moveTo(stood.x, stood.y, stood.z, 0.0F, 0.0F);
        check.check("king_summons_need_room", !walls.isEmpty() && walled == 0, walls.size() + " blocks around him, " + walled + " came");
        int first = king.summon(level, foe);
        int again = king.summon(level, foe);
        int own = king.ownSummons(level);
        check.check("king_summons_capped", first == CrimsonKing.SUMMONS_PER_CALL && first + again <= CrimsonKing.MAX_SUMMONS
                        && own == first + again,
                "first " + first + ", again " + again + ", alive " + own);
        // Lured far off or dead makes no difference to the count: each batch is removed before the next call.
        int total = first + again;
        for (int i = 0; i < 40; i++) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, king.getBoundingBox().inflate(32.0),
                    m -> m.getTags().contains(CrimsonKing.SUMMON_TAG))) {
                m.discard();
            }
            total += king.summon(level, foe);
        }
        check.check("king_summons_end", total == CrimsonKing.TOTAL_SUMMONS, total + " called in all");

        // level with the King, as on the flat test world, so a slope cannot put the foe out of the sweep's reach
        foe.moveTo(king.getX() - 2.0, king.getY(), king.getZ(), 0.0F, 0.0F);
        cultist.moveTo(king.getX() + 3.0, king.getY(), king.getZ(), 0.0F, 0.0F);
        float foeBefore = foe.getHealth();
        float cultBefore = cultist.getHealth();
        int hit = king.sweep(level);
        check.check("king_sweeps_foes_only", hit >= 1 && foe.getHealth() < foeBefore && cultist.getHealth() == cultBefore,
                "hit " + hit + ", foe " + foeBefore + " -> " + foe.getHealth() + ", cultist " + cultBefore + " -> " + cultist.getHealth());

        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, ThaumaturgicConcilium.id("entities/crimson_king"));
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        var crown = TCCrimson.RED_CROWN.get();
        boolean drops = false;
        if (table != LootTable.EMPTY) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, king)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, king.position())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().magic())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
            for (var stack : table.getRandomItems(params)) {
                drops |= stack.is(crown);
            }
        }
        check.check("king_drops_red_crown", drops, "table " + (table == LootTable.EMPTY ? "missing" : "found"));
    }
}
