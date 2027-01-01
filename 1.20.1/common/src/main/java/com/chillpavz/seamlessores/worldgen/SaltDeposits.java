package com.chillpavz.seamlessores.worldgen;

import com.chillpavz.seamlessores.Constants;
import com.chillpavz.seamlessores.SeamlessOresConfig;
import com.chillpavz.seamlessores.content.HostStone;
import com.chillpavz.seamlessores.content.OreVariant;
import com.chillpavz.seamlessores.content.SeamlessOresContent;
import com.chillpavz.seamlessores.platform.Services;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.stream.Stream;

/**
 * Salt's rock salt deposit in the stones other mods place. It is no ore vein but a feature of Salt's own
 * (salt:mineral_deposit), so {@link OreSideInjector} never sees it.
 *
 * <p>Read from its jar: {@code MineralDepositFeature.placeBlock} walks {@code mainTargets} and, for every entry whose
 * rule test takes the block that stood there, sets one state picked by weight. It does NOT stop at the first match, so
 * the LAST matching entry wins and ours go behind Salt's. Each is a copy of the entry that takes the stone today, for
 * that stone alone, with the variant in the place of the ore: the plain salt blocks among it keep their share. Where
 * geology refuses rock salt (OreGeology), the whole entry is the stone: the rock stays rock, as for every other ore.
 */
final class SaltDeposits {

    static final String NAME = "Salt deposits";

    private static final String FEATURE = "salt:mineral_rock_salt";

    private SaltDeposits() {}

    static void inject(RegistryAccess registries, WorldgenEra era) {
        if (!Services.PLATFORM.isModLoaded("salt") || !SeamlessOresConfig.isModOreEnabled("salt", false)) {
            return;
        }
        final int[] added = {0};
        final boolean done = era.rewriteFeature(registries, FEATURE, feature -> {
            final JsonObject config = feature.getAsJsonObject("config");
            final JsonArray targets = config == null ? null : config.getAsJsonArray("mainTargets");
            if (targets == null) {
                return null;
            }
            final int own = targets.size();
            for (HostStone host : HostStone.ALL) {
                final Block stone = host.present() && SeamlessOresConfig.isHostEnabled(host.name()) ? host.block() : null;
                for (int i = 0; stone != null && i < own; i++) {
                    final JsonObject entry = targets.get(i).getAsJsonObject();
                    final JsonObject ours = takes(entry.getAsJsonObject("ruleTest"), stone) ? inStone(entry, host, stone) : null;
                    if (ours != null) {
                        targets.add(ours);
                        added[0]++;
                    }
                }
            }
            return added[0] == 0 ? null : feature;
        });
        if (done) {
            Constants.LOG.info("{}: {} stones answered for, by a look of their own or by staying rock", NAME, added[0]);
        } else {
            Constants.LOG.warn("{}: {} could not be extended, so rock salt keeps its plain look in every stone", NAME, FEATURE);
        }
    }

    /** Whether Salt's rule test, a block tag in every version read, takes this stone. */
    private static boolean takes(JsonObject test, Block stone) {
        return test != null && test.has("tag") && stone.defaultBlockState()
                .is(TagKey.create(Registries.BLOCK, new ResourceLocation(test.get("tag").getAsString())));
    }

    /** The entry again, for this stone alone: our variant for the ore, or the stone where geology refuses it; null if neither. */
    private static JsonObject inStone(JsonObject entry, HostStone host, Block stone) {
        final String stoneId = BuiltInRegistries.BLOCK.getKey(stone).toString();
        final JsonObject copy = entry.deepCopy();
        final boolean refused = Stream.concat(host.refused().stream(), host.rockRefused().stream())
                .anyMatch(ore -> "salt".equals(ore.requiredModId()));
        boolean changed = refused;
        for (JsonElement element : copy.getAsJsonObject("blockStateProvider").getAsJsonArray("entries")) {
            final JsonObject state = element.getAsJsonObject().getAsJsonObject("data");
            final String becomes = refused ? stoneId : variantIn(host, state.get("Name").getAsString());
            if (becomes != null) {
                state.remove("Properties");
                state.addProperty("Name", becomes);
                changed = true;
            }
        }
        if (!changed) {
            return null;
        }
        final JsonObject test = new JsonObject();
        test.addProperty("predicate_type", "minecraft:block_match");
        test.addProperty("block", stoneId);
        copy.add("ruleTest", test);
        return copy;
    }

    private static String variantIn(HostStone host, String ore) {
        for (Map.Entry<OreVariant, Block> variant : SeamlessOresContent.blocks().entrySet()) {
            if (variant.getKey().host() == host && "salt".equals(variant.getKey().ore().requiredModId())
                    && variant.getKey().ore().forms().stream().anyMatch(form -> form.toString().equals(ore))) {
                return BuiltInRegistries.BLOCK.getKey(variant.getValue()).toString();
            }
        }
        return null;
    }
}
