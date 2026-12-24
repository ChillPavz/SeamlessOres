package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.content.SourceBehaviour.Hook;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * An ore in a host stone. Sounds like the stone rather than like the ore it stands in for, as vanilla's
 * deepslate ores sound like deepslate.
 *
 * <p>The sound cannot be baked into the block properties: a host may belong to another mod, which may
 * not have registered yet when we do. So it is read from the stone on use, and falls back to the
 * ore's own sound if the stone does not resolve. From 26.4 a block's sound is a key into the
 * block sound set registry rather than a SoundType.
 *
 * <p>An ore that does something of its own while it sits in the world or is mined hands those calls to the
 * block it stands in for: see {@link SourceBehaviour}. The methods called only work on the world and position
 * they are given, so they treat this block as their own.
 */
public class HostedOreBlock extends DropExperienceBlock {

    protected final OreVariant variant;
    protected final SourceBehaviour behaviour;

    public HostedOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(xp, properties);
        this.variant = variant;
        this.behaviour = new SourceBehaviour(variant);
    }

    @Override
    protected Optional<ResourceKey<BlockSoundSet>> getSounds(BlockState state) {
        return hostSound(variant.host(), super.getSounds(state));
    }

    static Optional<ResourceKey<BlockSoundSet>> hostSound(HostStone host,
                                                          Optional<ResourceKey<BlockSoundSet>> fallback) {
        final Block stone = host.block();
        if (stone == null) {
            return fallback;
        }
        final Optional<ResourceKey<BlockSoundSet>> sounds = stone.defaultBlockState().getSounds();
        return sounds.isPresent() ? sounds : fallback;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        final Block source = behaviour.source(Hook.BREAKING);
        if (source != null) {
            try {
                return source.playerWillDestroy(level, pos, state, player);
            } catch (RuntimeException | LinkageError e) {
                behaviour.failed(e);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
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
}
