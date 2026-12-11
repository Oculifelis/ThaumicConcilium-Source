package com.thaumaturgicconcilium.cult;

import com.thaumaturgicconcilium.cult.village.CRVillagers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Headless checks of the New Crimson Revelations parts no playtest reaches: the Overgrown Taintacle's numbers and arrow
 * immunity, the extra Tainted Lands spawns, the Outer Lands urn, crate and bag finds (rolled through the real block and
 * bag tables, so the loot modifiers are what is tested), the cult armour drops, the Thaumaturge villager's trades at
 * every level and its village towers, the runic baubles and the scribing tools. Run by {@code SelfTest}.
 */
public final class NCRSelfTest {
    public interface Check {
        void check(String name, boolean ok, String detail);
    }

    private NCRSelfTest() {
    }

    private static Identifier tt(String path) {
        return Identifier.fromNamespaceAndPath("thaumaturge", path);
    }

    public static void run(ServerLevel level, Check out) {
        String[] parts = {"taintacle", "tainted_spawns", "outer_lands_finds", "cult_armour", "villager", "baubles"};
        for (String part : parts) {
            try {
                switch (part) {
                    case "taintacle" -> taintacle(level, out);
                    case "tainted_spawns" -> taintedSpawns(level, out);
                    case "outer_lands_finds" -> finds(level, out);
                    case "cult_armour" -> cultArmour(level, out);
                    case "villager" -> villager(level, out);
                    default -> baubles(level, out);
                }
            } catch (Exception ex) {
                out.check("ncr_" + part, false, "crashed: " + ex);
            }
        }
    }

    private static void taintacle(ServerLevel level, Check out) {
        var t = CRRegistry.OVERGROWN_TAINTACLE.get().create(level, EntitySpawnReason.COMMAND);
        if (t == null) {
            out.check("ncr_taintacle_stats", false, "no taintacle");
            return;
        }
        t.setPos(0.5, 200.0, 0.5);
        double hp = t.getAttributeValue(Attributes.MAX_HEALTH);
        double armour = t.getAttributeValue(Attributes.ARMOR);
        double dmg = t.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double kb = t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        out.check("ncr_taintacle_stats", hp == 200.0 && armour == 16.0 && dmg == 9.0 && kb == 1.0 && t.getHealth() == 200.0F,
                "health " + hp + " (now " + t.getHealth() + ") armour " + armour + " damage " + dmg + " knockback res " + kb);
        var types = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE);
        float before = t.getHealth();
        boolean arrowHit = t.hurtServer(level, new DamageSource(types.getOrThrow(DamageTypes.ARROW)), 20.0F);
        float afterArrow = t.getHealth();
        t.invulnerableTime = 0;
        boolean meleeHit = t.hurtServer(level, level.damageSources().generic(), 20.0F);
        float afterMelee = t.getHealth();
        out.check("ncr_taintacle_arrow_immune", !arrowHit && afterArrow == before && meleeHit && afterMelee < before,
                "arrow hit=" + arrowHit + " health " + before + "->" + afterArrow + ", generic hit=" + meleeHit + " ->" + afterMelee);
        var drops = rollEntity(level, t, 64);
        out.check("ncr_taintacle_loot", !drops.isEmpty(), "64 kills dropped " + summary(drops));
        t.discard();
    }

    private static void taintedSpawns(ServerLevel level, Check out) {
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        var tag = TagKey.create(Registries.BIOME, tt("is_tainted"));
        List<String> short_ = new ArrayList<>();
        int count = 0;
        for (var biome : biomes.getTagOrEmpty(tag)) {
            count++;
            List<EntityType<?>> monsters = new ArrayList<>();
            for (var w : biome.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap()) {
                monsters.add(w.value().type());
            }
            for (var want : List.of(CRRegistry.OVERGROWN_TAINTACLE.get(), BuiltInRegistries.ENTITY_TYPE.getValue(tt("taint_seed")),
                    BuiltInRegistries.ENTITY_TYPE.getValue(tt("taint_swarm")))) {
                if (!monsters.contains(want)) {
                    short_.add(biome.getRegisteredName() + " lacks " + EntityType.getKey(want));
                }
            }
        }
        out.check("ncr_tainted_lands_spawns", count > 0 && short_.isEmpty(), count + " tainted biomes; " + short_);
    }

    private static boolean ours(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(CultContent.MODID);
    }

    private static void finds(ServerLevel level, Check out) {
        var fake = FakePlayerFactory.getMinecraft(level);
        BlockPos pos = new BlockPos(0, 200, 0);
        level.getChunk(pos);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<String> bad = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (String kind : List.of("urn", "crate")) {
            for (String tier : List.of("common", "uncommon", "rare")) {
                Block block = BuiltInRegistries.BLOCK.getValue(tt("loot_" + kind + "_" + tier));
                int found = 0;
                int silkFound = 0;
                for (int i = 0; i < 400; i++) {
                    for (ItemStack s : Block.getDrops(block.defaultBlockState(), level, pos, null, fake, ItemStack.EMPTY)) {
                        found += ours(s) ? 1 : 0;
                    }
                    for (ItemStack s : Block.getDrops(block.defaultBlockState(), level, pos, null, fake, silk)) {
                        silkFound += ours(s) ? 1 : 0;
                    }
                }
                seen.add(kind + "_" + tier + " " + found + "/400 silk " + silkFound);
                if (found == 0 || silkFound > 0) {
                    bad.add(kind + "_" + tier);
                }
            }
        }
        for (String tier : List.of("common", "uncommon", "rare")) {
            LootTable table = level.getServer().reloadableRegistries().getLootTable(
                    ResourceKey.create(Registries.LOOT_TABLE, tt("gameplay/loot_bag_" + tier)));
            int found = 0;
            for (int i = 0; i < 400; i++) {
                var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, fake.position())
                        .withOptionalParameter(LootContextParams.THIS_ENTITY, fake).create(LootContextParamSets.CHEST);
                for (ItemStack s : table.getRandomItems(params)) {
                    found += ours(s) ? 1 : 0;
                }
            }
            seen.add("bag_" + tier + " " + found + "/400");
            if (found == 0) {
                bad.add("bag_" + tier);
            }
        }
        out.check("ncr_outer_lands_finds", bad.isEmpty(), "short " + bad + "; " + seen);
    }

    private static void cultArmour(ServerLevel level, Check out) {
        List<String> bad = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (var entry : List.of(
                java.util.Map.entry(Identifier.fromNamespaceAndPath(CultContent.MODID, "crimson_paladin"), "crimson_paladin_"),
                java.util.Map.entry(Identifier.fromNamespaceAndPath(CultContent.MODID, "crimson_ranger"), "crimson_ranger_"),
                java.util.Map.entry(tt("cultist_leader"), "crimson_paladin_"),
                java.util.Map.entry(tt("cultist_ranger_captain"), "crimson_ranger_"))) {
            var type = BuiltInRegistries.ENTITY_TYPE.getValue(entry.getKey());
            if (!(type.create(level, EntitySpawnReason.COMMAND) instanceof Mob mob)) {
                bad.add(entry.getKey() + " no mob");
                continue;
            }
            mob.setPos(0.5, 200.0, 0.5);
            String prefix = entry.getValue();
            Predicate<ItemStack> want = s -> ours(s) && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().startsWith(prefix);
            int hits = 0;
            // Only the loot modifiers are run (with the mob's real table id): Thaumaturge's own captain table rolls an
            // explorer map whose structure search would stall the tick hundreds of times over.
            for (ItemStack s : modifiersOnly(level, mob, 1024)) {
                hits += want.test(s) ? 1 : 0;
            }
            seen.add(entry.getKey().getPath() + " " + hits + "/1024");
            if (hits == 0) {
                bad.add(entry.getKey().getPath());
            }
            mob.discard();
        }
        out.check("ncr_cult_armour_drops", bad.isEmpty(), "short " + bad + "; " + seen);
    }

    private static void villager(ServerLevel level, Check out) {
        List<String> bad = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (int lvl = 1; lvl <= 5; lvl++) {
            Villager v = EntityType.VILLAGER.create(level, EntitySpawnReason.COMMAND);
            if (v == null) {
                bad.add("no villager");
                break;
            }
            v.setPos(0.5, 200.0, 0.5);
            v.setVillagerData(v.getVillagerData().withProfession(CRVillagers.THAUMATURGE).withLevel(lvl));
            var offers = v.getOffers();
            int broken = 0;
            for (var o : offers) {
                broken += o.getResult().isEmpty() || o.getCostA().isEmpty() ? 1 : 0;
            }
            seen.add("level " + lvl + ": " + offers.size());
            if (offers.isEmpty() || broken > 0) {
                bad.add("level " + lvl + (broken > 0 ? " " + broken + " empty trades" : " no trades"));
            }
            v.discard();
        }
        out.check("ncr_villager_trades", bad.isEmpty(), "short " + bad + "; " + seen);

        List<String> towers = new ArrayList<>();
        var pools = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        for (String biome : List.of("plains", "desert", "savanna", "snowy", "taiga")) {
            Identifier at = Identifier.fromNamespaceAndPath(CultContent.MODID, "village/" + biome + "/thaumaturge_tower");
            var template = level.getStructureManager().get(at);
            boolean sized = template.isPresent() && template.get().getSize().getX() > 0;
            var pool = pools.getValue(Identifier.withDefaultNamespace("village/" + biome + "/houses"));
            boolean pooled = pool != null && pool.getTemplates().stream().anyMatch(p -> p.getFirst().toString().contains(at.toString()));
            if (!sized || !pooled) {
                towers.add(biome + (sized ? "" : " no template") + (pooled ? "" : " not in houses pool"));
            }
        }
        out.check("ncr_village_towers", towers.isEmpty(), "short " + towers);
    }

    private static void baubles(ServerLevel level, Check out) {
        List<String> bad = new ArrayList<>();
        var charge = com.leclowndu93150.thaumaturge.registry.TTDataComponents.RUNIC_CHARGE.get();
        for (var item : List.of(CRRegistry.PROTECTION_RING, CRRegistry.RUNIC_RING, CRRegistry.RUNIC_AMULET, CRRegistry.RUNIC_GIRDLE,
                CRRegistry.RUNIC_RING_CHARGED, CRRegistry.RUNIC_RING_REGEN, CRRegistry.RUNIC_AMULET_EMERGENCY, CRRegistry.RUNIC_GIRDLE_KINETIC)) {
            ItemStack s = new ItemStack(item.get());
            Integer c = s.get(charge);
            if (c == null || c <= 0) {
                bad.add(item.getId().getPath() + " no runic charge");
            }
            boolean special = item.getId().getPath().matches(".*_(charged|regen|emergency|kinetic)");
            if (special != (s.get(CRRegistry.RUNIC_BONUS.get()) != null)) {
                bad.add(item.getId().getPath() + " bonus=" + (s.get(CRRegistry.RUNIC_BONUS.get()) != null));
            }
        }
        out.check("ncr_runic_baubles", bad.isEmpty(), "short " + bad);

        var tag = TagKey.create(Registries.ITEM, tt("scribing_tools"));
        List<String> tools = new ArrayList<>();
        for (var item : List.<net.neoforged.neoforge.registries.DeferredItem<? extends Item>>of(CRRegistry.KNOWLEDGE_SCRIBING_TOOLS,
                CRRegistry.SANITATION_SCRIBING_TOOLS, CRRegistry.TECHNOMANCER_SCRIBING_TOOLS, CRRegistry.PRIMORDIAL_SCRIBING_TOOLS)) {
            ItemStack s = new ItemStack(item.get());
            if (!s.is(tag) || s.getMaxDamage() <= 0) {
                tools.add(item.getId().getPath() + " tagged=" + s.is(tag) + " durability " + s.getMaxDamage());
            }
        }
        out.check("ncr_scribing_tools", tools.isEmpty(), "short " + tools);

        var spellParts = level.registryAccess().lookup(ResourceKey.<Object>createRegistryKey(tt("spell_part")));
        boolean poison = spellParts.isPresent() && spellParts.get().containsKey(Identifier.fromNamespaceAndPath(CultContent.MODID, "taint_poison"));
        out.check("ncr_taint_poison_part", poison, "spell part registry " + (spellParts.isPresent() ? "found" : "missing") + ", taint_poison=" + poison);
    }

    private static List<ItemStack> rollEntity(ServerLevel level, Mob mob, int times) {
        var fake = FakePlayerFactory.getMinecraft(level);
        var source = level.damageSources().playerAttack(fake);
        List<ItemStack> all = new ArrayList<>();
        if (mob.getLootTable().isEmpty()) {
            return all;
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(mob.getLootTable().get());
        for (int i = 0; i < times; i++) {
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, fake)
                    .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, fake)
                    .create(LootContextParamSets.ENTITY);
            all.addAll(table.getRandomItems(params));
        }
        return all;
    }

    private static List<ItemStack> modifiersOnly(ServerLevel level, Mob mob, int times) {
        var fake = FakePlayerFactory.getMinecraft(level);
        var source = level.damageSources().playerAttack(fake);
        List<ItemStack> all = new ArrayList<>();
        if (mob.getLootTable().isEmpty()) {
            return all;
        }
        Identifier id = mob.getLootTable().get().identifier();
        for (int i = 0; i < times; i++) {
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, fake)
                    .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, fake)
                    .create(LootContextParamSets.ENTITY);
            var context = new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(java.util.Optional.empty());
            all.addAll(net.neoforged.neoforge.common.CommonHooks.modifyLoot(id,
                    new it.unimi.dsi.fastutil.objects.ObjectArrayList<>(), context));
        }
        return all;
    }

    private static String summary(List<ItemStack> stacks) {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (ItemStack s : stacks) {
            counts.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
        }
        return counts.toString();
    }
}
