package com.chillpavz.seamlessores.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Terramity's iridium: its block class also asks for a pickaxe of the tier above netherite, which that mod lists in
 * the item tag {@code terramity:plus_one_tier}. Without this a diamond pickaxe would harvest the variants.
 * {@code canHarvestBlock} is Forge's block method (Terramity is a Forge mod); elsewhere it is an ordinary unused one.
 */
public class GatedOreBlock extends HostedOreBlock {

    private static final TagKey<Item> PLUS_ONE =
            TagKey.create(Registries.ITEM, new ResourceLocation("terramity", "plus_one_tier"));

    public GatedOreBlock(OreVariant variant, IntProvider xp, Properties properties) {
        super(variant, xp, properties);
    }

    public static boolean handles(OreType ore) {
        return "terramity_iridium".equals(ore.key());
    }

    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return player.hasCorrectToolForDrops(state) && player.getMainHandItem().is(PLUS_ONE);
    }
}
