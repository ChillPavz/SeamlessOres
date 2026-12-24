package com.chillpavz.seamlessores.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A redstone-like variant whose source ore is guarded by mobs ({@link OreGuard}). */
public class GuardedRedStoneOreBlock extends HostedRedStoneOreBlock {

    private final OreVariant variant;

    public GuardedRedStoneOreBlock(OreVariant variant, Properties properties) {
        super(variant.host(), properties);
        this.variant = variant;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity,
                              ItemStack tool) {
        OreGuard.mined(variant, level, player, pos);
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }
}
