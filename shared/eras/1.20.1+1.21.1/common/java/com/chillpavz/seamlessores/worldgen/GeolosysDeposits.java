package com.chillpavz.seamlessores.worldgen;

import com.chillpavz.seamlessores.Constants;
import com.chillpavz.seamlessores.SeamlessOresConfig;
import com.chillpavz.seamlessores.content.HostStone;
import com.chillpavz.seamlessores.content.OreVariant;
import com.chillpavz.seamlessores.content.SeamlessOresContent;
import com.chillpavz.seamlessores.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Geolosys' deposits in the look of the stone they meet. Geolosys lays them from its own code, never through an ore
 * feature, so {@link OreSideInjector} never sees them.
 *
 * <p>Read from both jars (7.0.14 and 8.0.3): a deposit holds {@code stone id -> (block -> chance)} with a
 * {@code "default"} entry, and picks by the stone that stands there. So a stone gets an entry of its own: the one that
 * serves it today, with our variant for each ore, and with the "nothing here" block ({@code null}) for an ore geology
 * refuses there. The chances stay, so the amount does not change.
 *
 * <p><b>Only a stone the deposit already replaces gets an entry.</b> Its code places ore where the stone is among the
 * replaceable ones OR has an entry, so an entry for any other stone would ADD ore.
 *
 * <p>All reflection: Geolosys is never on our compile classpath. Running twice changes nothing, and it has to run again
 * after every data reload, since Geolosys reads its deposits anew there.
 */
public final class GeolosysDeposits {

    static final String NAME = "Geolosys deposits";

    private static final String PACKAGE = "com.oitsjustjose.geolosys.";

    private static boolean failed;

    private GeolosysDeposits() {}

    /** At server start, and after a data reload. Never throws: a Geolosys that changed shape keeps its own ores everywhere. */
    public static void apply() {
        if (failed || !Services.PLATFORM.isModLoaded("geolosys") || !SeamlessOresConfig.isModOreEnabled("geolosys", false)) {
            return;
        }
        try {
            final Object registry = registry();
            final Map<HostStone, Map<String, BlockState>> looks = looks();
            int entries = 0;
            final List<?> deposits = (List<?>) registry.getClass().getMethod("getOres").invoke(registry);
            for (Object deposit : deposits) {
                for (HostStone host : HostStone.ALL) {
                    if (host.present() && SeamlessOresConfig.isHostEnabled(host.name()) && answer(deposit, host, looks.get(host))) {
                        entries++;
                    }
                }
            }
            if (entries > 0) {
                // The prospector's pick looks for a list of blocks made from the deposits when they were read.
                Class.forName(PACKAGE + "common.utils.Prospecting").getMethod("populateDepositBlocks").invoke(null);
                Constants.LOG.info("{}: {} entries in {} deposits take the look of their stone", NAME, entries, deposits.size());
            }
            answerVeins(looks);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            Constants.LOG.error("{}: could not be read, so Geolosys' ores keep their own look in every stone", NAME, e);
        }
    }

    /** Gives one stone its entry in one deposit. False if the deposit never replaces it or nothing in it changes. */
    @SuppressWarnings("unchecked")
    private static boolean answer(Object deposit, HostStone host, Map<String, BlockState> looks) throws ReflectiveOperationException {
        final Block stone = host.block();
        final String id = BuiltInRegistries.BLOCK.getKey(stone).toString();
        final Object data = read(deposit, "depositData");
        final Map<String, HashMap<BlockState, Float>> ores = (Map<String, HashMap<BlockState, Float>>)
                (data == null ? read(deposit, "oreToWtMap") : data.getClass().getMethod("oreWeightMap").invoke(data));
        final HashMap<BlockState, Float> own = ores.get(id);
        final HashMap<BlockState, Float> today = own != null ? own
                : replaces(deposit, data, stone.defaultBlockState()) ? ores.get("default") : null;
        if (today == null) {
            return false;
        }
        final Set<String> refused = Stream.concat(host.refused().stream(), host.rockRefused().stream())
                .filter(ore -> "geolosys".equals(ore.requiredModId()))
                .flatMap(ore -> ore.forms().stream()).map(Object::toString).collect(Collectors.toSet());
        final HashMap<BlockState, Float> ours = new HashMap<>();
        boolean changed = false;
        for (Map.Entry<BlockState, Float> entry : today.entrySet()) {
            final BlockState ore = entry.getKey();
            final String name = ore == null ? "" : BuiltInRegistries.BLOCK.getKey(ore.getBlock()).toString();
            final BlockState becomes = refused.contains(name) ? null : looks == null ? ore : looks.getOrDefault(name, ore);
            changed |= becomes != ore;
            ours.merge(becomes, entry.getValue(), Float::sum);
        }
        if (changed) {
            ores.put(id, ours);
        }
        return changed;
    }

    /**
     * The game's large veins. Geolosys scans every chunk and turns their copper ore into malachite and their iron ore into
     * hematite (or into plain rock, its removeVeinOres), by a block -> block table. We restyle those veins to granite copper
     * and tuff iron ({@link VeinOreInjector}), which that table does not know: they would stay. So ours join it, and its
     * malachite and hematite there take the look of the vein's rock, the raw metal blocks' replacements too.
     */
    @SuppressWarnings("unchecked")
    private static void answerVeins(Map<HostStone, Map<String, BlockState>> looks) throws ReflectiveOperationException {
        for (Feature<?> feature : BuiltInRegistries.FEATURE) {
            if (!feature.getClass().getName().equals(PACKAGE + "common.world.feature.RemoveVeinsFeature")) {
                continue;
            }
            Map<Block, Block> table = (Map<Block, Block>) read(feature, "oreReplacementMap");
            if (table == null && read(feature, "remapper") == null) {
                final Method build = feature.getClass().getDeclaredMethod("makeRemapper");       // 8.0 fills it at the first chunk
                build.setAccessible(true);
                build.invoke(feature);
            }
            table = table != null ? table : (Map<Block, Block>) read(feature, "remapper");
            final Collection<Block> scanned = (Collection<Block>) read(feature, "UNACCEPTABLE");  // 7.0 asks this list first
            answerVein(table, scanned, looks, Blocks.GRANITE, Blocks.COPPER_ORE, Blocks.RAW_COPPER_BLOCK);
            answerVein(table, scanned, looks, Blocks.TUFF, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK);
        }
    }

    private static void answerVein(Map<Block, Block> table, Collection<Block> scanned, Map<HostStone, Map<String, BlockState>> looks,
                                   Block rock, Block ore, Block raw) {
        final Block becomes = table.get(ore);
        if (becomes == null) {
            return;
        }
        for (Map.Entry<OreVariant, Block> variant : SeamlessOresContent.blocks().entrySet()) {
            final HostStone host = variant.getKey().host();
            if (host.block() != rock || !variant.getKey().ore().forms().contains(BuiltInRegistries.BLOCK.getKey(ore))) {
                continue;
            }
            final BlockState look = looks.getOrDefault(host, Map.of()).get(BuiltInRegistries.BLOCK.getKey(becomes).toString());
            final boolean removed = becomes == Blocks.STONE || becomes == Blocks.DEEPSLATE;
            final Block ours = removed ? rock : look != null ? look.getBlock() : becomes;
            table.put(variant.getValue(), ours);
            table.put(raw, ours);
            if (scanned != null && !scanned.contains(variant.getValue())) {
                scanned.add(variant.getValue());
            }
        }
    }

    /** Whether the deposit takes this stone without an entry: a block tag from 8.0 on, a set of states before. */
    @SuppressWarnings("unchecked")
    private static boolean replaces(Object deposit, Object data, BlockState stone) throws ReflectiveOperationException {
        if (data != null) {
            return stone.is((TagKey<Block>) data.getClass().getMethod("blocksOresCanReplace").invoke(data));
        }
        return ((Collection<?>) deposit.getClass().getMethod("getBlockStateMatchers").invoke(deposit)).contains(stone);
    }

    /** Every variant of a Geolosys ore, by its stone and the ore it stands for. */
    private static Map<HostStone, Map<String, BlockState>> looks() {
        final Map<HostStone, Map<String, BlockState>> looks = new HashMap<>();
        for (Map.Entry<OreVariant, Block> variant : SeamlessOresContent.blocks().entrySet()) {
            if ("geolosys".equals(variant.getKey().ore().requiredModId())) {
                variant.getKey().ore().forms().forEach(form -> looks.computeIfAbsent(variant.getKey().host(), h -> new HashMap<>())
                        .put(form.toString(), variant.getValue().defaultBlockState()));
            }
        }
        return looks;
    }

    private static Object registry() throws ReflectiveOperationException {
        final Class<?> api = Class.forName(PACKAGE + "api.GeolosysAPI");
        for (Field field : api.getFields()) {
            if (field.getName().equals("plutonRegistry") || field.getName().equals("DEPOSIT_REGISTRY")) {
                return field.get(null);
            }
        }
        throw new NoSuchFieldException("no deposit registry in " + api.getName());
    }

    /** A field of the deposit or its parents, null if there is none of that name. */
    private static Object read(Object deposit, String name) throws ReflectiveOperationException {
        for (Class<?> type = deposit.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    field.setAccessible(true);
                    return field.get(deposit);
                }
            }
        }
        return null;
    }
}
