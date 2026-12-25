package com.thaumaturgicconcilium;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.thaumaturgicconcilium.spell.entity.ConcentratedWarpChargeEntity;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.mojang.authlib.GameProfile;
import com.thaumaturgicconcilium.compat.gadomancy.SinAuras;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import com.thaumaturgicconcilium.entity.ThrownConciliumBottle;
import com.thaumaturgicconcilium.mob.ThaumaturgeEntity;
import com.thaumaturgicconcilium.mob.ThaumaturgeMenu;
import com.thaumaturgicconcilium.rift.AstralMonitorMenu;
import com.thaumaturgicconcilium.spell.effect.VisConductorEffect;
import com.thaumaturgicconcilium.spell.entity.CompressedBlastEntity;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** Dev-server checks that no item vanishes and that magic leaves claims and protected players alone. All in one tick. */
final class ProtectionSelfTest {
    private ProtectionSelfTest() {
    }

    static void run(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, ServerPlayer player) {
        clean(level, spot);
        try {
            menus(level, check, spot);
            smelting(level, check, spot);
            conductor(level, check, spot, player);
            Body caster = new Body(level, "caster");
            Body victim = new Body(level, "victim");
            try {
                caster.setPos(0.5, spot.getY(), 0.5);
                victim.setPos(2.5, spot.getY(), 0.5);
                boolean joined = level.addFreshEntity(caster) & level.addFreshEntity(victim);
                check.check("protection_test_players_join", joined && level.getEntity(caster.getUUID()) == caster, "joined=" + joined);
                blasts(level, check, spot, caster, victim);
                bottle(level, check, spot, caster, victim);
                orphans(level, check, spot, victim);
                leaving(level, check, spot, victim);
                lithographer(level, check, spot);
                kingSummons(level, check, spot);
                pets(level, check, caster);
            } finally {
                caster.discard();
                victim.discard();
            }
        } finally {
            clean(level, spot);
        }
    }

    private static AABB around(BlockPos spot) {
        return new AABB(spot).inflate(12.0);
    }

    private static void clean(ServerLevel level, BlockPos spot) {
        level.getEntitiesOfClass(ItemEntity.class, around(spot)).forEach(Entity::discard);
    }

    private static int lying(ServerLevel level, BlockPos spot, Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, around(spot), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    /** What lies in a window belongs on the ground once its player is dead: that inventory is already spilled. */
    private static void menus(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        FakePlayer dead = new FakePlayer(level, profile("dead"));
        dead.setPos(0.5, spot.getY(), 0.5);
        dead.setHealth(0.0F);
        AbstractContainerMenu trade = new ThaumaturgeMenu(1, dead.getInventory(), (ThaumaturgeEntity) null);
        trade.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
        trade.getSlot(1).set(new ItemStack(Items.EMERALD, 3));
        trade.removed(dead);
        AbstractContainerMenu monitor = new AstralMonitorMenu(2, dead.getInventory(), InteractionHand.MAIN_HAND);
        monitor.getSlot(0).set(new ItemStack(Items.GOLD_INGOT));
        monitor.removed(dead);
        int offer = lying(level, spot, Items.DIAMOND);
        int payout = lying(level, spot, Items.EMERALD);
        int inside = lying(level, spot, Items.GOLD_INGOT);
        check.check("trade_window_spills_on_death", offer == 5 && payout == 3 && dead.getInventory().isEmpty(),
                "offer " + offer + " of 5, payout " + payout + " of 3, dead inventory empty " + dead.getInventory().isEmpty());
        check.check("monitor_window_spills_on_death", inside == 1 && dead.getInventory().isEmpty(), inside + " of 1");
        clean(level, spot);

        FakePlayer alive = new FakePlayer(level, profile("alive"));
        alive.setPos(0.5, spot.getY(), 0.5);
        trade = new ThaumaturgeMenu(3, alive.getInventory(), (ThaumaturgeEntity) null);
        trade.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
        trade.removed(alive);
        int kept = alive.getInventory().countItem(Items.DIAMOND);
        int spilled = lying(level, spot, Items.DIAMOND);
        check.check("trade_window_gives_back", kept == 5 && spilled == 0, "kept " + kept + ", spilled " + spilled);
        clean(level, spot);

        // A player changing dimension is taken out of the old one first, and only then do the windows close.
        FakePlayer traveller = new FakePlayer(level, profile("traveller"));
        traveller.setPos(0.5, spot.getY(), 0.5);
        trade = new ThaumaturgeMenu(4, traveller.getInventory(), (ThaumaturgeEntity) null);
        trade.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
        monitor = new AstralMonitorMenu(5, traveller.getInventory(), InteractionHand.MAIN_HAND);
        monitor.getSlot(0).set(new ItemStack(Items.GOLD_INGOT));
        traveller.setRemoved(Entity.RemovalReason.CHANGED_DIMENSION);
        trade.removed(traveller);
        monitor.removed(traveller);
        int carried = traveller.getInventory().countItem(Items.DIAMOND);
        int plate = traveller.getInventory().countItem(Items.GOLD_INGOT);
        int behind = lying(level, spot, Items.DIAMOND) + lying(level, spot, Items.GOLD_INGOT);
        check.check("windows_follow_through_a_portal", carried == 5 && plate == 1 && behind == 0,
                "offer " + carried + " of 5, monitor " + plate + " of 1, left behind " + behind);
        clean(level, spot);

        FakePlayer quitter = new FakePlayer(level, profile("quitter"));
        quitter.setPos(0.5, spot.getY(), 0.5);
        trade = new ThaumaturgeMenu(6, quitter.getInventory(), (ThaumaturgeEntity) null);
        trade.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
        quitter.setRemoved(Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        trade.removed(quitter);
        int dropped = lying(level, spot, Items.DIAMOND);
        check.check("trade_window_spills_on_logout", dropped == 5 && quitter.getInventory().isEmpty(), dropped + " of 5");
        clean(level, spot);
    }

    /** 99 ore in one stack make 64 ingots now and leave 35 ore. */
    private static void smelting(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        ItemStack ore = new ItemStack(Items.RAW_IRON);
        ore.set(DataComponents.MAX_STACK_SIZE, 99);
        ore.setCount(99);
        level.addFreshEntity(new ItemEntity(level, 0.5, spot.getY(), 0.5, ore));
        new SinAuras(TTAspects.ORDO, SinAuras.Action.SMELT, 1, 2, 1, 0).apply(level, spot);
        int ingots = lying(level, spot, Items.IRON_INGOT);
        int left = lying(level, spot, Items.RAW_IRON);
        check.check("smelting_pylon_loses_nothing", ingots == 64 && left == 35, ingots + " ingots, " + left + " ore left of 99");
        clean(level, spot);
    }

    private static void conductor(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, ServerPlayer player) {
        Consumer<BreakBlockEvent> noBreak = e -> e.setCanceled(e.getPos().equals(spot));
        Entity[] blamed = new Entity[1];
        var cow = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setNoAi(true);
        cow.setPos(2.0, spot.getY(), 0.5);
        level.addFreshEntity(cow);
        Consumer<LivingIncomingDamageEvent> watch = e -> {
            if (e.getEntity() == cow) {
                blamed[0] = e.getSource().getEntity();
            }
        };
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, watch);
        try {
            level.setBlockAndUpdate(spot, TCRegistry.DESTABILIZED_CRYSTAL.get().defaultBlockState());
            NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, noBreak);
            VisConductorEffect.blow(level, spot, player, 1.0F);
            NeoForge.EVENT_BUS.unregister(noBreak);
            boolean stands = level.getBlockState(spot).is(TCRegistry.DESTABILIZED_CRYSTAL.get());
            boolean quiet = blamed[0] == null;
            VisConductorEffect.blow(level, spot, player, 1.0F);
            boolean gone = level.getBlockState(spot).isAir();
            check.check("claimed_crystal_stays_whole", stands && quiet && gone, "claimed: stands " + stands + ", no blast " + quiet + "; free: gone " + gone);
            check.check("crystal_blast_has_its_caster", blamed[0] == player, String.valueOf(blamed[0]));
        } finally {
            NeoForge.EVENT_BUS.unregister(noBreak);
            NeoForge.EVENT_BUS.unregister(watch);
            cow.discard();
            level.removeBlock(spot, false);
        }
    }

    private static CompressedBlastEntity.Blast strike(double knock, double blind) {
        return new CompressedBlastEntity.Blast(0, 0.0F, knock, 1.0, 0.0, 0.0, blind, 100, 0, Optional.empty());
    }

    private static void blasts(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, Body caster, Body victim) {
        Vec3 at = new Vec3(0.5, spot.getY(), 0.5);
        boolean[] thrown = new boolean[2];
        boolean[] blinded = new boolean[2];
        boolean casterThrown = true;
        for (int i = 0; i < 2; i++) {
            caster.pvp = i == 1;
            caster.setDeltaMovement(Vec3.ZERO);
            victim.setDeltaMovement(Vec3.ZERO);
            CompressedBlastEntity.launch(level, at, Vec3.ZERO, strike(5.0, 0.0), ItemStack.EMPTY, caster).tick();
            thrown[i] = victim.getDeltaMovement().y > 0.5;
            casterThrown &= caster.getDeltaMovement().y > 0.5;
            CompressedBlastEntity.launch(level, at, Vec3.ZERO, strike(0.0, 5.0), new ItemStack(Items.FIREWORK_ROCKET), caster).tick();
            blinded[i] = victim.hasEffect(MobEffects.BLINDNESS);
            victim.removeAllEffects();
            caster.removeAllEffects();
        }
        check.check("blast_spares_protected_players", !thrown[0] && !blinded[0], "thrown " + thrown[0] + ", blinded " + blinded[0]);
        check.check("blast_reaches_others", thrown[1] && blinded[1] && casterThrown,
                "with PvP thrown " + thrown[1] + ", blinded " + blinded[1] + ", caster thrown " + casterThrown);
    }

    /** A caster who logged out before the blast went off: nobody is left to answer for it, so it does no harm. */
    private static void orphans(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, Body victim) {
        Body gone = new Body(level, "gone");
        gone.pvp = true;
        gone.setPos(0.5, spot.getY(), 0.5);
        gone.discard();
        boolean[] broken = new boolean[2];
        for (int i = 0; i < 2; i++) {
            level.setBlockAndUpdate(spot.above(2), Blocks.GLASS.defaultBlockState());
            CompressedBlastEntity.launch(level, Vec3.atCenterOf(spot.above(3)), Vec3.ZERO,
                    new CompressedBlastEntity.Blast(0, 1.5F, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 0, Optional.empty()), ItemStack.EMPTY, i == 0 ? gone : null).tick();
            broken[i] = level.getBlockState(spot.above(2)).isAir();
            level.removeBlock(spot.above(2), false);
        }
        check.check("blast_without_its_caster_fizzles", !broken[0] && broken[1], "caster gone broke " + broken[0] + ", never had one broke " + broken[1]);
        clean(level, spot);

        victim.removeAllEffects();
        try {
            for (BlockPos p : BlockPos.betweenClosed(spot.offset(-7, -1, -7), spot.offset(7, -1, 7))) {
                level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            }
            smash(level, spot, gone);
            boolean spared = victim.getActiveEffects().isEmpty();
            int orphaned = tainted(level, spot);
            smash(level, spot, null);
            boolean reached = !victim.getActiveEffects().isEmpty();
            int dispensed = tainted(level, spot);
            check.check("taint_bottle_without_its_thrower", spared && orphaned == 0 && reached && dispensed > 0,
                    "thrower gone: spared " + spared + ", tainted " + orphaned + "; from a dispenser: reached " + reached + ", tainted " + dispensed);
        } finally {
            for (BlockPos p : BlockPos.betweenClosed(spot.offset(-7, -1, -7), spot.offset(7, 1, 7))) {
                level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
            victim.removeAllEffects();
        }
    }

    private static void bottle(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, Body caster, Body victim) {
        int[] asked = new int[1];
        Consumer<BlockEvent.EntityPlaceEvent> noPlace = e -> {
            asked[0]++;
            e.setCanceled(true);
        };
        try {
            for (BlockPos p : BlockPos.betweenClosed(spot.offset(-7, -1, -7), spot.offset(7, -1, 7))) {
                level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            }
            caster.pvp = false;
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlace);
            smash(level, spot, caster);
            NeoForge.EVENT_BUS.unregister(noPlace);
            boolean spared = victim.getActiveEffects().isEmpty();
            int claimed = tainted(level, spot);
            caster.pvp = true;
            smash(level, spot, caster);
            boolean reached = !victim.getActiveEffects().isEmpty();
            int free = tainted(level, spot);
            check.check("taint_bottle_spares_protected_players", spared && reached, "protected spared " + spared + ", with PvP reached " + reached);
            check.check("taint_bottle_respects_claims", asked[0] > 0 && claimed == 0 && free > 0,
                    "asked " + asked[0] + ", claimed ground tainted " + claimed + ", free ground tainted " + free);
        } finally {
            NeoForge.EVENT_BUS.unregister(noPlace);
            for (BlockPos p : BlockPos.betweenClosed(spot.offset(-7, -1, -7), spot.offset(7, 1, 7))) {
                level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** Breaking a loaded Lithographer drops the block and each monitor in it once. */
    private static void lithographer(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        level.setBlockAndUpdate(spot, com.thaumaturgicconcilium.rift.TCRifts.LITHOGRAPHER.get().defaultBlockState());
        var be = (com.thaumaturgicconcilium.rift.LithographerBlockEntity) level.getBlockEntity(spot);
        for (int i = 0; i < com.thaumaturgicconcilium.rift.LithographerBlockEntity.SLOTS; i++) {
            be.monitors().setItem(i, new ItemStack(com.thaumaturgicconcilium.rift.TCRifts.ASTRAL_MONITOR.get()));
        }
        level.destroyBlock(spot, true);
        int monitors = lying(level, spot, com.thaumaturgicconcilium.rift.TCRifts.ASTRAL_MONITOR.get());
        int blocks = lying(level, spot, com.thaumaturgicconcilium.rift.TCRifts.LITHOGRAPHER.get().asItem());
        check.check("loaded_lithographer_drops_once", monitors == 4 && blocks == 1, monitors + " of 4 monitors, " + blocks + " of 1 block");
        clean(level, spot);
    }

    /** Logging out or changing dimension in the middle of a held spell ends the hold, and a warp charge does not outlive its owner. */
    private static void leaving(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, Body victim) {
        var part = com.thaumaturgicconcilium.spell.SpellUtil.part("spotlight");
        boolean[] held = new boolean[2];
        boolean[] left = new boolean[2];
        for (int i = 0; i < 2; i++) {
            FakePlayer caster = new FakePlayer(level, profile("channel" + i));
            com.thaumaturgicconcilium.spell.Channel.touch(caster, part);
            held[i] = com.thaumaturgicconcilium.spell.Channel.active(caster.getUUID(), part, level.getGameTime());
            NeoForge.EVENT_BUS.post(i == 0 ? new PlayerEvent.PlayerLoggedOutEvent(caster)
                    : new PlayerEvent.PlayerChangedDimensionEvent(caster, Level.OVERWORLD, Level.NETHER));
            left[i] = com.thaumaturgicconcilium.spell.Channel.active(caster.getUUID(), part, level.getGameTime());
        }
        check.check("logout_ends_a_held_spell", held[0] && !left[0], "held " + held[0] + ", after logout " + left[0]);
        check.check("dimension_change_ends_a_held_spell", held[1] && !left[1], "held " + held[1] + ", after the change " + left[1]);

        Body gone = new Body(level, "charger");
        gone.setPos(0.5, spot.getY(), 0.5);
        boolean creative = victim.getAbilities().instabuild;
        victim.getAbilities().instabuild = true;
        var stays = ConcentratedWarpChargeEntity.spawn(level, victim, victim.position().add(0, 2, 0), ConcentratedWarpChargeEntity.Charge.DEFAULT);
        var orphan = ConcentratedWarpChargeEntity.spawn(level, gone, gone.position().add(0, 2, 0), ConcentratedWarpChargeEntity.Charge.DEFAULT);
        stays.tick();
        orphan.tick();
        check.check("warp_charge_ends_without_its_owner", !stays.isRemoved() && orphan.isRemoved(),
                "owner here: removed " + stays.isRemoved() + "; owner gone: removed " + orphan.isRemoved());
        stays.discard();
        orphan.discard();
        victim.getAbilities().instabuild = creative;
        clean(level, spot);
    }

    /**
     * A cultist the King called gives nothing when killed, before and after a save and reload; the same cultist on its own
     * gives its experience and loot.
     */
    private static void kingSummons(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        var type = com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_PALADIN.get();
        FakePlayer hunter = new FakePlayer(level, profile("hunter"));
        int items = 0;
        int orbs = 0;
        int ownItems = 0;
        int ownOrbs = 0;
        // Other mods' kill rewards listen for drops like this one; a called cultist's death must not reach them.
        int[] heard = new int[2];
        int[] at = new int[1];
        Consumer<net.neoforged.neoforge.event.entity.living.LivingDropsEvent> other = e -> heard[at[0] < 2 ? 0 : 1]++;
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.living.LivingDropsEvent.class, other);
        // 0: called, 1: called and reloaded, 2 and up: on its own, several so that a chance drop shows up
        for (int i = 0; i < 10; i++) {
            var cultist = type.create(level, EntitySpawnReason.COMMAND);
            cultist.setPos(0.5, spot.getY(), 0.5);
            if (i < 2) {
                cultist.addTag(com.thaumaturgicconcilium.crimson.CrimsonKing.SUMMON_TAG);
            }
            if (i == 1) {
                var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
                cultist.saveWithoutId(out);
                var tag = out.buildResult();
                cultist.discard();
                cultist = type.create(level, EntitySpawnReason.COMMAND);
                cultist.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
                cultist.setPos(0.5, spot.getY(), 0.5);
            }
            at[0] = i;
            level.addFreshEntity(cultist);
            // the reloaded one dies with no player behind it: the drops that need none are stopped too
            cultist.hurt(i == 1 ? level.damageSources().generic() : level.damageSources().playerAttack(hunter), 10000.0F);
            int lay = level.getEntitiesOfClass(ItemEntity.class, around(spot)).size();
            int glow = level.getEntitiesOfClass(ExperienceOrb.class, around(spot)).size();
            if (i < 2) {
                items += lay;
                orbs += glow;
            } else {
                ownItems += lay;
                ownOrbs += glow;
            }
            cultist.discard();
            level.getEntitiesOfClass(ExperienceOrb.class, around(spot)).forEach(Entity::discard);
            clean(level, spot);
        }
        NeoForge.EVENT_BUS.unregister(other);
        check.check("king_summons_reach_no_reward_listener", heard[0] == 0 && heard[1] > 0, "called " + heard[0] + ", on their own " + heard[1]);
        check.check("king_summons_give_nothing", items == 0 && orbs == 0 && ownItems > 0 && ownOrbs > 0,
                "called: " + items + " items, " + orbs + " orbs; on their own: " + ownItems + " items, " + ownOrbs + " orbs");
    }

    /** The Witchery blind and the Vis Conductor pass over tamed animals of their caster and of players who are away. */
    private static void pets(ServerLevel level, CrimsonSelfTest.Check check, Body caster) {
        Wolf wild = EntityType.WOLF.create(level, EntitySpawnReason.COMMAND);
        Wolf own = EntityType.WOLF.create(level, EntitySpawnReason.COMMAND);
        Wolf away = EntityType.WOLF.create(level, EntitySpawnReason.COMMAND);
        own.tame(caster);
        Body gone = new Body(level, "breeder");
        away.tame(gone);
        gone.discard();
        Wolf left = EntityType.WOLF.create(level, EntitySpawnReason.COMMAND);
        Body elsewhere = new Body(level.getServer().getLevel(Level.NETHER), "netherer");
        left.tame(elsewhere);
        boolean ownerFound = left.getOwner() == elsewhere;
        boolean hitsLeft = Guard.mayHit(caster, left);
        boolean hitsWild = Guard.mayHit(caster, wild);
        boolean hitsOwn = Guard.mayHit(caster, own);
        boolean hitsAway = Guard.mayHit(caster, away);
        check.check("spells_spare_pets", hitsWild && !hitsOwn && !hitsAway && !hitsLeft && own.isTame() && away.isTame() && left.isTame(),
                "wild " + hitsWild + ", own " + hitsOwn + ", of a player away " + hitsAway
                        + ", of one in another dimension " + hitsLeft + " (owner found " + ownerFound + ")");
    }

    /** Throws a Bottle of Thick Taint straight down onto the platform. */
    private static void smash(ServerLevel level, BlockPos spot, Body caster) {
        ThrownConciliumBottle bottle = new ThrownConciliumBottle(level, 0.5, spot.getY() + 0.5, 4.5, new ItemStack(TCRegistry.BOTTLE_OF_THICK_TAINT.get()));
        bottle.setOwner(caster);
        bottle.setDeltaMovement(0.0, -1.5, 0.0);
        bottle.tick();
        bottle.discard();
    }

    private static int tainted(ServerLevel level, BlockPos spot) {
        int found = 0;
        for (BlockPos p : BlockPos.betweenClosed(spot.offset(-7, 0, -7), spot.offset(7, 1, 7))) {
            if (!level.getBlockState(p).isAir()) {
                found++;
            }
        }
        return found;
    }

    private static GameProfile profile(String name) {
        return new GameProfile(UUID.nameUUIDFromBytes(("thaumaturgicconcilium:protection_test_" + name).getBytes()), "tc_" + name);
    }

    /** A survival player with no connection, whose PvP rule the test sets. */
    private static final class Body extends Player {
        private boolean pvp;

        private Body(ServerLevel level, String name) {
            super(level, profile(name));
        }

        @Override
        public boolean canHarmPlayer(Player target) {
            return pvp;
        }

        @Override
        public GameType gameMode() {
            return GameType.SURVIVAL;
        }
    }
}
