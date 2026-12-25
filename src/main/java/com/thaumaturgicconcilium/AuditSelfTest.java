package com.thaumaturgicconcilium;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.thaumaturgicconcilium.boss.TCBosses;
import com.thaumaturgicconcilium.compat.gadomancy.SinAuras;
import com.thaumaturgicconcilium.crimson.CrimsonHighPriest;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import com.thaumaturgicconcilium.crimson.TCCrimson;
import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.entity.ShardPowderEntity;
import com.thaumaturgicconcilium.mob.MadThaumaturgeEntity;
import com.thaumaturgicconcilium.mob.NetherExplorerEntity;
import com.thaumaturgicconcilium.mob.TCMobs;
import com.thaumaturgicconcilium.rift.CausalBouillon;
import com.thaumaturgicconcilium.rift.HexBlock;
import com.thaumaturgicconcilium.rift.TCRifts;
import com.thaumaturgicconcilium.spell.effect.ReflectionEffect;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** Dev-server checks of block drops, claim events, experience counting and what survives a save. All in one tick. */
final class AuditSelfTest {
    private AuditSelfTest() {
    }

    static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        BlockPos spot = new BlockPos(0, 220, 0);
        level.getChunk(spot);
        drops(level, check, spot);
        bouillonWarning(check);
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        GameType mode = player.gameMode.getGameModeForPlayer();
        try {
            player.setGameMode(GameType.SURVIVAL);
            blockEvents(level, check, spot, player);
            experience(check, player);
            hexCentre(level, check, spot, player);
            softBlocks(level, check, spot, player);
            ProtectionSelfTest.run(level, check, spot, player);
        } finally {
            player.setGameMode(mode);
        }
        saves(level, check, spot);
        replacement(level, check, spot);
        pylons(level, check, spot);
        priests(level, check, spot);
    }

    private static void drops(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        for (Block block : List.of(TCRifts.VIS_CONDENSER.get(), TCRifts.LITHOGRAPHER.get(), TCBosses.SOLID_VOID.get())) {
            List<ItemStack> got = Block.getDrops(block.defaultBlockState(), level, spot, null);
            check.check("drops_itself_" + block.getDescriptionId(), got.size() == 1 && got.get(0).is(block.asItem()), got.toString());
        }
    }

    private static void blockEvents(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, ServerPlayer player) {
        Consumer<BlockEvent.EntityPlaceEvent> noPlace = e -> e.setCanceled(true);
        Consumer<BreakBlockEvent> noBreak = e -> e.setCanceled(true);
        List<BlockPos> ring = List.of(spot, spot.east());
        Consumer<BreakBlockEvent> noCorner = e -> e.setCanceled(e.getPos().equals(spot.east()));
        try {
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlace);
            boolean placed = Guard.place(level, player, spot, Blocks.STONE.defaultBlockState());
            NeoForge.EVENT_BUS.unregister(noPlace);
            check.check("claim_stops_placing", !placed && level.getBlockState(spot).isAir(), "placed=" + placed + " " + level.getBlockState(spot));
            placed = Guard.place(level, player, spot, Blocks.STONE.defaultBlockState());
            check.check("free_ground_placing", placed && level.getBlockState(spot).is(Blocks.STONE), "placed=" + placed + " " + level.getBlockState(spot));
            NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, noBreak);
            boolean claimed = Guard.mayBreak(level, player, spot);
            NeoForge.EVENT_BUS.unregister(noBreak);
            boolean free = Guard.mayBreak(level, player, spot);
            NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, noCorner);
            boolean ringed = Guard.mayChange(level, player, ring);
            NeoForge.EVENT_BUS.unregister(noCorner);
            check.check("one_claimed_block_stops_a_wand_build", !ringed && Guard.mayChange(level, player, ring), "ringed=" + ringed);
            player.setGameMode(GameType.ADVENTURE);
            boolean adventure = Guard.mayBreak(level, player, spot) || Guard.place(level, player, spot.above(), Blocks.STONE.defaultBlockState());
            player.setGameMode(GameType.SURVIVAL);
            check.check("claim_stops_breaking", !claimed && free && !adventure, "claimed=" + claimed + " free=" + free + " adventure=" + adventure);
        } finally {
            NeoForge.EVENT_BUS.unregister(noPlace);
            NeoForge.EVENT_BUS.unregister(noBreak);
            NeoForge.EVENT_BUS.unregister(noCorner);
            level.removeBlock(spot, false);
        }
    }

    /** Points are read from the level and bar, so a stale running total neither blocks the spell nor pays for it. */
    private static void experience(CrimsonSelfTest.Check check, ServerPlayer player) {
        int level = player.experienceLevel;
        int total = player.totalExperience;
        float bar = player.experienceProgress;
        StringBuilder wrong = new StringBuilder();
        for (int points : new int[]{0, 7, 352, 353, 1000, 1507, 1508, 5000}) {
            player.experienceLevel = 0;
            player.experienceProgress = 0.0F;
            player.totalExperience = 0;
            player.giveExperiencePoints(points);
            player.totalExperience = 0;
            int read = ReflectionEffect.points(player);
            if (Math.abs(read - points) > 1) {
                wrong.append(points).append(" read as ").append(read).append("; ");
            }
        }
        player.experienceLevel = level;
        player.totalExperience = total;
        player.experienceProgress = bar;
        check.check("reflection_counts_levels", wrong.isEmpty(), wrong.toString());
    }

    /** Mining the middle of a hex puts the block it was built on back. */
    private static void hexCentre(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, ServerPlayer player) {
        level.setBlockAndUpdate(spot, TCRifts.HEX.get().defaultBlockState().setValue(HexBlock.MASTER, true));
        player.gameMode.destroyBlock(spot);
        check.check("hex_centre_comes_back", level.getBlockState(spot).is(Blocks.BEDROCK), level.getBlockState(spot).toString());
        level.removeBlock(spot, false);
    }

    private static void softBlocks(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot, ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CRRegistry.DISTORTION_PICKAXE.get()));
        float torch = Blocks.TORCH.defaultBlockState().getDestroyProgress(player, level, spot);
        float bedrock = Blocks.BEDROCK.defaultBlockState().getDestroyProgress(player, level, spot);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        check.check("distortion_pickaxe_soft_blocks", torch > 0.0F && torch < 0.1F && bedrock == 0.0F, "torch " + torch + ", bedrock " + bedrock);
    }

    private static void pylons(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        var boss = TCBosses.CRIMSON_PONTIFEX.get().create(level, EntitySpawnReason.COMMAND);
        boss.setNoAi(true);
        boss.setPos(0.5, spot.getY(), 0.5);
        boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600));
        level.addFreshEntity(boss);
        new SinAuras(TTAspects.ORDO, SinAuras.Action.DISARM, 1, 2, 1, 0).apply(level, spot);
        check.check("envy_pylon_spares_bosses", boss.getMainHandItem().is(Items.STICK), boss.getMainHandItem().toString());
        SinAuras sloth = new SinAuras(TTAspects.ORDO, SinAuras.Action.EXTEND_EFFECTS, 1, 2, 20, 2400);
        for (int i = 0; i < 300; i++) {
            sloth.apply(level, spot);
        }
        int left = boss.getEffect(MobEffects.GLOWING).getDuration();
        check.check("sloth_pylon_has_a_cap", left == 3000, "600 ticks grew to " + left);
        boss.discard();
    }

    private static void priests(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        CrimsonHighPriest one = TCCrimson.CRIMSON_HIGH_PRIEST.get().create(level, EntitySpawnReason.COMMAND);
        CrimsonHighPriest two = TCCrimson.CRIMSON_HIGH_PRIEST.get().create(level, EntitySpawnReason.COMMAND);
        for (CrimsonHighPriest p : List.of(one, two)) {
            p.setNoAi(true);
            p.setPos(0.5, spot.getY(), 0.5);
            level.addFreshEntity(p);
        }
        check.check("one_body_rises_once", CrimsonHighPriest.selfTestOneBody(level, one, two, TTEntities.CULTIST_KNIGHT.get()), "");
        one.discard();
        two.discard();
    }

    private static CompoundTag save(ServerLevel level, Entity e) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        e.saveWithoutId(out);
        return out.buildResult();
    }

    private static void load(ServerLevel level, Entity e, CompoundTag tag) {
        e.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    }

    private static void saves(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        MadThaumaturgeEntity mad = TCMobs.MAD_THAUMATURGE.get().create(level, EntitySpawnReason.COMMAND);
        mad.setNoGravity(true);
        CompoundTag tag = save(level, mad);
        load(level, mad, tag);
        check.check("mad_thaumaturge_lands_after_load", !mad.isNoGravity(), "noGravity=" + mad.isNoGravity());

        NetherExplorerEntity explorer = TCMobs.NETHER_EXPLORER.get().create(level, EntitySpawnReason.COMMAND);
        explorer.setPersistenceRequired();
        check.check("nether_explorer_leaves", !explorer.isPersistenceRequired() && explorer.removeWhenFarAway(130.0 * 130.0)
                && !explorer.removeWhenFarAway(100.0 * 100.0), "persistent=" + explorer.isPersistenceRequired());

        ShardPowderEntity mote = new ShardPowderEntity(level, 0.5, spot.getY(), 0.5, TTAspects.ORDO, mad, 3);
        tag = save(level, mote);
        ShardPowderEntity loaded = TCRegistry.SHARD_POWDER.get().create(level, EntitySpawnReason.COMMAND);
        load(level, loaded, tag);
        CompoundTag again = save(level, loaded);
        check.check("mote_keeps_its_caster", tag.contains("caster") && tag.get("caster").equals(again.get("caster")), again.toString());

        ThrownTrident trident = EntityType.TRIDENT.create(level, EntitySpawnReason.COMMAND);
        trident.pickup = AbstractArrow.Pickup.ALLOWED;
        Arrow arrow = new Arrow(level, 0.5, spot.getY(), 0.5, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        check.check("motes_spare_tridents", ShardPowderEntity.isThrownGear(trident) && !ShardPowderEntity.isThrownGear(arrow),
                "trident=" + ShardPowderEntity.isThrownGear(trident) + " arrow=" + ShardPowderEntity.isThrownGear(arrow));
    }

    /** A warned player goes into the Bouillon by staying in the rift, not by brushing it again a few seconds later. */
    private static void bouillonWarning(CrimsonSelfTest.Check check) {
        long[] brush = {0, 0};
        boolean brushed = CausalBouillon.stayed(brush, 100) || CausalBouillon.stayed(brush, 199);
        long[] stay = {0, 0};
        boolean early = false;
        for (int t = 5; t < 60; t += 5) {
            early |= CausalBouillon.stayed(stay, t);
        }
        boolean taken = CausalBouillon.stayed(stay, 60);
        check.check("bouillon_warning_needs_a_stay", !brushed && !early && taken, "brush=" + brushed + " early=" + early + " stay=" + taken);
    }

    /** A creature that already had its roll is never swapped, however often it joins the world. */
    private static void replacement(ServerLevel level, CrimsonSelfTest.Check check, BlockPos spot) {
        int swapped = 0;
        for (int i = 0; i < 60; i++) {
            Entity knight = TTEntities.CULTIST_KNIGHT.get().create(level, EntitySpawnReason.COMMAND);
            knight.setPos(0.5, spot.getY(), 0.5);
            TCEvents.keepAsIs(knight);
            if (!level.addFreshEntity(knight)) {
                swapped++;
            }
            knight.discard();
        }
        check.check("settled_mobs_keep_their_kind", swapped == 0, swapped + " of 60 swapped");
    }
}
