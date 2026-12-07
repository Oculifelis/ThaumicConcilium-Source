package com.thaumaturgicconcilium.cult.golem;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NCR's golem materials (Dark Golemancy) for Thaumaturge's golem press. Numbers are NCR's: health, armour and damage in
 * half points, the body block, a simple mechanism, and the starting traits.
 */
public final class CRGolems {
    public static final DeferredRegister<GolemMaterial> MATERIALS = DeferredRegister.create(GolemMaterial.REGISTRY_KEY, CultContent.MODID);

    /** Crimson plate: 22 health, 9 armour, 3 damage; light and fireproof. */
    public static final DeferredHolder<GolemMaterial, GolemMaterial> CULT_PLATE = MATERIALS.register("cult_plate",
            () -> new GolemMaterial(List.of(CultContent.id("golem_mat_cult_plate")),
                    CultContent.id("textures/block/golem_crimson_plate.png"), 4342338, 22, 9, 3,
                    () -> new ItemStack(CRRegistry.CRIMSON_PLATE.get()), () -> new ItemStack(TTItems.MECHANISM_SIMPLE.get()),
                    List.of(TTGolemTraits.LIGHT, TTGolemTraits.FIREPROOF)));
    /** Flesh: 2 health, no armour, 1 damage; mends itself. */
    public static final DeferredHolder<GolemMaterial, GolemMaterial> FLESH = MATERIALS.register("flesh",
            () -> new GolemMaterial(List.of(CultContent.id("golem_mat_flesh")),
                    net.minecraft.resources.ResourceLocation.parse("thaumaturge:textures/block/flesh_block.png"), 13474967, 2, 0, 1,
                    () -> new ItemStack(TTBlocks.FLESH_BLOCK.get()), () -> new ItemStack(TTItems.MECHANISM_SIMPLE.get()),
                    List.of(TTGolemTraits.REPAIR)));
    /** Magic tallow: 14 health, 4 armour, 3 damage; no traits. */
    public static final DeferredHolder<GolemMaterial, GolemMaterial> TALLOW = MATERIALS.register("tallow",
            () -> new GolemMaterial(List.of(CultContent.id("golem_mat_tallow")),
                    net.minecraft.resources.ResourceLocation.parse("thaumaturge:textures/block/tallow_block.png"), 12823156, 14, 4, 3,
                    () -> new ItemStack(TTBlocks.TALLOW_BLOCK.get()), () -> new ItemStack(TTItems.MECHANISM_SIMPLE.get()),
                    List.of()));

    private CRGolems() {
    }

    public static void register(IEventBus bus) {
        MATERIALS.register(bus);
    }
}
