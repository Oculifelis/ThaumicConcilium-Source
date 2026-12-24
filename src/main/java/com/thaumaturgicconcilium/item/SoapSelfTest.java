package com.thaumaturgicconcilium.item;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.IResearchStage;
import com.leclowndu93150.thaumaturge.api.research.KnowledgeReward;
import com.leclowndu93150.thaumaturge.api.research.ResearchParent;
import com.leclowndu93150.thaumaturge.api.warp.IPlayerWarp;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.recipe.crucible.CrucibleRecipe;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.mojang.authlib.GameProfile;
import com.thaumaturgicconcilium.TCRegistry;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Checks the two washing soaps on a fake player: each wash outcome with the roll forced to hit or miss, the chance sums,
 * the scrub timing (letting go at the threshold does nothing, holding on ends the use one tick past it and washes once),
 * stack use, and that the recipes, research entries and aspects load as generated. Runs in one server tick at a spot
 * high above the world spawn, which it leaves as it found it.
 */
public final class SoapSelfTest {
    private static final String NS = "thaumaturgicconcilium";

    private final ServerLevel level;
    private final CrimsonSelfTest.Check check;
    private final FakePlayer player;
    private final BlockPos spot;

    private SoapSelfTest(ServerLevel level, CrimsonSelfTest.Check check) {
        this.level = level;
        this.check = check;
        this.player = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes((NS + ":soap_test").getBytes()), "tc_soap_test"));
        BlockPos spawn = level.getSharedSpawnPos();
        this.spot = new BlockPos(spawn.getX(), (level.getMaxBuildHeight() - 1) - 4, spawn.getZ());
    }

    public static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        new SoapSelfTest(level, check).all();
    }

    private void all() {
        BlockState was = level.getBlockState(spot);
        try {
            washes();
            chances();
            timing();
            stack();
            data();
        } finally {
            level.setBlock(spot, was, Block.UPDATE_CLIENTS);
            player.removeAllEffects();
            WarpHelper.getWarp(player).clear();
        }
    }

    // ---------------------------------------------------------------- setup

    private void reset(int normal, int temporary, int permanent, boolean ward, boolean fluid) {
        player.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        player.removeAllEffects();
        if (ward) {
            player.addEffect(new MobEffectInstance(TTMobEffects.WARP_WARD, 600));
        }
        level.setBlock(spot, fluid ? TTBlocks.PURIFYING_FLUID.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        IPlayerWarp warp = WarpHelper.getWarp(player);
        warp.clear();
        warp.set(WarpType.NORMAL, normal);
        warp.set(WarpType.TEMPORARY, temporary);
        warp.set(WarpType.PERMANENT, permanent);
    }

    private static ItemStack soap(Item item, int count, Float chance) {
        ItemStack stack = new ItemStack(item, count);
        if (chance != null) {
            stack.set(TCRegistry.SOAP.get(), WashingSoapItem.stats(stack).withChance(chance));
        }
        return stack;
    }

    private String warp() {
        IPlayerWarp w = WarpHelper.getWarp(player);
        return "normal " + w.get(WarpType.NORMAL) + ", temporary " + w.get(WarpType.TEMPORARY) + ", permanent " + w.get(WarpType.PERMANENT);
    }

    private boolean warpIs(int normal, int temporary, int permanent) {
        IPlayerWarp w = WarpHelper.getWarp(player);
        return w.get(WarpType.NORMAL) == normal && w.get(WarpType.TEMPORARY) == temporary && w.get(WarpType.PERMANENT) == permanent;
    }

    /** Finishes a scrub by releasing one tick past the threshold; returns whether the stack lost exactly one. */
    private boolean finish(ItemStack stack) {
        int before = stack.getCount();
        int remaining = stack.getUseDuration(player) - WashingSoapItem.stats(stack).scrubTicks() - 1;
        stack.getItem().releaseUsing(stack, level, player, remaining);
        return stack.getCount() == before - 1;
    }

    // ---------------------------------------------------------------- the washes

    private void washes() {
        Item alpha = TCRegistry.SANITIZING_SOAP_ALPHA.get();
        Item beta = TCRegistry.SANITIZING_SOAP_BETA.get();

        reset(5, 4, 2, false, false);
        boolean used = finish(soap(alpha, 1, 0.0F));
        check.check("soap_alpha_miss", used && warpIs(4, 0, 2), warp() + (used ? "" : ", soap not used"));

        reset(5, 4, 2, false, false);
        used = finish(soap(alpha, 1, 1.0F));
        check.check("soap_alpha_hit", used && warpIs(3, 0, 2), warp() + (used ? "" : ", soap not used"));

        reset(5, 0, 2, true, true);
        boolean sure = WashingSoapItem.chance(player, SoapStats.ALPHA) >= 1.0F;
        used = finish(soap(alpha, 1, null));
        check.check("soap_alpha_ward_and_fluid", sure && used && warpIs(1, 0, 2), warp() + ", sure " + sure);

        reset(1, 0, 2, false, false);
        used = finish(soap(alpha, 1, 1.0F));
        check.check("soap_alpha_last_point", used && warpIs(0, 0, 2), warp());

        reset(3, 1, 3, false, false);
        used = finish(soap(beta, 1, 1.0F));
        check.check("soap_beta_hit", used && warpIs(5, 1, 2), warp());

        reset(3, 1, 3, false, false);
        used = finish(soap(beta, 1, 0.0F));
        check.check("soap_beta_miss", used && warpIs(3, 3, 3), warp());

        reset(3, 1, 0, false, false);
        ItemStack kept = soap(beta, 1, 1.0F);
        finish(kept);
        check.check("soap_beta_no_permanent", kept.getCount() == 1 && warpIs(3, 1, 0), warp() + ", soaps left " + kept.getCount());
    }

    private void chances() {
        String got = "";
        boolean ok = true;
        float[][] want = {{0.50F, 0.75F, 1.00F}, {0.10F, 0.25F, 0.40F}};
        SoapStats[] stats = {SoapStats.ALPHA, SoapStats.BETA};
        for (int i = 0; i < 2; i++) {
            reset(0, 0, 0, false, false);
            float base = WashingSoapItem.chance(player, stats[i]);
            reset(0, 0, 0, true, false);
            float ward = WashingSoapItem.chance(player, stats[i]);
            reset(0, 0, 0, true, true);
            float both = WashingSoapItem.chance(player, stats[i]);
            reset(0, 0, 0, false, true);
            float fluid = WashingSoapItem.chance(player, stats[i]);
            ok &= near(base, want[i][0]) && near(ward, want[i][1]) && near(fluid, want[i][1]) && near(both, want[i][2]);
            got += String.format("%s %.2f/%.2f/%.2f/%.2f; ", stats[i].mode(), base, ward, fluid, both);
        }
        check.check("soap_chances", ok, got);
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 1.0E-4F;
    }

    // ---------------------------------------------------------------- timing and stacks

    private void timing() {
        for (Item item : List.of(TCRegistry.SANITIZING_SOAP_ALPHA.get(), TCRegistry.SANITIZING_SOAP_BETA.get())) {
            String name = BuiltInRegistries.ITEM.getKey(item).getPath();
            SoapStats stats = WashingSoapItem.stats(new ItemStack(item));

            // letting go after exactly scrub_ticks does nothing
            reset(3, 0, 3, false, false);
            ItemStack early = soap(item, 1, 1.0F);
            int dur = early.getUseDuration(player);
            early.getItem().releaseUsing(early, level, player, dur - stats.scrubTicks());
            boolean nothing = early.getCount() == 1 && warpIs(3, 0, 3);
            check.check("soap_release_early_" + name, nothing, "let go at " + stats.scrubTicks() + ": " + warp() + ", count " + early.getCount());

            // holding on: the use ends by itself one tick past scrub_ticks and washes once
            reset(3, 0, 3, false, false);
            ItemStack held = soap(item, 3, 1.0F);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            int ticks = 0;
            int endedAt = -1;
            try {
                Method tick = LivingEntity.class.getDeclaredMethod("updatingUsingItem");
                tick.setAccessible(true);
                while (player.isUsingItem() && ticks < dur + 5) {
                    int scrubbed = dur - player.getUseItemRemainingTicks();
                    tick.invoke(player);
                    ticks++;
                    if (!player.isUsingItem()) {
                        endedAt = scrubbed;
                    }
                }
            } catch (ReflectiveOperationException e) {
                check.check("soap_hold_" + name, false, "could not tick the use: " + e);
                continue;
            }
            ItemStack left = player.getMainHandItem();
            boolean onePast = endedAt == stats.scrubTicks() + 1;
            boolean washedOnce = left.getCount() == 2;
            boolean alphaWash = item != TCRegistry.SANITIZING_SOAP_ALPHA.get() || warpIs(1, 0, 3);
            boolean betaWash = item != TCRegistry.SANITIZING_SOAP_BETA.get() || warpIs(5, 0, 2);
            check.check("soap_hold_" + name, onePast && washedOnce && alphaWash && betaWash,
                    "use ended at scrub tick " + endedAt + " after " + ticks + " ticks, count " + left.getCount() + ", " + warp());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private void stack() {
        reset(2, 0, 0, false, false);
        ItemStack three = soap(TCRegistry.SANITIZING_SOAP_ALPHA.get(), 3, 0.0F);
        finish(three);
        int max = new ItemStack(TCRegistry.SANITIZING_SOAP_BETA.get()).getMaxStackSize();
        check.check("soap_stack_of_three", three.getCount() == 2 && max == 64, "count " + three.getCount() + ", max stack " + max);
    }

    // ---------------------------------------------------------------- recipes, research, aspects

    private void data() {
        recipe("sanitizing_soap_alpha", "thaumaturge:sanity_soap", Map.of(TTAspects.VICTUS, 16, TTAspects.ORDO, 32));
        recipe("sanitizing_soap_beta", NS + ":sanitizing_soap_alpha",
                Map.of(TTAspects.ALIENIS, 16, TTAspects.PERMUTATIO, 32, TTAspects.VICTUS, 32));
        // both soaps share one research entry (joined in 0.8.2)
        research("sanitizing_soap_alpha", "thaumaturge:sane_soap", List.of(TTAspects.VICTUS, TTAspects.ORDO));
        // Thaumaturge builds the shared index on a server tick after start, later than this test, so build it here
        com.leclowndu93150.thaumaturge.api.aspect.IAspectIndex index = AspectIndexAccess.index();
        if (index == null || AspectIndexAccess.of(TCRegistry.SANITIZING_SOAP_ALPHA.get()).isEmpty()) {
            index = com.leclowndu93150.thaumaturge.content.aspect.AspectIndexBuilder.build(
                    level.getServer().getRecipeManager(), level.registryAccess());
        }
        for (Item item : List.of(TCRegistry.SANITIZING_SOAP_ALPHA.get(), TCRegistry.SANITIZING_SOAP_BETA.get())) {
            AspectList list = index.of(item);
            check.check("soap_aspects_" + BuiltInRegistries.ITEM.getKey(item).getPath(), !list.isEmpty(), String.valueOf(list));
        }
    }

    private void recipe(String id, String catalyst, Map<ResourceKey<IAspect>, Integer> essentia) {
        String name = "soap_recipe_" + id;
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath(NS, "crucible/" + id);
        Optional<RecipeHolder<?>> holder = level.getServer().getRecipeManager().byKey(key);
        if (holder.isEmpty() || !(holder.get().value() instanceof CrucibleRecipe r)) {
            check.check(name, false, "missing or not a crucible recipe");
            return;
        }
        Item cat = BuiltInRegistries.ITEM.get(ResourceLocation.parse(catalyst));
        boolean catOk = r.catalyst().test(new ItemStack(cat));
        boolean essOk = r.aspects().size() == essentia.size()
                && essentia.entrySet().stream().allMatch(e -> r.aspects().amountOf(e.getKey(), level.registryAccess()) == e.getValue());
        boolean gateOk = r.researchGate().map(g -> g.entry().equals(ResourceLocation.fromNamespaceAndPath(NS, "sanitizing_soap_alpha"))).orElse(false);
        ItemStack out = r.getResultItem(level.registryAccess());
        boolean outOk = out.getItem() == BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, id))
                && out.getCount() == 1;
        check.check(name, catOk && essOk && gateOk && outOk,
                "catalyst " + catOk + ", essentia " + r.aspects() + ", gate " + gateOk + ", result " + outOk);
    }

    private void research(String id, String parent, List<ResourceKey<IAspect>> notes) {
        String name = "soap_research_" + id;
        Optional<IResearchEntry> found = level.registryAccess().registryOrThrow(IResearchEntry.REGISTRY_KEY)
                .getOptional(ResourceLocation.fromNamespaceAndPath(NS, id));
        if (found.isEmpty()) {
            check.check(name, false, "missing");
            return;
        }
        IResearchEntry e = found.get();
        boolean cat = e.category().is(ResourceLocation.fromNamespaceAndPath(NS, "concilium"));
        boolean parents = e.parents().stream().map(ResearchParent::id).collect(Collectors.toSet()).equals(java.util.Set.of(ResourceLocation.parse(parent)));
        List<IResearchStage> stages = e.stages();
        boolean stageOk = stages.size() == 2;
        if (stageOk) {
            List<KnowledgeReward> need = stages.get(0).requiredKnowledge();
            stageOk = need.size() == 1 && need.get(0).amount() == 1 && need.get(0).category().is(ResourceLocation.parse("thaumaturge:alchemy"))
                    && stages.get(1).recipes().equals(List.of(ResourceLocation.fromNamespaceAndPath(NS, "crucible/sanitizing_soap_alpha"),
                            ResourceLocation.fromNamespaceAndPath(NS, "crucible/sanitizing_soap_beta")));
        }
        boolean noteOk = e.noteAspects().size() == notes.size()
                && notes.stream().allMatch(a -> e.noteAspects().amountOf(a, level.registryAccess()) == 1);
        boolean icon = !e.icons().isEmpty();
        check.check(name, cat && parents && stageOk && noteOk && e.complexity() == 2 && icon,
                "category " + cat + ", parents " + parents + ", stages " + stageOk + ", notes " + e.noteAspects()
                        + ", complexity " + e.complexity() + ", icon " + icon);
    }
}
