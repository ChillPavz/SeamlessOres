package com.chillpavz.seamlessores.worldgen;

import com.chillpavz.seamlessores.content.OreVariant;
import com.google.gson.JsonObject;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

/**
 * The worldgen code whose Minecraft API changed shape at 26.3, behind one interface.
 *
 * <p>Up to 26.2 an ore feature is a {@code Feature} instance configured by a
 * {@code ConfiguredFeature}, the large veins are hard-coded in {@code OreVeinifier}, and
 * {@code CountPlacement} keeps its count in a field. From 26.3 a feature type is a codec, ore features
 * are data in {@code Registries.FEATURE}, veins are material rules, and the count is a record
 * accessor. Each side lives in its own era folder ({@code src/era261}, {@code src/era263}) and is
 * loaded by name, so one jar carries both and links only the one that matches the running game.
 */
public interface WorldgenEra {

    /** For the log line, e.g. {@code Era263}. */
    String name();

    /** The registry our two feature types go into: {@code FEATURE} up to 26.2, {@code FEATURE_TYPE} from 26.3. */
    ResourceKey<? extends Registry<?>> featureTypeRegistry();

    /** The same registry, as the built-in instance (Fabric registers into it directly); null for none. */
    Registry<?> builtInFeatureTypes();

    /** Hands over the bastion-safe ore and nether gem feature types, whatever their era's form. */
    void registerFeatureTypes(BiConsumer<Identifier, Object> sink);

    /** Every ore site, freshly read: an injector may have rebound some since the last call. */
    List<OreSite> oreSites(RegistryAccess registries);

    /**
     * Whether the ore side should add "this stone" next to {@code original}: from 26.3 always, since it
     * can say "the original target AND this stone"; before, only where the original accepts the stone.
     */
    boolean receives(RuleTest original, Block stone);

    /** Restyles the large ore veins, and keeps them out of the Sulfur Caves. Server start, after the ores. */
    void injectVeins(RegistryAccess registries);

    /** The upper bound of a count placement's provider, or -1 when it cannot be read. */
    int maxCount(CountPlacement placement);

    /**
     * Re-encodes one feature ({@code CONFIGURED_FEATURE} up to 26.2, {@code FEATURE} from 26.3) through
     * its own codec, hands the JSON to {@code edit}, and decodes and rebinds the result. {@code edit}
     * returns null to leave the feature as it is. False when the feature is absent or unchanged.
     */
    boolean rewriteFeature(RegistryAccess registries, Identifier id, UnaryOperator<JsonObject> edit);

    /**
     * The block of a variant whose source does something of its own when a player harvests it: {@code playerDestroy}
     * takes a server level and player from 26.3. Asked while blocks register.
     */
    Block harvestedOre(OreVariant variant, IntProvider xp, BlockBehaviour.Properties properties);

    /** The biome a chunk holds at a quart position: {@code getNoiseBiome} up to 26.3, {@code getBiome} from 26.4. */
    Holder<Biome> chunkBiome(ChunkAccess chunk, int quartX, int quartY, int quartZ);

    /**
     * The noise settings' default block, for the up-to-26.2 vein hook. Gone from 26.4, where that hook never
     * runs; {@code fallback} is returned there.
     */
    BlockState defaultBlock(NoiseBasedChunkGenerator generator, BlockState fallback);
}
