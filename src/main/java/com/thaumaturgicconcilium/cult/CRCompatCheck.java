package com.thaumaturgicconcilium.cult;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.api.aspect.AspectDataMaps;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanKeys;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.IResearchStage;
import com.leclowndu93150.thaumaturge.api.research.ResearchAddendum;
import com.leclowndu93150.thaumaturge.api.research.ResearchParent;
import com.leclowndu93150.thaumaturge.api.research.ResearchRequirement;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanEntry;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.aspect.AspectIndex;
import com.leclowndu93150.thaumaturge.content.aspect.AspectIndexHolder;
import com.thaumaturgicconcilium.cult.enchant.CREnchantments;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Development-only headless check of the Thaumaturge side of the mod, run on a dedicated server with
 * {@code -Dthaumaturgicconcilium.cult_compatcheck=<out.json>} ({@code ./gradlew runServer -Pcompatcheck=<out.json>}). Inert otherwise.
 * Once Thaumaturge has built its aspect index it writes facts about every item's aspects, the entity aspects, every
 * research entry, category, scan, spell part and golem material of the mod, a Beheading trial, then stops the server.
 */
@EventBusSubscriber(modid = CultContent.MODID)
public final class CRCompatCheck {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String OUT = System.getProperty("thaumaturgicconcilium.cult_compatcheck");
    private static final String NS = CultContent.MODID;
    private static int ticks;
    private static boolean done;

    private CRCompatCheck() {
    }

    private static final boolean DEV = !String.valueOf(CRCompatCheck.class.getProtectionDomain().getCodeSource().getLocation()).endsWith(".jar");

    /** Dev runs only: says why a wand click on an infusion matrix does or does not start a craft. */
    @SubscribeEvent
    static void matrixClick(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!DEV || !(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || !(level.getBlockEntity(event.getPos()) instanceof com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix be)) {
            return;
        }
        JsonObject o = new JsonObject();
        try {
            java.lang.reflect.Field fa = be.getClass().getDeclaredField("active");
            fa.setAccessible(true);
            java.lang.reflect.Field fj = be.getClass().getDeclaredField("job");
            fj.setAccessible(true);
            o.addProperty("hand", event.getHand().toString());
            o.addProperty("held", BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString());
            o.addProperty("active", (Boolean) fa.get(be));
            o.addProperty("job", fj.get(be) != null);
            o.addProperty("valid_location", com.leclowndu93150.thaumaturge.content.infusion.MatrixEnvironment.validLocation(level, event.getPos()));
            be.refreshSurroundings();   // the matrix caches its pedestal survey; read what tryStartCraft will see
            level.recipeAccess().recipeMap().byType(com.leclowndu93150.thaumaturge.registry.TTRecipeTypes.INFUSION.get()).forEach(h -> {
                if (h.id().identifier().toString().equals(NS + ":infusion/crimson_praetor_helm")) {
                    o.addProperty("praetor_gate", h.value().doesPassGate(event.getEntity()));
                }
            });
            java.lang.reflect.Method staged = be.getClass().getDeclaredMethod("stagedInput", net.minecraft.server.level.ServerLevel.class);
            staged.setAccessible(true);
            com.leclowndu93150.thaumaturge.content.infusion.InfusionInput input = (com.leclowndu93150.thaumaturge.content.infusion.InfusionInput) staged.invoke(be, level);
            o.addProperty("catalyst", BuiltInRegistries.ITEM.getKey(input.catalyst().getItem()) + " " + input.catalyst().getComponentsPatch());
            JsonArray comps = new JsonArray();
            input.components().forEach(st -> comps.add(BuiltInRegistries.ITEM.getKey(st.getItem()) + " " + st.getComponentsPatch()));
            o.add("components", comps);
            com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipeMatcher.Match m =
                    com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipeMatcher.find(level, event.getEntity(), input);
            o.addProperty("match", m == null ? "none" : m.holder().id().identifier() + " locked=" + m.locked()
                    + " jobComponents=" + (m.recipe().jobComponents(input) != null));
            level.getServer().execute(() -> {
                try {
                    LOG.info("CRDEBUG matrix after click: active={} job={}", fa.get(be), fj.get(be) != null);
                } catch (Exception e) {
                    LOG.error("CRDEBUG", e);
                }
            });
        } catch (Throwable t) {
            o.addProperty("error", t.toString());
        }
        LOG.info("CRDEBUG matrix click {}", o);
    }

    private static JsonObject pendingOut;
    private static List<String> pendingFails;
    private static net.minecraft.core.BlockPos altarMatrix;
    private static int altarTicks;

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        if (OUT == null) {
            return;
        }
        if (done) {
            if (pendingOut != null) {
                altarTick(event.getServer());
            }
            return;
        }
        ticks++;
        boolean indexed = AspectIndexHolder.getConcrete() != AspectIndex.EMPTY;
        if (!indexed && ticks < 1200) {
            return;
        }
        done = true;
        MinecraftServer server = event.getServer();
        JsonObject out = new JsonObject();
        out.addProperty("index_built", indexed);
        out.addProperty("ticks_waited", ticks);
        List<String> fails = new ArrayList<>();
        try {
            check(server, out, fails);
        } catch (Throwable t) {
            LOG.error("CRCOMPAT crashed", t);
            fails.add("crashed: " + t);
        }
        if (!indexed) {
            fails.add("aspect index never built");
        }
        if (altarMatrix != null) {
            pendingOut = out;
            pendingFails = fails;
            return;
        }
        finish(server, out, fails);
    }

    /** Runs the started altar craft for up to two minutes, logging its job, then writes the result. */
    private static void altarTick(MinecraftServer server) {
        altarTicks++;
        net.minecraft.server.level.ServerLevel level = server.overworld();
        Object be = level.getBlockEntity(altarMatrix);
        Object job = null;
        try {
            java.lang.reflect.Field fj = be.getClass().getDeclaredField("job");
            fj.setAccessible(true);
            job = fj.get(be);
        } catch (Exception e) {
            LOG.error("CRCOMPAT altar job read", e);
        }
        ItemStack center = level.getBlockEntity(altarMatrix.below(2)) instanceof com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal p ? p.getItem() : ItemStack.EMPTY;
        String cid = BuiltInRegistries.ITEM.getKey(center.getItem()).toString();
        boolean crafted = cid.equals("thaumaturge:crimson_praetor_helm");
        if (altarTicks % 100 == 1 || crafted || altarTicks >= 2400) {
            LOG.info("CRCOMPAT altar t={} job={} center={}", altarTicks, job, cid);
        }
        if (crafted || altarTicks >= 2400) {
            JsonObject o = pendingOut.getAsJsonObject("altar_probe");
            o.addProperty("crafted", crafted);
            o.addProperty("ticks", altarTicks);
            o.addProperty("center_after", cid);
            if (!crafted) {
                pendingFails.add("altar craft of crimson_praetor_helm did not finish: center " + cid + ", job " + job);
            }
            JsonObject out = pendingOut;
            pendingOut = null;
            finish(server, out, pendingFails);
        }
    }

    private static void finish(MinecraftServer server, JsonObject out, List<String> fails) {
        JsonArray f = new JsonArray();
        fails.forEach(f::add);
        out.add("fails", f);
        out.addProperty("result", fails.isEmpty() ? "PASS" : "FAIL");
        try (Writer w = Files.newBufferedWriter(Path.of(OUT), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(out, w);
        } catch (Exception e) {
            LOG.error("CRCOMPAT cannot write {}", OUT, e);
        }
        fails.forEach(s -> LOG.error("CRCOMPAT FAIL {}", s));
        LOG.info("CRCOMPAT RESULT {} ({} fails)", fails.isEmpty() ? "PASS" : "FAIL", fails.size());
        server.halt(false);
    }

    private static String id(ResourceKey<?> key) {
        return key.identifier().toString();
    }

    private static <T> Optional<Registry<T>> reg(MinecraftServer server, ResourceKey<Registry<T>> key) {
        return server.registryAccess().lookup(key);
    }

    private static String fmt(AspectList list) {
        if (list == null) {
            return "none";
        }
        StringBuilder b = new StringBuilder();
        for (AspectInstance a : list.sortedByAmount()) {
            b.append(b.isEmpty() ? "" : " ").append(a.aspect().getRegisteredName()).append('=').append(a.amount());
        }
        return b.toString();
    }

    private static JsonObject lang(Class<?> anchor, String ns) {
        try (InputStream in = anchor.getResourceAsStream("/assets/" + ns + "/lang/en_us.json")) {
            if (in != null) {
                return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception e) {
            LOG.warn("CRCOMPAT cannot read {} lang", ns, e);
        }
        return new JsonObject();
    }

    private static void check(MinecraftServer server, JsonObject out, List<String> fails) {
        JsonObject ours = lang(CRCompatCheck.class, NS);
        JsonObject theirs = lang(AspectDataMaps.class, "thaumaturge");
        java.util.function.Predicate<String> hasLang = k -> ours.has(k) || theirs.has(k);

        // Items: the final aspect index (base data plus what Thaumaturge derives from recipes)
        JsonObject items = new JsonObject();
        JsonArray empty = new JsonArray();
        int count = 0;
        int withAspects = 0;
        for (Map.Entry<ResourceKey<Item>, Item> e : BuiltInRegistries.ITEM.entrySet()) {
            if (!e.getKey().identifier().getNamespace().equals(NS)) {
                continue;
            }
            count++;
            AspectList list = AspectIndexAccess.of(e.getValue());
            AspectList base = e.getValue().builtInRegistryHolder().getData(AspectDataMaps.BASE_ASPECTS);
            if (list == null || list.isEmpty()) {
                // spawn eggs get no aspects, as with Thaumaturge's vanilla eggs
                if (!e.getKey().identifier().getPath().endsWith("_spawn_egg")) {
                    empty.add(id(e.getKey()));
                }
            } else {
                withAspects++;
            }
            JsonObject o = new JsonObject();
            o.addProperty("index", fmt(list));
            o.addProperty("base", fmt(base));
            items.add(id(e.getKey()), o);
            String desc = e.getValue().getDescriptionId();
            if (!hasLang.test(desc)) {
                fails.add("item " + id(e.getKey()) + " has no name (" + desc + ")");
            }
        }
        out.addProperty("items", count);
        out.addProperty("items_with_aspects", withAspects);
        out.add("items_without_aspects", empty);
        out.add("item_aspects", items);
        if (!empty.isEmpty()) {
            fails.add(empty.size() + " of " + count + " items have no aspects");
        }

        // Entity aspects
        JsonObject ents = new JsonObject();
        for (Map.Entry<ResourceKey<EntityType<?>>, EntityType<?>> e : BuiltInRegistries.ENTITY_TYPE.entrySet()) {
            if (!e.getKey().identifier().getNamespace().equals(NS)) {
                continue;
            }
            AspectList list = e.getValue().builtInRegistryHolder().getData(AspectDataMaps.ENTITY_ASPECTS);
            ents.addProperty(id(e.getKey()), fmt(list));
            if (list == null || list.isEmpty()) {
                fails.add("entity " + id(e.getKey()) + " has no aspects");
            }
        }
        out.add("entity_aspects", ents);

        // Recipes loaded (ids) and the research the recipe files name
        Set<String> recipes = new HashSet<>();
        for (RecipeHolder<?> h : server.getRecipeManager().getRecipes()) {
            recipes.add(id(h.id()));
        }
        Set<String> ourRecipes = new HashSet<>();
        for (String r : recipes) {
            if (r.startsWith(NS + ":")) {
                ourRecipes.add(r);
            }
        }
        out.addProperty("recipes_loaded", ourRecipes.size());

        Registry<IResearchEntry> entries = reg(server, IResearchEntry.REGISTRY_KEY).orElse(null);
        if (entries == null) {
            fails.add("research entry registry missing");
            return;
        }
        Set<String> research = new HashSet<>();
        for (Map.Entry<ResourceKey<IResearchEntry>, IResearchEntry> e : entries.entrySet()) {
            research.add(id(e.getKey()));
        }
        // Thaumaturge's own scan keys (ScanKeys) are research once scanned, and required_research may name them
        ResourceKey<Registry<IAspect>> aspectReg = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("thaumaturge", "aspect"));
        reg(server, aspectReg).ifPresent(r -> r.registryKeySet().forEach(k -> research.add(ScanKeys.aspect(k).toString())));

        Set<String> recipeResearchRefs = new HashSet<>();
        var files = server.getResourceManager().listResources("recipe", rl -> rl.getNamespace().equals(NS) && rl.getPath().endsWith(".json"));
        for (var e : files.entrySet()) {
            try (Reader r = e.getValue().openAsReader()) {
                walkResearch(JsonParser.parseReader(r), recipeResearchRefs);
            } catch (Exception ex) {
                fails.add("recipe file " + e.getKey() + " unreadable: " + ex.getMessage());
            }
        }
        for (String ref : recipeResearchRefs) {
            if (!research.contains(ref)) {
                fails.add("a recipe names missing research " + ref);
            }
        }
        out.addProperty("recipe_research_refs", recipeResearchRefs.size());

        // Research entries of ours: files against the registry, then every link and key
        Set<String> entryFiles = new HashSet<>();
        server.getResourceManager().listResources("thaumaturge/research_entry", rl -> rl.getNamespace().equals(NS) && rl.getPath().endsWith(".json"))
                .keySet().forEach(rl -> entryFiles.add(NS + ":" + rl.getPath().substring("thaumaturge/research_entry/".length(), rl.getPath().length() - 5)));
        Set<String> recipesInResearch = new HashSet<>();
        JsonObject entryFacts = new JsonObject();
        int ourEntries = 0;
        for (Map.Entry<ResourceKey<IResearchEntry>, IResearchEntry> e : entries.entrySet()) {
            String rid = id(e.getKey());
            if (!rid.startsWith(NS + ":")) {
                continue;
            }
            ourEntries++;
            IResearchEntry entry = e.getValue();
            JsonObject o = new JsonObject();
            String where = "research " + rid;
            if (!entry.category().isBound()) {
                fails.add(where + ": category not bound");
            } else {
                o.addProperty("category", entry.category().getRegisteredName());
            }
            if (!hasLang.test(entry.nameKey())) {
                fails.add(where + ": no lang for name " + entry.nameKey());
            }
            for (ResearchParent p : entry.parents()) {
                String pid = p.id().toString();
                if (!research.contains(pid)) {
                    fails.add(where + ": parent " + pid + " missing");
                } else if (p.stage() > entries.getValue(p.id()).stages().size()) {
                    fails.add(where + ": parent " + pid + " stage " + p.stage() + " beyond its stages");
                }
            }
            for (Identifier s : entry.siblings()) {
                if (!research.contains(s.toString())) {
                    fails.add(where + ": sibling " + s + " missing");
                }
            }
            if (entry.stages().isEmpty()) {
                fails.add(where + ": no stages");
            }
            int n = 0;
            for (IResearchStage st : entry.stages()) {
                n++;
                String sw = where + " stage " + n;
                if (!hasLang.test(st.textKey())) {
                    fails.add(sw + ": no lang for text " + st.textKey());
                }
                for (Identifier r : st.recipes()) {
                    recipesInResearch.add(r.toString());
                    if (!recipes.contains(r.toString())) {
                        fails.add(sw + ": recipe " + r + " not loaded");
                    }
                }
                checkReqs(st.obtain(), sw + " obtain", fails);
                checkReqs(st.craft(), sw + " craft", fails);
                for (Identifier r : st.requiredResearch()) {
                    if (!research.contains(r.toString())) {
                        fails.add(sw + ": required research " + r + " missing");
                    }
                }
            }
            int a = 0;
            for (ResearchAddendum ad : entry.addenda()) {
                a++;
                String aw = where + " addendum " + a;
                if (!hasLang.test(ad.textKey())) {
                    fails.add(aw + ": no lang for text " + ad.textKey());
                }
                for (Identifier r : ad.recipes()) {
                    recipesInResearch.add(r.toString());
                    if (!recipes.contains(r.toString())) {
                        fails.add(aw + ": recipe " + r + " not loaded");
                    }
                }
                for (Identifier r : ad.requiredResearch()) {
                    if (!research.contains(r.toString())) {
                        fails.add(aw + ": required research " + r + " missing");
                    }
                }
            }
            o.addProperty("stages", entry.stages().size());
            o.addProperty("addenda", entry.addenda().size());
            entryFacts.add(rid, o);
        }
        for (String file : entryFiles) {
            if (!research.contains(file)) {
                fails.add("research file " + file + " did not load");
            }
        }
        out.addProperty("research_files", entryFiles.size());
        out.addProperty("research_loaded", ourEntries);
        out.add("research", entryFacts);
        JsonArray notInResearch = new JsonArray();
        for (String r : new java.util.TreeSet<>(ourRecipes)) {
            if (!recipesInResearch.contains(r)) {
                notInResearch.add(r);
            }
        }
        out.add("recipes_not_shown_in_research", notInResearch);

        // Categories, scans, spell parts, golem materials of ours
        reg(server, IResearchCategory.REGISTRY_KEY).ifPresentOrElse(r -> {
            int c = 0;
            for (Map.Entry<ResourceKey<IResearchCategory>, IResearchCategory> e : r.entrySet()) {
                if (!id(e.getKey()).startsWith(NS + ":")) {
                    continue;
                }
                c++;
                e.getValue().requiredResearch().ifPresent(req -> {
                    if (!research.contains(req.toString())) {
                        fails.add("category " + id(e.getKey()) + ": required research " + req + " missing");
                    }
                });
            }
            out.addProperty("categories", c);
        }, () -> fails.add("research category registry missing"));
        reg(server, ScanEntry.REGISTRY_KEY).ifPresentOrElse(r -> {
            int c = 0;
            for (Map.Entry<ResourceKey<ScanEntry>, ScanEntry> e : r.entrySet()) {
                if (!id(e.getKey()).startsWith(NS + ":")) {
                    continue;
                }
                c++;
                ScanEntry s = e.getValue();
                int size = s.blocks().map(h -> h.size()).orElse(0) + s.items().map(h -> h.size()).orElse(0) + s.entities().map(h -> h.size()).orElse(0);
                if (size == 0) {
                    fails.add("scan " + id(e.getKey()) + " matches nothing");
                }
            }
            out.addProperty("scans", c);
        }, () -> fails.add("scan registry missing"));
        reg(server, SpellPart.REGISTRY_KEY).ifPresentOrElse(r -> {
            JsonArray parts = new JsonArray();
            for (Map.Entry<ResourceKey<SpellPart>, SpellPart> e : r.entrySet()) {
                if (!id(e.getKey()).startsWith(NS + ":")) {
                    continue;
                }
                parts.add(id(e.getKey()));
                if (!hasLang.test(SpellPart.nameKey(e.getKey()))) {
                    fails.add("spell part " + id(e.getKey()) + ": no lang for " + SpellPart.nameKey(e.getKey()));
                }
                if (!hasLang.test(SpellPart.descriptionKey(e.getKey()))) {
                    fails.add("spell part " + id(e.getKey()) + ": no lang for " + SpellPart.descriptionKey(e.getKey()));
                }
            }
            out.add("spell_parts", parts);
        }, () -> fails.add("spell part registry missing"));
        reg(server, GolemMaterial.REGISTRY_KEY).ifPresentOrElse(r -> {
            JsonArray mats = new JsonArray();
            for (Map.Entry<ResourceKey<GolemMaterial>, GolemMaterial> e : r.entrySet()) {
                if (!id(e.getKey()).startsWith(NS + ":")) {
                    continue;
                }
                mats.add(id(e.getKey()));
                for (Identifier req : e.getValue().research()) {
                    if (!research.contains(req.toString())) {
                        fails.add("golem material " + id(e.getKey()) + ": research " + req + " missing");
                    }
                }
                if (e.getValue().base().isEmpty()) {
                    fails.add("golem material " + id(e.getKey()) + ": no base item");
                }
            }
            out.add("golem_materials", mats);
        }, () -> out.addProperty("golem_materials", "registry not found"));

        beheading(server, out, fails);
        spawns(server, out, fails);
        infusionProbe(server, out, fails);
        altarProbe(server, out);
    }

    private static void checkReqs(List<ResearchRequirement> reqs, String where, List<String> fails) {
        for (ResearchRequirement r : reqs) {
            if (r.items().size() == 0) {
                fails.add(where + ": requirement matches no item");
            }
        }
    }

    /** Every string under a key with "research" in its name. */
    private static void walkResearch(JsonElement e, Set<String> into) {
        if (e.isJsonObject()) {
            for (Map.Entry<String, JsonElement> m : e.getAsJsonObject().entrySet()) {
                if (m.getKey().contains("research")) {
                    collectStrings(m.getValue(), into);
                } else {
                    walkResearch(m.getValue(), into);
                }
            }
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> walkResearch(x, into));
        }
    }

    private static void collectStrings(JsonElement e, Set<String> into) {
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            String s = e.getAsString();
            into.add(s.contains(":") ? s : "minecraft:" + s);
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> collectStrings(x, into));
        } else if (e.isJsonObject()) {
            e.getAsJsonObject().entrySet().forEach(m -> collectStrings(m.getValue(), into));
        }
    }

    private static boolean COUNTING_HEADS;
    private static boolean COUNTER_ADDED;
    private static int EVENT_HEADS;

    private static void countHeads(LivingDropsEvent event) {
        if (COUNTING_HEADS) {
            for (ItemEntity d : event.getDrops()) {
                if (d.getItem().is(Items.ZOMBIE_HEAD)) {
                    EVENT_HEADS += d.getItem().getCount();
                }
            }
        }
    }

    /** Forty zombies killed by a fake player with an Execution Axe at Beheading 5: about half should drop heads. */
    private static void beheading(MinecraftServer server, JsonObject out, List<String> fails) {
        ServerLevel level = server.overworld();
        BlockPos at = new BlockPos(0, 200, 0);
        level.getChunk(at);
        FakePlayer fake = FakePlayerFactory.getMinecraft(level);
        ItemStack axe = new ItemStack(CRRegistry.EXECUTION_AXE.get());
        axe.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(CREnchantments.BEHEADING), 5);
        fake.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, axe);
        fake.setPos(at.getX(), at.getY(), at.getZ());
        AABB box = new AABB(at).inflate(16, 260, 16);
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
        COUNTING_HEADS = true;
        EVENT_HEADS = 0;
        if (!COUNTER_ADDED) {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, LivingDropsEvent.class, CRCompatCheck::countHeads);
            COUNTER_ADDED = true;
        }
        int kills = 0;
        for (int i = 0; i < 40; i++) {
            var z = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
            if (z == null) {
                break;
            }
            z.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            level.addFreshEntity(z);
            z.hurtServer(level, level.damageSources().playerAttack(fake), 10000F);
            if (!z.isAlive()) {
                kills++;
            }
        }
        int heads = 0;
        for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (ie.getItem().is(Items.ZOMBIE_HEAD)) {
                heads += ie.getItem().getCount();
            }
            ie.discard();
        }
        COUNTING_HEADS = false;
        // the drop event sees every head; items in a chunk that is not entity-loaded are invisible to the box search
        heads = Math.max(heads, EVENT_HEADS);
        JsonObject o = new JsonObject();
        o.addProperty("kills", kills);
        o.addProperty("zombie_heads", heads);
        out.add("beheading_trial", o);
        if (kills < 40) {
            fails.add("beheading trial killed only " + kills + " of 40");
        } else if (heads < 8 || heads > 32) {
            fails.add("beheading trial dropped " + heads + " heads from 40 kills (expected about 20)");
        }
    }

    /** The Overgrown Taintacle spawns and survives a few ticks of its own goals. */
    private static void spawns(MinecraftServer server, JsonObject out, List<String> fails) {
        ServerLevel level = server.overworld();
        JsonObject o = new JsonObject();
        for (EntityType<?> type : List.of(CRRegistry.OVERGROWN_TAINTACLE.get())) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            Entity e = type.create(level, EntitySpawnReason.COMMAND);
            if (e == null) {
                fails.add("entity " + name + " could not be created");
                continue;
            }
            e.setPos(4.5, 200, 4.5);
            level.addFreshEntity(e);
            try {
                for (int i = 0; i < 20; i++) {
                    e.tick();
                }
                o.addProperty(name, e.isAlive() ? "alive after 20 ticks" : "died");
                if (e instanceof LivingEntity le && le.getHealth() <= 0) {
                    fails.add("entity " + name + " died on its own");
                }
            } catch (Throwable t) {
                fails.add("entity " + name + " crashed while ticking: " + t);
            }
            e.discard();
        }
        out.add("mob_spawns", o);
    }

    /** Feeds every infusion recipe of the mod its own catalyst and components, as Thaumaturge's matrix does, and logs which part fails. */
    private static void infusionProbe(MinecraftServer server, JsonObject out, List<String> fails) {
        JsonObject o = new JsonObject();
        for (RecipeHolder<?> holder : server.getRecipeManager().recipeMap().byType(com.leclowndu93150.thaumaturge.registry.TTRecipeTypes.INFUSION.get())) {
            String rid = holder.id().identifier().toString();
            if (!rid.startsWith(NS + ":")) {
                continue;
            }
            com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipe r = (com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipe) holder.value();
            ItemStack cat = r.catalyst().items().findFirst().map(h -> new ItemStack(h)).orElse(ItemStack.EMPTY);
            List<ItemStack> comps = new ArrayList<>();
            net.minecraft.util.context.ContextMap ctx = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(server.overworld());
            r.components().forEach(ing -> comps.add(ing.display().resolveForFirstStack(ctx)));
            com.leclowndu93150.thaumaturge.content.infusion.InfusionInput input = new com.leclowndu93150.thaumaturge.content.infusion.InfusionInput(cat, comps);
            boolean catOk = r.catalyst().test(cat);
            boolean compsOk = r.matchComponents(comps) != null;
            boolean matches = r.matches(input, server.overworld());
            String line = "catalyst " + BuiltInRegistries.ITEM.getKey(cat.getItem()) + " " + catOk + ", components " + comps.size() + " " + compsOk + ", matches " + matches
                    + ", gate " + r.researchGate().map(Object::toString).orElse("none") + ", result " + BuiltInRegistries.ITEM.getKey(r.resultItem().getItem());
            o.addProperty(rid, line);
            LOG.info("CRCOMPAT infusion {} {}", rid, line);
            if (!matches) {
                fails.add("infusion " + rid + " does not match its own inputs: " + line);
            }
        }
        out.add("infusion_probe", o);
    }

    /** Builds the playtest's praetor helm altar with the same commands and logs what the real matrix reads and matches. */
    private static void altarProbe(MinecraftServer server, JsonObject out) {
        JsonObject o = new JsonObject();
        try {
            net.minecraft.server.level.ServerLevel level = server.overworld();
            net.minecraft.commands.CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput();
            int x = 80, y = 200, z = 80;
            List<String> cmds = new ArrayList<>(List.of("forceload add 72 72 88 88",
                    "fill 72 200 72 88 203 88 minecraft:air",
                    "setblock 80 200 80 thaumaturge:pedestal_arcane", "setblock 80 202 80 thaumaturge:infusion_matrix",
                    "setblock 79 200 79 thaumaturge:pillar_arcane[facing=north]", "setblock 79 200 81 thaumaturge:pillar_arcane[facing=west]",
                    "setblock 81 200 79 thaumaturge:pillar_arcane[facing=east]", "setblock 81 200 81 thaumaturge:pillar_arcane[facing=south]"));
            int[][] ring = {{-3, -3}, {0, -3}, {3, -3}, {-3, 0}, {3, 0}};
            for (int[] r : ring) {
                cmds.add("setblock " + (x + r[0]) + " 200 " + (z + r[1]) + " thaumaturge:pedestal_arcane");
                cmds.add("data merge block " + (x + r[0]) + " 200 " + (z + r[1]) + " {Item:{id:\"thaumaturgicconcilium:crimson_plate\",count:1}}");
            }
            for (int[] k : new int[][] {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
                cmds.add("setblock " + (x + k[0]) + " 200 " + (z + k[1]) + " minecraft:skeleton_skull");
            }
            String[] asp = {"thaumaturge:aversio", "thaumaturge:metallum", "thaumaturge:praemunio"};
            for (int i = 0; i < asp.length; i++) {
                cmds.add("setblock " + (x + 5) + " 200 " + (z - 3 + i) + " thaumaturge:jar_normal{Aspect:\"" + asp[i] + "\",Amount:64}");
            }
            cmds.add("data merge block 80 200 80 {Item:{id:\"thaumaturge:crimson_plate_helm\",count:1}}");
            for (String c : cmds) {
                server.getCommands().performPrefixedCommand(src, c);
            }
            net.minecraft.core.BlockPos mpos = new net.minecraft.core.BlockPos(x, y + 2, z);
            Object be = level.getBlockEntity(mpos);
            o.addProperty("matrix_be", be == null ? "none" : be.getClass().getName());
            o.addProperty("valid_location", com.leclowndu93150.thaumaturge.content.infusion.MatrixEnvironment.validLocation(level, mpos));
            java.lang.reflect.Method staged = be.getClass().getDeclaredMethod("stagedInput", net.minecraft.server.level.ServerLevel.class);
            staged.setAccessible(true);
            com.leclowndu93150.thaumaturge.content.infusion.InfusionInput input = (com.leclowndu93150.thaumaturge.content.infusion.InfusionInput) staged.invoke(be, level);
            o.addProperty("catalyst", BuiltInRegistries.ITEM.getKey(input.catalyst().getItem()).toString() + " " + input.catalyst().getComponentsPatch());
            JsonArray comps = new JsonArray();
            input.components().forEach(st -> comps.add(BuiltInRegistries.ITEM.getKey(st.getItem()) + " " + st.getComponentsPatch()));
            o.add("components", comps);
            net.neoforged.neoforge.common.util.FakePlayer fp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
            com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipeMatcher.Match m =
                    com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipeMatcher.find(level, fp, input);
            o.addProperty("match", m == null ? "none" : m.holder().id().identifier() + " locked=" + m.locked()
                    + " jobComponents=" + (m.recipe().jobComponents(input) != null));
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(fp).withSuppressedOutput(),
                    "tt research @s grant thaumaturgicconcilium:praetor_armor");
            com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix matrix = (com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix) be;
            matrix.onRightClick(level, fp);
            matrix.onRightClick(level, fp);
            java.lang.reflect.Field fj = be.getClass().getDeclaredField("job");
            fj.setAccessible(true);
            o.addProperty("job_started", fj.get(be) != null);
            o.addProperty("gate_after_grant", m != null && m.recipe().doesPassGate(fp));
            altarMatrix = mpos;
        } catch (Throwable t) {
            o.addProperty("error", t.toString());
        }
        LOG.info("CRCOMPAT altar {}", o);
        out.add("altar_probe", o);
    }
}
