package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.content.SourceBehaviour.Hook;
import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A variant of an ore that an explosion sets off in turn (Stargate Journey's naquadah): the source turns unstable where
 * it stands and blows up within four ticks. The variant hands the spot to the source in that state, so the blast is
 * the installed version's own.
 */
public class ChainExplodingOreBlock extends HostedOreBlock {

    private static final String UNSTABLE = "unstable";

    public ChainExplodingOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(variant, xp, properties);
    }

    public static boolean handles(OreType ore) {
        return SourceBehaviour.has(ore, Hook.EXPLODED);
    }

    /** Forge and NeoForge's own hook, in place of the block's removal by the explosion. */
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        final Block source = behaviour.source(Hook.EXPLODED);
        if (source != null && source.getStateDefinition().getProperty(UNSTABLE) instanceof BooleanProperty unstable) {
            if (!level.isClientSide()) {
                level.setBlock(pos, source.defaultBlockState().setValue(unstable, true), Block.UPDATE_ALL);
                level.scheduleTick(pos, source, 1 + level.getRandom().nextInt(4));
            }
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        wasExploded(level, pos, explosion);
    }

    /** Forge and NeoForge's own hook: it is still there, so an explosion drops nothing of it, as of its source. */
    public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return behaviour.source(Hook.EXPLODED) == null;
    }
}
