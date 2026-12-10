package com.chillpavz.seamlessores.mixin;

import com.chillpavz.seamlessores.worldgen.SulfurCaves;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/**
 * The 26.3 and 26.4 side of {@link OreFeatureMixin}. On 26.3 {@code canPlaceOre} is an instance method of
 * {@code AbstractOreFeature}, the parent of the ore and the scattered ore feature. 26.4 inlined the target
 * test into both features and kept only {@code checkAirExposure}, which they call right after the test
 * matched and before placing; a false there skips the block, exactly as {@code canPlaceOre} did. Each
 * version has one of the two methods, and {@code require = 0} lets the other one miss. Named by string and
 * {@code @Pseudo} because the class does not exist before 26.3.
 */
@Pseudo
@Mixin(targets = "net.minecraft.world.level.levelgen.feature.AbstractOreFeature")
public abstract class AbstractOreFeatureMixin {

    @Inject(method = "canPlaceOre", at = @At("RETURN"), cancellable = true, require = 0)
    private void seamlessores$keepOutOfSulfur(CallbackInfoReturnable<Boolean> cir,
                                              @Local(argsOnly = true) BlockState replaced,
                                              @Local(argsOnly = true) Function<BlockPos, BlockState> level,
                                              @Local(argsOnly = true) BlockPos.MutableBlockPos pos) {
        if (cir.getReturnValueZ() && SulfurCaves.keepsOreOut(replaced, level, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "checkAirExposure", at = @At("RETURN"), cancellable = true, require = 0)
    private void seamlessores$keepOutOfSulfur264(CallbackInfoReturnable<Boolean> cir,
                                                 @Local(argsOnly = true) Function<BlockPos, BlockState> level,
                                                 @Local(argsOnly = true) BlockPos.MutableBlockPos pos) {
        if (cir.getReturnValueZ() && SulfurCaves.keepsOreOut(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
