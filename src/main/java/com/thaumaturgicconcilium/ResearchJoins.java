package com.thaumaturgicconcilium;

import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Research entries folded into one in 0.8.2 (tools/join_research.py). When a player logs in, finishing any folded entry
 * finishes the entry it joined, and the folded record is dropped.
 */
public final class ResearchJoins {
    private ResearchJoins() {}

    /** Folded research id -> the entry it joined. Keep equal to JOINS in tools/join_research.py. */
    static final Map<String, String> JOINED = Map.of(
            "knowledge_scribing_tools", "technomancer_scribing_tools",
            "sanitation_scribing_tools", "technomancer_scribing_tools",
            "sanitizing_soap_beta", "sanitizing_soap_alpha",
            "silverwood_shard_mill", "shard_mill",
            "golem_mat_tallow", "golem_mat_flesh",
            "golem_mat_cult_plate", "golem_mat_flesh");

    static void register() {
        NeoForge.EVENT_BUS.addListener(ResearchJoins::login);
    }

    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        if (knowledge == null) {
            return;
        }
        int moved = 0;
        for (Map.Entry<String, String> join : JOINED.entrySet()) {
            ResourceLocation old = ThaumaturgicConcilium.id(join.getKey());
            if (!knowledge.researchList().contains(old)) {
                continue;
            }
            ResourceLocation now = ThaumaturgicConcilium.id(join.getValue());
            boolean finished = knowledge.isResearchComplete(old);
            knowledge.removeResearch(old);
            if (finished && !knowledge.isResearchComplete(now)) {
                ResearchManager.complete(player, now);
            }
            moved++;
        }
        if (moved > 0) {
            knowledge.sync(player);
            ThaumaturgicConcilium.LOG.info("Moved {} joined research records of {}", moved, player.getGameProfile().getName());
        }
    }
}
