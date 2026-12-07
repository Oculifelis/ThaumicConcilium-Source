package com.thaumaturgicconcilium.cult.compat;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.thaumaturgicconcilium.cult.infusion.InfusionEnchantingRecipe;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * JEI: the infusion enchantments (Beheading, Chameleon, Vis Attunement) and information pages for the loot-only
 * cultist gear. Every other recipe is a Thaumaturge or vanilla type, which those already show. Loaded only with JEI.
 */
@JeiPlugin
public final class CRJeiPlugin implements IModPlugin {
    private static final IRecipeType<JeiKit.Conversion> INFUSION_ENCHANTING =
            JeiKit.type(CultContent.id("infusion_enchanting"));

    @Override
    public Identifier getPluginUid() {
        return CultContent.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new JeiKit.ConversionCategory(registration.getJeiHelpers().getGuiHelper(),
                INFUSION_ENCHANTING, Component.translatable("jei.thaumaturgicconcilium.infusion_enchanting"), Items.ENCHANTED_BOOK));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        JeiKit.stations(registration, INFUSION_ENCHANTING, TTItems.INFUSION_MATRIX.get());
    }

    private static List<ItemStack> stacks(Ingredient ingredient) {
        return ingredient.items().map(ItemStack::new).toList();
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(INFUSION_ENCHANTING, JeiKit.recipes(CRRegistry.INFUSION_ENCHANTING.get()).stream()
                .<JeiKit.Conversion>map(holder -> {
                    InfusionEnchantingRecipe r = holder.value();
                    JeiKit.Builder b = JeiKit.Conversion.builder().in(stacks(r.catalyst()));
                    r.components().forEach(c -> b.in(stacks(c)));
                    ItemStack[] out = stacks(r.catalyst()).stream().map(s -> {
                        ItemStack e = s.copy();
                        e.enchant(r.enchantment(), 1);
                        return e;
                    }).toArray(ItemStack[]::new);
                    return b.station(TTItems.INFUSION_MATRIX.get()).aspects(r.aspects()).out(out)
                            .note(Component.translatable("jei.thaumaturgicconcilium.infusion_enchanting.note")).build();
                }).toList());
        JeiKit.infoPages(registration, CultContent.MODID);
    }
}
