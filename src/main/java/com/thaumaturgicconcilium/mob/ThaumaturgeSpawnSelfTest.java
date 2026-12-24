package com.thaumaturgicconcilium.mob;

import com.mojang.authlib.GameProfile;
import com.thaumaturgicconcilium.TCConfig;
import com.thaumaturgicconcilium.TCDataMaps;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Dev-server checks of {@link ThaumaturgeSpawns} and of which Thaumaturges leave and which stay. All in one tick. */
public final class ThaumaturgeSpawnSelfTest {
    private final ServerLevel level;
    private final CrimsonSelfTest.Check check;
    private final BlockPos spot;

    private ThaumaturgeSpawnSelfTest(ServerLevel level, CrimsonSelfTest.Check check) {
        this.level = level;
        this.check = check;
        BlockPos spawn = level.getRespawnData().pos();
        this.spot = new BlockPos(spawn.getX(), 200, spawn.getZ());
    }

    public static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        ThaumaturgeSpawnSelfTest test = new ThaumaturgeSpawnSelfTest(level, check);
        test.share();
        test.rolls();
        test.witchery();
        List<ChunkAccess> chunks = new ArrayList<>();
        List<Long> times = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ChunkAccess chunk = level.getChunk(test.spot.offset((i % 3 - 1) * 16, 0, (i / 3 - 1) * 16));
            chunks.add(chunk);
            times.add(chunk.getInhabitedTime());
            chunk.setInhabitedTime(0L);
        }
        ChunkAccess middle = level.getChunk(test.spot);
        var references = new HashMap<>(middle.getAllReferences());
        middle.setAllReferences(new HashMap<>());
        try {
            test.stays();
            test.trades();
            test.haunt(middle);
            test.old(middle, chunks.get(0));
        } finally {
            middle.setAllReferences(references);
            for (int i = 0; i < 9; i++) {
                chunks.get(i).setInhabitedTime(times.get(i));
            }
        }
    }

    // ---- the share ----

    private double shareIn(Holder<Biome> biome) {
        double own = 0.0;
        double all = 0.0;
        double chance = ThaumaturgeSpawns.chance(TCMobs.THAUMATURGE.get(), biome);
        for (var e : biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            boolean it = e.value().type() == TCMobs.THAUMATURGE.get();
            double weight = e.weight() * (it ? chance : 1.0);
            own += it ? weight : 0.0;
            all += weight;
        }
        return own <= 0.0 ? 0.0 : own / all;
    }

    private void share() {
        double most = TCDataMaps.cultTuning(TCMobs.THAUMATURGE.get(), "wild_share", -1.0);
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        List<String> over = new ArrayList<>();
        int with = 0;
        for (Holder<Biome> biome : biomes.listElements().toList()) {
            double share = shareIn(biome);
            with += share > 0.0 ? 1 : 0;
            if (share > most + 1.0e-6) {
                over.add(biome.getRegisteredName() + " " + share);
            }
        }
        boolean on = TCConfig.group("thaumaturge_spawns");
        double plains = shareIn(biomes.getOrThrow(Biomes.PLAINS));
        double desert = shareIn(biomes.getOrThrow(Biomes.DESERT));
        double shore = shareIn(biomes.getOrThrow(Biomes.STONY_SHORE));
        double river = shareIn(biomes.getOrThrow(Biomes.RIVER));
        check.check("thaumaturge_share", most > 0.0 && most <= 0.1 && over.isEmpty() && (on ? with > 20 && plains > 0.0 && desert > 0.0 : with == 0) && shore == 0.0 && river == 0.0,
                "most " + most + " plains " + plains + " desert " + desert + " stony shore " + shore + " river " + river + ", in " + with + " biomes, over " + over);
    }

    /** The roll lets through the part it is asked for, and gives a whole group one answer. */
    private void rolls() {
        int hits = 0;
        int same = 0;
        for (int i = 0; i < 40000; i++) {
            BlockPos at = new BlockPos((i % 200) * 16, 64, (i / 200) * 16);
            long time = i % 2 == 0 ? 0L : i;
            double roll = ThaumaturgeSpawns.roll(level, at, time);
            hits += roll < 0.3 ? 1 : 0;
            same += roll == ThaumaturgeSpawns.roll(level, at.offset(15, 20, 15), time) ? 1 : 0;
        }
        check.check("thaumaturge_roll", Math.abs(hits / 40000.0 - 0.3) < 0.015 && same == 40000, hits + " of 40000 pass at 0.3, one answer a group in " + same);
    }

    /** What the Witchery pack held: the Pontifex's hints and the Witchery mobs' aspects. */
    private void witchery() {
        boolean on = net.neoforged.fml.ModList.get().isLoaded("witchery") && TCConfig.group("witchery");
        var hints = ThaumaturgeTrade.get(level, net.minecraft.resources.ResourceKey.create(ThaumaturgeTrade.REGISTRY_KEY, com.thaumaturgicconcilium.ThaumaturgicConcilium.id("crimson_pontifex"))).orElseThrow().hints();
        int peeler = 0;
        int spells = 0;
        int all = 0;
        for (var hint : hints) {
            all += hint.weight();
            peeler += hint.research().getPath().equals("material_peeler") ? hint.weight() : 0;
            spells += hint.research().getPath().equals("crimson_spells") ? hint.weight() : 0;
        }
        check.check("pontifex_hints", all == 10 && peeler == (on ? 3 : 7) && spells == (on ? 4 : 0), "with Witchery " + on + ": peeler " + peeler + " spells " + spells + " of " + all);
        var aspects = net.neoforged.neoforge.registries.RegistryManager.getDataMap(Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.parse("thaumaturge:entity_aspects"));
        int with = 0;
        for (String mob : List.of("burned_witch", "sloppy_alchemist", "chort")) {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(com.thaumaturgicconcilium.ThaumaturgicConcilium.id(mob));
            with += type.isPresent() && type.get().builtInRegistryHolder().getData(aspects) != null ? 1 : 0;
        }
        check.check("witchery_mob_aspects", with == (on ? 3 : 0), with + " of the Witchery mobs have aspects");
    }

    // ---- who stays ----

    private ThaumaturgeEntity made(EntitySpawnReason reason) {
        ThaumaturgeEntity one = TCMobs.THAUMATURGE.get().create(level, EntitySpawnReason.COMMAND);
        one.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.0F, 0.0F);
        one.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), reason, null);
        return one;
    }

    /** Whether it leaves once it has been alone; it never may before. */
    private boolean leaves(ThaumaturgeEntity one) {
        one.setNoActionTime(0);
        one.aiStep();
        if (one.removeWhenFarAway(1.0e6)) {
            throw new IllegalStateException("left at once");
        }
        one.setNoActionTime(601);
        return one.removeWhenFarAway(1.0e6) && !one.isPersistenceRequired();
    }

    /** Saved and loaded again; {@code edit} changes the saved data in between. */
    private ThaumaturgeEntity again(ThaumaturgeEntity one, Consumer<CompoundTag> edit) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        one.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        edit.accept(tag);
        ThaumaturgeEntity back = TCMobs.THAUMATURGE.get().create(level, EntitySpawnReason.COMMAND);
        back.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        return back;
    }

    private void stays() {
        ThaumaturgeEntity wild = made(EntitySpawnReason.NATURAL);
        boolean leaves = leaves(wild);
        boolean later = leaves(again(wild, t -> { }));
        boolean fresh = leaves(made(EntitySpawnReason.CHUNK_GENERATION)) && leaves(again(made(EntitySpawnReason.CHUNK_GENERATION), t -> { }));
        check.check("thaumaturge_wild_leaves", leaves && later && fresh, "natural " + leaves + " after a reload " + later + " made with its chunk " + fresh);

        wild.setCustomName(Component.literal("Kept"));
        boolean named = !leaves(wild) && !leaves(again(wild, t -> { }));
        check.check("thaumaturge_named_stays", named, "stays " + named);

        boolean egg = !leaves(made(EntitySpawnReason.SPAWN_ITEM_USE)) && !leaves(made(EntitySpawnReason.COMMAND)) && !leaves(again(made(EntitySpawnReason.SPAWN_ITEM_USE), t -> { }));
        boolean placed = !leaves(made(EntitySpawnReason.STRUCTURE)) && !leaves(again(made(EntitySpawnReason.STRUCTURE), t -> { }));
        boolean data = !leaves(again(made(EntitySpawnReason.NATURAL), t -> { t.remove("UUID"); t.remove("origin"); })) && !leaves(again(made(EntitySpawnReason.NATURAL), t -> t.remove("UUID")));
        ThaumaturgeEntity carried = made(EntitySpawnReason.NATURAL);
        var cart = EntityType.MINECART.create(level, EntitySpawnReason.COMMAND);
        cart.setPos(carried.position());
        boolean rides = carried.startRiding(cart, true, false);
        carried.aiStep();
        carried.stopRiding();
        boolean kept = rides && !leaves(carried) && !leaves(again(carried, t -> { }));
        check.check("thaumaturge_carried_stays", kept, "rode " + rides + " stays after " + kept);
        boolean peaceful = carried.getType().isAllowedInPeaceful();
        check.check("thaumaturge_peaceful", peaceful, "stays in Peaceful " + peaceful);
        check.check("thaumaturge_placed_stays", egg && placed && data, "egg or command " + egg + " structure " + placed + " command with data " + data);
    }

    /** A real trade through the menu. */
    private void trades() {
        ThaumaturgeEntity one = made(EntitySpawnReason.NATURAL);
        var trade = ThaumaturgeTrade.get(level, ThaumaturgeTrade.THAUMATURGE).orElseThrow();
        ItemStack offer = ItemStack.EMPTY;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (!stack.isEmpty() && trade.valueOf(stack) > 0 && !trade.isHintInput(stack)) {
                offer = stack;
                break;
            }
        }
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("tc_trade_test".getBytes()), "tc_trade_test"));
        player.setPos(one.position());
        ThaumaturgeMenu menu = new ThaumaturgeMenu(1, player.getInventory(), one);
        boolean looked = leaves(one);
        menu.getSlot(0).set(offer.copy());
        menu.clickMenuButton(player, ThaumaturgeMenu.TRADE_BUTTON);
        boolean taken = menu.getSlot(0).getItem().isEmpty();
        boolean stays = !leaves(one) && !leaves(again(one, t -> { }));
        check.check("thaumaturge_trader_stays", !offer.isEmpty() && looked && taken && stays, "offered " + offer + " before the trade it leaves " + looked + " taken " + taken + " stays after " + stays);
    }

    private void haunt(ChunkAccess chunk) {
        var hut = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.SWAMP_HUT).value();
        chunk.addReferenceForStructure(hut, chunk.getPos().pack());
        boolean fresh = !leaves(made(EntitySpawnReason.CHUNK_GENERATION));
        boolean old = !leaves(again(made(EntitySpawnReason.NATURAL), t -> t.remove("origin")));
        boolean passing = leaves(made(EntitySpawnReason.NATURAL));
        chunk.setAllReferences(new HashMap<>());
        check.check("thaumaturge_haunt_stays", fresh && old && passing, "made with the hut " + fresh + " old world " + old + " a later natural one leaves " + passing);
    }

    /** A Thaumaturge saved by an older version: no word of where it came from. */
    private void old(ChunkAccess chunk, ChunkAccess corner) {
        double ticks = TCDataMaps.cultTuning(TCMobs.THAUMATURGE.get(), "old_stay_ticks", 1200.0);
        boolean quiet = leaves(again(made(EntitySpawnReason.NATURAL), t -> t.remove("origin")));
        // Saved again before it ever ticked: still unknown, not settled.
        boolean unticked = leaves(again(again(made(EntitySpawnReason.NATURAL), t -> t.remove("origin")), t -> { }));
        ThaumaturgeEntity had = made(EntitySpawnReason.NATURAL);
        had.setCustomName(Component.literal("Kept"));
        boolean named = !leaves(again(had, t -> t.remove("origin")));
        corner.setInhabitedTime((long) ticks);
        boolean near = !leaves(again(made(EntitySpawnReason.NATURAL), t -> t.remove("origin")));
        boolean wild = leaves(made(EntitySpawnReason.NATURAL));
        corner.setInhabitedTime(0L);
        check.check("thaumaturge_old_world", quiet && unticked && named && near && wild, "far from players it leaves " + quiet + " " + unticked + ", named stays " + named
                + ", where players have been it stays " + near + ", a new wild one there leaves " + wild);
    }
}
