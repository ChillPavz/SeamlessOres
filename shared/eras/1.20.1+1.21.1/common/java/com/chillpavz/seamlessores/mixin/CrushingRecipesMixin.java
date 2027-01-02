package com.chillpavz.seamlessores.mixin;

import com.chillpavz.seamlessores.content.CrushingRecipes;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Adds the variants' crushing recipes to the recipe files as they are read. See {@link CrushingRecipes}.
 *
 * <p>Here and not in {@code RecipeManager.apply}: KubeJS cancels that method at its head and takes the recipes over,
 * and what it takes over is the map this returns. PRIORITY 1200 and {@code require = 0} as in {@link SulfurNoiseFillMixin}:
 * a mod that overwrites the method must not stop the game.
 */
@Mixin(value = SimpleJsonResourceReloadListener.class, priority = 1200)
public abstract class CrushingRecipesMixin {

    @Inject(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Ljava/util/Map;",
            at = @At("RETURN"), require = 0)
    private void seamlessores$addCrushingRecipes(ResourceManager manager, ProfilerFiller profiler,
                                                 CallbackInfoReturnable<Map<ResourceLocation, JsonElement>> cir) {
        if ((Object) this instanceof RecipeManager) {
            CrushingRecipes.addTo(cir.getReturnValue(), ResourceLocation::tryParse);
        }
    }
}
