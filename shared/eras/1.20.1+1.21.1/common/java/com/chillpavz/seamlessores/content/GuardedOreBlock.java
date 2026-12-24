package com.chillpavz.seamlessores.content;

import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A variant whose source ore is guarded by mobs ({@link OreGuard}). */
public class GuardedOreBlock extends HostedOreBlock {

    public GuardedOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(variant, xp, properties);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity,
                              ItemStack tool) {
        OreGuard.mined(variant, level, player, pos);
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }
}
