package com.thaumaturgicconcilium.compat.bases;

import com.leclowndu93150.thaumaturge.api.aspect.AspectDataMaps;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.casters.CasterManager;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Self-test checks for the Casting Bracelets, run only when Thaumic Bases is loaded: each bracelet is registered with its
 * cap and staff core as default parts and the right capacity, has aspects, borrows a partner core that exists, has its
 * recipe exactly when its partner mods are loaded, the research loads, and a cast's cooldown is halved.
 */
public final class BraceletSelfTest {
    private BraceletSelfTest() {
    }

    public static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        ModList mods = ModList.get();
        boolean tainted = mods.isLoaded("taintedmagic");
        // name -> capacity, borrowed core, recipe expected
        Map<String, Object[]> want = new LinkedHashMap<>();
        want.put("infernal", new Object[] {35, "forsakenmagic:infernal", true});
        want.put("tainted", new Object[] {35, "forsakenmagic:tainted", true});
        want.put("blood", new Object[] {50, "forsakenmagic:blood_staff", mods.isLoaded("neovitae")});
        want.put("witchwood", new Object[] {50, "forsakenmagic:witchwood_staff", mods.isLoaded("arsmagicalegacy")});
        if (tainted) {
            want.put("warpwood", new Object[] {90, "taintedmagic:warpwood_staff", true});
        }
        boolean warpwood = BuiltInRegistries.ITEM.containsKey(ThaumaturgicConcilium.id("casting_bracelet_warpwood"));
        check.check("bracelets_registered", BasesContent.bracelets().size() == want.size() && warpwood == tainted,
                BasesContent.bracelets().size() + "/" + want.size() + " bracelets, warpwood=" + warpwood + " tainted magic=" + tainted);

        var rods = level.registryAccess().registryOrThrow(WandRod.REGISTRY_KEY);
        var recipes = level.getRecipeManager();
        List<String> parts = new ArrayList<>();
        List<String> aspects = new ArrayList<>();
        List<String> borrowed = new ArrayList<>();
        List<String> recipeOk = new ArrayList<>();
        for (Map.Entry<String, Object[]> e : want.entrySet()) {
            String name = e.getKey();
            var item = BuiltInRegistries.ITEM.get(ThaumaturgicConcilium.id("casting_bracelet_" + name));
            WandParts p = new ItemStack(item).get(TTDataComponents.WAND_PARTS.get());
            if (item instanceof BraceletItem bracelet && p != null && p.rod().capacity() == (int) e.getValue()[0] && p.rod().staff() && !p.sceptre()
                    && bracelet.isStaff(new ItemStack(item))) {
                parts.add(name);
            }
            var a = item.builtInRegistryHolder().getData(AspectDataMaps.BASE_ASPECTS);
            if (a != null && !a.isEmpty()) {
                aspects.add(name);
            }
            // The bracelet's own lookup: a core its mod has retired still leads to the one that took its place.
            if (rods.getOptional(ResourceLocation.parse((String) e.getValue()[1])).isPresent()) {
                borrowed.add(name);
            }
            boolean has = recipes.byKey(ThaumaturgicConcilium.id("infusion/casting_bracelet_" + name)).isPresent();
            if (has == (boolean) e.getValue()[2]) {
                recipeOk.add(name);
            }
        }
        int n = want.size();
        check.check("bracelets_default_parts", parts.size() == n, parts.size() + "/" + n + " staff parts with the right capacity " + parts);
        check.check("bracelets_aspects", aspects.size() == n, aspects.size() + "/" + n + " " + aspects);
        check.check("bracelets_borrow_partner_core", borrowed.size() == n, borrowed.size() + "/" + n + " " + borrowed);
        check.check("bracelets_recipes_match_partners", recipeOk.size() == n, recipeOk.size() + "/" + n + " " + recipeOk);
        boolean research = level.registryAccess().registry(IResearchEntry.REGISTRY_KEY)
                .map(r -> r.containsKey(ThaumaturgicConcilium.id("infernal_bracelet"))).orElse(false);
        check.check("bracelets_research", research, "infernal_bracelet entry loaded=" + research);

        var fake = FakePlayerFactory.getMinecraft(level);
        CasterManager.setCooldown(fake, 40);
        float before = CasterManager.getCooldown(fake);
        BasesContent.halveCooldown(fake);
        float after = CasterManager.getCooldown(fake);
        CasterManager.setCooldown(fake, 0);
        check.check("bracelets_halve_cooldown", before > 0 && Math.abs(after * 2 - before) < 0.11F, "cooldown " + before + "s to " + after + "s");
    }
}
