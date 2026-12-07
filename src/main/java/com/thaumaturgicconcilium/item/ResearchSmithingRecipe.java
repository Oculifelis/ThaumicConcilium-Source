package com.thaumaturgicconcilium.item;

import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGated;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgicconcilium.TCRegistry;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.level.Level;

/**
 * A smithing transform (the vanilla {@code minecraft:smithing_transform} fields: template, base, addition, result) that
 * only gives its result to a player who has the Thaumaturge research in {@code research}. The research check runs in
 * {@code SmithingMenuMixin}, since a smithing recipe never sees the player.
 */
public final class ResearchSmithingRecipe implements SmithingRecipe, ResearchGated {
    public static final MapCodec<ResearchSmithingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.optionalFieldOf("template", Ingredient.EMPTY).forGetter(r -> r.template),
            Ingredient.CODEC.fieldOf("base").forGetter(r -> r.base),
            Ingredient.CODEC.optionalFieldOf("addition", Ingredient.EMPTY).forGetter(r -> r.addition),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research)).apply(i, ResearchSmithingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchSmithingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.template,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.addition,
            ItemStack.STREAM_CODEC, r -> r.result,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.research, ResearchSmithingRecipe::new);
    public static final RecipeSerializer<ResearchSmithingRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<ResearchSmithingRecipe> codec() {
            return MAP_CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ResearchSmithingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    private final Ingredient template;
    private final Ingredient base;
    private final Ingredient addition;
    private final ItemStack result;
    private final Optional<ResearchGate> research;
    private final SmithingTransformRecipe transform;

    public ResearchSmithingRecipe(Ingredient template, Ingredient base, Ingredient addition, ItemStack result, Optional<ResearchGate> research) {
        this.template = template;
        this.base = base;
        this.addition = addition;
        this.result = result;
        this.research = research;
        this.transform = new SmithingTransformRecipe(template, base, addition, result);
    }

    @Override
    public Optional<ResearchGate> researchGate() {
        return research;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return transform.matches(input, level);
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        return transform.assemble(input, registries);
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return transform.getResultItem(registries);
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return transform.isTemplateIngredient(stack);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return transform.isBaseIngredient(stack);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return transform.isAdditionIngredient(stack);
    }

    @Override
    public boolean isIncomplete() {
        return transform.isIncomplete();
    }

    @Override
    public RecipeSerializer<ResearchSmithingRecipe> getSerializer() {
        return TCRegistry.RESEARCH_SMITHING_RECIPE.get();
    }
}
