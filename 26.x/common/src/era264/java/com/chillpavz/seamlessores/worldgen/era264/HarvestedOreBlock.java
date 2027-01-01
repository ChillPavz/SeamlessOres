package com.chillpavz.seamlessores.worldgen.era264;

import com.chillpavz.seamlessores.content.HostedOreBlock;
import com.chillpavz.seamlessores.content.OreVariant;
import com.chillpavz.seamlessores.content.SourceBehaviour.Hook;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A variant whose source does something of its own when harvested. {@code playerDestroy} takes a server level and
 * player from 26.3, so each era has its own copy.
 */
public class HarvestedOreBlock extends HostedOreBlock {

    public HarvestedOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(variant, xp, properties);
    }

    /** The source harvests as any block does, with this block's own drops, then adds what is its own. */
    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity,
                              ItemStack tool) {
        final Block source = behaviour.source(Hook.HARVESTED);
        if (source == null) {
            super.playerDestroy(level, player, pos, state, blockEntity, tool);
            return;
        }
        try {
            source.playerDestroy(level, player, pos, state, blockEntity, tool);
        } catch (RuntimeException | LinkageError e) {
            // The drops may be out already, so they are not dropped again here.
            behaviour.failed(e);
        }
    }

    /** This block's own experience first, then what the source lets out, without paying experience twice (the breaker is passed from 26.4). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience, Entity breaker) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience, breaker);
        final Block source = behaviour.source(Hook.AFTER_BREAK);
        if (source != null) {
            try {
                source.defaultBlockState().spawnAfterBreak(level, pos, tool, false, breaker);
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
    }
}
