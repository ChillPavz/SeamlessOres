package com.chillpavz.seamlessores.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A variant of an ore that lights up when hit, used or walked on, as redstone ore does, but sparks in its own
 * colour: Create Nuclear's uranium and Project Red's electrotine. The light is ours; the sparks are the source's
 * own ({@code animateTick}, handed on by {@link SourceBehaviour}). {@code lit} is the game's own property, the
 * one the sources read, so they accept this block's state.
 */
public class GlowingOreBlock extends HostedOreBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int LIGHT = 9;

    public GlowingOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(variant, xp, properties.randomTicks().lightLevel(state -> state.getValue(LIT) ? LIGHT : 0));
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    public static boolean handles(OreType ore) {
        return "createnuclear_uranium".equals(ore.key()) || "projectred_exploration_electrotine".equals(ore.key());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    private void touched(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide()) {
            animateTick(state.setValue(LIT, true), level, pos, level.getRandom());
        } else if (!state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        touched(state, level, pos);
        super.attack(state, level, pos, player);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully()) {
            touched(state, level, pos);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        touched(state, level, pos);
        final ItemStack held = player.getItemInHand(hand);
        return held.getItem() instanceof BlockItem && new BlockPlaceContext(player, hand, held, hit).canPlace()
                ? InteractionResult.PASS : InteractionResult.SUCCESS;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(LIT);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
        }
    }
}
