package com.thaumaturgicconcilium.mixin;

import com.leclowndu93150.thaumaturge.api.recipe.ResearchGated;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A smithing recipe gated by a Thaumaturge research ({@link com.thaumaturgicconcilium.item.ResearchSmithingRecipe})
 * shows no result to a player without that research. The result is only worked out on the server.
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {
    private SmithingMenuMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slots) {
        super(type, id, inventory, access, slots);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void thaumaturgicconcilium$researchGate(CallbackInfo ci) {
        RecipeHolder<?> used = resultSlots.getRecipeUsed();
        if (used != null && used.value() instanceof ResearchGated gated && !resultSlots.getItem(0).isEmpty()
                && !gated.doesPassGate(player)) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            resultSlots.setRecipeUsed(null);
        }
    }
}
