package com.chillpavz.seamlessores.mixin;

import com.chillpavz.seamlessores.content.CrushingHolders;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;

/**
 * Adds the variants' crushing recipes to the game's recipes. See {@link CrushingHolders}.
 *
 * <p>{@code create} is where every 26.x version gathers them: from a list up to 26.2, from the recipe registry after
 * that. The handler takes no arguments of it, so the one class fits both. {@code require = 0}: a miss leaves the
 * variants without these recipes.
 */
@Mixin(value = RecipeMap.class, priority = 1200)
public abstract class RecipeMapMixin {

    @Shadow
    @Final
    @Mutable
    private Multimap<RecipeType<?>, RecipeHolder<?>> byType;

    @Shadow
    @Final
    @Mutable
    private Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey;

    @Inject(method = "create", at = @At("RETURN"), require = 0)
    private static void seamlessores$addCrushingRecipes(CallbackInfoReturnable<RecipeMap> cir) {
        final List<RecipeHolder<?>> added = CrushingHolders.copies(cir.getReturnValue().values());
        if (added.isEmpty()) {
            return;
        }
        final RecipeMapMixin recipes = (RecipeMapMixin) (Object) cir.getReturnValue();
        final ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> types = ImmutableMultimap.builder();
        final ImmutableMap.Builder<ResourceKey<Recipe<?>>, RecipeHolder<?>> keys = ImmutableMap.builder();
        types.putAll(recipes.byType);
        keys.putAll(recipes.byKey);
        for (RecipeHolder<?> holder : added) {
            types.put(holder.value().getType(), holder);
            keys.put(holder.id(), holder);
        }
        recipes.byType = types.build();
        recipes.byKey = keys.build();
    }
}
