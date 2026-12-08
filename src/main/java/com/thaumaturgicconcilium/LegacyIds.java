package com.thaumaturgicconcilium;

import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.capability.ResearchFlag;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import java.util.ArrayList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Builds before the 2026-11-14 rename used the mod id "thaumicconcilium". Two things keep those worlds loading:
 * <ul>
 * <li>Every entry we register (blocks, items, block entities, entities, data components, attachments, menus, sounds...)
 * gets a registry alias from the old id, so chunks, inventories and saved data resolve to the new one.</li>
 * <li>Research and research points saved under the old namespace move to the new ids when a player logs in.</li>
 * </ul>
 * Datapack registry entries (enchantments, spell parts, villager trades, worldgen) cannot be aliased; they were
 * renamed outright.
 */
public final class LegacyIds {
    private LegacyIds() {}

    /** Folded research id -> the entry it joined. Keep equal to JOINS in tools/join_research.py. */
    static final java.util.Map<String, String> JOINED = java.util.Map.of(
            "tainted_bracelet", "infernal_bracelet",
            "warpwood_bracelet", "infernal_bracelet",
            "witchwood_bracelet", "infernal_bracelet",
            "blood_bracelet", "infernal_bracelet",
            "knowledge_scribing_tools", "technomancer_scribing_tools",
            "sanitation_scribing_tools", "technomancer_scribing_tools",
            "sanitizing_soap_beta", "sanitizing_soap_alpha",
            "silverwood_shard_mill", "shard_mill",
            "golem_mat_tallow", "golem_mat_flesh",
            "golem_mat_cult_plate", "golem_mat_flesh");

    static void register(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, LegacyIds::aliasRegistry);
        NeoForge.EVENT_BUS.addListener(LegacyIds::migrateKnowledge);
        if (Boolean.getBoolean(ThaumaturgicConcilium.MODID + ".selftest")) {
            NeoForge.EVENT_BUS.addListener(LegacyIds::checkAliases);
        }
    }

    private static void aliasRegistry(RegisterEvent event) {
        Registry<?> registry = event.getRegistry();
        int count = 0;
        for (Identifier id : new ArrayList<>(registry.keySet())) {
            if (id.getNamespace().equals(ThaumaturgicConcilium.MODID)) {
                registry.addAlias(ThaumaturgicConcilium.legacyId(id.getPath().replace(ThaumaturgicConcilium.MODID, ThaumaturgicConcilium.LEGACY_MODID)), id);
                count++;
            }
        }
        if (count > 0) {
            ThaumaturgicConcilium.LOG.debug("Aliased {} old ids in {}", count, event.getRegistryKey().identifier());
        }
    }

    /** Development check: every item and block must still resolve from its old id. */
    private static void checkAliases(ServerStartedEvent event) {
        int ok = 0;
        java.util.List<String> bad = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals(ThaumaturgicConcilium.MODID)) {
                continue;
            }
            Identifier old = ThaumaturgicConcilium.legacyId(id.getPath().replace(ThaumaturgicConcilium.MODID, ThaumaturgicConcilium.LEGACY_MODID));
            if (BuiltInRegistries.ITEM.getValue(old) == BuiltInRegistries.ITEM.getValue(id)) {
                ok++;
            } else {
                bad.add(old.toString());
            }
        }
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            if (id.getNamespace().equals(ThaumaturgicConcilium.MODID)) {
                Identifier old = ThaumaturgicConcilium.legacyId(id.getPath().replace(ThaumaturgicConcilium.MODID, ThaumaturgicConcilium.LEGACY_MODID));
                if (BuiltInRegistries.BLOCK.getValue(old) == BuiltInRegistries.BLOCK.getValue(id)) {
                    ok++;
                } else {
                    bad.add(old.toString());
                }
            }
        }
        if (bad.isEmpty() && ok > 0) {
            ThaumaturgicConcilium.LOG.info("LEGACY ALIAS PASS: {} old thaumicconcilium item and block ids resolve", ok);
        } else {
            ThaumaturgicConcilium.LOG.error("LEGACY ALIAS FAIL: {} ok, unresolved {}", ok, bad);
        }
    }

    private static Identifier renamed(Identifier old) {
        if (old.getNamespace().equals(ThaumaturgicConcilium.LEGACY_MODID)) {
            return ThaumaturgicConcilium.id(old.getPath().replace(ThaumaturgicConcilium.LEGACY_MODID, ThaumaturgicConcilium.MODID));
        }
        return null;
    }

    private static void migrateKnowledge(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        if (knowledge == null) {
            return;
        }
        int moved = migrate(knowledge);
        if (moved > 0) {
            knowledge.sync(player);
            ThaumaturgicConcilium.LOG.info("Moved {} research records of {} from the old thaumicconcilium ids", moved,
                    player.getGameProfile().name());
        }
    }

    /** Moves research, stages, flags, completion and research points from the old namespace. Returns records moved. */
    static int migrate(IPlayerKnowledge knowledge) {
        int moved = 0;
        for (Identifier old : new ArrayList<>(knowledge.researchList())) {
            Identifier now = renamed(old);
            if (now == null) {
                continue;
            }
            knowledge.addResearch(now);
            int stage = knowledge.researchStage(old);
            if (stage > 0) {
                knowledge.setResearchStage(now, Math.max(stage, knowledge.researchStage(now)));
            }
            for (ResearchFlag flag : ResearchFlag.values()) {
                if (knowledge.hasResearchFlag(old, flag)) {
                    knowledge.setResearchFlag(now, flag);
                }
            }
            if (knowledge.isResearchComplete(old) && knowledge instanceof PlayerKnowledge impl) {
                impl.markComplete(now);
            }
            knowledge.removeResearch(old);
            moved++;
        }
        // Research entries folded into one in 0.8.2 (tools/join_research.py): finishing any of them finishes the kept one.
        for (java.util.Map.Entry<String, String> join : JOINED.entrySet()) {
            Identifier old = ThaumaturgicConcilium.id(join.getKey());
            if (!knowledge.researchList().contains(old)) {
                continue;
            }
            Identifier now = ThaumaturgicConcilium.id(join.getValue());
            if (knowledge.isResearchComplete(old) && !knowledge.isResearchComplete(now) && knowledge instanceof PlayerKnowledge impl) {
                knowledge.addResearch(now);
                impl.markComplete(now);
            }
            knowledge.removeResearch(old);
            moved++;
        }
        // Research points are kept per category: thaumicconcilium:concilium.
        moved += moveCategory(knowledge, Identifier.fromNamespaceAndPath(ThaumaturgicConcilium.LEGACY_MODID, "concilium"),
                ThaumaturgicConcilium.id("concilium"));
        return moved;
    }

    private static int moveCategory(IPlayerKnowledge knowledge, Identifier from, Identifier to) {
        ResourceKey<IResearchCategory> oldCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY, from);
        ResourceKey<IResearchCategory> newCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY, to);
        int moved = 0;
        for (KnowledgeType type : KnowledgeType.values()) {
            int raw = knowledge.rawKnowledge(type, oldCategory);
            if (raw > 0) {
                knowledge.addKnowledge(type, newCategory, raw);
                knowledge.addKnowledge(type, oldCategory, -raw);
                moved++;
            }
        }
        return moved;
    }
}
