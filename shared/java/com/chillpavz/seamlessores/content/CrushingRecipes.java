package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.Constants;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Gives every variant the Create crushing recipe of the ore it stands in for (GitHub issue #13).
 *
 * <p>Create names most ores by item, one recipe each, so a variant picked up with Silk Touch fits none of them.
 * (The ores it takes by tag, such as tin and silver, take our variants already.) Each recipe is copied as it stands
 * when the game loads its recipes: amounts, chances and time are the source ore's own, also where a pack changed
 * them, and an ore of any mod counts. Two things differ: the ingredient is the variant, and the piece of rock that
 * comes out now and then is the variant's own stone instead of cobblestone, cobbled deepslate or netherrack.
 *
 * <p>Nothing here names a Create class. Without Create there is no such recipe, and nothing happens.
 */
public final class CrushingRecipes {

    public static final String TYPE = "create:crushing";

    /** The rock a source recipe gives back: what the variant's own stone takes the place of. */
    private static final Set<String> ROCK = Set.of("minecraft:cobblestone", "minecraft:stone",
            "minecraft:cobbled_deepslate", "minecraft:deepslate", "minecraft:netherrack", "minecraft:end_stone");

    private CrushingRecipes() {
    }

    /** One variant by item id: itself, the ore it stands in for, and its stone (null where the stone has no item). */
    public record Variant(String path, String item, String source, String stone) {
    }

    /** Adds the copies to the recipes read from the data packs, before the game parses them. */
    public static <K> void addTo(Map<K, JsonElement> recipes, Function<String, K> id) {
        try {
            final Map<String, JsonObject> crushing = new HashMap<>();
            for (Map.Entry<K, JsonElement> entry : recipes.entrySet()) {
                if (entry.getValue() instanceof JsonObject recipe && recipe.get("type") instanceof JsonPrimitive type
                        && TYPE.equals(type.getAsString())) {
                    crushing.put(entry.getKey().toString(), recipe);
                }
            }
            if (crushing.isEmpty()) {
                return;
            }
            final Map<String, JsonObject> copies = copies(crushing, variants());
            copies.forEach((name, recipe) -> recipes.putIfAbsent(id.apply(name), recipe));
            report(copies.size());
        } catch (RuntimeException e) {
            failed(e);
        }
    }

    public static void report(int copies) {
        Constants.LOG.info("Create: added {} crushing recipes, so that ore variants crush like their ore", copies);
    }

    public static void failed(RuntimeException e) {
        Constants.LOG.warn("Create: no crushing recipes for the ore variants, reading Create's own failed", e);
    }

    /** Every registered variant whose ore is known, in a fixed order. */
    public static List<Variant> variants() {
        final List<Variant> variants = new ArrayList<>();
        for (Map.Entry<OreVariant, Block> entry : SeamlessOresContent.blocks().entrySet()) {
            final OreVariant variant = entry.getKey();
            final String item = itemId(entry.getValue());
            if (item != null && variant.source() != null) {
                variants.add(new Variant(variant.path(), item, variant.source().toString(), itemId(variant.host().block())));
            }
        }
        variants.sort(Comparator.comparing(Variant::path));
        return variants;
    }

    private static String itemId(Block block) {
        final Item item = block == null ? Items.AIR : block.asItem();
        return item == Items.AIR ? null : BuiltInRegistries.ITEM.getKey(item).toString();
    }

    /**
     * The copies by recipe id, from crushing recipes by recipe id. A variant that a recipe already names (a pack's
     * own) is left alone. An ore with several recipes gives its variants as many.
     */
    public static Map<String, JsonObject> copies(Map<String, JsonObject> crushing, Collection<Variant> variants) {
        final Map<String, List<JsonObject>> byOre = new HashMap<>();
        for (JsonObject recipe : new TreeMap<>(crushing).values()) {
            final Set<String> named = new HashSet<>();
            collectItems(ingredient(recipe), named);
            named.forEach(ore -> byOre.computeIfAbsent(ore, key -> new ArrayList<>()).add(recipe));
        }
        final Map<String, JsonObject> copies = new TreeMap<>();
        for (Variant variant : variants) {
            if (byOre.containsKey(variant.item())) {
                continue;
            }
            int n = 1;
            for (JsonObject recipe : byOre.getOrDefault(variant.source(), List.of())) {
                copies.put(Constants.MOD_ID + ":crushing/" + variant.path() + (n == 1 ? "" : "_" + n), copy(recipe, variant));
                n++;
            }
        }
        return copies;
    }

    /** {@code ingredients}, a list of one, up to 1.21.1; {@code ingredient} in Create's builds for later versions. */
    private static JsonElement ingredient(JsonObject recipe) {
        return recipe.has("ingredients") ? recipe.get("ingredients") : recipe.get("ingredient");
    }

    /** The items an ingredient names: {@code {"item": id}} or a plain id. Tags are left out: they take variants already. */
    private static void collectItems(JsonElement ingredient, Set<String> items) {
        if (ingredient instanceof JsonArray list) {
            list.forEach(element -> collectItems(element, items));
        } else if (ingredient instanceof JsonObject object) {
            collectItems(object.get("item"), items);
        } else if (ingredient instanceof JsonPrimitive id && id.isString() && !id.getAsString().startsWith("#")) {
            items.add(id.getAsString());
        }
    }

    private static JsonObject copy(JsonObject recipe, Variant variant) {
        final JsonObject copy = recipe.deepCopy();
        if (copy.has("ingredients")) {
            final JsonObject ours = new JsonObject();
            ours.addProperty("item", variant.item());
            final JsonArray list = new JsonArray();
            list.add(ours);
            copy.add("ingredients", list);
        } else if (copy.get("ingredient") instanceof JsonObject) {
            final JsonObject ours = new JsonObject();
            ours.addProperty("item", variant.item());
            copy.add("ingredient", ours);
        } else {
            copy.addProperty("ingredient", variant.item());
        }
        if (variant.stone() != null && copy.get("results") instanceof JsonArray results) {
            for (JsonElement result : results) {
                if (result instanceof JsonObject object) {
                    for (String key : List.of("item", "id")) {
                        if (object.get(key) instanceof JsonPrimitive id && ROCK.contains(id.getAsString())) {
                            object.addProperty(key, variant.stone());
                        }
                    }
                }
            }
        }
        return copy;
    }
}
