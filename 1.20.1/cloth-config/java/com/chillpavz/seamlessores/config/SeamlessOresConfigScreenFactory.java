package com.chillpavz.seamlessores.config;

import com.chillpavz.seamlessores.Constants;
import com.chillpavz.seamlessores.content.HostStone;
import com.chillpavz.seamlessores.content.OreType;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.gui.ConfigScreenProvider;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Builds the config screen: cloth's SIDEBAR layout, showing only the mods actually installed.
 *
 * <p><b>This file is triplicated VERBATIM in the fabric, neoforge and forge modules, and all three
 * must stay byte-identical.</b> It cannot live in {@code common} because cloth-config is a loader
 * dependency. It is also <b>client-only</b> — it names {@code Screen}, which does not exist on a
 * dedicated server — so it must only ever be reached from a client-guarded hook, exactly like
 * NeoForge's {@code SeamlessOresConfigScreen}.
 *
 * <h2>Why the layout is switched</h2>
 * Cloth's default {@code ClothConfigScreen} lays the categories out as a horizontal tab strip. That
 * is fine for four or five categories and stops working at thirteen: the strip overflows, and its
 * two arrow buttons are <b>not</b> "previous/next tab" — read out of the real jar, the left one is
 * {@code tabsScroller.scrollTo(0)} and the right one {@code tabsScroller.scrollTo(getMaxScroll())},
 * i.e. jump-to-start and jump-to-end. They also only scroll the strip; neither selects anything. On
 * top of that each arrow is disabled while the strip is already at that end, so at the default
 * position the left arrow is greyed out and reads as missing. The practical result is that the
 * middle categories can only be reached by scrolling the strip by hand.
 *
 * <p>None of that is configurable, and changing it would mean mixing into another mod's GUI class —
 * fragile at the best of times and multiplied by every branch and loader we ship. Cloth already
 * ships the answer: {@code setGlobalized(true)} selects {@code GlobalizedClothConfigScreen}, which
 * replaces the strip with a vertically scrolling sidebar listing every category, plus a search
 * field. Nothing overflows, every category is one click away, and it is cloth's own supported
 * layout rather than our patch of theirs.
 *
 * <h2>Why this can hook in without reflection</h2>
 * {@code AutoConfig.getConfigScreen} does not merely return some {@code Supplier<Screen>}; it
 * returns the {@link ConfigScreenProvider} it just built (verified by disassembling the method). The
 * provider exposes a public {@code setBuildFunction}, which runs against the fully populated
 * {@code ConfigBuilder} just before {@code build()}. So both the layout and the category list can be
 * changed with no reflection, no access widening and no mixin.
 *
 * <p>The {@code instanceof} is a real guard rather than a formality: if a future cloth stops
 * returning the provider, this silently keeps the old tabbed screen with every category showing,
 * instead of throwing on the way to a config button. Degrade, never crash.
 */
public final class SeamlessOresConfigScreenFactory {

    private SeamlessOresConfigScreenFactory() {}

    /** AutoConfig's own key shape, so these match the categories it created. */
    private static final String CATEGORY_PREFIX = "text.autoconfig." + Constants.MOD_ID + ".category.";

    /**
     * Mod id -> the config category that mod owns.
     *
     * <p>Only third-party mods appear here. Overworld and Nether are vanilla and always shown.
     *
     * <p>Kept ordered for readability only; the screen's order comes from the field declaration
     * order in {@link SeamlessOresConfigData}, not from this map.
     */
    private static final Map<String, String> MOD_CATEGORIES = new LinkedHashMap<>();

    static {
        MOD_CATEGORIES.put("cobblemon", "cobblemon");
        MOD_CATEGORIES.put("create", "create");
        MOD_CATEGORIES.put("create_new_age", "create_new_age");
        MOD_CATEGORIES.put("tfmg", "tfmg");
        MOD_CATEGORIES.put("densemekanism", "dense_mekanism");
        MOD_CATEGORIES.put("immersiveengineering", "immersive_engineering");
        MOD_CATEGORIES.put("mekanism", "mekanism");
        MOD_CATEGORIES.put("oreganized", "oreganized");
        MOD_CATEGORIES.put("malum", "malum");
        MOD_CATEGORIES.put("energizedpower", "energized_power");
        MOD_CATEGORIES.put("expores", "exp_ores");
        MOD_CATEGORIES.put("bigreactors", "extreme_reactors");
        MOD_CATEGORIES.put("iceandfire", "ice_and_fire");
        MOD_CATEGORIES.put("modern_industrialization", "modern_industrialization");
        MOD_CATEGORIES.put("mysticalagriculture", "mystical_agriculture");
        MOD_CATEGORIES.put("occultism", "occultism");
        MOD_CATEGORIES.put("techreborn", "tech_reborn");
        MOD_CATEGORIES.put("mythicmetals", "mythic_metals");
        MOD_CATEGORIES.put("mythicupgrades", "mythic_upgrades");
        MOD_CATEGORIES.put("powah", "powah");
        MOD_CATEGORIES.put("silentgear", "silent_gear");
        MOD_CATEGORIES.put("silentgems", "silents_gems");
        MOD_CATEGORIES.put("things", "things");
        MOD_CATEGORIES.put("biggerreactors", "bigger_reactors");
        MOD_CATEGORIES.put("embers", "embers_rekindled");
        MOD_CATEGORIES.put("create_tank_defenses", "create_tank_defenses");
        MOD_CATEGORIES.put("oresabovediamonds", "ores_above_diamonds");
        MOD_CATEGORIES.put("scalinghealth", "scaling_health");
        MOD_CATEGORIES.put("scguns", "scorched_guns");
        MOD_CATEGORIES.put("silentcompat", "silent_gear_compat");
        MOD_CATEGORIES.put("sullysmod", "sullys_mod");
        MOD_CATEGORIES.put("superbwarfare", "superb_warfare");
        MOD_CATEGORIES.put("epicpaladins", "epic_paladins");
        MOD_CATEGORIES.put("rftoolsbase", "rftools_base");
        MOD_CATEGORIES.put("expandeddelight", "expanded_delight");
        MOD_CATEGORIES.put("theurgy", "theurgy");
        MOD_CATEGORIES.put("evilcraft", "evilcraft");
        MOD_CATEGORIES.put("iter_rpg", "iter_rpg");
        MOD_CATEGORIES.put("electrodynamics", "electrodynamics");
        MOD_CATEGORIES.put("denseores", "dense_ores");
        MOD_CATEGORIES.put("beo", "basic_end_ores");
        MOD_CATEGORIES.put("bno", "basic_nether_ores");
        MOD_CATEGORIES.put("werewolves", "werewolves");
        MOD_CATEGORIES.put("elementalcraft", "elementalcraft");
        MOD_CATEGORIES.put("treasure2", "treasure2");
        MOD_CATEGORIES.put("tconstruct", "tinkersconstruct");
        MOD_CATEGORIES.put("rubinated_nether", "rubinatednether");
        MOD_CATEGORIES.put("railcraft", "railcraftreborn");
        MOD_CATEGORIES.put("projectred_exploration", "projectredexploration");
        MOD_CATEGORIES.put("jeg", "justenoughguns");
        MOD_CATEGORIES.put("cgs", "creategunsmithing");
        MOD_CATEGORIES.put("bronze", "bronze");
        MOD_CATEGORIES.put("miningmaster", "miningmaster");
        MOD_CATEGORIES.put("thesilverage", "thesilverage");
        MOD_CATEGORIES.put("theleadage", "theleadage");
        MOD_CATEGORIES.put("gemsandcrystals", "gemsandcrystals");
        MOD_CATEGORIES.put("clutter", "clutter");
        MOD_CATEGORIES.put("simpleores", "simpleores");
        MOD_CATEGORIES.put("the_deep_void", "thedeepvoid");
        MOD_CATEGORIES.put("valoria", "valoria");
        MOD_CATEGORIES.put("overworld_netherite_ore", "overworldnetherite");
        MOD_CATEGORIES.put("buddycards", "buddycards");
        MOD_CATEGORIES.put("butchery", "butchery");
        MOD_CATEGORIES.put("createloveandwar", "createloveandwar");
        MOD_CATEGORIES.put("createnuclear", "createnuclear");
        MOD_CATEGORIES.put("darkblades", "darkblades");
        MOD_CATEGORIES.put("divinerpg", "divinerpg");
        MOD_CATEGORIES.put("fossil", "fossil");
        MOD_CATEGORIES.put("samurai_dynasty", "samuraidynasty");
        MOD_CATEGORIES.put("survival_instinct", "survivalinstinct");
        MOD_CATEGORIES.put("terramity", "terramity");
        MOD_CATEGORIES.put("boh", "boxofhorrors");
        MOD_CATEGORIES.put("armageddon_mod", "armageddon");
        MOD_CATEGORIES.put("hazennstuff", "hazen_n_stuff");
        MOD_CATEGORIES.put("overworldnetheriteoremodfabric", "overworldnetheritefabric");
        MOD_CATEGORIES.put("hbm", "hbm");
        MOD_CATEGORIES.put("irons_spellbooks", "irons_spellbooks");
        MOD_CATEGORIES.put("sgjourney", "sgjourney");
        MOD_CATEGORIES.put("allomancy", "allomancy");
        MOD_CATEGORIES.put("bluepower", "bluepower");
        MOD_CATEGORIES.put("growthcraft", "growthcraft");
        MOD_CATEGORIES.put("roundabout", "roundabout");
        MOD_CATEGORIES.put("primalmagick", "primalmagick");
        MOD_CATEGORIES.put("soulsweapons", "soulsweapons");
        MOD_CATEGORIES.put("legendary_monsters", "legendary_monsters");
        MOD_CATEGORIES.put("witcher_rpg", "witcher_rpg");
        MOD_CATEGORIES.put("mna", "mna");
        MOD_CATEGORIES.put("deepresonance", "deepresonance");
        MOD_CATEGORIES.put("feywild", "feywild");
        MOD_CATEGORIES.put("forestry", "forestry");
        MOD_CATEGORIES.put("evolvedmekanism", "evolvedmekanism");
        MOD_CATEGORIES.put("nuclearcraft", "nuclearcraft");
        MOD_CATEGORIES.put("pixelmon", "pixelmon");
        MOD_CATEGORIES.put("dungeons_and_combat", "dungeons_and_combat");
        MOD_CATEGORIES.put("psg", "psg");
        MOD_CATEGORIES.put("crystals_overhauled", "crystals_overhauled");
        MOD_CATEGORIES.put("aoa3", "aoa3");
        MOD_CATEGORIES.put("salt", "salt");
        MOD_CATEGORIES.put("geolosys", "geolosys");
    }

    /** The config screen to open, given whatever screen the player came from. */
    public static Screen create(Screen parent) {
        final Supplier<Screen> supplier = AutoConfig.getConfigScreen(SeamlessOresConfigData.class, parent);

        if (supplier instanceof ConfigScreenProvider<?> provider) {
            provider.setBuildFunction(builder -> {
                builder.setGlobalized(true);
                // Start the sidebar open, so every category name is readable straight away.
                // Collapsed it shows a thin strip, which reintroduces the problem this solves.
                builder.setGlobalizedExpanded(true);
                hideCategoriesOfAbsentMods(builder);
                // The Modded Stones tab only matters with a mod installed that places one of the stones.
                if (HostStone.ALL.stream().noneMatch(host -> host.placedBy() != null && host.present())) {
                    builder.removeCategoryIfExists(Component.translatable(CATEGORY_PREFIX + "modded_stones"));
                }
                // The Sulfur Caves and their cinnabar come with Vanilla Backport on this band.
                if (!HostStone.CINNABAR.present()) {
                    builder.removeCategoryIfExists(Component.translatable(CATEGORY_PREFIX + "sulfur_caves"));
                }
                return builder.build();
            });
        } else {
            Constants.LOG.warn("Cloth Config returned {} rather than a ConfigScreenProvider - "
                            + "falling back to its tabbed layout with every category showing",
                    supplier.getClass().getName());
        }

        return supplier.get();
    }

    /**
     * Drops the category of every supported mod that is not installed.
     *
     * <p>Purely a display decision, and deliberately so. The field stays on the data class, so the
     * value stays in the config FILE and keeps being pushed into the worldgen holder — uninstalling
     * a mod and putting it back does not silently reset how you had it configured. It also cannot
     * desync anything: the registered block set is derived from the loaded mod set on both sides,
     * and config only ever gates injection.
     *
     * <p>The mod list is taken from {@link OreType#ALL} rather than written out again here, so the
     * screen cannot drift from the ores that actually exist. A mod that owns an ore but has no
     * category mapped is reported rather than ignored: the failure mode otherwise is a category
     * that is simply always visible, which nobody would notice.
     */
    private static void hideCategoriesOfAbsentMods(ConfigBuilder builder) {
        for (OreType ore : OreType.ALL) {
            if (ore.requiredModId() != null && !MOD_CATEGORIES.containsKey(ore.requiredModId())) {
                Constants.LOG.warn("No config category mapped for mod '{}' - its options will always"
                        + " be shown. Add it to SeamlessOresConfigScreenFactory.MOD_CATEGORIES.", ore.requiredModId());
            }
        }
        // Shown only with an ore that exists in this game: its mod installed, and the ore shipped in this build.
        MOD_CATEGORIES.forEach((modId, category) -> {
            if (OreType.ALL.stream().noneMatch(ore -> modId.equals(ore.requiredModId()) && ore.isLoaded())) {
                builder.removeCategoryIfExists(Component.translatable(CATEGORY_PREFIX + category));
            }
        });
    }
}
