package com.thaumaturgicconcilium;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The common config, {@code config/thaumaturgicconcilium-common.toml}: one on/off switch for each compat module, all on by
 * default. It is read once at mod construction, because a switched-off module registers nothing and loads no code. The
 * data of a module (recipes, research, loot and the like) carries a {@code thaumaturgicconcilium:group} condition that
 * reads the same switch, so the datapack side follows along.
 */
public final class TCConfig {
    /** Compat group key -> the mod it hooks into, in file order. */
    private static final Map<String, String> GROUP_MOD = new LinkedHashMap<>();
    /** Content group key -> what it holds, in file order. These carry the mod's own items, mobs and spells. */
    private static final Map<String, String> CONTENT = new LinkedHashMap<>();
    private static final Map<String, Boolean> ON = new LinkedHashMap<>();

    static {
        GROUP_MOD.put("horizons", "thaumichorizons");
        GROUP_MOD.put("bases", "thaumaturgicbases");
        GROUP_MOD.put("gadomancy", "gadomancyawakened");
        GROUP_MOD.put("automagia", "automagia");
        GROUP_MOD.put("witchery", "witchery");
        GROUP_MOD.put("arsmagica", "arsmagicalegacy");
        GROUP_MOD.put("neovitae", "neovitae");
        GROUP_MOD.put("castersgauntlet", "casters_gauntlet");
        CONTENT.put("soaps", "The Sanitizing Soaps. Off: they are not registered, with their recipes and research, so copies in an existing world vanish with a log warning, as if uninstalled.");
        CONTENT.put("crimson", "The Crimson Cult in the world. Off: no Avanpost towers, Crimson Raid, natural cult spawns, Crimson Portal archers, cult drops or cult chest loot. Mobs and items stay registered, so existing worlds are untouched.");
        CONTENT.put("sanguine", "The Overgrown Taintacle. Off: it no longer spawns in the Tainted Lands. Everything stays registered, so existing worlds are untouched.");
        CONTENT.put("thaumaturge_spawns", "Thaumaturges in the wild. Off: none turn up on their own. The ones already in a world, spawn eggs and commands are untouched.");
        load();
    }

    private TCConfig() {
    }

    private static void load() {
        Path file = FMLPaths.CONFIGDIR.get().resolve(ThaumaturgicConcilium.MODID + "-common.toml");
        boolean changed = false;
        try (CommentedFileConfig cfg = CommentedFileConfig.builder(file).sync().preserveInsertionOrder().build()) {
            cfg.load();
            for (Map.Entry<String, String> e : GROUP_MOD.entrySet()) {
                String path = "compat." + e.getKey();
                if (!(cfg.get(path) instanceof Boolean)) {
                    cfg.set(path, true);
                    changed = true;
                }
                if (cfg.getComment(path) == null) {
                    cfg.setComment(path, " Hooks into the mod '" + e.getValue() + "' when it is installed. Off: its content, links and data are not loaded.");
                    changed = true;
                }
                ON.put(e.getKey(), Boolean.TRUE.equals(cfg.get(path)));
            }
            for (Map.Entry<String, String> e : CONTENT.entrySet()) {
                String path = "content." + e.getKey();
                if (!(cfg.get(path) instanceof Boolean)) {
                    cfg.set(path, true);
                    changed = true;
                }
                if (cfg.getComment(path) == null) {
                    cfg.setComment(path, " " + e.getValue());
                    changed = true;
                }
                ON.put(e.getKey(), Boolean.TRUE.equals(cfg.get(path)));
            }
            if (changed) {
                cfg.save();
            }
        } catch (RuntimeException ex) {
            // An unreadable file leaves every group on.
            ThaumaturgicConcilium.LOG.error("Could not read {}; all compat groups stay on", file, ex);
            GROUP_MOD.keySet().forEach(k -> ON.putIfAbsent(k, true));
            CONTENT.keySet().forEach(k -> ON.putIfAbsent(k, true));
        }
    }

    /** True when the compat group with this key is switched on. */
    public static boolean group(String key) {
        return ON.getOrDefault(key, true);
    }

    /** True when the compat group for this mod id is on (a mod with no group is always on). */
    public static boolean compat(String modid) {
        for (Map.Entry<String, String> e : GROUP_MOD.entrySet()) {
            if (e.getValue().equals(modid)) {
                return group(e.getKey());
            }
        }
        return true;
    }

    /**
     * Whether the installed {@code thaumichorizons} has the items the Horizons recipes ask for. Another port under the same
     * mod id may not, and then the data counts as if Horizons were absent, so the plain recipes load instead.
     */
    private static boolean horizonsItems() {
        for (String path : new String[] {"injector", "syringe_human", "corpse_effigy", "void_putty", "focus_containment", "golem_powder"}) {
            if (!BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath("thaumichorizons", path))) {
                return false;
            }
        }
        return true;
    }

    /** {@code {"type": "thaumaturgicconcilium:group", "group": "horizons"}}: true while that compat group is on. */
    public record GroupCondition(String group) implements ICondition {
        public static final MapCodec<GroupCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("group").forGetter(GroupCondition::group)).apply(i, GroupCondition::new));

        @Override
        public boolean test(IContext context) {
            return TCConfig.group(group) && (!"horizons".equals(group) || horizonsItems());
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.CONDITION_SERIALIZERS, ThaumaturgicConcilium.MODID);

    static {
        CONDITIONS.register("group", () -> GroupCondition.CODEC);
    }

    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
    }
}
