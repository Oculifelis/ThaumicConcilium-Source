package com.thaumaturgicconcilium.item;

import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGated;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgicconcilium.TCRegistry;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/**
 * A smithing transform (the vanilla {@code minecraft:smithing_transform} fields: template, base, addition, result) that
 * only gives its result to a player who has the Thaumaturge research in {@code research}. The research check runs in
 * {@code SmithingMenuMixin}, since a smithing recipe never sees the player.
 */
public final class ResearchSmithingRecipe implements SmithingRecipe, ResearchGated {
    public static final MapCodec<ResearchSmithingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SmithingTransformRecipe.MAP_CODEC.forGetter(r -> r.transform),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research)).apply(i, ResearchSmithingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchSmithingRecipe> STREAM_CODEC = StreamCodec.composite(
            SmithingTransformRecipe.STREAM_CODEC, r -> r.transform,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.research, ResearchSmithingRecipe::new);
    public static final RecipeSerializer<ResearchSmithingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final SmithingTransformRecipe transform;
    private final Optional<ResearchGate> research;

    public ResearchSmithingRecipe(SmithingTransformRecipe transform, Optional<ResearchGate> research) {
        this.transform = transform;
        this.research = research;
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
    public ItemStack assemble(SmithingRecipeInput input) {
        return transform.assemble(input);
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return transform.templateIngredient();
    }

    @Override
    public Ingredient baseIngredient() {
        return transform.baseIngredient();
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return transform.additionIngredient();
    }

    @Override
    public boolean showNotification() {
        return transform.showNotification();
    }

    @Override
    public String group() {
        return transform.group();
    }

    @Override
    public PlacementInfo placementInfo() {
        return transform.placementInfo();
    }

    @Override
    public List<RecipeDisplay> display() {
        return transform.display();
    }

    @Override
    public RecipeSerializer<ResearchSmithingRecipe> getSerializer() {
        return TCRegistry.RESEARCH_SMITHING_RECIPE.get();
    }
}
