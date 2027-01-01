package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.content.SourceBehaviour.Hook;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.List;

/**
 * An ore in a host stone. Sounds like the stone rather than like the ore it stands in for, as vanilla's
 * deepslate ores sound like deepslate.
 *
 * <p>The sound cannot be baked into the block properties: a host may belong to another mod, which may
 * not have registered yet when we do. So it is read from the stone on use, and falls back to the
 * ore's own sound if the stone does not resolve.
 *
 * <p>An ore that does something of its own while it sits in the world or is mined hands those calls to the
 * block it stands in for: see {@link SourceBehaviour}. The methods called only work on the world and position
 * they are given, so they treat this block as their own.
 */
public class HostedOreBlock extends DropExperienceBlock {

    protected final OreVariant variant;
    protected final SourceBehaviour behaviour;

    public HostedOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        // At 1.20.1 DropExperienceBlock takes (Properties, IntProvider); from 1.21 the other way round.
        super(properties, xp);
        this.variant = variant;
        this.behaviour = new SourceBehaviour(variant);
    }

    @Override
    @SuppressWarnings("deprecation")
    public SoundType getSoundType(BlockState state) {
        return hostSound(variant.host(), super.getSoundType(state));
    }

    static SoundType hostSound(HostStone host, SoundType fallback) {
        final Block stone = host.block();
        return stone == null ? fallback : stone.defaultBlockState().getSoundType();
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        final Block source = behaviour.source(Hook.BREAKING);
        if (source != null) {
            try {
                source.playerWillDestroy(level, pos, state, player);
                return;
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        final Block source = behaviour.source(Hook.ANIMATED);
        if (source != null) {
            try {
                source.animateTick(state, level, pos, random);
                return;
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        super.animateTick(state, level, pos, random);
    }

    /** The source harvests as any block does, with this block's own drops, then adds what is its own. */
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity,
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

    @Override
    public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
        final Block source = behaviour.source(Hook.SHATTERED);
        if (source != null) {
            try {
                source.destroy(level, pos, state);
                return;
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        super.destroy(level, pos, state);
    }

    /** With the source's own state: what it does may depend on which block it is asked about. */
    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        final Block source = behaviour.source(Hook.RANDOM_TICKS);
        if (source != null) {
            try {
                source.defaultBlockState().randomTick(level, pos, random);
                return;
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        super.randomTick(state, level, pos, random);
    }

    /** What the source does underfoot, on top of what any block does. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        final Block source = behaviour.source(Hook.STEPPED);
        if (source != null) {
            try {
                source.stepOn(level, pos, state, entity);
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    /** The source's own drops, where they come from its code. */
    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        final Block source = behaviour.source(Hook.DROPS);
        if (source != null) {
            try {
                // With Silk Touch the source hands out itself: here that is this block.
                return source.defaultBlockState().getDrops(params).stream()
                        .map(stack -> stack.is(source.asItem()) ? new ItemStack(this, stack.getCount()) : stack).toList();
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        return super.getDrops(state, params);
    }

    /** This block's own experience first, then what the source lets out, without paying experience twice. */
    @Override
    @SuppressWarnings("deprecation")
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        final Block source = behaviour.source(Hook.AFTER_BREAK);
        if (source != null) {
            try {
                source.defaultBlockState().spawnAfterBreak(level, pos, tool, false);
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
    }
}
