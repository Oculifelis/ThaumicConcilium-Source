package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.leclowndu93150.thaumaturge.api.aspect.AspectDataMaps;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.compat.bases.CrimsonRaid;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * Self-test checks for the cult's gunners and the Crimson Raid, run only when Thaumic Bases is loaded: each gunner spawns
 * holding a Bases gun or lancet, is in the crimson_cult tag and has aspects, and the raid starts.
 */
public final class BasesCultSelfTest {
    private BasesCultSelfTest() {
    }

    public static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        TagKey<EntityType<?>> cult = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("crimson_cult"));
        List<EntityType<? extends CrimsonGunner>> types = List.of(BasesCult.CRIMSON_DUELIST.get(), BasesCult.CRIMSON_SEER.get(),
                BasesCult.CRIMSON_BLOODLETTER.get());
        List<String> armed = new ArrayList<>();
        List<String> tagged = new ArrayList<>();
        List<String> aspected = new ArrayList<>();
        for (EntityType<? extends CrimsonGunner> type : types) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            CrimsonGunner gunner = type.create(level, EntitySpawnReason.COMMAND);
            if (gunner != null) {
                gunner.setPos(0.5, 64.0, 0.5);
                gunner.finalizeSpawn(level, level.getCurrentDifficultyAt(gunner.blockPosition()), EntitySpawnReason.COMMAND, null);
                var held = gunner.getMainHandItem();
                if (!held.isEmpty() && BuiltInRegistries.ITEM.getKey(held.getItem()).getNamespace().equals("thaumaturgicbases")) {
                    armed.add(name);
                }
                gunner.discard();
            }
            if (type.builtInRegistryHolder().is(cult)) {
                tagged.add(name);
            }
            var aspects = type.builtInRegistryHolder().getData(AspectDataMaps.ENTITY_ASPECTS);
            if (aspects != null && !aspects.isEmpty()) {
                aspected.add(name);
            }
        }
        check.check("bases_gunners_spawn_armed", armed.size() == types.size(), armed.size() + "/" + types.size() + " armed " + armed);
        check.check("bases_gunners_in_crimson_cult", tagged.size() == types.size(), tagged.size() + "/" + types.size() + " " + tagged);
        check.check("bases_gunners_aspects", aspected.size() == types.size(), aspected.size() + "/" + types.size() + " " + aspected);
        String raid = CrimsonRaid.selfTestStart(level, new BlockPos(0, 64, 0));
        check.check("bases_crimson_raid_starts", raid.equals("up"), raid);
    }
}
