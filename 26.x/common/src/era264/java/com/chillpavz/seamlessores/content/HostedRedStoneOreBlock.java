package com.chillpavz.seamlessores.content;

import java.util.Optional;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Redstone ore in a host stone: vanilla's lit behaviour, the stone's sound. See HostedOreBlock.
 *
 * <p>From 26.4 RedStoneOreBlock is an experience-dropping block that takes its experience range; vanilla
 * gives its own redstone ores 1 to 5, and so do we.
 */
public class HostedRedStoneOreBlock extends RedStoneOreBlock {

    private final HostStone host;

    public HostedRedStoneOreBlock(HostStone host, Properties properties) {
        super(UniformInt.of(1, 5), properties);
        this.host = host;
    }

    @Override
    protected Optional<ResourceKey<BlockSoundSet>> getSounds(BlockState state) {
        return HostedOreBlock.hostSound(host, super.getSounds(state));
    }
}
