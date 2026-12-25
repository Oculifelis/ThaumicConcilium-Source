package com.thaumaturgicconcilium;

import com.thaumaturgicconcilium.boss.LesserPortalEntity;
import com.thaumaturgicconcilium.boss.TCBosses;
import com.thaumaturgicconcilium.rift.LithographerBlockEntity;
import com.thaumaturgicconcilium.rift.TCRifts;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Save/load round trips of the Lesser Portal waves and the Lithographer projection, run once the dev server has started
 * when the JVM has {@code -Dthaumaturgicconcilium.selftest=true} (only the Gradle server run sets it). Logs one
 * {@code SELFTEST PASS} or {@code SELFTEST FAIL} line per check. It also rolls the cultists' loot for the cult's cloth and
 * plate and checks the Crimson Bulwark spawns with only its shield, and
 * that the cult's gunners and the Crimson Raid are there with Thaumic Bases and absent without it. (The Sloppy Alchemist ram goal is transient goal state and
 * is not saved, so it has no round trip.)
 */
final class SelfTest {
    private SelfTest() {
    }

    static void register() {
        if (Boolean.getBoolean("thaumaturgicconcilium.selftest")) {
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> run(e.getServer().overworld()));
        }
    }

    private static void check(String name, boolean ok, String detail) {
        ThaumaturgicConcilium.LOG.info("SELFTEST {} {}: {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private static void portal(ServerLevel level, String name, int stage, int counter, boolean boss, LesserPortalEntity.Wave expect) {
        LesserPortalEntity portal = TCBosses.LESSER_PORTAL.get().create(level, EntitySpawnReason.COMMAND);
        LesserPortalEntity loaded = TCBosses.LESSER_PORTAL.get().create(level, EntitySpawnReason.COMMAND);
        if (portal == null || loaded == null) {
            check(name, false, "could not create the portal");
            return;
        }
        portal.selfTestSet(stage, counter, boss);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        portal.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        check(name, loaded.wave() == expect && portal.snapshot().equals(loaded.snapshot()), loaded.snapshot());
    }

    private static void lithographer(ServerLevel level, String name, LithographerBlockEntity.Projection p, int ticks) {
        BlockPos pos = new BlockPos(0, 64, 0);
        LithographerBlockEntity be = new LithographerBlockEntity(pos, TCRifts.LITHOGRAPHER.get().defaultBlockState());
        be.selfTestSet(p, ticks);
        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
        LithographerBlockEntity loaded = new LithographerBlockEntity(pos, TCRifts.LITHOGRAPHER.get().defaultBlockState());
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        check(name, loaded.projection() == p && be.snapshot().equals(loaded.snapshot()), loaded.snapshot());
    }

    /** A hurt Chort squeals like a hurt pig. */
    private static void chortSound(ServerLevel level) {
        var chort = com.thaumaturgicconcilium.compat.witchery.WitcheryMobs.CHORT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        chort.setNoAi(true);
        chort.setPos(4.5, 200.0, 4.5);
        level.addFreshEntity(chort);
        java.util.List<net.minecraft.sounds.SoundEvent> heard = new java.util.ArrayList<>();
        java.util.function.Consumer<net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity> atEntity = e -> heard.add(e.getSound().value());
        java.util.function.Consumer<net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition> atPosition = e -> heard.add(e.getSound().value());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity.class, atEntity);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition.class, atPosition);
        try {
            chort.hurtServer(level, level.damageSources().generic(), 1.0F);
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(atEntity);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(atPosition);
            chort.discard();
        }
        var squeal = net.minecraft.sounds.SoundEvents.PIG_SOUNDS.get(net.minecraft.world.entity.animal.pig.PigSoundVariants.SoundSet.CLASSIC)
                .adultSounds().hurtSound().value();
        check("hurt_chort_squeals", heard.contains(squeal), heard.stream().map(h -> h.location().toString()).toList().toString());
    }

    /** The shipped Lithographer cost, or the value the test datapack in tools/selftest_datapack sets. */
    private static void buildCost() {
        java.util.Map<?, Integer> cost = TCDataMaps.wandBuildCost(TCRifts.LITHOGRAPHER.get());
        Integer aqua = cost.get(com.leclowndu93150.thaumaturge.api.aspect.TTAspects.AQUA);
        int hex = TCDataMaps.wandBuildCost(TCRifts.HEX.get()).size();
        if (aqua != null && aqua == 77) {
            check("build_cost_override", cost.size() == 1 && hex == 2, "lithographer " + cost + " hex aspects=" + hex);
        } else {
            check("build_cost_default", aqua != null && aqua == 50 && cost.size() == 4 && hex == 2,
                    "lithographer " + cost + " hex aspects=" + hex + " (test pack not loaded)");
        }
    }

    /** The cult_tuning data map loads: every tuned cult mob has its entry, with all its keys (values match the code). */
    private static void cultTuning() {
        String[] names = {"crimson_alchemist", "crimson_high_priest", "crimson_bulwark", "crimson_summoner", "crimson_warden",
                "crimson_hierarch", "crimson_inquisitor", "crimson_king"};
        int[] keys = {6, 5, 11, 6, 4, 7, 4, 13};
        java.util.List<String> bad = new java.util.ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(ThaumaturgicConcilium.id(names[i]));
            java.util.Map<String, Double> values = type.builtInRegistryHolder().getData(TCDataMaps.CULT_TUNING);
            if (values == null || values.size() != keys[i]) {
                bad.add(names[i] + "=" + (values == null ? "none" : values.size()));
            }
        }
        double share = TCDataMaps.cultTuning(com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_HIERARCH.get(), "redirect_share", -1.0);
        double ritual = TCDataMaps.cultTuning(com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_KING.get(), "ritual_ticks", -1.0);
        check("cult_tuning_loaded", bad.isEmpty() && share == 0.5 && ritual == 120.0,
                (names.length - bad.size()) + "/" + names.length + " entries, wrong " + bad + ", hierarch share " + share + ", king ritual " + ritual);
    }

    /** The damage types load with their vanilla and Fundamentum tags, and the items given base aspects in 0.7.0 have them. */
    private static void damageAndAspects(ServerLevel level) {
        var types = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
        java.util.List<net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>> all = java.util.List.of(
                TCDamage.THAUMATURGY, TCDamage.VIS_DISCHARGE, TCDamage.SHADOWBEAM, TCDamage.CRIMSON_RITE, TCDamage.SMITE,
                TCDamage.EMBER, TCDamage.VOID_TOUCH, TCDamage.ARC_BOLT, TCDamage.SHADE_TOUCH, TCDamage.QUICKSILVER_CRUSH,
                TCDamage.CHORT_SPIT, TCDamage.QUENCHING_SPLASH);
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (var key : all) {
            if (types.get(key).isEmpty()) {
                missing.add(key.identifier().getPath());
            }
        }
        check("damage_types_registered", missing.isEmpty(), (all.size() - missing.size()) + "/" + all.size() + " missing " + missing);
        if (!missing.isEmpty()) {
            return;
        }
        boolean emberFire = types.getOrThrow(TCDamage.EMBER).is(net.minecraft.tags.DamageTypeTags.IS_FIRE);
        boolean voidCreative = types.getOrThrow(TCDamage.VOID_TOUCH).is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean arcane = types.getOrThrow(TCDamage.THAUMATURGY).is(fundamentum("element/arcane"));
        boolean blunt = types.getOrThrow(TCDamage.QUICKSILVER_CRUSH).is(fundamentum("kind/blunt"));
        boolean shadow = types.getOrThrow(TCDamage.SHADE_TOUCH).is(fundamentum("element/shadow"));
        check("damage_type_tags", emberFire && !voidCreative && arcane && blunt && shadow, "ember is_fire=" + emberFire
                + " void_touch bypasses_invulnerability=" + voidCreative + " thaumaturgy arcane=" + arcane
                + " quicksilver_crush blunt=" + blunt + " shade_touch shadow=" + shadow);
        java.util.List<String> bare = new java.util.ArrayList<>();
        String[] names = {"astral_monitor", "crimson_annales", "hex_of_predictability", "hex_of_predictability_thick", "lithographer",
                "nether_membrane", "polishment_device", "primordial_life", "quicksilver_crucible", "rift_gem", "terra_cast_gem",
                "solid_void", "void_reality", "void_slag", "warped_thaumaturge_drum", "crimson_shade_spawn_egg",
                "brightest_one_spawn_egg", "dissolved_spawn_egg"};
        for (String name : names) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(ThaumaturgicConcilium.id(name));
            var aspects = item.builtInRegistryHolder().getData(com.leclowndu93150.thaumaturge.api.aspect.AspectDataMaps.BASE_ASPECTS);
            if (aspects == null || aspects.isEmpty()) {
                bare.add(name);
            }
        }
        check("item_base_aspects", bare.isEmpty(), (names.length - bare.size()) + "/" + names.length + " without " + bare);
    }

    /** Concilium's own cultists, each of which also drops the cult's cloth and plate (loot modifiers to cultist_materials). */
    static final String[] CULTISTS = {"crimson_paladin", "crimson_archer", "crimson_ranger", "crimson_standard_bearer",
            "crimson_ritualist", "crimson_hexer", "crimson_summoner", "crimson_high_priest", "crimson_bulwark", "crimson_alchemist",
            "crimson_warden", "crimson_hierarch", "crimson_inquisitor"};

    /**
     * Rolls each cultist's loot table (global loot modifiers included) 256 times as if a player killed it without looting:
     * Crimson Cloth and Crimson Plate must both turn up, cloth on at least 40% of kills and never more than 2 per kill
     * (one cloth source). Then a freshly spawned Bulwark must hold only its shield and hit for 12.5.
     */
    private static void cultDrops(ServerLevel level) {
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var source = level.damageSources().playerAttack(fake);
        var cloth = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(ThaumaturgicConcilium.id("crimson_cloth"));
        var plate = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(ThaumaturgicConcilium.id("crimson_plate"));
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (String name : CULTISTS) {
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(ThaumaturgicConcilium.id(name));
            var mob = type.create(level, EntitySpawnReason.COMMAND);
            if (!(mob instanceof net.minecraft.world.entity.Mob m) || m.getLootTable().isEmpty()) {
                missing.add(name + " (no mob or table)");
                continue;
            }
            m.setPos(0.5, 64.0, 0.5);
            var table = level.getServer().reloadableRegistries().getLootTable(m.getLootTable().get());
            boolean sawPlate = false;
            int clothKills = 0;
            int maxCloth = 0;
            for (int i = 0; i < 256; i++) {
                var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, m)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, m.position())
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, source)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.LAST_DAMAGE_PLAYER, fake)
                        .withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ATTACKING_ENTITY, fake)
                        .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
                int clothCount = 0;
                for (var stack : table.getRandomItems(params)) {
                    if (stack.is(cloth)) {
                        clothCount += stack.getCount();
                    }
                    sawPlate |= stack.is(plate);
                }
                maxCloth = Math.max(maxCloth, clothCount);
                clothKills += clothCount > 0 ? 1 : 0;
            }
            if (clothKills < 103 || maxCloth > 2 || !sawPlate) {
                missing.add(name + " cloth " + clothKills + "/256 max " + maxCloth + (sawPlate ? "" : " no plate"));
            }
            m.discard();
        }
        check("cultist_cult_materials", missing.isEmpty(), (CULTISTS.length - missing.size()) + "/" + CULTISTS.length + " drop cloth once and plate; short " + missing);
        var bulwark = com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_BULWARK.get().create(level, EntitySpawnReason.COMMAND);
        if (bulwark == null) {
            check("bulwark_shield_only", false, "no bulwark");
            return;
        }
        bulwark.setPos(0.5, 64.0, 0.5);
        bulwark.finalizeSpawn(level, level.getCurrentDifficultyAt(bulwark.blockPosition()), EntitySpawnReason.COMMAND, null);
        double damage = bulwark.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        boolean shield = bulwark.getOffhandItem().is(com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_CULT_SHIELD.get());
        check("bulwark_shield_only", bulwark.getMainHandItem().isEmpty() && shield && damage == 12.5,
                "main hand " + bulwark.getMainHandItem() + " off hand shield=" + shield + " attack damage " + damage);
        bulwark.discard();
    }

    private static net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> fundamentum(String path) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("fundamentum", path));
    }

    /** Every infusion that takes one of Forsaken Magic's old sin shards takes the crystal of the same aspect too. */
    private static void crystals(ServerLevel level) {
        java.util.List<String> left = new java.util.ArrayList<>(java.util.List.of("burdening_amulet", "dump_jackboots", "ring_of_blustering_light", "tight_belt"));
        if (net.neoforged.fml.ModList.get().isLoaded("thaumaturgicbases") && TCConfig.compat("thaumaturgicbases")) {
            left.addAll(java.util.List.of("casting_bracelet_infernal", "casting_bracelet_tainted"));
        }
        java.util.List<String> wrong = new java.util.ArrayList<>();
        java.util.List<net.minecraft.world.item.ItemStack[]> pairs = new java.util.ArrayList<>();
        var aspects = level.registryAccess().lookupOrThrow(com.leclowndu93150.thaumaturge.api.aspect.IAspect.REGISTRY_KEY);
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            TCDataMaps.MillShard shard = item.builtInRegistryHolder().getData(TCDataMaps.MILL_SHARD);
            if (shard != null) {
                var crystal = new net.minecraft.world.item.ItemStack(com.leclowndu93150.thaumaturge.registry.TTItems.ESSENTIA_CRYSTAL.get());
                crystal.set(com.leclowndu93150.thaumaturge.registry.TTDataComponents.CRYSTAL_ASPECT.get(), new com.leclowndu93150.thaumaturge.api.aspect.AspectInstance(aspects.getOrThrow(shard.aspect()), 1));
                pairs.add(new net.minecraft.world.item.ItemStack[] {new net.minecraft.world.item.ItemStack(item), crystal});
            }
        }
        for (var holder : level.getServer().getRecipeManager().getRecipes()) {
            net.minecraft.resources.Identifier id = holder.id().identifier();
            String name = id.getPath().replace("infusion/", "");
            if (!id.getNamespace().equals(ThaumaturgicConcilium.MODID) || !left.contains(name)
                    || !(holder.value() instanceof com.leclowndu93150.thaumaturge.api.recipe.IInfusionRecipe recipe)) {
                continue;
            }
            int taken = 0;
            for (var part : recipe.components()) {
                for (var pair : pairs) {
                    if (part.test(pair[0]) && !part.test(pair[1])) {
                        wrong.add(name);
                    }
                    taken += part.test(pair[0]) && part.test(pair[1]) ? 1 : 0;
                }
            }
            if (taken > 0) {
                left.remove(name);
            }
        }
        check("recipes_take_crystals", left.isEmpty() && wrong.isEmpty() && pairs.size() == 8, pairs.size() + " crystals, not taken by " + left + ", shard only in " + wrong);
    }

    private static void run(ServerLevel level) {
        try {
            portal(level, "portal_roundtrip_fresh", 0, 200, false, LesserPortalEntity.Wave.RUSH);
            portal(level, "portal_roundtrip_steady", 7, 37, false, LesserPortalEntity.Wave.STEADY);
            portal(level, "portal_roundtrip_boss_pause", 12, 113, true, LesserPortalEntity.Wave.PAUSE);
            portal(level, "portal_roundtrip_drain", 16, 9, false, LesserPortalEntity.Wave.DRAIN);
            lithographer(level, "lithographer_roundtrip_idle", LithographerBlockEntity.Projection.IDLE, 0);
            lithographer(level, "lithographer_roundtrip_raising", LithographerBlockEntity.Projection.RAISING, 7);
            lithographer(level, "lithographer_roundtrip_imprinting", LithographerBlockEntity.Projection.IMPRINTING, 15);
            // project() mid-raise used to restart with the plates half down; it must be ignored now.
            LithographerBlockEntity busy = new LithographerBlockEntity(new BlockPos(0, 64, 0), TCRifts.LITHOGRAPHER.get().defaultBlockState());
            busy.selfTestSet(LithographerBlockEntity.Projection.RAISING, 7);
            busy.project();
            check("lithographer_project_ignored_mid_raise", busy.projection() == LithographerBlockEntity.Projection.RAISING
                    && busy.deploy() == -7, busy.snapshot());
            buildCost();
            damageAndAspects(level);
            cultTuning();
            cultDrops(level);
            crystals(level);
            AuditSelfTest.run(level, SelfTest::check);
            com.thaumaturgicconcilium.boss.EtherealSelfTest.run(level, SelfTest::check);
            com.thaumaturgicconcilium.mob.ThaumaturgeSpawnSelfTest.run(level, SelfTest::check);
            com.thaumaturgicconcilium.cult.NCRSelfTest.run(level, SelfTest::check);
            com.thaumaturgicconcilium.crimson.CrimsonSelfTest.start(level, SelfTest::check);
            com.thaumaturgicconcilium.crimson.CrimsonProvokeSelfTest.start(level, SelfTest::check);
            com.thaumaturgicconcilium.crimson.BulwarkSelfTest.start(level, SelfTest::check);
            com.thaumaturgicconcilium.crimson.CrimsonCourtSelfTest.start(level, SelfTest::check);
            if (TCConfig.group("soaps")) {
                com.thaumaturgicconcilium.item.SoapSelfTest.run(level, SelfTest::check);
            }
            if (net.neoforged.fml.ModList.get().isLoaded("witchery") && com.thaumaturgicconcilium.TCConfig.compat("witchery")) {
                // The imp pact with a fake player at a loaded spot high above the origin.
                level.getChunk(new BlockPos(0, 200, 0));
                var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
                fake.setPos(0.5, 200.0, 0.5);
                com.thaumaturgicconcilium.compat.witchery.ImpPactSelfTest.run(fake);
                chortSound(level);
            }
            if (net.neoforged.fml.ModList.get().isLoaded("thaumaturgicbases") && com.thaumaturgicconcilium.TCConfig.compat("thaumaturgicbases")) {
                com.thaumaturgicconcilium.compat.bases.link.cult.BasesCultSelfTest.run(level, SelfTest::check);
            } else {
                boolean gunner = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(ThaumaturgicConcilium.id("crimson_duelist"));
                check("no_bases_no_gunners", !gunner, "crimson_duelist registered=" + gunner);
                String raid = com.thaumaturgicconcilium.compat.bases.CrimsonRaid.selfTestStart(level, new BlockPos(0, 64, 0));
                check("no_bases_no_raid", !raid.equals("up"), raid);
            }
        } catch (Exception ex) {
            ThaumaturgicConcilium.LOG.error("SELFTEST FAIL crashed", ex);
        }
    }
}
