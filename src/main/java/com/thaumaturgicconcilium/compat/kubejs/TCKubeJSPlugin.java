package com.thaumaturgicconcilium.compat.kubejs;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;

/**
 * KubeJS support. KubeJS finds this class through {@code kubejs.plugins.txt}; nothing else in the mod touches it, so
 * the mod runs the same without KubeJS. The recipe schemas themselves are data, in
 * {@code data/thaumaturgicconcilium/kubejs/recipe_schema/}; this class adds the two key types they use:
 * {@code thaumaturgicconcilium:aspects} (an aspect list) and {@code thaumaturgicconcilium:research} (a research gate).
 */
public class TCKubeJSPlugin implements KubeJSPlugin {
    @Override
    public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
        registry.unit(Aspects.TYPE, Aspects.INSTANCE);
        registry.unit(Research.TYPE, Research.INSTANCE);
    }

    private static JsonElement json(RecipeScriptContext cx, Object from) {
        return from instanceof JsonElement j ? j : JsonUtils.of(cx.cx(), from);
    }

    /** Aspect amounts: {ignis: 60, aversio: 60} or the codec's own list form. */
    public static final class Aspects implements RecipeComponent<JsonElement> {
        public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(ThaumaturgicConcilium.id("aspects"));
        public static final Aspects INSTANCE = new Aspects();

        @Override
        public ResourceKey<RecipeComponentType<?>> type() {
            return TYPE;
        }

        @Override
        public Codec<JsonElement> codec() {
            return ExtraCodecs.JSON;
        }

        @Override
        public TypeInfo typeInfo() {
            return TypeInfo.OBJECT;
        }

        @Override
        public JsonElement wrap(RecipeScriptContext cx, Object from) {
            return TCKubeJSJson.aspects(json(cx, from));
        }

        @Override
        public boolean isEmpty(JsonElement value) {
            return value == null || value.isJsonNull() || value.isJsonArray() && value.getAsJsonArray().isEmpty();
        }

        @Override
        public String toString() {
            return TYPE.identifier().toString();
        }
    }

    /** A research gate: an entry id, or {entry, stage, negate}. */
    public static final class Research implements RecipeComponent<JsonElement> {
        public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(ThaumaturgicConcilium.id("research"));
        public static final Research INSTANCE = new Research();

        @Override
        public ResourceKey<RecipeComponentType<?>> type() {
            return TYPE;
        }

        @Override
        public Codec<JsonElement> codec() {
            return ExtraCodecs.JSON;
        }

        @Override
        public TypeInfo typeInfo() {
            return TypeInfo.OBJECT;
        }

        @Override
        public JsonElement wrap(RecipeScriptContext cx, Object from) {
            return TCKubeJSJson.research(json(cx, from));
        }

        @Override
        public String toString() {
            return TYPE.identifier().toString();
        }
    }
}
