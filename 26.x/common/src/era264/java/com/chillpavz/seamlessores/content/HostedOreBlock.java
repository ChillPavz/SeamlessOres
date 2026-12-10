package com.chillpavz.seamlessores.content;

import java.util.Optional;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An ore in a host stone. Sounds like the stone rather than like the ore it stands in for, as vanilla's
 * deepslate ores sound like deepslate.
 *
 * <p>The sound cannot be baked into the block properties: a host may belong to another mod, which may
 * not have registered yet when we do. So it is read from the stone on use, and falls back to the
 * ore's own sound if the stone does not resolve. From 26.4 a block's sound is a key into the block
 * sound set registry rather than a SoundType.
 */
public class HostedOreBlock extends DropExperienceBlock {

    private final HostStone host;

    public HostedOreBlock(HostStone host, IntProvider xp, Properties properties) {
        super(xp, properties);
        this.host = host;
    }

    @Override
    protected Optional<ResourceKey<BlockSoundSet>> getSounds(BlockState state) {
        return hostSound(host, super.getSounds(state));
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
}
