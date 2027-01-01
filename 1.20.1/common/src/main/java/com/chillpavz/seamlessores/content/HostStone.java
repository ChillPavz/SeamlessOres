package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.chillpavz.seamlessores.content.OreType.COAL;
import static com.chillpavz.seamlessores.content.OreType.COPPER;
import static com.chillpavz.seamlessores.content.OreType.DIAMOND;
import static com.chillpavz.seamlessores.content.OreType.EMERALD;
import static com.chillpavz.seamlessores.content.OreType.GOLD;
import static com.chillpavz.seamlessores.content.OreType.IRON;
import static com.chillpavz.seamlessores.content.OreType.LAPIS;
import static com.chillpavz.seamlessores.content.OreType.NETHER_GOLD;
import static com.chillpavz.seamlessores.content.OreType.QUARTZ;
import static com.chillpavz.seamlessores.content.OreType.REDSTONE;
import static com.chillpavz.seamlessores.content.OreType.ZINC;

/**
 * A stone that ore sits in, where no ore of that look exists.
 *
 * <p>Declared by id, never by Block reference: a host may belong to another mod, which may register
 * after us, and this mod never compiles against it. The block is looked up when first needed, which is
 * always after every mod has registered (and for the game's own rock, at any time).
 *
 * <p>Two kinds of host, and the difference is where their ores come from:
 * <ul>
 *   <li><b>The game's own rock</b> ({@link #placedBy()} null): granite, diorite, andesite and tuff take
 *       the ore that generates in them, by tier (see {@link OreTier}); dripstone, basalt and
 *       blackstone each have a mechanism of their own. Which ores pair is derived from the ore table.</li>
 *   <li><b>A stone another mod places</b>: Blockus' limestone, Create's strata, Twigs' rhyolite.
 *       Such a stone is laid down AFTER the ores (or the ores into it), so it ends up around ore of
 *       every form, the "swallowed" ores. Which ones is measured, not derived: every ore that reaches
 *       the stone's height band in its biome at a rate above the floor. A missing pair is a visible
 *       bug, because the stone swallows that ore regardless. Its variants exist while the mod that
 *       places it is installed. That is the stone's own mod, except for the vanilla rock in Create's
 *       strata: calcite is such a host only because Create lays it down in bands, so it hangs on
 *       Create (calcite_iron_ore; minecraft_calcite_iron_ore before 6.0.0, aliased).</li>
 * </ul>
 * Dripstone is both: the game's own rock with derived pairs, which Create's strata also lay over ore.
 *
 * <p>A swallowed ore that never forms in the stone (the fixed geology rule, {@link OreGeology}) gets no
 * variant there: worldgen turns it into the stone instead.
 *
 * <p>tools/&lt;band&gt;/generate_assets.py PARSES this table, and so does Seamless Glowing Ores' pack
 * generator: keep each host one expression of the shape {@code vanilla("path", OreTier.X, MapColor.Y)}
 * (with an optional second id path) or {@code placed("namespace", "path", OreTier.X, MapColor.Y, ORE, ...)},
 * optionally followed by {@code .placedBy("mod")}, {@code .swallowing("mod", ORE, ...)} or {@code .backportedBy("mod")}.
 */
public final class HostStone {

    // --- The game's own rock ---------------------------------------------------------------------
    // Stone and deepslate are absent: vanilla ships matching ores for both.
    public static final HostStone GRANITE = vanilla("granite", OreTier.STONE, MapColor.DIRT);
    public static final HostStone DIORITE = vanilla("diorite", OreTier.STONE, MapColor.QUARTZ);
    public static final HostStone ANDESITE = vanilla("andesite", OreTier.STONE, MapColor.STONE);
    // Tuff sits in deepslate_ore_replaceables, so vanilla currently puts deepslate-textured ore in it.
    // That is the most visible seam in the game and the clearest single win for this mod.
    public static final HostStone TUFF = vanilla("tuff", OreTier.DEEPSLATE, MapColor.TERRACOTTA_GRAY);
    // Ore never generates IN dripstone. The dripstone cluster converts the cave shell after the ores
    // and skips them, so its variants are swapped in there instead of by the ore features. One variant
    // per ore covers both tiers: the caves straddle y=0, so deepslate ore gets wrapped as well.
    // Create's strata lay dripstone too, in the mountains as well, and swallow these ores there.
    public static final HostStone DRIPSTONE = vanilla("dripstone", "dripstone_block", OreTier.DRIPSTONE,
            MapColor.TERRACOTTA_BROWN)
            .swallowing("create", COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    // Cinnabar is the game's own rock from 26.2; on this band Vanilla Backport adds it under the same id,
    // in its Sulfur Caves, so the host exists only with that mod (an id test alone would also match
    // another mod's minecraft:cinnabar). Its variants ADD ore, see OreTier.CINNABAR.
    public static final HostStone CINNABAR = vanilla("cinnabar", OreTier.CINNABAR, MapColor.COLOR_RED)
            .backportedBy("vanillabackport");
    // Nether hosts: the two stones in base_stone_nether besides netherrack itself. Their variants ADD
    // ore, see OreTier.NETHER, so their worldgen injection is config-gated.
    public static final HostStone BASALT = vanilla("basalt", OreTier.NETHER, MapColor.COLOR_BLACK);
    public static final HostStone BLACKSTONE = vanilla("blackstone", OreTier.NETHER, MapColor.COLOR_BLACK);
    // The same rock deep in the Overworld, a stone other worldgen places: Terralith (mod or datapack)
    // puts blackstone in deepslate_ore_replaceables and lays it in its thermal and mantle caves before
    // the ores, so ore lands in it. Measured and judged like any such stone (pairs, fixed geology rule),
    // but present in every game, because a datapack cannot be detected at registration: its variants
    // only generate where a pack lays the rock. Its ids were minecraft_blackstone_* before 6.0.0 (aliased); gold keeps
    // minecraft_blackstone_gold_ore, because blackstone_gold_ore was the Nether one's.
    public static final HostStone MINECRAFT_BLACKSTONE = placed("minecraft", "blackstone", OreTier.DEEPSLATE,
            MapColor.COLOR_BLACK,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    // Calcite and smooth basalt are in no ore replaceables tag, so ore never generates in them on its
    // own; they are hosts only where Create lays them down, below.

    // --- Stones other mods place ------------------------------------------------------------------
    // The tier is the ore form a variant takes its strength, experience and drops from: every host
    // under 3.0 hardness takes the stone ore's, the rest the deepslate ore's. Which of the game's ores
    // each one swallows is measured for this band by the pair model (references/tools/som-grid).

    // Blockus (Fabric). Map colours read from BlockusBlocks. Limestone, marble and bluestone copy stone's
    // properties and viridite copies deepslate's; viridite lies deep and in the deep dark: no coal, no emerald.
    public static final HostStone BLOCKUS_LIMESTONE = placed("blockus", "limestone", OreTier.STONE, MapColor.WOOD,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone BLOCKUS_MARBLE = placed("blockus", "marble", OreTier.STONE, MapColor.QUARTZ,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone BLOCKUS_BLUESTONE = placed("blockus", "bluestone", OreTier.STONE, MapColor.COLOR_CYAN,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone BLOCKUS_VIRIDITE = placed("blockus", "viridite", OreTier.DEEPSLATE, MapColor.PLANT,
            IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);

    // Create. Its strata are one layered feature per dimension, which also lays down three of the game's
    // stones. Scoria and smooth basalt are in BOTH strata, so they take the overworld ores and the two
    // Nether ones; scorchia only the Nether. Map colours and hardness as read on 26.x.
    public static final HostStone CREATE_ASURINE = placed("create", "asurine", OreTier.STONE, MapColor.COLOR_BLUE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone CREATE_CRIMSITE = placed("create", "crimsite", OreTier.STONE, MapColor.COLOR_RED,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone CREATE_LIMESTONE = placed("create", "limestone", OreTier.STONE, MapColor.SAND,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone CREATE_OCHRUM = placed("create", "ochrum", OreTier.STONE, MapColor.TERRACOTTA_YELLOW,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone CREATE_SCORCHIA = placed("create", "scorchia", OreTier.STONE,
            MapColor.TERRACOTTA_GRAY,
            NETHER_GOLD, QUARTZ);
    public static final HostStone CREATE_SCORIA = placed("create", "scoria", OreTier.STONE, MapColor.COLOR_BROWN,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC, NETHER_GOLD, QUARTZ);
    public static final HostStone CREATE_VERIDIUM = placed("create", "veridium", OreTier.STONE, MapColor.WARPED_NYLIUM,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone MINECRAFT_CALCITE = placed("minecraft", "calcite", OreTier.STONE,
            MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC).placedBy("create");
    public static final HostStone MINECRAFT_SMOOTH_BASALT = placed("minecraft", "smooth_basalt", OreTier.STONE,
            MapColor.COLOR_BLACK,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC, NETHER_GOLD, QUARTZ).placedBy("create");

    // Create: TFMG lays strata of its own with Create's layered feature, 1 in 18 chunks from y -30 to 70.
    // Bauxite copies deepslate's properties, galena and lignite calcite's, all at hardness 1.25 or under
    // (TFMGPaletteStoneTypes, TFMGBlocks): stone tier.
    public static final HostStone TFMG_BAUXITE = placed("tfmg", "bauxite", OreTier.STONE, MapColor.DEEPSLATE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone TFMG_GALENA = placed("tfmg", "galena", OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone TFMG_LIGNITE = placed("tfmg", "lignite", OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Twigs: rhyolite (a pillar, hardness 1.5) low in the overworld, schist (1.0) in mountains, bloodstone
    // (1.0) in three Nether biomes. Map colours from their DyeColor in TwigsBlocks.
    public static final HostStone TWIGS_RHYOLITE = placed("twigs", "rhyolite", OreTier.STONE, MapColor.COLOR_BROWN,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone TWIGS_SCHIST = placed("twigs", "schist", OreTier.STONE, MapColor.SNOW,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone TWIGS_BLOODSTONE = placed("twigs", "bloodstone", OreTier.STONE, MapColor.COLOR_GRAY,
            NETHER_GOLD, QUARTZ);

    // Born in Chaos: black argillite blobs (size 27, three a chunk, y -17 to 17) laid over stone, granite,
    // diorite and andesite AFTER the game's ores, in every Overworld biome. Hardness 4.0, so it takes the
    // deepslate ore's form. A host only (owner, 15 Oct 2026); the mod is All Rights Reserved, so its
    // texture is referenced by key, never shipped.
    public static final HostStone BORN_IN_CHAOS_V1_BLACK_ARGILLITE = placed("born_in_chaos_v1", "black_argillite",
            OreTier.DEEPSLATE, MapColor.COLOR_BLACK,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // EmbellishCraft (Forge only on this band): one minecraft:ore blob per stone on both ore
    // replaceables tags, added at underground_ores AFTER the game's ores, so ore stays inside as stone ore.
    // Every Overworld biome, larvikite in cold ones. Hardness 1.5 (stone's form) and map colours read from
    // its RockType and InitRockBlocks.
    public static final HostStone EMBELLISHCRAFT_BASALT = placed("embellishcraft", "basalt",
            OreTier.STONE, MapColor.COLOR_BLACK,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone EMBELLISHCRAFT_SLATE = placed("embellishcraft", "slate",
            OreTier.STONE, MapColor.TERRACOTTA_BLUE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);
    public static final HostStone EMBELLISHCRAFT_MARBLE = placed("embellishcraft", "marble",
            OreTier.STONE, MapColor.QUARTZ,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);
    public static final HostStone EMBELLISHCRAFT_GNEISS = placed("embellishcraft", "gneiss",
            OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, ZINC);
    public static final HostStone EMBELLISHCRAFT_JADE = placed("embellishcraft", "jade",
            OreTier.STONE, MapColor.TERRACOTTA_GREEN,
            COAL, IRON, COPPER, GOLD, EMERALD);
    public static final HostStone EMBELLISHCRAFT_LARVIKITE = placed("embellishcraft", "larvikite",
            OreTier.STONE, MapColor.TERRACOTTA_LIGHT_BLUE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);

    // Quark (Forge at 1.20.1, NeoForge at 1.21.1): its big stone clusters are a code generator at
    // underground_decoration, AFTER every ore feature, replacing stone, granite, diorite and andesite, so ore
    // stays inside as stone ore (the chunk sweep restyles it). Limestone in swamps and oceans, jasper in
    // badlands and sandy biomes, shale in snowy (and, from 1.21.1, cold) ones, y 20 to 80. Hardness 1.5
    // and map colours read from its NewStoneTypesModule. Myalite (the End) waits for a colour handler.
    public static final HostStone QUARK_LIMESTONE = placed("quark", "limestone",
            OreTier.STONE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone QUARK_JASPER = placed("quark", "jasper",
            OreTier.STONE, MapColor.TERRACOTTA_RED,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone QUARK_SHALE = placed("quark", "shale",
            OreTier.STONE, MapColor.ICE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Regions Unexplored (Fabric and Forge, 0.5.6): surface-rule skins, laid before every feature, and on this band in
    // no ore replaceables tag, mossy stone included (1.21.1 tags it): all three ADD ore, so their switches are Off by
    // default. Mossy stone in maple forests, argillite on the Ancient Delta's cave floors, chalk in the Chalk Cliffs.
    public static final HostStone REGIONS_UNEXPLORED_MOSSY_STONE = placed("regions_unexplored", "mossy_stone",
            OreTier.STONE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);
    public static final HostStone REGIONS_UNEXPLORED_ARGILLITE = placed("regions_unexplored", "argillite",
            OreTier.STONE, MapColor.TERRACOTTA_ORANGE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);
    public static final HostStone REGIONS_UNEXPLORED_CHALK = placed("regions_unexplored", "chalk",
            OreTier.STONE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, EMERALD);

    // Blue Power (Forge, 0.10): one minecraft:ore blob on base_stone_overworld at underground_ores, AFTER the game's
    // ores, which stay inside it. Every Overworld biome, y 46 to 128. Hardness 5 (BlockStoneOre), so the deepslate
    // form; no map colour.
    public static final HostStone BLUEPOWER_MARBLE = placed("bluepower", "marble",
            OreTier.DEEPSLATE, MapColor.NONE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);

    // Primal Magick (Forge at 1.20.1, NeoForge above): marble as two minecraft:ore blobs on base_stone_overworld at
    // underground_ores, AFTER the game's ores, which stay inside. Every Overworld biome, y 0 to 60 and 64 to 128.
    // Hardness 1.5, map colour read from BlocksPM. Its id is marble_raw up to 1.21.1, marble from 26.1.
    public static final HostStone PRIMALMAGICK_MARBLE_RAW = placed("primalmagick", "marble_raw",
            OreTier.STONE, MapColor.QUARTZ,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Valoria (Forge at 1.20.1, NeoForge at 1.21.1), all AFTER the game's ores, which stay inside: limestone is a
    // minecraft:ore blob on stone_ore_replaceables, every Overworld biome; ancient stone is the core of its
    // ephemarite balls, laid over plain stone in about one chunk in seven. Hardness as stone, map colours read from
    // BlockRegistry.
    public static final HostStone VALORIA_LIMESTONE = placed("valoria", "limestone",
            OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone VALORIA_ANCIENT_STONE = placed("valoria", "ancient_stone",
            OreTier.STONE, MapColor.TERRACOTTA_BROWN,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Samurai Dynasty (Forge at 1.20.1, NeoForge above): spirit stone is a minecraft:ore blob on
    // stone_ore_replaceables at underground_ores, AFTER the game's ores, which stay inside. Every Overworld biome,
    // any height up to 120. Hardness 4 (BlocksRegistry), so the deepslate form. Its id is spirit_stone_base at
    // 1.20.1.
    public static final HostStone SAMURAI_DYNASTY_SPIRIT_STONE_BASE = placed("samurai_dynasty", "spirit_stone_base",
            OreTier.DEEPSLATE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Scorched Guns 2 (Forge): phosphorite is a minecraft:ore blob of 64 on stone_ore_replaceables at
    // underground_ores, AFTER the game's ores, which stay inside. Every Overworld biome, y -64 to 100. Hardness 1.5.
    public static final HostStone SCGUNS_PHOSPHORITE = placed("scguns", "phosphorite",
            OreTier.STONE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Railcraft Reborn (Forge): quarried stone is a minecraft:ore blob on base_stone_overworld at underground_ores,
    // AFTER the game's ores, which stay inside. Forests, y 20 to 80. A copy of stone. From 1.21.1 it is a patch at
    // the surface that replaces ore too, so it hosts none there.
    public static final HostStone RAILCRAFT_QUARRIED_STONE = placed("railcraft", "quarried_stone",
            OreTier.STONE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);

    // Create Nuclear (Fabric and Forge at 1.20.1, NeoForge at 1.21.1): autunite is a layer of its Create strata, one
    // body in 64 chunks, y -63 to 16, at underground_ores over stone and deepslate, AFTER the game's ores, which stay
    // inside. Four textures, as Create's stones. Hardness 1.25 and map colour read from CNPaletteStoneTypes.
    public static final HostStone CREATENUCLEAR_AUTUNITE = placed("createnuclear", "autunite",
            OreTier.STONE, MapColor.COLOR_GREEN,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Fossils and Archeology: Revival (Fabric and Forge): volcanic rock is a minecraft:ore blob on
    // deepslate_ore_replaceables, added from code at underground_ores, AFTER the game's ores, which stay inside it as
    // deepslate ore. Every Overworld biome, below y 0. Hardness 1 and map colour read from ModBlocks.
    public static final HostStone FOSSIL_VOLCANIC_ROCK = placed("fossil", "volcanic_rock",
            OreTier.STONE, MapColor.COLOR_BLACK,
            IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);

    // Terramity (Forge): igneostone is a replace blob of radius 5 over plain stone at underground_decoration, a step
    // AFTER the ores, which stay inside it. Every Overworld biome, one a chunk, y -60 to 64. Its own ruby has a block
    // in it already. Hardness 2.5, no map colour (IgneostoneBlock).
    public static final HostStone TERRAMITY_IGNEOSTONE = placed("terramity", "igneostone",
            OreTier.STONE, MapColor.NONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // HBM's Nuclear Tech: Continuum (both loaders): its limestone is a small ore blob on base_stone_overworld at
    // underground_ores, AFTER the game's ores, which stay inside. Every Overworld biome, y 25 to 54. Hardness 5
    // (ModOreBlocks), so the deepslate form. Its pairs are the game's ores, zinc and the largest mods' ores only
    // (shared/tools/approved.py, SMALL).
    public static final HostStone HBM_STONE_RESOURCE_LIMESTONE = placed("hbm", "stone_resource_limestone",
            OreTier.DEEPSLATE, MapColor.STONE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);

    // Forbidden and Arcanus: the bottom 13 blocks of the overworld. Darkstone copies stone at
    // hardness 4.5 (ModBlocks), so it takes the deepslate ore's form.
    public static final HostStone FORBIDDEN_ARCANUS_DARKSTONE = placed("forbidden_arcanus", "darkstone",
            OreTier.DEEPSLATE, MapColor.STONE,
            IRON, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);

    // Meadow: limestone in the Meadow biome, laid after every ore. Meadow already puts its own alpine ores
    // in it for the game's ores it covers, so only the others are paired here. Copies stone.
    public static final HostStone MEADOW_LIMESTONE = placed("meadow", "limestone", OreTier.STONE, MapColor.STONE,
            ZINC);

    // Mythic Upgrades: its own two cave biomes, which list no emerald; not in any ore replaceables tag,
    // and zinc is placed after them, so zinc never reaches them. Sapphire schist is its Nether rifts
    // stone, where it swallows only Mythic Upgrades' own ruby ore.
    public static final HostStone MYTHICUPGRADES_AQUAMARINE_SCHIST = placed("mythicupgrades", "aquamarine_schist",
            OreTier.STONE, MapColor.COLOR_LIGHT_BLUE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND);
    public static final HostStone MYTHICUPGRADES_CITRINE_SCHIST = placed("mythicupgrades", "citrine_schist",
            OreTier.STONE, MapColor.COLOR_YELLOW,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND);
    public static final HostStone MYTHICUPGRADES_PERIDOT_SCHIST = placed("mythicupgrades", "peridot_schist",
            OreTier.STONE, MapColor.COLOR_LIGHT_GREEN,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND);
    public static final HostStone MYTHICUPGRADES_TOPAZ_SCHIST = placed("mythicupgrades", "topaz_schist", OreTier.STONE,
            MapColor.COLOR_ORANGE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND);
    public static final HostStone MYTHICUPGRADES_SAPPHIRE_SCHIST = placed("mythicupgrades", "sapphire_schist",
            OreTier.STONE, MapColor.LAPIS);
    // The End: its own End biome (mythic_barrens) lays ametrine schist, ametrine ore, jade schist, jade ore,
    // in that order, so jade schist swallows the ametrine placed before it; ametrine schist comes first and
    // swallows nothing. Its own gem in its own schist stays the author's look. Hardness 1.5, resistance 6.0
    // and map colour read from MythicBlocks.
    public static final HostStone MYTHICUPGRADES_JADE_SCHIST = placed("mythicupgrades", "jade_schist",
            OreTier.STONE, MapColor.PLANT);

    // Promenade (Fabric). Both in stone_ore_replaceables, so later ore lands in them.
    public static final HostStone PROMENADE_ASPHALT = placed("promenade", "asphalt", OreTier.STONE, MapColor.DEEPSLATE,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);
    public static final HostStone PROMENADE_BLUNITE = placed("promenade", "blunite", OreTier.STONE,
            MapColor.TERRACOTTA_CYAN,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Spawn: reefstone under the oceans, y 10 to 63. Hardness 1.0 (SpawnBlocks).
    public static final HostStone SPAWN_REEFSTONE = placed("spawn", "reefstone", OreTier.STONE,
            MapColor.TERRACOTTA_GRAY,
            COAL, IRON, COPPER, GOLD, REDSTONE, EMERALD, LAPIS, DIAMOND, ZINC);

    // Oh The Biomes We've Gone: its rock is in no ore tag and is laid by surface rules, before every feature, so
    // a variant here ADDS ore (its switch is Off by default). Dacite fills the top 10 blocks of stone in Dacite
    // Ridges, white dacite the same in Skyris Vale and on the Dacite Shore, red rock the floor where the surface
    // noise is high in Red Rock Valley and Peaks. Map colours read from its BWGBlocks.
    public static final HostStone BIOMESWEVEGONE_DACITE = placed("biomeswevegone", "dacite",
            OreTier.STONE, MapColor.TERRACOTTA_BROWN,
            COAL, IRON, COPPER, GOLD, EMERALD, ZINC);
    public static final HostStone BIOMESWEVEGONE_WHITE_DACITE = placed("biomeswevegone", "white_dacite",
            OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, EMERALD, LAPIS, ZINC);
    public static final HostStone BIOMESWEVEGONE_RED_ROCK = placed("biomeswevegone", "red_rock",
            OreTier.STONE, MapColor.COLOR_RED,
            COAL, IRON, COPPER, GOLD, EMERALD, ZINC);

    // Galosphere (Fabric and Forge at 1.20.1): pink salt is laid by noise patches on the floors and ceilings of Pink Salt
    // Caves at vegetal_decoration, AFTER every ore feature, replacing base_stone_overworld 3 blocks deep and
    // never an ore block, so ore stays inside as stone or deepslate ore (the chunk sweep restyles it). Pink,
    // rose or pastel by noise. Rock salt keeps only what a salt bed holds (OreGeology), so the game's ores
    // walled in by it become salt. Strength 0.75 and no map colour, read from its GBlocks.
    public static final HostStone GALOSPHERE_PINK_SALT = placed("galosphere", "pink_salt",
            OreTier.STONE, MapColor.NONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);
    public static final HostStone GALOSPHERE_ROSE_PINK_SALT = placed("galosphere", "rose_pink_salt",
            OreTier.STONE, MapColor.NONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);
    public static final HostStone GALOSPHERE_PASTEL_PINK_SALT = placed("galosphere", "pastel_pink_salt",
            OreTier.STONE, MapColor.NONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);

    // Atmospheric (Forge): its surface rule lays arid and red arid sandstone under Dunes, Spiny Thicket and
    // Scrubland (the floor's surface depth plus up to 30, the game's desert sandstone rule) and the four travertines
    // one surface depth deep in Hot Springs below y 93, by noise; before every feature and in no ore tag, so these
    // variants ADD ore (switches Off by default). Their biomes list no emerald. Map colours read from its
    // AtmosphericProperties.
    public static final HostStone ATMOSPHERIC_ARID_SANDSTONE = placed("atmospheric", "arid_sandstone",
            OreTier.STONE, MapColor.SAND,
            COAL, IRON, COPPER, GOLD, LAPIS, ZINC);
    public static final HostStone ATMOSPHERIC_RED_ARID_SANDSTONE = placed("atmospheric", "red_arid_sandstone",
            OreTier.STONE, MapColor.TERRACOTTA_ORANGE,
            COAL, IRON, COPPER, GOLD, LAPIS, ZINC);
    public static final HostStone ATMOSPHERIC_IVORY_TRAVERTINE = placed("atmospheric", "ivory_travertine",
            OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, ZINC);
    public static final HostStone ATMOSPHERIC_PEACH_TRAVERTINE = placed("atmospheric", "peach_travertine",
            OreTier.STONE, MapColor.TERRACOTTA_PINK,
            COAL, IRON, COPPER, GOLD, ZINC);
    public static final HostStone ATMOSPHERIC_PERSIMMON_TRAVERTINE = placed("atmospheric", "persimmon_travertine",
            OreTier.STONE, MapColor.TERRACOTTA_ORANGE,
            COAL, IRON, COPPER, GOLD, ZINC);
    public static final HostStone ATMOSPHERIC_SAFFRON_TRAVERTINE = placed("atmospheric", "saffron_travertine",
            OreTier.STONE, MapColor.COLOR_RED,
            COAL, IRON, COPPER, GOLD, ZINC);

    // YUNG's Cave Biomes (Fabric and Forge): ancient sandstone as noisy spheres on the Lost Caves' walls at
    // local_modifications, BEFORE the ores, and in both ore replaceables tags, so the game's stone ore forms in it:
    // a restyle. The Lost Caves list no emerald. Map colour read from its BlockModule.
    public static final HostStone YUNGSCAVEBIOMES_ANCIENT_SANDSTONE = placed("yungscavebiomes", "ancient_sandstone",
            OreTier.STONE, MapColor.SAND,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);

    // Darker Depths (Forge): its surface rules (DDSurfaceRules) fill the Molten Cavern with darkslate, floor
    // the Glowshroom Forest with grimestone and the Sandy Catacombs with one block of aridrock, before every
    // feature; all three are in deepslate_ore_replaceables, so the game's deepslate ore forms in them: restyles.
    // Their biomes list no emerald. Darkslate and grimestone take no map colour, aridrock sand (DDBlocks).
    // Duskrock is placed by nothing (its features are in no biome modifier) and arid deepslate is in no ore tag.
    public static final HostStone DARKERDEPTHS_DARKSLATE = placed("darkerdepths", "darkslate",
            OreTier.DEEPSLATE, MapColor.NONE,
            COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);
    public static final HostStone DARKERDEPTHS_GRIMESTONE = placed("darkerdepths", "grimestone",
            OreTier.DEEPSLATE, MapColor.NONE,
            IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);
    public static final HostStone DARKERDEPTHS_ARIDROCK = placed("darkerdepths", "aridrock",
            OreTier.DEEPSLATE, MapColor.SAND,
            IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, ZINC);

    // Nature's Spirit (Fabric and Forge): every stone is laid at raw_generation, before the ores. Travertine (cliffs)
    // is in stone_ore_replaceables, so ore lands in it: a restyle. Chert (replace blobs under badlands and arid
    // surfaces), white chalk and pink sandstone (cliffs) are in no ore tag, so their variants ADD ore (switches
    // Off by default). Nature's Spirit ships its own chert ores for the game's eight, so chert takes only zinc of
    // these. Their biomes list no emerald. Map colours read from its NSBlocks.
    public static final HostStone NATURES_SPIRIT_CHERT = placed("natures_spirit", "chert",
            OreTier.STONE, MapColor.WOOD,
            ZINC);
    public static final HostStone NATURES_SPIRIT_TRAVERTINE = placed("natures_spirit", "travertine",
            OreTier.STONE, MapColor.COLOR_LIGHT_GRAY,
            COAL, IRON, COPPER, GOLD, LAPIS, ZINC);
    public static final HostStone NATURES_SPIRIT_WHITE_CHALK = placed("natures_spirit", "white_chalk",
            OreTier.STONE, MapColor.TERRACOTTA_WHITE,
            COAL, IRON, COPPER, GOLD, ZINC);
    public static final HostStone NATURES_SPIRIT_PINK_SANDSTONE = placed("natures_spirit", "pink_sandstone",
            OreTier.STONE, MapColor.SAND,
            COAL, IRON, COPPER, GOLD, ZINC);

    // BetterEnd (Fabric only, every band): its End biomes' surface rules lay these, before every feature, in no
    // ore tag, so the End's ores never form in them and a variant ADDS ore (switches Off by default). Brimstone
    // takes its inactive look, the one it is laid in. Umbralith picks one of seven textures by weight, as
    // BetterEnd's own blockstate; its glowing layers are not drawn.
    public static final HostStone BETTEREND_FLAVOLITE = placed("betterend", "flavolite", OreTier.STONE, null);
    public static final HostStone BETTEREND_VIOLECITE = placed("betterend", "violecite", OreTier.STONE, null);
    public static final HostStone BETTEREND_SULPHURIC_ROCK = placed("betterend", "sulphuric_rock", OreTier.STONE, null);
    public static final HostStone BETTEREND_BRIMSTONE = placed("betterend", "brimstone", OreTier.STONE, null);
    public static final HostStone BETTEREND_UMBRALITH = placed("betterend", "umbralith", OreTier.STONE, null);
    public static final HostStone BETTEREND_AZURE_JADESTONE = placed("betterend", "azure_jadestone", OreTier.STONE, null);
    public static final HostStone BETTEREND_SANDY_JADESTONE = placed("betterend", "sandy_jadestone", OreTier.STONE, null);
    public static final HostStone BETTEREND_VIRID_JADESTONE = placed("betterend", "virid_jadestone", OreTier.STONE, null);

    // The Outer End (Forge at 1.20.1): violite and its tangled kinds are minecraft:ore blobs at the strongholds
    // step and ancient stone one at local_modifications, both before the End's ores, replacing end stone, in no
    // ore tag: a variant ADDS ore. Its halite is rock salt, which keeps no End ore, so it is no host.
    public static final HostStone OUTER_END_VIOLITE = placed("outer_end", "violite", OreTier.STONE, null);
    public static final HostStone OUTER_END_ROSE_TANGLED_VIOLITE = placed("outer_end", "rose_tangled_violite", OreTier.STONE, null);
    public static final HostStone OUTER_END_MINT_TANGLED_VIOLITE = placed("outer_end", "mint_tangled_violite", OreTier.STONE, null);
    public static final HostStone OUTER_END_COBALT_TANGLED_VIOLITE = placed("outer_end", "cobalt_tangled_violite", OreTier.STONE, null);
    public static final HostStone OUTER_END_ANCIENT_STONE = placed("outer_end", "ancient_stone", OreTier.STONE, null);

    // Enlightend (Forge at 1.20.1): palerock is laid by its own features under the End islands, around the
    // adamantite nodes, in no ore tag: a variant ADDS ore.
    public static final HostStone ENLIGHTENED_END_PALEROCK = placed("enlightened_end", "palerock", OreTier.STONE, null);

    // Legendary Monsters (Forge at 1.20.1, NeoForge at 1.21.1): enderstone deposits are minecraft:ore blobs on end
    // stone, in no ore tag: a variant ADDS ore.
    public static final HostStone LEGENDARY_MONSTERS_ENDERSTONE = placed("legendary_monsters", "enderstone", OreTier.STONE, null);

    // Unusual End (Forge at 1.20.1, NeoForge at 1.21.1): patches, piles and isles in its Gloopstone Highlands and
    // raw purpur in the End, in no ore tag: a variant ADDS ore. Gloopslate turns a quarter at random, as its own
    // blockstate.
    public static final HostStone UNUSUALEND_GLOOPSTONE = placed("unusualend", "gloopstone", OreTier.STONE, null);
    public static final HostStone UNUSUALEND_GLOOPSLATE = placed("unusualend", "gloopslate", OreTier.STONE, null);
    public static final HostStone UNUSUALEND_WARPED_STONE = placed("unusualend", "warped_stone", OreTier.STONE, null);
    public static final HostStone UNUSUALEND_GNEISS = placed("unusualend", "gneiss", OreTier.STONE, null);
    public static final HostStone UNUSUALEND_RAW_PURPUR_BLOCK = placed("unusualend", "raw_purpur_block", OreTier.STONE, null);

    // Endless Biomes (Forge at 1.20.1): slipstone and arkan are laid by its own features at local_modifications,
    // before the End's ores, in no ore tag: a variant ADDS ore.
    public static final HostStone ENDLESSBIOMES_SLIPSTONE = placed("endlessbiomes", "slipstone", OreTier.STONE, null);
    public static final HostStone ENDLESSBIOMES_ARKAN = placed("endlessbiomes", "arkan", OreTier.STONE, null);

    /**
     * Registration order: the game's own rock first, then the stones other mods place, by mod, as the
     * config screen lists them.
     */
    public static final List<HostStone> ALL = List.of(
            GRANITE, DIORITE, ANDESITE, TUFF, DRIPSTONE, CINNABAR, BASALT, BLACKSTONE, MINECRAFT_BLACKSTONE,
            BLOCKUS_LIMESTONE, BLOCKUS_MARBLE, BLOCKUS_BLUESTONE, BLOCKUS_VIRIDITE, CREATE_ASURINE, CREATE_CRIMSITE,
            CREATE_LIMESTONE, CREATE_OCHRUM, CREATE_SCORCHIA, CREATE_SCORIA, CREATE_VERIDIUM, MINECRAFT_CALCITE,
            MINECRAFT_SMOOTH_BASALT, TFMG_BAUXITE, TFMG_GALENA, TFMG_LIGNITE, TWIGS_RHYOLITE, TWIGS_SCHIST,
            TWIGS_BLOODSTONE, BORN_IN_CHAOS_V1_BLACK_ARGILLITE, EMBELLISHCRAFT_BASALT, EMBELLISHCRAFT_SLATE, EMBELLISHCRAFT_MARBLE, EMBELLISHCRAFT_GNEISS, EMBELLISHCRAFT_JADE, EMBELLISHCRAFT_LARVIKITE,
            QUARK_LIMESTONE, QUARK_JASPER, QUARK_SHALE,
            REGIONS_UNEXPLORED_MOSSY_STONE, REGIONS_UNEXPLORED_ARGILLITE, REGIONS_UNEXPLORED_CHALK,
            BLUEPOWER_MARBLE,
            PRIMALMAGICK_MARBLE_RAW,
            VALORIA_LIMESTONE, VALORIA_ANCIENT_STONE,
            SAMURAI_DYNASTY_SPIRIT_STONE_BASE,
            SCGUNS_PHOSPHORITE,
            RAILCRAFT_QUARRIED_STONE,
            CREATENUCLEAR_AUTUNITE,
            FOSSIL_VOLCANIC_ROCK,
            TERRAMITY_IGNEOSTONE,
            HBM_STONE_RESOURCE_LIMESTONE,
            FORBIDDEN_ARCANUS_DARKSTONE, MEADOW_LIMESTONE, MYTHICUPGRADES_AQUAMARINE_SCHIST,
            MYTHICUPGRADES_CITRINE_SCHIST, MYTHICUPGRADES_PERIDOT_SCHIST, MYTHICUPGRADES_TOPAZ_SCHIST,
            MYTHICUPGRADES_SAPPHIRE_SCHIST, MYTHICUPGRADES_JADE_SCHIST, PROMENADE_ASPHALT, PROMENADE_BLUNITE, SPAWN_REEFSTONE,
            BIOMESWEVEGONE_DACITE, BIOMESWEVEGONE_WHITE_DACITE, BIOMESWEVEGONE_RED_ROCK,
            GALOSPHERE_PINK_SALT, GALOSPHERE_ROSE_PINK_SALT, GALOSPHERE_PASTEL_PINK_SALT,
            ATMOSPHERIC_ARID_SANDSTONE, ATMOSPHERIC_RED_ARID_SANDSTONE, ATMOSPHERIC_IVORY_TRAVERTINE, ATMOSPHERIC_PEACH_TRAVERTINE,
            ATMOSPHERIC_PERSIMMON_TRAVERTINE, ATMOSPHERIC_SAFFRON_TRAVERTINE, YUNGSCAVEBIOMES_ANCIENT_SANDSTONE, DARKERDEPTHS_DARKSLATE,
            DARKERDEPTHS_GRIMESTONE, DARKERDEPTHS_ARIDROCK, NATURES_SPIRIT_CHERT, NATURES_SPIRIT_TRAVERTINE,
            NATURES_SPIRIT_WHITE_CHALK, NATURES_SPIRIT_PINK_SANDSTONE,
            BETTEREND_FLAVOLITE, BETTEREND_VIOLECITE, BETTEREND_SULPHURIC_ROCK, BETTEREND_BRIMSTONE,
            BETTEREND_UMBRALITH, BETTEREND_AZURE_JADESTONE, BETTEREND_SANDY_JADESTONE, BETTEREND_VIRID_JADESTONE,
            OUTER_END_VIOLITE, OUTER_END_ROSE_TANGLED_VIOLITE, OUTER_END_MINT_TANGLED_VIOLITE, OUTER_END_COBALT_TANGLED_VIOLITE,
            OUTER_END_ANCIENT_STONE,
            ENLIGHTENED_END_PALEROCK,
            LEGENDARY_MONSTERS_ENDERSTONE,
            UNUSUALEND_GLOOPSTONE, UNUSUALEND_GLOOPSLATE, UNUSUALEND_WARPED_STONE, UNUSUALEND_GNEISS,
            UNUSUALEND_RAW_PURPUR_BLOCK,
            ENDLESSBIOMES_SLIPSTONE, ENDLESSBIOMES_ARKAN);

    private final String name;
    private final ResourceLocation id;
    private final OreTier tier;
    private final MapColor mapColor;
    private final String placedBy;
    private final String swallowedBy;
    private final List<OreType> swallows;
    private final List<OreType> refused;
    private volatile Block block;
    /** The mod that adds this game rock to this band, or null: see {@link #backportedBy}. */
    private String backportedBy;

    private HostStone(String name, ResourceLocation id, OreTier tier, MapColor mapColor, String placedBy,
                      String swallowedBy, List<OreType> listed) {
        this.name = name;
        this.id = id;
        this.tier = tier;
        this.mapColor = mapColor;
        this.placedBy = placedBy;
        this.swallowedBy = swallowedBy;
        // The listed ores and the measured modded ones, in ore table order: the registration and
        // creative tab order.
        final Set<OreType> all = new LinkedHashSet<>(listed);
        all.addAll(ModdedPairs.of(id.toString()));
        final List<OreType> swallows = new ArrayList<>();
        final List<OreType> refused = new ArrayList<>();
        for (OreType ore : OreType.ALL) {
            if (all.contains(ore)) {
                swallows.add(ore);
                if (OreGeology.fixed(name, ore.key())) {
                    refused.add(ore);
                }
            }
        }
        this.swallows = List.copyOf(swallows);
        this.refused = List.copyOf(refused);
    }

    /** The game's own rock, {@code minecraft:<name>}. */
    private static HostStone vanilla(String name, OreTier tier, MapColor mapColor) {
        return vanilla(name, name, tier, mapColor);
    }

    /** The game's own rock whose id path is not the name its variants carry (dripstone_block). */
    private static HostStone vanilla(String name, String path, OreTier tier, MapColor mapColor) {
        return new HostStone(name, new ResourceLocation("minecraft", path), tier, mapColor, null, null, List.of());
    }

    /**
     * A stone the mod {@code namespace} places, around the listed ores and the measured modded ones.
     * Its name carries the namespace, because two mods may each have a limestone.
     */
    private static HostStone placed(String namespace, String path, OreTier tier, MapColor mapColor, OreType... ores) {
        return new HostStone(namespace + "_" + path, new ResourceLocation(namespace, path), tier,
                mapColor, namespace, namespace, List.of(ores));
    }

    /** The same stone, present only while {@code modId} is installed: it is that mod that places it. */
    private HostStone placedBy(String modId) {
        return new HostStone(name, id, tier, mapColor, modId, modId, swallows);
    }

    /**
     * The same rock, which only {@code modId} adds to this Minecraft (a later game block, backported): it
     * exists, and its variants with it, only while that mod is installed. The block may be registered
     * after ours, so its presence is never read from the block registry.
     */
    private HostStone backportedBy(String modId) {
        this.backportedBy = modId;
        return this;
    }

    /** The same rock, which {@code modId}'s stone feature also lays over the listed ores. */
    private HostStone swallowing(String modId, OreType... ores) {
        return new HostStone(name, id, tier, mapColor, placedBy, modId, List.of(ores));
    }

    /** Id prefix for our variants, e.g. {@code granite} or {@code blockus_limestone}. */
    public String name() {
        return name;
    }

    /** The stone's own block id. */
    public ResourceLocation id() {
        return id;
    }

    public OreTier tier() {
        return tier;
    }

    public MapColor mapColor() {
        return mapColor;
    }

    /** The mod that places this stone, or null for the game's own rock. */
    public String placedBy() {
        return placedBy;
    }

    /** True for the game's own blocks, including vanilla rock another mod lays down: the Vanilla Stones tab. */
    public boolean vanillaRock() {
        return "minecraft".equals(id.getNamespace());
    }

    /**
     * Whether this host exists in this game: a mod's stone while the mod that places it is installed, the
     * game's own rock while this Minecraft has the block. Vanilla blocks are registered before any mod,
     * so this is safe to ask during our own registration.
     */
    public boolean present() {
        if (backportedBy != null) {
            return Services.PLATFORM.isModLoaded(backportedBy);
        }
        return placedBy == null
                ? BuiltInRegistries.BLOCK.containsKey(id)
                : Services.PLATFORM.isModLoaded(placedBy) && ModdedPairs.shipsHere(placedBy);
    }

    /**
     * The ores a mod's stone feature lays this rock over, refused ones included, while that mod is
     * installed; none otherwise.
     */
    public List<OreType> swallows() {
        return swallowedBy != null && Services.PLATFORM.isModLoaded(swallowedBy) ? swallows : List.of();
    }

    /**
     * Whether this stone adds ore rather than restyling it: see {@link ModdedPairs#addsOre}. The game's own
     * rock never does here (basalt and blackstone add by their tier).
     */
    public boolean addsOre() {
        return placedBy != null && ModdedPairs.addsOre(id.toString());
    }

    /** The swallowed ores that never form in this rock: worldgen turns them into the stone. */
    public List<OreType> refused() {
        return swallowedBy != null && Services.PLATFORM.isModLoaded(swallowedBy) ? refused : List.of();
    }

    /** The ores that have a variant in this host, in ore table order. Independent of what is installed. */
    public List<OreType> ores() {
        final List<OreType> ores = new ArrayList<>();
        for (OreType ore : OreType.ALL) {
            if (placedBy == null ? ore.formIn(this) != null && !OreGeology.fixed(name, ore.key())
                    : swallows.contains(ore) && !refused.contains(ore)) {
                ores.add(ore);
            }
        }
        return ores;
    }

    /**
     * The game's own rock only: the ores that generate in it but never form there by the fixed geology
     * rule (a modded ore, {@link OreGeology}). No variant is built; worldgen keeps the rock where one lands.
     */
    public List<OreType> rockRefused() {
        final List<OreType> ores = new ArrayList<>();
        if (placedBy == null) {
            for (OreType ore : OreType.ALL) {
                if (ore.formIn(this) != null && OreGeology.fixed(name, ore.key())) {
                    ores.add(ore);
                }
            }
        }
        return ores;
    }

    /**
     * The stone itself, or null if the id does not resolve. Only call once every mod has registered, i.e.
     * never during our own registration for a mod's stone.
     */
    public Block block() {
        Block found = block;
        if (found == null) {
            found = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            block = found;
        }
        return found;
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
