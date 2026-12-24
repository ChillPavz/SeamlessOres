package com.chillpavz.seamlessores.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A variant of an ore whose behaviour is a set of procedures in its mod: see {@link OreProcedures}. A placed block
 * smoulders on scheduled ticks where its source does; one the world generated does not, as its source does not.
 */
public class ProcedureOreBlock extends HostedOreBlock {

    private static final int TICK_DELAY = 2;

    public ProcedureOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(variant, xp, properties);
    }

    /**
     * Forge and NeoForge's own hook (every one of these ores is from a mod of theirs): the block is taken out first and
     * the procedure runs after, as in the sources. Run before it, the block still stood there and muffled magmanum's blast.
     */
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
                                       FluidState fluid) {
        playerWillDestroy(level, pos, state, player);
        final boolean removed = level.setBlock(pos, fluid.createLegacyBlock(),
                level.isClientSide() ? Block.UPDATE_ALL_IMMEDIATE : Block.UPDATE_ALL);
        if (!level.isClientSide()) {
            OreProcedures.of(variant.ore()).broken(level, pos, player);
        }
        return removed;
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        super.wasExploded(level, pos, explosion);
        if (!level.isClientSide()) {
            OreProcedures.of(variant.ore()).exploded(level, pos);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (OreProcedures.answersUse(variant.ore())) {
            OreProcedures.of(variant.ore()).broken(level, pos, player);
            return InteractionResult.SUCCESS;
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (OreProcedures.ticks(variant.ore())) {
            level.scheduleTick(pos, this, TICK_DELAY);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        if (OreProcedures.ticks(variant.ore())) {
            OreProcedures.of(variant.ore()).ticked(level, pos);
            level.scheduleTick(pos, this, TICK_DELAY);
        }
    }

    /** Forge: mobs keep clear of smouldering ore, as of its source. */
    public BlockPathTypes getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) {
        return OreProcedures.ticks(variant.ore()) ? BlockPathTypes.DANGER_FIRE : null;
    }
}
