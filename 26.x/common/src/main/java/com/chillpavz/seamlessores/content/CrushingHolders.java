package com.chillpavz.seamlessores.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link CrushingRecipes} for 26.x, where no method hands out the recipe files any more: the parsed crushing recipes
 * are written back to JSON, copied, and parsed again.
 */
public final class CrushingHolders {

    private CrushingHolders() {
    }

    /** The recipes to add beside {@code all}; none without Create, and none that {@code all} holds already. */
    public static List<RecipeHolder<?>> copies(Collection<RecipeHolder<?>> all) {
        final List<RecipeHolder<?>> added = new ArrayList<>();
        try {
            final List<RecipeHolder<?>> crushing = all.stream().filter(holder -> CrushingRecipes.TYPE.equals(
                    String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType())))).toList();
            if (crushing.isEmpty()) {
                return added;
            }
            // Written out here: the game's own constant for it changed its name at 26.3.
            final Codec<Recipe<?>> codec = BuiltInRegistries.RECIPE_SERIALIZER.byNameCodec()
                    .dispatch(Recipe::getSerializer, RecipeSerializer::codec);
            final DynamicOps<JsonElement> ops = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
                    .createSerializationContext(JsonOps.INSTANCE);
            final Map<String, JsonObject> written = new HashMap<>();
            for (RecipeHolder<?> holder : crushing) {
                codec.encodeStart(ops, holder.value()).result().filter(JsonElement::isJsonObject)
                        .ifPresent(json -> written.put(holder.id().identifier().toString(), json.getAsJsonObject()));
            }
            CrushingRecipes.copies(written, CrushingRecipes.variants()).forEach((name, json) -> {
                if (!written.containsKey(name)) {
                    codec.parse(ops, json).result().ifPresent(recipe -> added.add(new RecipeHolder<>(
                            ResourceKey.create(Registries.RECIPE, Identifier.parse(name)), recipe)));
                }
            });
            CrushingRecipes.report(added.size());
        } catch (RuntimeException e) {
            CrushingRecipes.failed(e);
        }
        return added;
    }
}
