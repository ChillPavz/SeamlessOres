#!/usr/bin/env python3
"""
Generates Seamless Ores' client assets: blockstates, two-layer block models, item model
definitions, the lang file, and (optionally) the ore overlay textures.

Run with Python 3.14 -- Pillow is only installed there on this machine:

    py -3.14 tools/generate_assets.py                # JSON only (safe, idempotent)
    py -3.14 tools/generate_assets.py --textures     # ALSO re-extract the 8 overlay PNGs

--textures is OFF by default on purpose. The extraction is a starting point that needs hand
cleanup in a pixel editor, and re-running it would silently throw that work away.

How the overlays are derived
----------------------------
Vanilla ore textures are the base stone with ore blobs painted over it, so `iron_ore.png` minus
`stone.png` isolates the blobs. Vanilla also *shades* the stone around each blob, though, and a
naive diff captures that shading too -- it shows up as grey haze over granite. The colour-distance
threshold below discards those near-stone pixels. Coal is the worst case (dark blobs, dark
shading) and needs the most hand cleanup.

These overlays are derived from Mojang's textures and therefore remain Mojang's IP. Do not claim
ownership of them in the README or on any store page.
"""

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

# The overlay art lives once, in the repository's shared/textures pool (shared/tools/assetgen.py).
sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))), "shared", "tools"))
import approved  # noqa: E402
import assetgen  # noqa: E402
import parity  # noqa: E402
from assetgen import (POOL, TOOL_TAGS, assert_no_dashes, era_file, jar, jar_tags, pick,  # noqa: E402
                      look_models, read_mod_tags, defer_to_source, silk_touch_to, stone_name, texture_path, title,
                      write_json, write_texture_json)
import placed  # noqa: E402
import cinnabar  # noqa: E402
import renamed  # noqa: E402
import retired  # noqa: E402

MOD_ID = "seamlessores"

BAND = os.path.basename(os.path.dirname(os.path.abspath(__file__)))

# Colour-distance (summed per-channel) above which a pixel counts as ore rather than shaded stone.
# 0 keeps 141/256 px for iron and hazes over granite; 60 keeps 76 and looks right; 90 eats real blobs.
THRESHOLD = 60

CLIENT_JAR = os.path.expanduser(
    "~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar"
)

# Create (Create Fly, mod id 'create') jar - source of the zinc loot table shape and the zinc ore
# texture the overlay is derived from. Machine-specific default, override with the CREATE_JAR env
# var. Licence: the jar ships CC0 at root plus the original Create MIT - deriving the overlay is
# fine; keep the attribution line in the README. When the jar is missing, zinc JSON still generates
# (the loot shape is baked below, verified identical to vanilla iron_ore's) but the texture step
# skips zinc.
CREATE_JAR = jar("create-1.21.1-6.0.10.jar", "CREATE_JAR")

# Mythic Upgrades (mod id 'mythicupgrades', MIT, 26.2 on all four loaders). Source of its ore
# textures and the facts behind the entries below. Override with MYTHIC_UPGRADES_JAR.
MYTHIC_UPGRADES_JAR = jar("mythicupgrades-neoforge-1.21.1-5.1.1.jar", "MYTHIC_UPGRADES_JAR")

# Mythic Metals (mod id 'mythicmetals', MIT). Fabric only on every version it has ever shipped, so
# its variants only ever register there. Source of its ore textures, loot tables and tool tags.
SILENT_GEMS_JAR = jar("silentgems-26.1.2-neoforge-5.1.4.jar", "SILENT_GEMS_JAR")

MYTHIC_METALS_JAR = jar("mythicmetals-0.24.6+1.21.jar", "MYTHIC_METALS_JAR")

# Every third-party jar we read, keyed by the mod id used in the ORES table below. A missing jar is
# a warning rather than an error: the JSON still generates, only the texture step is skipped.
DENSEMEKANISM_JAR = jar("densemekanism-1.21.1-1.2.jar", "DENSEMEKANISM_JAR")

POWAH_JAR = jar("Powah-7.0.4-alpha.jar", "POWAH_JAR")

TFMG_JAR = jar("tfmg-1.2.2.jar", "TFMG_JAR")

ENERGIZEDPOWER_JAR = pick("energizedpower", "26.2", "neoforge", "ENERGIZEDPOWER_JAR")

THINGS_JAR = jar("things-0.4.2+1.21.jar", "THINGS_JAR")

SILENTGEAR_JAR = pick("silentgear", "26.1.2", "neoforge", "SILENTGEAR_JAR")

CREATE_NEW_AGE_JAR = jar("create-new-age-1.2.0+neoforge-mc1.21.1.jar", "CREATE_NEW_AGE_JAR")

TECHREBORN_JAR = pick("techreborn", "1.21.1", "fabric", "TECHREBORN_JAR")
MODERN_INDUSTRIALIZATION_JAR = pick("modern_industrialization", "1.21.1", "neoforge", "MODERN_INDUSTRIALIZATION_JAR")
OCCULTISM_JAR = pick("occultism", "1.21.1", "neoforge", "OCCULTISM_JAR")
# Ice and Fire Community Edition, the maintained fork (same mod id and ids); NeoForge only at 1.21.1.
ICEANDFIRE_JAR = pick("iceandfire", "1.21.1", "neoforge", "ICEANDFIRE_JAR")
EXTREME_REACTORS_JAR = pick("bigreactors", "1.21.1", "neoforge", "EXTREME_REACTORS_JAR")
MYSTICAL_AGRICULTURE_JAR = pick("mysticalagriculture", "1.21.1", "neoforge", "MYSTICAL_AGRICULTURE_JAR")
# Cobblemon 1.7.3 and 1.8.0 (both 1.21.1) ship identical ore features, loot tables and tags;
# checked side by side, so either jar serves.
COBBLEMON_JAR = pick("cobblemon", "1.21.1", "neoforge", "COBBLEMON_JAR")
# Immersive Engineering. IE REDREW nickel and uranium after 1.20.1, so the overlays must come
# from THIS band's own jar rather than the newest one; the two eras are different art.
# Its ore art is used with BluSunrize's permission (14 Sept 2026), on the stated condition that
# Immersive Engineering and BluSunrize are credited. See the README credits table.
IMMERSIVE_ENGINEERING_JAR = jar("ImmersiveEngineering-1.21.1-12.4.2-194.jar", "IMMERSIVE_ENGINEERING_JAR")
# Mekanism (MIT, Copyright (c) 2017-2025 Aidan C. Brady, read from the repo's own LICENSE rather
# than a platform label). Five ores. ITS FEATURE IS NOT minecraft:ore either: mekanism:ore, whose
# config is its own record, which is the second mod to need the ForeignOreTargets path.
# Mekanism DRAWS TIN DIFFERENTLY on 1.20.1, so the overlay for that branch is the pack's
# old_tin_overlay.png; every other overlay is the same drawing on both bands.
MEKANISM_JAR = pick("mekanism", "1.21.1", "neoforge", "MEKANISM_JAR")
# Oreganized. Its code is MIT but its LICENSE keeps the assets All Rights Reserved; its ore art is
# used with the permission of Binome (Team Galena), given 2 Oct 2026. Lead and silver, both plain
# minecraft:ore on stone_ore_replaceables and deepslate_ore_replaceables, so a pure restyle.
# By name: Oreganized 5.6.0 for 1.21.1 ships its content in nested jars, which this reads nothing from.
OREGANIZED_JAR = jar("Oreganized-1.21.1-5.3.0.jar", "OREGANIZED_JAR")
# Malum (Sammy Semicolon). Its jar says All Rights Reserved; the ore art is used with SammySemicolon's
# permission (8 Oct 2026), credited with a link as Immersive Engineering is.
MALUM_JAR = jar("malum-1.21.1-1.8.2.jar", "MALUM_JAR")
MOD_JARS = {"born_in_chaos_v1": pick("born_in_chaos_v1", "1.21.1", "neoforge"),
            "oreganized": OREGANIZED_JAR,
            "iceandfire": ICEANDFIRE_JAR,
            "malum": MALUM_JAR,
            "create_new_age": CREATE_NEW_AGE_JAR,
            "mekanism": MEKANISM_JAR,
            "immersiveengineering": IMMERSIVE_ENGINEERING_JAR,
            "cobblemon": COBBLEMON_JAR,
            "techreborn": TECHREBORN_JAR,
            "modern_industrialization": MODERN_INDUSTRIALIZATION_JAR,
            "occultism": OCCULTISM_JAR,
            "bigreactors": EXTREME_REACTORS_JAR,
            "mysticalagriculture": MYSTICAL_AGRICULTURE_JAR,
            "silentgear": SILENTGEAR_JAR,
            "things": THINGS_JAR,
            "energizedpower": ENERGIZEDPOWER_JAR,
            "tfmg": TFMG_JAR,
            "powah": POWAH_JAR,
            "densemekanism": DENSEMEKANISM_JAR,
            "create": CREATE_JAR, "mythicupgrades": MYTHIC_UPGRADES_JAR,
            "silentgems": SILENT_GEMS_JAR,
            "mythicmetals": MYTHIC_METALS_JAR,
            "createpropulsion": pick("createpropulsion", "1.21.1", "neoforge"),
            "hazennstuff": jar("hazennstuff-1.4.0.14.jar"),
            "actuallyadditions": jar("actuallyadditions-1.3.26+mc1.21.1.jar"),
            "superbwarfare": pick("superbwarfare", "1.21.1", "neoforge"),
            "epicpaladins": jar("epicpaladins-1.4.3-1.21.1.jar"),
            "rftoolsbase": pick("rftoolsbase", "1.21.1", "neoforge"),
            "expandeddelight": jar("expandeddelight-0.1.4.jar"),
            "theurgy": pick("theurgy", "1.21.1", "neoforge"),
            "evilcraft": pick("evilcraft", "1.21.1", "neoforge"),
            "electrodynamics": pick("electrodynamics", "1.21.1", "neoforge"),
            "betternether": jar("better-nether-21.0.11.jar"),
            "denseores": jar("denseores-1.2.2.jar"),
            "bno": jar("BasicNetherOres-fabric-1.21.1-10.1.0.jar"),
            "werewolves": jar("Werewolves-1.21-2.0.3.4.jar"),
            "elementalcraft": pick("elementalcraft", "1.21.1", "neoforge"),
            "treasure2": pick("treasure2", "1.21.1", "neoforge"),
            "sulfurpotassiummod": jar("sulfurpotassiummod-1.21-2.0.0+Fabric.jar"),
            "railcraft": pick("railcraft", "1.21.1", "neoforge"),
            "projectred_exploration": jar("ProjectRed-1.21.1-4.23.0-exploration.jar"),
            "cgs": jar("create-gunsmithing-1.21.1-1.4.9.jar"),
            "bronze": jar("bronze-neoforge-1.21.1-2.0.6.jar"),
            "oritech": pick("oritech", "1.21.1", "neoforge"),
            "thesilverage": pick("thesilverage", "1.21.1", "neoforge"),
            "theleadage": pick("theleadage", "1.21.1", "neoforge"),
            "gemsandcrystals": jar("gemsandcrystals-1.4.7-neoforge+1.21.1.jar"),
            "clutter": jar("clutter-1.21.1-0.6.7.jar"),
            "simpleores": pick("simpleores", "1.21.1", "neoforge"),
            "overworld_netherite_ore": pick("overworld_netherite_ore", "1.21.1", "neoforge"),
            "buddycards": pick("buddycards", "1.21.1", "neoforge"),
            "butchery": pick("butchery", "1.21.1", "neoforge"),
            "createnuclear": pick("createnuclear", "1.21.1", "neoforge"),
            "darkblades": pick("darkblades", "1.21.1", "neoforge"),
            "divinerpg": pick("divinerpg", "1.21.1", "neoforge"),
            "samurai_dynasty": pick("samurai_dynasty", "1.21.1", "neoforge"),
            "armageddon_mod": pick("armageddon_mod", "1.21.1", "neoforge"),
            "jeg": pick("just-enough-guns", "1.21.1", "neoforge"),
            "valoria": pick("valoria", "1.21.1", "neoforge"),
            "beo": pick("beo", "1.21", "neoforge"),
            "hbm": pick("hbm", "1.21.1", "neoforge"),
            "irons_spellbooks": pick("irons_spellbooks", "1.21.1", "neoforge"),
            "sgjourney": pick("sgjourney", "1.21.1", "neoforge"),
            "allomancy": pick("allomancy", "1.21.1", "neoforge"),
            "growthcraft": pick("growthcraft", "1.21.1", "neoforge"),
            "primalmagick": pick("primalmagick", "1.21.1", "neoforge"),
            "soulsweapons": pick("soulsweapons", "1.21.1", "fabric"),
            "witcher_rpg": pick("witcher_rpg", "1.21.1", "neoforge"),
            "mna": pick("mna", "1.21.1", "neoforge"),
            "deepresonance": pick("deepresonance", "1.21.1", "neoforge"),
            "feywild": pick("feywild", "1.21.1", "neoforge"),
            "forestry": pick("forestry", "1.21.1", "neoforge"),
            "evolvedmekanism": pick("evolvedmekanism", "1.21.1", "neoforge"),
            "nuclearcraft": pick("nuclearcraft", "1.21.1", "neoforge"),
            "pixelmon": pick("pixelmon", "1.21.1", "neoforge"),
            "psg": pick("psg", "1.21.1", "neoforge"),
            "crystals_overhauled": pick("crystals_overhauled", "1.21.1", "neoforge"),
            "aoa3": pick("aoa3", "1.21.1", "neoforge"),
            "legendary_monsters": pick("legendary_monsters", "1.21.1", "neoforge"),
            "geolosys": pick("geolosys", "1.21.1", "neoforge")}

# How each host stone is drawn, which only this script needs: the host table itself (which stones,
# which tier, which ores) is READ from HostStone.java (shared/tools/placed.py), so the blocks that
# register and the files generated here cannot drift apart. A host with several looks must be mirrored
# exactly, or its ore is the one tile that never varies. Read from each stone's own blockstate and
# models in this band's jars (assetgen.look_models has the looks).
#   column: basalt AND blackstone are cube_column blocks in vanilla (side + _top textures), and so is
#   Twigs' rhyolite (a pillar, placed upright); the side sprite on all six faces mismatches the tops.
HOST_LOOK = {
    "minecraft:granite": ("single", "minecraft:block/granite"),
    "minecraft:diorite": ("single", "minecraft:block/diorite"),
    "minecraft:andesite": ("single", "minecraft:block/andesite"),
    "minecraft:tuff": ("single", "minecraft:block/tuff"),
    "minecraft:dripstone_block": ("single", "minecraft:block/dripstone_block"),
    # Vanilla Backport's cinnabar: the game's own id and texture key, from that mod (referenced, not shipped).
    "minecraft:cinnabar": ("single", "minecraft:block/cinnabar"),
    "minecraft:basalt": ("column", "minecraft:block/basalt_side", "minecraft:block/basalt_top"),
    "minecraft:blackstone": ("column", "minecraft:block/blackstone", "minecraft:block/blackstone_top"),
    "blockus:limestone": ("single", "blockus:block/limestone"),
    "blockus:marble": ("single", "blockus:block/marble"),
    "blockus:bluestone": ("single", "blockus:block/bluestone"),
    "blockus:viridite": ("single", "blockus:block/viridite"),
    "create:asurine": ("textures4", "create:block/palettes/stone_types/natural/asurine_"),
    "create:crimsite": ("textures4", "create:block/palettes/stone_types/natural/crimsite_"),
    "create:limestone": ("single", "create:block/palettes/stone_types/limestone"),
    "create:ochrum": ("textures4", "create:block/palettes/stone_types/natural/ochrum_"),
    "create:scorchia": ("single", "create:block/palettes/stone_types/scorchia"),
    "create:scoria": ("single", "create:block/palettes/stone_types/scoria"),
    "create:veridium": ("textures4", "create:block/palettes/stone_types/natural/veridium_"),
    "minecraft:calcite": ("single", "minecraft:block/calcite"),
    "minecraft:smooth_basalt": ("single", "minecraft:block/smooth_basalt"),
    "tfmg:bauxite": ("textures4", "tfmg:block/palettes/stone_types/natural/bauxite_"),
    "tfmg:galena": ("textures4", "tfmg:block/palettes/stone_types/natural/galena_"),
    "tfmg:lignite": ("single", "tfmg:block/lignite"),
    "twigs:rhyolite": ("column", "twigs:block/rhyolite_side", "twigs:block/rhyolite_top"),
    "twigs:schist": ("single", "twigs:block/schist"),
    "twigs:bloodstone": ("single", "twigs:block/bloodstone"),
    "forbidden_arcanus:darkstone": ("single", "forbidden_arcanus:block/darkstone"),
    # Born in Chaos names its black argillite texture tiemnyikirpich6 (its block model).
    "born_in_chaos_v1:black_argillite": ("single", "born_in_chaos_v1:block/tiemnyikirpich6"),
    "embellishcraft:basalt": ("single", "embellishcraft:block/basalt"),
    "embellishcraft:slate": ("single", "embellishcraft:block/slate"),
    "embellishcraft:marble": ("single", "embellishcraft:block/marble"),
    "embellishcraft:gneiss": ("single", "embellishcraft:block/gneiss"),
    "embellishcraft:jade": ("single", "embellishcraft:block/jade"),
    "embellishcraft:larvikite": ("single", "embellishcraft:block/larvikite"),
    "biomeswevegone:dacite": ("single", "biomeswevegone:block/dacite"),
    "biomeswevegone:white_dacite": ("single", "biomeswevegone:block/white_dacite"),
    "biomeswevegone:red_rock": ("single", "biomeswevegone:block/red_rock"),
    "galosphere:pink_salt": ("single", "galosphere:block/pink_salt"),
    "galosphere:rose_pink_salt": ("single", "galosphere:block/rose_pink_salt"),
    "galosphere:pastel_pink_salt": ("single", "galosphere:block/pastel_pink_salt"),
    "atmospheric:arid_sandstone": ("bottom_top", "atmospheric:block/arid_sandstone", "atmospheric:block/arid_sandstone_top", "atmospheric:block/arid_sandstone_bottom"),
    "atmospheric:red_arid_sandstone": ("bottom_top", "atmospheric:block/red_arid_sandstone", "atmospheric:block/red_arid_sandstone_top", "atmospheric:block/red_arid_sandstone_bottom"),
    "atmospheric:ivory_travertine": ("column", "atmospheric:block/ivory_travertine_side", "atmospheric:block/ivory_travertine_top"),
    "atmospheric:peach_travertine": ("column", "atmospheric:block/peach_travertine_side", "atmospheric:block/peach_travertine_top"),
    "atmospheric:persimmon_travertine": ("column", "atmospheric:block/persimmon_travertine_side", "atmospheric:block/persimmon_travertine_top"),
    "atmospheric:saffron_travertine": ("column", "atmospheric:block/saffron_travertine_side", "atmospheric:block/saffron_travertine_top"),
    "yungscavebiomes:ancient_sandstone": ("bottom_top", "yungscavebiomes:block/ancient_sandstone", "yungscavebiomes:block/ancient_sandstone_top", "yungscavebiomes:block/ancient_sandstone_bottom"),
    "darkerdepths:darkslate": ("column", "darkerdepths:block/darkslate", "darkerdepths:block/darkslate_top"),
    "darkerdepths:grimestone": ("column", "darkerdepths:block/grimestone", "darkerdepths:block/grimestone_top"),
    "darkerdepths:aridrock": ("column", "darkerdepths:block/aridrock", "darkerdepths:block/aridrock_top"),
    "natures_spirit:chert": ("column", "natures_spirit:block/chert", "natures_spirit:block/chert_top"),
    "natures_spirit:travertine": ("single", "natures_spirit:block/travertine"),
    "natures_spirit:white_chalk": ("single", "natures_spirit:block/white_chalk"),
    "natures_spirit:pink_sandstone": ("bottom_top", "natures_spirit:block/pink_sandstone", "natures_spirit:block/pink_sandstone_top", "natures_spirit:block/pink_sandstone_bottom"),
    "quark:limestone": ("single", "quark:block/limestone"),
    "quark:jasper": ("single", "quark:block/jasper"),
    "quark:shale": ("single", "quark:block/shale"),
    "meadow:limestone": ("single", "meadow:block/limestone"),
    "mythicupgrades:aquamarine_schist": ("single", "mythicupgrades:block/aquamarine_schist"),
    "mythicupgrades:citrine_schist": ("single", "mythicupgrades:block/citrine_schist"),
    "mythicupgrades:peridot_schist": ("single", "mythicupgrades:block/peridot_schist"),
    "mythicupgrades:topaz_schist": ("single", "mythicupgrades:block/topaz_schist"),
    "mythicupgrades:sapphire_schist": ("single", "mythicupgrades:block/sapphire_schist"),
    "mythicupgrades:jade_schist": ("single", "mythicupgrades:block/jade_schist"),
    "promenade:asphalt": ("single", "promenade:block/asphalt"),
    "promenade:blunite": ("single", "promenade:block/blunite"),
    "regions_unexplored:mossy_stone": ("moss_mirrored", "minecraft:block/stone", "seamlessores:block/regions_unexplored_mossy_stone_moss"),
    "regions_unexplored:argillite": ("mirrored", "regions_unexplored:block/argillite"),
    "regions_unexplored:chalk": ("single", "regions_unexplored:block/chalk"),
    "spawn:reefstone": ("single", "spawn:block/reefstone"),
    "wilderwild:gabbro": ("mirrored_turned", "wilderwild:block/gabbro"),
    "subterrous:dacite": ("single", "subterrous:block/dacite"),
    "subterrous:gabbro": ("single", "subterrous:block/gabbro"),
    "subterrous:shale": ("weighted", [(f"subterrous:block/shale_{i}", 1) for i in (1, 2, 3)]),
    "subterrous:arkose": ("bottom_top", "subterrous:block/arkose", "subterrous:block/arkose_top", "subterrous:block/arkose_bottom"),
    "subterrous:green_marlstone": ("single", "subterrous:block/green_marlstone"),
    "subterrous:marlstone": ("single", "subterrous:block/marlstone"),
    "nomansland:siltstone": ("mirrored_turned", "nomansland:block/underground/siltstone"),
    "primalmagick:marble_raw": ("single", "primalmagick:block/marble_raw"),
    "spelunkers_charm:dunestone": ("single", "spelunkers_charm:block/dunestone"),
    "spelunkers_charm:permafrost": ("single", "spelunkers_charm:block/permafrost"),
    "valoria:limestone": ("mirrored_turned", "valoria:block/limestone"),
    "valoria:ancient_stone": ("single", "valoria:block/ancient_stone"),
    "samurai_dynasty:spirit_stone": ("single", "samurai_dynasty:block/spirit_stone"),
    "createnuclear:autunite": ("textures4", "createnuclear:block/palettes/stone_types/natural/autunite_"),
    "hbm:stone_resource_limestone": ("single", "hbm:blocks/stone_resource.limestone"),
    "betterend:flavolite": ("single", "betterend:block/flavolite"),
    "betterend:violecite": ("single", "betterend:block/violecite"),
    "betterend:sulphuric_rock": ("turned4", "betterend:block/sulphuric_rock", "betterend:block/sulphuric_rock_top"),
    "betterend:brimstone": ("single", "betterend:block/inactive_brimstone"),
    "betterend:umbralith": ("weighted", [("betterend:block/umbralith", 10), ("betterend:block/umbralith_2", 10), ("betterend:block/umbralith_6", 10), ("betterend:block/umbralith_7", 10), ("betterend:block/umbralith_3", 1), ("betterend:block/umbralith_4", 1), ("betterend:block/umbralith_5", 1)]),
    "betterend:azure_jadestone": ("single", "betterend:block/azure_jadestone"),
    "betterend:sandy_jadestone": ("single", "betterend:block/sandy_jadestone"),
    "betterend:virid_jadestone": ("single", "betterend:block/virid_jadestone"),
    "legendary_monsters:enderstone": ("single", "legendary_monsters:block/enderstone"),
    "unusualend:gloopstone": ("single", "unusualend:block/gloop_stone"),
    "unusualend:gloopslate": ("turned4", "unusualend:block/gloopslate"),
    "unusualend:warped_stone": ("single", "unusualend:block/warped_stone"),
    "unusualend:gneiss": ("column", "unusualend:block/gneiss", "unusualend:block/gneiss_top"),
    "unusualend:raw_purpur_block": ("single", "unusualend:block/purpur_stone"),
}

# The mods that PLACE a host stone, for the README and the config screen, and the jar each one's
# stone textures are read from (a translucent ore's overlay is painted over them). Where each exists
# here, on both platforms: so-older-band-stone-survey in the maintainer notes.
STONE_MODS = {
    # Deep blackstone: the game's rock, laid by Terralith's caves (the mod or its datapack).
    "minecraft": {"display": "Terralith", "bands": "its mod or datapack, Fabric and NeoForge"},
    "blockus": {"display": "Blockus", "bands": "Fabric"},
    "create": {"display": "Create", "bands": "NeoForge"},
    "born_in_chaos_v1": {"display": "Born in Chaos", "bands": "NeoForge"},
    "embellishcraft": {"display": "EmbellishCraft", "bands": "NeoForge"},
    "biomeswevegone": {"display": "Oh The Biomes We've Gone", "bands": "Fabric and NeoForge"},
    "galosphere": {"display": "Galosphere", "bands": "Fabric and NeoForge"},
    "atmospheric": {"display": "Atmospheric", "bands": "NeoForge"},
    "yungscavebiomes": {"display": "YUNG's Cave Biomes", "bands": "Fabric and NeoForge"},
    "darkerdepths": {"display": "Darker Depths", "bands": "NeoForge"},
    "natures_spirit": {"display": "Nature's Spirit", "bands": "Fabric and NeoForge"},
    "quark": {"display": "Quark", "bands": "NeoForge"},
    "nomansland": {"display": "No Man's Land", "bands": "NeoForge"},
    "subterrous": {"display": "Subterrous", "bands": "Fabric and NeoForge"},
    "primalmagick": {"display": "Primal Magick", "bands": "NeoForge"},
    "spelunkers_charm": {"display": "Spelunker's Charm II", "bands": "NeoForge, with its stone replacers option on"},
    "valoria": {"display": "Valoria", "bands": "NeoForge"},
    "samurai_dynasty": {"display": "Samurai Dynasty", "bands": "NeoForge"},
    "createnuclear": {"display": "Create Nuclear", "bands": "NeoForge"},
    "hbm": {"display": "HBM's Nuclear Tech: Continuum", "bands": "Fabric and NeoForge"},
    "forbidden_arcanus": {"display": "Forbidden and Arcanus", "bands": "NeoForge"},
    "meadow": {"display": "Let's Do Meadow", "bands": "Fabric and NeoForge"},
    "mythicupgrades": {"display": "Mythic Upgrades", "bands": "Fabric and NeoForge"},
    "promenade": {"display": "Promenade", "bands": "Fabric and NeoForge"},
    "regions_unexplored": {"display": "Regions Unexplored", "bands": "Fabric and NeoForge"},
    "spawn": {"display": "Spawn", "bands": "NeoForge"},
    "tfmg": {"display": "Create: TFMG", "bands": "NeoForge"},
    "twigs": {"display": "Twigs", "bands": "Fabric and NeoForge"},
    "wilderwild": {"display": "Wilder Wild", "bands": "Fabric"},
    "betterend": {"display": "BetterEnd", "bands": "Fabric"},
    "legendary_monsters": {"display": "Legendary Monsters", "bands": "NeoForge"},
    "unusualend": {"display": "Unusual End", "bands": "NeoForge"},
}
STONE_JARS = {"minecraft": CLIENT_JAR,
              "blockus": jar("blockus-2.9.18+1.21.1.jar"),
              "create": jar("create-1.21.1-6.0.10.jar"),
              "born_in_chaos_v1": pick("born_in_chaos_v1", "1.21.1", "neoforge"),
              "embellishcraft": jar("embellishcraft-1.21.1-8.0.0.4.jar"),
              "biomeswevegone": pick("biomeswevegone", "1.21.1", "neoforge"),
              "galosphere": jar("Galosphere-1.21.1-1.5.5-NeoForge.jar"),
              "atmospheric": pick("atmospheric", "1.21.1", "neoforge"),
              "yungscavebiomes": jar("YungsCaveBiomes-1.21.1-NeoForge-3.1.1.jar"),
              "darkerdepths": jar("darkerdepths-2.1.6.jar"),
              "natures_spirit": pick("natures_spirit", "1.21.1", "neoforge"),
              "quark": pick("quark", "1.21.1", "neoforge"),
              "nomansland": pick("nomansland", "1.21.1", "neoforge"),
              "subterrous": pick("subterrous", "1.21.1", "neoforge"),
              "primalmagick": pick("primalmagick", "1.21.1", "neoforge"),
              "spelunkers_charm": pick("spelunkers_charm", "1.21.1", "neoforge"),
              "valoria": pick("valoria", "1.21.1", "neoforge"),
              "samurai_dynasty": pick("samurai_dynasty", "1.21.1", "neoforge"),
              "createnuclear": pick("createnuclear", "1.21.1", "neoforge"),
              "hbm": pick("hbm", "1.21.1", "neoforge"),
              "forbidden_arcanus": pick("forbidden_arcanus", "1.21.1", "neoforge"),
              "meadow": pick("meadow", "1.21.1", "neoforge"),
              "mythicupgrades": jar("mythicupgrades-neoforge-1.21.1-5.1.1.jar"),
              "promenade": pick("promenade", "1.21.1", "neoforge"),
              "regions_unexplored": pick("regions_unexplored", "1.21.1", "neoforge"),
              "spawn": jar("spawn-4.0.7-1.21.1.jar"),   # by name: the library adopts no 1.21.1 NeoForge file
              "tfmg": jar("tfmg-1.2.2.jar"),
              "twigs": jar("Twigs-1.21.1-3.1.2.jar"),
              "wilderwild": jar("WilderWild-4.2.1-mc1.21.1.jar"),
              "betterend": jar("better-end-21.0.11.jar"),
              "legendary_monsters": jar("legendary_monsters-2.2.4 MC 1.21.1.jar"),
              "unusualend": jar("unusualend-2.3.1b.jar")}
HOST_TABLE = era_file(os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),
                                   "common"), BAND, "java/com/chillpavz/seamlessores/content/HostStone.java")

# Ore definitions. KEEP IN SYNC WITH OreType.java.
#   name    - id suffix, so <host>_<name>_ore
#   overlay - texture key; separate from name because overworld and nether gold are different
#             textures (gold specks over stone vs over netherrack) while both yield <host>_gold_ore
#   tiers   - vanilla ore per host tier; a pairing only exists where the tier is present
#   source  - vanilla texture the overlay is extracted from
#   base    - vanilla texture it is diffed AGAINST (stone for overworld, netherrack for nether)
# Note tuff uses the LIGHT stone overlay, not the deepslate one.
# Animated overlays. An ore whose source texture animates needs its overlay to animate in step, or
# our variant sits still next to a pulsing one. Values are copied from the SOURCE MOD'S OWN mcmeta
# rather than chosen, so the two stay synchronised.
#
# Only two Mythic Metals ore blocks animate (every mcmeta in the jar was checked): stormyx on both
# its hosts, and the DEEPSLATE unobtainium ore while its stone one is a still image.
#
# This is the safe vanilla path: a plain N-frame vertical strip on an ordinary sprite. It is NOT the
# same as animating a Fusion connecting sheet, which crashes the game on load.
ANIMATED_OVERLAYS = {
    "stormyx": {"frametime": 20, "interpolate": True},              # 5 frames, matches stormyx_ore
    "unobtainium_deepslate": {"frametime": 60, "interpolate": True},  # 4 frames, deepslate ore only
    # Extreme Reactors' yellorite: 6 frames played in a custom order (a pulse, then a long rest),
    # copied verbatim from its own yellorite_ore.png.mcmeta. The frame list IS the animation here,
    # so frametime alone would play the pulse back to back with no rest.
    "yellorite": {"frametime": 2, "frames": [0, 1, 2, 3, 4, 5, 5, 5, 4, 3, 2, 1,
                                             0, 0, 0, 0, 0, 0, 0, 0, 0]},
    # Extreme Reactors' benitoite: 10 frames, same pulse-and-rest shape, from its own mcmeta.
    "benitoite": {"frametime": 2, "frames": [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 9, 9, 8, 7, 6, 5, 4, 3, 2, 1,
                                             0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]},
    "anglesite": {"frametime": 2, "frames": [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 9, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]},  # from its own mcmeta
    "soulsweapons_moonstone": {"frametime": 2},  # Marium's Soulslike Weaponry, from its own mcmeta
}

# Third-party mods whose ores get variants.
#
# KEEP IN SYNC with OreType.java's requiredModId values and with
# SeamlessOresConfigScreenFactory.MOD_CATEGORIES. generate_readme() cross-checks this against the
# mod ids actually used in ORE_DEFS and fails if the two disagree, so drift is caught at build time
# rather than showing up as a mod missing from the README's credits.
#
#   display  - the mod's own name for itself; also the config category label
#   category - config category key, which differs from the mod id wherever the name does
#   licence  - READ FROM THE JAR'S OWN METADATA, never from the platform listing
#   author   - as the jar declares it; blank where it declares none. Do not guess one.
#
# The licences matter here rather than being decoration: the overlay for each of these is DERIVED
# from that mod's own ore texture, so attribution is an obligation, not a courtesy.
MODS = {
    "born_in_chaos_v1": {"display": "Born in Chaos", "category": "born_in_chaos",
                         "licence": "All Rights Reserved, used with permission",
                       "link": "https://modrinth.com/mod/borninchaos", "author": "Mongoose_artist"},
    "create":         {"display": "Create",            "category": "create",
                       "licence": "MIT",          "author": ""},
    "create_new_age": {"display": "Create: New Age",   "category": "create_new_age",
                       "licence": "BSD-3-Clause", "author": "Antarctic Gardens"},
    "tfmg":           {"display": "Create: TFMG",      "category": "tfmg",
                       "licence": "MIT",          "author": "DrMangoTea, Pepa, Luna"},
    "densemekanism":  {"display": "Dense Mekanism",    "category": "dense_mekanism",
                       "licence": "MIT",          "author": ""},
    "energizedpower": {"display": "Energized Power",   "category": "energized_power",
                       "licence": "MIT",          "author": "JDDev0"},
    "mythicmetals":   {"display": "Mythic Metals",     "category": "mythic_metals",
                       "licence": "MIT",          "author": "Noaaan"},
    "mythicupgrades": {"display": "Mythic Upgrades",   "category": "mythic_upgrades",
                       "licence": "MIT",          "author": "TriQue"},
    "powah":          {"display": "Powah",             "category": "powah",
                       "licence": "LGPL-3.0",     "author": "owmii, Technici4n, shartte"},
    "silentgear":     {"display": "Silent Gear",       "category": "silent_gear",
                       "licence": "MIT",          "author": "SilentChaos512"},
    "iceandfire":     {"display": "Ice and Fire",      "category": "ice_and_fire",
                       "licence": "LGPL-3.0",     "author": "Alexthe666, the Community Edition by IAFEnvoy"},
    "silentgems":     {"display": "Silent's Gems",     "category": "silents_gems",
                       "licence": "MIT",          "author": "SilentChaos512"},
    "things":         {"display": "Things",            "category": "things",
                       "licence": "MIT",          "author": "glisco"},
    "techreborn":     {"display": "Tech Reborn",       "category": "tech_reborn",
                       "licence": "MIT",          "author": "Team Reborn, modmuss50, drcrazy"},
    "modern_industrialization": {"display": "Modern Industrialization", "category": "modern_industrialization",
                       "licence": "MIT",          "author": "Azerococo, Technici4n"},
    "occultism":      {"display": "Occultism",         "category": "occultism",
                       "licence": "MIT",          "author": "Kli Kli"},
    "bigreactors":    {"display": "Extreme Reactors",  "category": "extreme_reactors",
                       "licence": "MIT",          "author": "ZeroNoRyouki"},
    "mysticalagriculture": {"display": "Mystical Agriculture", "category": "mystical_agriculture",
                       "licence": "MIT",          "author": "BlakeBr0"},
    "immersiveengineering": {"display": "Immersive Engineering", "category": "immersive_engineering",
                       "licence": "Blu's License of Common Sense, used with permission",
                       "author": "BluSunrize, Damien A.W. Hazard",
                       "link": "https://modrinth.com/mod/immersiveengineering"},
    "malum":          {"display": "Malum",             "category": "malum",
                       "licence": "All Rights Reserved, used with permission",
                       "author": "Sammy Semicolon",
                       "link": "https://modrinth.com/mod/malum"},
    "oreganized":     {"display": "Oreganized",        "category": "oreganized",
                       "licence": "MIT code, assets All Rights Reserved, used with permission",
                       "author": "Team Galena",
                       "link": "https://modrinth.com/mod/oreganized"},
    "mekanism":       {"display": "Mekanism",         "category": "mekanism",
                       "licence": "MIT",          "author": "Aidan C. Brady",
                       "link": "https://modrinth.com/mod/mekanism"},
    "cobblemon":      {"display": "Cobblemon",         "category": "cobblemon",
                       "licence": "MPL-2.0",      "author": "The Cobblemon Team"},
    "createpropulsion": {"display": "Create: Propulsion", "category": "create_propulsion",
                       "licence": "MIT", "author": "Sergey Feduk, Tronco_78, Bunting_chj, SSnowly, KyivSec"},
    "hazennstuff": {"display": "Hazen 'N Stuff", "category": "hazen_n_stuff",
                       "licence": "PolyForm Shield 1.0.0. Required Notice: Copyright Hazen", "author": "Hazen"},
    "actuallyadditions": {"display": "Actually Additions", "category": "actually_additions",
                       "licence": "MIT", "author": "Ellpeck"},
    "superbwarfare": {"display": "Superb Warfare", "category": "superb_warfare",
                       "licence": "GPL-3.0", "author": "Atsuishio, Roki27, Light_Quanta and other contributors"},
    "epicpaladins": {"display": "Epic Paladins", "category": "epic_paladins",
                       "licence": "LGPL-3.0", "author": "epicpaladinssareus, VeroxUniverse, continued by Bandit-Bytes"},
    "rftoolsbase": {"display": "RFTools Base", "category": "rftools_base",
                       "licence": "MIT", "author": "McJty"},
    "expandeddelight": {"display": "Expanded Delight", "category": "expanded_delight",
                       "licence": "MIT", "author": "ianm1647"},
    "theurgy": {"display": "Theurgy", "category": "theurgy",
                       "licence": "CC BY-SA 4.0 (art)", "author": "Kli Kli"},
    "evilcraft": {"display": "EvilCraft", "category": "evilcraft",
                       "licence": "CC BY 4.0 (art)", "author": "rubensworks"},
    "electrodynamics": {"display": "Electrodynamics", "category": "electrodynamics",
                       "licence": "Aurilisdev licence, used with credit to Sebastian Siljuholtet Johansen and a link to its official download page",
                       "author": "Sebastian Siljuholtet Johansen (aurilisdev), skip999",
                       "link": "https://www.curseforge.com/minecraft/mc-mods/electrodynamics",
                       "notice_links": ("https://www.curseforge.com/minecraft/mc-mods/electrodynamics",
                                        "https://modrinth.com/mod/electrodynamics")},
    "betternether": {"display": "BetterNether", "category": "betternether",
                       "licence": "MIT", "author": "quiqueck, paulevs"},
    "denseores": {"display": "Dense Ores", "category": "dense_ores",
                       "licence": "AGPL-3.0 (art, as its Modrinth page)", "author": "NewJumperr"},
    "bno": {"display": "Basic Nether Ores", "category": "basic_nether_ores",
                       "licence": "MIT", "author": "cScotPlay"},
    "werewolves": {"display": "Werewolves: Become a Beast", "category": "werewolves",
                       "licence": "LGPL-3.0", "author": "Cheaterpaul, Maxanier, RebelT"},
    "elementalcraft": {"display": "Elemental Craft", "category": "elementalcraft",
                       "licence": "LGPL-2.1", "author": "Sirttas"},
    "treasure2": {"display": "Treasure2", "category": "treasure2",
                       "licence": "OSL-3.0", "author": "gottsch"},
    "sulfurpotassiummod": {"display": "Sulfur and Potassium", "category": "sulfurandpotassium",
                       "licence": "CC0-1.0", "author": "Branders"},
    "railcraft": {"display": "Railcraft Reborn", "category": "railcraftreborn",
                       "licence": "Railcraft Reborn License", "author": "Sm0keySa1m0n, Edivad99",
                       "notice_links": ("https://github.com/railcraft-reborn/railcraft",)},
    "projectred_exploration": {"display": "Project Red Exploration", "category": "projectredexploration",
                       "licence": "MIT", "author": "MrTJP, Chicken Bones, covers1624"},
    "cgs": {"display": "Create: Gunsmithing", "category": "creategunsmithing",
                       "licence": "GPL-3.0", "author": "Jetug, Dayton, melox"},
    "bronze": {"display": "Bronze", "category": "bronze",
                       "licence": "GPL-3.0", "author": "Khazoda"},
    "oritech": {"display": "Oritech", "category": "oritech",
                       "licence": "CC-BY-4.0", "author": "Rearth"},
    "thesilverage": {"display": "The Silver Age", "category": "thesilverage",
                       "licence": "MIT", "author": "PhantomWing"},
    "theleadage": {"display": "The Lead Age", "category": "theleadage",
                       "licence": "MIT", "author": "PhantomWing"},
    "gemsandcrystals": {"display": "Gems and Crystals", "category": "gemsandcrystals",
                       "licence": "MIT", "author": "Coliwogg"},
    "clutter": {"display": "Clutter", "category": "clutter",
                       "licence": "MIT", "author": "EmilSG"},
    "simpleores": {"display": "SimpleOres", "category": "simpleores",
                       "licence": "LGPL-3.0", "author": "AleXndrTheGr8st, Sinhika, Paint_Ninja, Paulem"},
    "overworld_netherite_ore": {"display": "Sky's Overworld Netherite", "category": "overworldnetherite",
                       "licence": "CC BY-NC 3.0, used with permission",
                       "link": "https://modrinth.com/mod/skys-overworld-netherite", "author": "SkyMods"},
    "buddycards": {"display": "Buddycards", "category": "buddycards",
                       "licence": "All Rights Reserved, used with permission",
                       "link": "https://modrinth.com/mod/buddycards", "author": "Wildcard"},
    "butchery": {"display": "Butchery", "category": "butchery",
                       "licence": "All Rights Reserved, used with permission",
                       "link": "https://modrinth.com/mod/butchery", "author": "Jmods"},
    "createnuclear": {"display": "Create Nuclear", "category": "createnuclear",
                       "licence": "All Rights Reserved, used with permission",
                       "link": "https://modrinth.com/mod/createnuclear", "author": "Create Nuclear team"},
    "darkblades": {"display": "DarkBlades", "category": "darkblades",
                       "licence": "All Rights Reserved, used with permission",
                       "link": "https://modrinth.com/mod/darkblades", "author": "GamerPotion"},
    "divinerpg": {"display": "DivineRPG", "category": "divinerpg",
                       "licence": "Custom licence, ore textures used with written permission",
                       "link": "https://modrinth.com/mod/divinerpg", "author": "the DivineRPG team"},
    "samurai_dynasty": {"display": "Samurai Dynasty", "category": "samuraidynasty",
                       "licence": "LGPL-3.0, used with permission",
                       "link": "https://modrinth.com/mod/epic-samurais", "author": "VeroxUniverse"},
    "armageddon_mod": {"display": "Armageddon", "category": "armageddon",
                       "licence": "Academic Free License 3.0, used with permission",
                       "link": "https://modrinth.com/mod/armageddon", "author": "choup"},
    "jeg": {"display": "Just Enough Guns", "category": "justenoughguns",
                       "licence": "GPL-3.0", "author": "MigaMi"},
    "valoria": {"display": "Valoria", "category": "valoria",
                       "licence": "Code GPL-3.0, assets CC BY-NC 4.0, used with permission",
                       "link": "https://modrinth.com/mod/valoria", "author": "IriDark"},
    "beo": {"display": "Basic End Ores", "category": "basic_end_ores",
                       "licence": "MIT", "author": "cScotPlay"},
    "hbm": {"display": "HBM's Nuclear Tech: Continuum", "category": "hbm",
                       "licence": "GPL-3.0", "author": "HbMinecraft, TheOriginalGolem and contributors",
                       "link": "https://www.curseforge.com/minecraft/mc-mods/ntm-continuum"},
    "irons_spellbooks": {"display": "Iron's Spells 'n Spellbooks", "category": "irons_spellbooks",
                       "licence": "All Rights Reserved, used with permission", "author": "iron431",
                       "link": "https://modrinth.com/mod/irons-spells-n-spellbooks"},
    "sgjourney": {"display": "Stargate Journey", "category": "sgjourney",
                       "licence": "CC BY-NC-SA 4.0, used with permission", "author": "Povstalec",
                       "link": "https://modrinth.com/mod/sgjourney"},
    "allomancy": {"display": "Allomancy", "category": "allomancy",
                       "licence": "GPL-3.0", "author": "legobmw99",
                       "link": "https://modrinth.com/mod/allomancy"},
    "growthcraft": {"display": "Growthcraft Community Edition", "category": "growthcraft",
                       "licence": "MPL-2.0, art CC BY-SA 4.0", "author": "Alatyami and the Growthcraft team",
                       "link": "https://www.curseforge.com/minecraft/mc-mods/growthcraft-community-edition"},
    "primalmagick": {"display": "Primal Magick", "category": "primalmagick",
                       "licence": "MIT", "author": "daedalus4096",
                       "link": "https://modrinth.com/mod/primal-magick"},
    "soulsweapons": {"display": "Marium's Soulslike Weaponry", "category": "soulsweapons",
                       "licence": "CC0-1.0", "author": "mariumbacchus",
                       "link": "https://modrinth.com/mod/mariums-soulslike-weaponry"},
    "witcher_rpg": {"display": "Witcher (RPG Series Plus)", "category": "witcher_rpg",
                       "licence": "All Rights Reserved, used with permission", "author": "Fichte",
                       "link": "https://modrinth.com/mod/witcher-rpg-class"},
    "mna": {"display": "Mana and Artifice", "category": "mna",
                       "licence": "All Rights Reserved, used with permission", "author": "Mithion",
                       "link": "https://modrinth.com/mod/mana-and-artifice"},
    "deepresonance": {"display": "Deep Resonance", "category": "deepresonance",
                       "licence": "MIT", "author": "McJty",
                       "link": "https://modrinth.com/mod/deep-resonance"},
    "feywild": {"display": "Feywild", "category": "feywild",
                       "licence": "MIT", "author": "saphienyako, noeppi_noeppi, MelanX",
                       "link": "https://modrinth.com/mod/feywild"},
    "forestry": {"display": "Forestry: Community Edition", "category": "forestry",
                       "licence": "LGPL-3.0", "author": "SirSengir and the Forestry team, thedarkcolour",
                       "link": "https://modrinth.com/mod/forestry-community-edition"},
    "evolvedmekanism": {"display": "Evolved Mekanism", "category": "evolvedmekanism",
                       "licence": "MIT", "author": "iglee42",
                       "link": "https://modrinth.com/mod/evolved-mekanism"},
    "nuclearcraft": {"display": "NuclearCraft: Neoteric", "category": "nuclearcraft",
                       "licence": "MIT", "author": "igentuman",
                       "link": "https://modrinth.com/mod/nuclearcraft-neoteric"},
    "pixelmon": {"display": "Pixelmon", "category": "pixelmon",
                       "licence": "All Rights Reserved, used with permission", "author": "the Pixelmon team",
                       "link": "https://modrinth.com/mod/pixelmon"},
    "psg": {"display": "Potassium 'n' Sulfur's Gunpowder", "category": "psg",
                       "licence": "All Rights Reserved, used with permission", "author": "Alessandra",
                       "link": "https://modrinth.com/mod/potassium-sulfur-gunpowder-psg"},
    "crystals_overhauled": {"display": "Crystals Overhauled", "category": "crystals_overhauled",
                       "licence": "All Rights Reserved, used with permission", "author": "superscratch4",
                       "link": "https://modrinth.com/mod/crystals-overhauled"},
    "aoa3": {"display": "Advent of Ascension", "category": "aoa3",
                       "licence": "All Rights Reserved, used with permission", "author": "Tslat",
                       "link": "https://modrinth.com/mod/adventofascension"},
    "legendary_monsters": {"display": "Legendary Monsters", "category": "legendary_monsters",
                       "licence": "All Rights Reserved, used with permission", "author": "Miauczel",
                       "link": "https://modrinth.com/mod/legendary-monsters"},
    "geolosys": {"display": "Geolosys", "category": "geolosys",
                       "licence": "GPL-3.0", "author": "oitsjustjose",
                       "link": "https://modrinth.com/mod/geolosys"},
}

ORE_DEFS = [
    {"name": "coal",     "overlay": "coal",     "source": "coal_ore",     "base": "stone",
     "tiers": {"stone": "coal_ore", "deepslate": "deepslate_coal_ore"}},
    {"name": "iron",     "overlay": "iron",     "source": "iron_ore",     "base": "stone",
     "tiers": {"stone": "iron_ore", "deepslate": "deepslate_iron_ore"}},
    {"name": "copper",   "overlay": "copper",   "source": "copper_ore",   "base": "stone",
     "tiers": {"stone": "copper_ore", "deepslate": "deepslate_copper_ore"}},
    {"name": "gold",     "overlay": "gold",     "source": "gold_ore",     "base": "stone",
     "tiers": {"stone": "gold_ore", "deepslate": "deepslate_gold_ore"}},
    {"name": "lapis",    "overlay": "lapis",    "source": "lapis_ore",    "base": "stone",
     "tiers": {"stone": "lapis_ore", "deepslate": "deepslate_lapis_ore"}},
    {"name": "diamond",  "overlay": "diamond",  "source": "diamond_ore",  "base": "stone",
     "tiers": {"stone": "diamond_ore", "deepslate": "deepslate_diamond_ore"}},
    # No dripstone emerald: emerald generates in the mountains only, where dripstone caves never reach.
    {"name": "emerald",  "overlay": "emerald",  "source": "emerald_ore",  "base": "stone",
     "skip_hosts": ["dripstone"],
     "tiers": {"stone": "emerald_ore", "deepslate": "deepslate_emerald_ore"}},
    {"name": "redstone", "overlay": "redstone", "source": "redstone_ore", "base": "stone",
     "tiers": {"stone": "redstone_ore", "deepslate": "deepslate_redstone_ore"}},
    # Nether. These ADD ore - vanilla's nether features match netherrack only - so their worldgen
    # injection is config-gated in OreTargetInjector. Registration and assets are unconditional.
    {"name": "gold",     "overlay": "nether_gold", "source": "nether_gold_ore",   "base": "netherrack",
     "tiers": {"nether": "nether_gold_ore"}},
    {"name": "quartz",   "overlay": "quartz",      "source": "nether_quartz_ore", "base": "netherrack",
     "tiers": {"nether": "nether_quartz_ore"}},
    # Zinc (Create). "mod" marks a third-party ore: ids live in that namespace, its blocks exist
    # only when the mod is loaded (registration is gated in SeamlessOresContent), the loot table
    # gets both loaders' conditions, tag entries become optional ({"required": false}), and the
    # texture/loot source is CREATE_JAR rather than the client jar. Verified from the real jar:
    # loot = vanilla iron shape dropping create:raw_zinc; tool tier = needs_iron_tool (NOT stone).
    {"name": "zinc",     "overlay": "zinc",        "source": "zinc_ore",          "base": "stone",
     "mod": "create", "raw_drop": "create:raw_zinc",
     "tiers": {"stone": "zinc_ore", "deepslate": "deepslate_zinc_ore"}},
    # Mythic Upgrades. All verified from its jar: every one is needs_iron_tool, drops a single item
    # with the ore_drops fortune formula, and returns the block on Silk Touch. The five overworld
    # ores target the same replaceables tags as vanilla, so injecting them is balance-neutral.
    # Ruby and sapphire are netherrack-only, so their basalt/blackstone variants ADD ore, exactly
    # like our nether gold and quartz, and ride the same host toggles and bastion protection.
    # Jade has no variant: nothing places a stone over it in the End (ametrine, below, has one).
    {"name": "aquamarine", "overlay": "aquamarine", "source": "aquamarine_ore", "base": "stone",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:aquamarine",
     "tiers": {"stone": "aquamarine_ore", "deepslate": "deepslate_aquamarine_ore"}},
    {"name": "citrine",    "overlay": "citrine",    "source": "citrine_ore",    "base": "stone",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:citrine",
     "tiers": {"stone": "citrine_ore", "deepslate": "deepslate_citrine_ore"}},
    {"name": "peridot",    "overlay": "peridot",    "source": "peridot_ore",    "base": "stone",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:peridot",
     "tiers": {"stone": "peridot_ore", "deepslate": "deepslate_peridot_ore"}},
    {"name": "topaz",      "overlay": "topaz",      "source": "topaz_ore",      "base": "stone",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:topaz",
     "tiers": {"stone": "topaz_ore", "deepslate": "deepslate_topaz_ore"}},
    # Necoium is the odd one: a METAL, so it drops raw_necoium and gives no XP, unlike the gems.
    {"name": "necoium",    "overlay": "necoium",    "source": "necoium_ore",    "base": "stone",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:raw_necoium",
     "tiers": {"stone": "necoium_ore", "deepslate": "deepslate_necoium_ore"}},
    {"name": "ruby",       "overlay": "ruby",       "source": "ruby_ore",       "base": "netherrack",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:ruby",
     "tiers": {"nether": "ruby_ore"}},
    {"name": "sapphire",   "overlay": "sapphire",   "source": "sapphire_ore",   "base": "netherrack",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:sapphire",
     "tiers": {"nether": "sapphire_ore"}},
    # Ametrine: an End ore (end_stone only), so its one form is the End one and no game rock takes it.
    # Its only host is Mythic Upgrades' own jade schist, laid over the ametrine its End biome placed first.
    {"name": "ametrine",   "overlay": "ametrine",   "source": "ametrine_ore",   "base": "end_stone",
     "mod": "mythicupgrades", "raw_drop": "mythicupgrades:ametrine",
     "tiers": {"end": "ametrine_ore"}},

    # --- Mythic Metals (mod id mythicmetals, MIT, Fabric only on every version) ------------------
    # KEEP IN SYNC WITH OreType.java. Hosts derived from the real jar's configured features; the
    # full table is in the maintainer notes.
    #
    # THE RULE THAT STOPS US INVENTING ORE: the "stone tier only" block below targets
    # stone_ore_replaceables ONLY, so those ores generate in granite, diorite and andesite but NEVER
    # in tuff, which lives in deepslate_ore_replaceables. No deepslate tier means no tuff variant.
    #
    # Loot comes from transforming Mythic Metals' own tables, NOT the vanilla iron shape: theirs use
    # set_count 1-2 plus rare secondary drops, so a hand-built table would halve the yield.
    {"name": "adamantite", "overlay": "adamantite", "source": "adamantite_ore", "base": "stone",
     "mod": "mythicmetals",
     "tiers": {"stone": "adamantite_ore", "deepslate": "deepslate_adamantite_ore"}},
    {"name": "carmot", "overlay": "carmot", "source": "carmot_ore", "base": "stone",
     "mod": "mythicmetals",
     "tiers": {"stone": "carmot_ore", "deepslate": "deepslate_carmot_ore"}},
    {"name": "morkite", "overlay": "morkite", "source": "morkite_ore", "base": "stone",
     "mod": "mythicmetals",
     "tiers": {"stone": "morkite_ore", "deepslate": "deepslate_morkite_ore"}},
    {"name": "mythril", "overlay": "mythril", "source": "mythril_ore", "base": "stone",
     "mod": "mythicmetals",
     "tiers": {"stone": "mythril_ore", "deepslate": "deepslate_mythril_ore"}},
    {"name": "prometheum", "overlay": "prometheum", "source": "prometheum_ore", "base": "stone",
     "mod": "mythicmetals",
     "tiers": {"stone": "prometheum_ore", "deepslate": "deepslate_prometheum_ore"}},
    {"name": "runite", "overlay": "runite", "source": "runite_ore", "base": "stone",
     "mod": "mythicmetals",
     "tiers": {"stone": "runite_ore", "deepslate": "deepslate_runite_ore"}},
    # Unobtainium's DEEPSLATE ore is animated (4 frames) and its stone one is not, so the tuff
    # variant needs its own overlay. This is the only ore that needs deepslate_overlay.
    {"name": "unobtainium", "overlay": "unobtainium", "deepslate_overlay": "unobtainium_deepslate",
     "source": "unobtainium_ore", "base": "stone", "mod": "mythicmetals",
     "tiers": {"stone": "unobtainium_ore", "deepslate": "deepslate_unobtainium_ore"}},
    # Stone tier only: three hosts each, never tuff.
    {"name": "aquarium", "overlay": "aquarium", "source": "aquarium_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "aquarium_ore"}},
    {"name": "banglum", "overlay": "banglum", "source": "banglum_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "banglum_ore"}},
    {"name": "kyber", "overlay": "kyber", "source": "kyber_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "kyber_ore"}},
    {"name": "manganese", "overlay": "manganese", "source": "manganese_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "manganese_ore"}},
    {"name": "osmium", "overlay": "osmium", "source": "osmium_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "osmium_ore"}},
    {"name": "platinum", "overlay": "platinum", "source": "platinum_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "platinum_ore"}},
    {"name": "quadrillum", "overlay": "quadrillum", "source": "quadrillum_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "quadrillum_ore"}},
    {"name": "silver", "overlay": "silver", "source": "silver_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "silver_ore"}},
    {"name": "starrite", "overlay": "starrite", "source": "starrite_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "starrite_ore"}},
    {"name": "tin", "overlay": "tin", "source": "tin_ore", "base": "stone",
     "mod": "mythicmetals", "tiers": {"stone": "tin_ore"}},
    # Mythic Metals ships its own tuff_orichalcum_ore through an explicit block_match
    # target ahead of its deepslate tag entry, so tuff is already seamless there: skipped.
    {"name": "orichalcum", "overlay": "orichalcum", "source": "orichalcum_ore", "base": "stone",
     "mod": "mythicmetals", "skip_hosts": ["tuff"],
     "tiers": {"stone": "orichalcum_ore", "deepslate": "deepslate_orichalcum_ore"}},
    # Nether. Like our own gold and quartz these ADD ore, so they ride the basalt and blackstone
    # host toggles and the bastion protection. Banglum's nether form reuses the plain name for the
    # same reason nether gold does: the host already disambiguates.
    {"name": "banglum", "overlay": "nether_banglum", "source": "nether_banglum_ore", "base": "netherrack",
     "mod": "mythicmetals", "tiers": {"nether": "nether_banglum_ore"}},
    {"name": "midas_gold", "overlay": "midas_gold", "source": "midas_gold_ore", "base": "netherrack",
     "mod": "mythicmetals", "tiers": {"nether": "midas_gold_ore"}},
    {"name": "palladium", "overlay": "palladium", "source": "palladium_ore", "base": "netherrack",
     "mod": "mythicmetals", "tiers": {"nether": "palladium_ore"}},
    # Mythic Metals already ships blackstone_stormyx_ore, so we only add the basalt one. Its
    # overlay is animated (5 frames), matching their own stormyx_ore.
    {"name": "stormyx", "overlay": "stormyx", "source": "stormyx_ore", "base": "netherrack",
     "mod": "mythicmetals", "skip_hosts": ["blackstone"], "tiers": {"nether": "stormyx_ore"}},

    # --- Silent's Gems (mod id silentgems, MIT) -------------------------------------------------
    # Every gem targets BOTH replaceables tags, so all four hosts apply and the restyle is
    # balance-neutral. Loot is the plain vanilla shape, so the tables transform directly.
    # KEEP IN SYNC WITH OreType.java, INCLUDING the silents_ prefixes: aquamarine, citrine,
    # peridot, topaz and silver would otherwise produce a block id we already register for
    # Mythic Upgrades or Mythic Metals. Ruby and sapphire need no prefix, because Mythic Upgrades
    # puts those in netherrack only while ours are overworld, so the ids never meet.
    {"name": "alexandrite",             "overlay": "alexandrite",             "source": "alexandrite_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:alexandrite",
     "tiers": {"stone": "alexandrite_ore", "deepslate": "deepslate_alexandrite_ore"}},
    {"name": "ammolite",                "overlay": "ammolite",                "source": "ammolite_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:ammolite",
     "tiers": {"stone": "ammolite_ore", "deepslate": "deepslate_ammolite_ore"}},
    {"name": "black_diamond",           "overlay": "black_diamond",           "source": "black_diamond_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:black_diamond",
     "tiers": {"stone": "black_diamond_ore", "deepslate": "deepslate_black_diamond_ore"}},
    {"name": "carnelian",               "overlay": "carnelian",               "source": "carnelian_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:carnelian",
     "tiers": {"stone": "carnelian_ore", "deepslate": "deepslate_carnelian_ore"}},
    {"name": "chaos",                   "overlay": "chaos",                   "source": "chaos_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:chaos_essence",
     "tiers": {"stone": "chaos_ore", "deepslate": "deepslate_chaos_ore"}},
    {"name": "garnet",                  "overlay": "garnet",                  "source": "garnet_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:garnet",
     "tiers": {"stone": "garnet_ore", "deepslate": "deepslate_garnet_ore"}},
    {"name": "heliodor",                "overlay": "heliodor",                "source": "heliodor_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:heliodor",
     "tiers": {"stone": "heliodor_ore", "deepslate": "deepslate_heliodor_ore"}},
    {"name": "iolite",                  "overlay": "iolite",                  "source": "iolite_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:iolite",
     "tiers": {"stone": "iolite_ore", "deepslate": "deepslate_iolite_ore"}},
    {"name": "kyanite",                 "overlay": "kyanite",                 "source": "kyanite_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:kyanite",
     "tiers": {"stone": "kyanite_ore", "deepslate": "deepslate_kyanite_ore"}},
    {"name": "moldavite",               "overlay": "moldavite",               "source": "moldavite_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:moldavite",
     "tiers": {"stone": "moldavite_ore", "deepslate": "deepslate_moldavite_ore"}},
    {"name": "pearl",                   "overlay": "pearl",                   "source": "pearl_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:pearl",
     "tiers": {"stone": "pearl_ore", "deepslate": "deepslate_pearl_ore"}},
    {"name": "rose_quartz",             "overlay": "rose_quartz",             "source": "rose_quartz_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:rose_quartz",
     "tiers": {"stone": "rose_quartz_ore", "deepslate": "deepslate_rose_quartz_ore"}},
    # Ruby and sapphire share a block NAME with Mythic Upgrades' nether ruby and sapphire (the hosts never
    # overlap), but NOT the art. The overlay key is separate, or both write ruby_overlay.png and one mod's
    # variants wear the other's art: exactly what happened until Sept 2026 (87-89 px apart).
    {"name": "ruby",                    "overlay": "silents_ruby",            "source": "ruby_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:ruby",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "sapphire",                "overlay": "silents_sapphire",        "source": "sapphire_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:sapphire",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    {"name": "tanzanite",               "overlay": "tanzanite",               "source": "tanzanite_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:tanzanite",
     "tiers": {"stone": "tanzanite_ore", "deepslate": "deepslate_tanzanite_ore"}},
    {"name": "turquoise",               "overlay": "turquoise",               "source": "turquoise_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:turquoise",
     "tiers": {"stone": "turquoise_ore", "deepslate": "deepslate_turquoise_ore"}},
    {"name": "white_diamond",           "overlay": "white_diamond",           "source": "white_diamond_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:white_diamond",
     "tiers": {"stone": "white_diamond_ore", "deepslate": "deepslate_white_diamond_ore"}},
    {"name": "silents_aquamarine",      "overlay": "silents_aquamarine",      "source": "aquamarine_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:aquamarine",
     "tiers": {"stone": "aquamarine_ore", "deepslate": "deepslate_aquamarine_ore"}},
    {"name": "silents_citrine",         "overlay": "silents_citrine",         "source": "citrine_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:citrine",
     "tiers": {"stone": "citrine_ore", "deepslate": "deepslate_citrine_ore"}},
    {"name": "silents_peridot",         "overlay": "silents_peridot",         "source": "peridot_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:peridot",
     "tiers": {"stone": "peridot_ore", "deepslate": "deepslate_peridot_ore"}},
    {"name": "silents_topaz",           "overlay": "silents_topaz",           "source": "topaz_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:topaz",
     "tiers": {"stone": "topaz_ore", "deepslate": "deepslate_topaz_ore"}},
    {"name": "silents_silver",          "overlay": "silents_silver",          "source": "silver_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:raw_silver",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},

    # --- Seven more third-party mods -------------------------------------------------------
    # NO raw_drop on any of these, deliberately: their loot is TRANSFORMED from the mod's own
    # tables. Dense Mekanism and Powah both use set_count, so a hand-built vanilla-shape table
    # would change their yields, exactly as it would have for Mythic Metals.
    # energized_tin is prefixed because plain tin is already Mythic Metals'.
    {"name": "dense_fluorite", "overlay": "dense_fluorite", "source": "dense_fluorite_ore", "base": "stone",
     "mod": "densemekanism",
     "tiers": {"stone": "dense_fluorite_ore", "deepslate": "dense_deepslate_fluorite_ore"}},
    {"name": "dense_lead", "overlay": "dense_lead", "source": "dense_lead_ore", "base": "stone",
     "mod": "densemekanism",
     "tiers": {"stone": "dense_lead_ore", "deepslate": "dense_deepslate_lead_ore"}},
    {"name": "dense_osmium", "overlay": "dense_osmium", "source": "dense_osmium_ore", "base": "stone",
     "mod": "densemekanism",
     "tiers": {"stone": "dense_osmium_ore", "deepslate": "dense_deepslate_osmium_ore"}},
    {"name": "dense_tin", "overlay": "dense_tin", "source": "dense_tin_ore", "base": "stone",
     "mod": "densemekanism",
     "tiers": {"stone": "dense_tin_ore", "deepslate": "dense_deepslate_tin_ore"}},
    {"name": "dense_uranium", "overlay": "dense_uranium", "source": "dense_uranium_ore", "base": "stone",
     "mod": "densemekanism",
     "tiers": {"stone": "dense_uranium_ore", "deepslate": "dense_deepslate_uranium_ore"}},
    {"name": "uraninite", "overlay": "uraninite", "source": "uraninite_ore", "base": "stone",
     "mod": "powah",
     "tiers": {"stone": "uraninite_ore", "deepslate": "deepslate_uraninite_ore"}},
    {"name": "uraninite_poor", "overlay": "uraninite_poor", "source": "uraninite_ore_poor", "base": "stone",
     "mod": "powah",
     "tiers": {"stone": "uraninite_ore_poor", "deepslate": "deepslate_uraninite_ore_poor"}},
    {"name": "uraninite_dense", "overlay": "uraninite_dense", "source": "uraninite_ore_dense", "base": "stone",
     "mod": "powah",
     "tiers": {"stone": "uraninite_ore_dense", "deepslate": "deepslate_uraninite_ore_dense"}},
    {"name": "lead", "overlay": "lead", "source": "lead_ore", "base": "stone",
     "mod": "tfmg",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "lithium", "overlay": "lithium", "source": "lithium_ore", "base": "stone",
     "mod": "tfmg",
     "tiers": {"stone": "lithium_ore", "deepslate": "deepslate_lithium_ore"}},
    {"name": "nickel", "overlay": "nickel", "source": "nickel_ore", "base": "stone",
     "mod": "tfmg",
     "tiers": {"stone": "nickel_ore", "deepslate": "deepslate_nickel_ore"}},
    {"name": "energized_tin", "overlay": "energized_tin", "source": "tin_ore", "base": "stone",
     "mod": "energizedpower",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    {"name": "gleaming", "overlay": "gleaming", "source": "gleaming_ore", "base": "stone",
     "mod": "things",
     "tiers": {"stone": "gleaming_ore", "deepslate": "deepslate_gleaming_ore"}},
    {"name": "bort", "overlay": "bort", "source": "bort_ore", "base": "stone",
     "mod": "silentgear",
     "tiers": {"stone": "bort_ore", "deepslate": "deepslate_bort_ore"}},
    {"name": "thorium", "overlay": "thorium", "source": "thorium_ore", "base": "stone",
     "mod": "create_new_age",
     "tiers": {"stone": "thorium_ore"}},

    # Silent's Gems in the NETHER. ONLY the eight that actually generate: the other thirteen have
    # count 0 AND size 0 in their placed features, so they are registered but place nothing, and a
    # variant would invent ore. These ADD ore (the mod targets c:netherracks only), so they ride the
    # host toggles, the nether dials and bastion protection, exactly like our gold and quartz.
    # They reuse the overworld overlay: measured against the mod’s own nether textures it lands
    # 96-100% on the gem pixels, because the same blobs are drawn on netherrack as on stone.
    {"name": "alexandrite", "overlay": "alexandrite", "source": "nether_alexandrite_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_alexandrite_ore"}},
    {"name": "black_diamond", "overlay": "black_diamond", "source": "nether_black_diamond_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_black_diamond_ore"}},
    {"name": "carnelian", "overlay": "carnelian", "source": "nether_carnelian_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_carnelian_ore"}},
    {"name": "silents_citrine", "overlay": "silents_citrine", "source": "nether_citrine_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_citrine_ore"}},
    {"name": "iolite", "overlay": "iolite", "source": "nether_iolite_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_iolite_ore"}},
    {"name": "moldavite", "overlay": "moldavite", "source": "nether_moldavite_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_moldavite_ore"}},
    {"name": "pearl", "overlay": "pearl", "source": "nether_pearl_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_pearl_ore"}},
    {"name": "tanzanite", "overlay": "tanzanite", "source": "nether_tanzanite_ore", "base": "netherrack",
     "mod": "silentgems",
     "tiers": {"nether": "nether_tanzanite_ore"}},
    # Ice and Fire Community Edition (mod id iceandfire, LGPL-3.0), NeoForge only at 1.21.1. The same
    # PREFIXED ids as 1.20.1. The overlays are the owner's, drawn from CE's own specks; the deepslate
    # silver ore has specks of its own. Sapphire targets stone_ore_replaceables only: no deepslate tier.
    {"name": "iceandfire_sapphire", "overlay": "iceandfire_sapphire", "source": "sapphire_ore",
     "base": "stone", "mod": "iceandfire",
     "tiers": {"stone": "sapphire_ore"}},
    {"name": "iceandfire_silver", "overlay": "iceandfire_silver", "deepslate_overlay": "iceandfire_deepslate_silver",
     "source": "silver_ore", "base": "stone", "mod": "iceandfire",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # Tech Reborn (Fabric only at 1.21.1). Its eight overworld ores all target the vanilla
    # replaceables tags: a pure restyle. Uranium does not exist here yet; cinnabar, pyrite and
    # sphalerite (netherrack only, they would ADD ore) and the four end stone ores are not covered.
    # Prefixed where the plain name is already taken, or shared with Modern Industrialization.
    {"name": "techreborn_bauxite", "overlay": "techreborn_bauxite", "source": "bauxite_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "bauxite_ore", "deepslate": "deepslate_bauxite_ore"}},
    {"name": "galena", "overlay": "galena", "source": "galena_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "galena_ore", "deepslate": "deepslate_galena_ore"}},
    {"name": "iridium", "overlay": "iridium", "source": "iridium_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "iridium_ore", "deepslate": "deepslate_iridium_ore"}},
    {"name": "techreborn_lead", "overlay": "techreborn_lead", "source": "lead_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "techreborn_ruby", "overlay": "techreborn_ruby", "source": "ruby_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "techreborn_sapphire", "overlay": "techreborn_sapphire", "source": "sapphire_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    {"name": "techreborn_silver", "overlay": "techreborn_silver", "source": "silver_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    {"name": "techreborn_tin", "overlay": "techreborn_tin", "source": "tin_ore", "base": "stone",
     "mod": "techreborn",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    # Modern Industrialization (NeoForge only at 1.21.1). Ten ores, all on the replaceables tags.
    {"name": "antimony", "overlay": "antimony", "source": "antimony_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "antimony_ore", "deepslate": "deepslate_antimony_ore"}},
    {"name": "mi_bauxite", "overlay": "mi_bauxite", "source": "bauxite_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "bauxite_ore", "deepslate": "deepslate_bauxite_ore"}},
    {"name": "mi_lead", "overlay": "mi_lead", "source": "lead_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "lignite_coal", "overlay": "lignite_coal", "source": "lignite_coal_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "lignite_coal_ore", "deepslate": "deepslate_lignite_coal_ore"}},
    {"name": "monazite", "overlay": "monazite", "source": "monazite_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "monazite_ore", "deepslate": "deepslate_monazite_ore"}},
    {"name": "mi_nickel", "overlay": "mi_nickel", "source": "nickel_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "nickel_ore", "deepslate": "deepslate_nickel_ore"}},
    {"name": "salt", "overlay": "salt", "source": "salt_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "salt_ore", "deepslate": "deepslate_salt_ore"}},
    {"name": "mi_tin", "overlay": "mi_tin", "source": "tin_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    {"name": "tungsten", "overlay": "tungsten", "source": "tungsten_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "tungsten_ore", "deepslate": "deepslate_tungsten_ore"}},
    {"name": "uranium", "overlay": "uranium", "source": "uranium_ore", "base": "stone",
     "mod": "modern_industrialization",
     "tiers": {"stone": "uranium_ore", "deepslate": "deepslate_uranium_ore"}},
    # Occultism: silver only. Its tier word comes LAST (silver_ore_deepslate). Iesnium is not
    # host plus blobs, so it has nothing to be seamless with.
    {"name": "occultism_silver", "overlay": "occultism_silver", "source": "silver_ore", "base": "stone",
     "mod": "occultism",
     "tiers": {"stone": "silver_ore", "deepslate": "silver_ore_deepslate"}},
    # Extreme Reactors: yellorite, animated (see ANIMATED_OVERLAYS). Benitoite would ADD nether ore
    # and anglesite is end stone, so neither is covered.
    {"name": "yellorite", "overlay": "yellorite", "source": "yellorite_ore", "base": "stone",
     "mod": "bigreactors",
     "tiers": {"stone": "yellorite_ore", "deepslate": "deepslate_yellorite_ore"}},
    # Mystical Agriculture: inferium and prosperity. Soulium sits on its own soulstone.
    {"name": "inferium", "overlay": "inferium", "source": "inferium_ore", "base": "stone",
     "mod": "mysticalagriculture",
     "tiers": {"stone": "inferium_ore", "deepslate": "deepslate_inferium_ore"}},
    {"name": "prosperity", "overlay": "prosperity", "source": "prosperity_ore", "base": "stone",
     "mod": "mysticalagriculture",
     "tiers": {"stone": "prosperity_ore", "deepslate": "deepslate_prosperity_ore"}},
    # Immersive Engineering (NeoForge only at 1.21.1). Five ores, and every one of its
    # features targets stone_ore_replaceables plus deepslate_ore_replaceables, so all four
    # overworld hosts are a pure restyle and no ore is invented. Read from its own configured
    # features, which are JSON in the jar even though the feature TYPE is its own.
    #
    # Two things here are unlike every other mod we cover: IE puts the tier word FIRST
    # (ore_lead, deepslate_ore_lead), and its ore textures live in a metal/ subfolder, which is
    # what texture_dir is for. Lead, nickel, silver and uranium are prefixed because those names
    # are already taken on this branch. Aluminum is free, but it is prefixed too: the pack's family
    # keys are ie_<metal> for all five, and the overlay art is ONE file shared by the mod and the
    # pack, so a bare name would leave the pack's drift check unable to find it.
    {"name": "ie_aluminum", "overlay": "ie_aluminum", "source": "ore_aluminum", "base": "stone",
     "mod": "immersiveengineering", "texture_dir": "metal",
     "tiers": {"stone": "ore_aluminum", "deepslate": "deepslate_ore_aluminum"}},
    {"name": "ie_lead", "overlay": "ie_lead", "source": "ore_lead", "base": "stone",
     "mod": "immersiveengineering", "texture_dir": "metal",
     "tiers": {"stone": "ore_lead", "deepslate": "deepslate_ore_lead"}},
    {"name": "ie_nickel", "overlay": "ie_nickel", "source": "ore_nickel", "base": "stone",
     "mod": "immersiveengineering", "texture_dir": "metal",
     "tiers": {"stone": "ore_nickel", "deepslate": "deepslate_ore_nickel"}},
    {"name": "ie_silver", "overlay": "ie_silver", "source": "ore_silver", "base": "stone",
     "mod": "immersiveengineering", "texture_dir": "metal",
     "tiers": {"stone": "ore_silver", "deepslate": "deepslate_ore_silver"}},
    {"name": "ie_uranium", "overlay": "ie_uranium", "source": "ore_uranium", "base": "stone",
     "mod": "immersiveengineering", "texture_dir": "metal",
     "tiers": {"stone": "ore_uranium", "deepslate": "deepslate_ore_uranium"}},
    # Mekanism (NeoForge at 1.21.1, Forge and NeoForge at 1.20.1). Five ores, every one of them
    # targeting stone_ore_replaceables AND deepslate_ore_replaceables, so all four overworld hosts
    # are a pure restyle and no ore is invented. Prefixed mek_ for all five: osmium, tin, lead and
    # uranium are names another supported mod already holds, and fluorite is prefixed too so the
    # family reads as one set and matches the pack's own mek_<ore> keys, which is what lets one
    # overlay file serve both the mod and the pack.
    #
    # NO raw_drop: the loot is transformed from Mekanism's own tables, because fluorite uses
    # set_count (2 to 4) and a hand-built vanilla-shape table would quietly change its yield.
    {"name": "mek_fluorite", "overlay": "mek_fluorite", "source": "fluorite_ore", "base": "stone",
     "mod": "mekanism",
     "tiers": {"stone": "fluorite_ore", "deepslate": "deepslate_fluorite_ore"}},
    {"name": "mek_lead", "overlay": "mek_lead", "source": "lead_ore", "base": "stone",
     "mod": "mekanism",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "mek_osmium", "overlay": "mek_osmium", "source": "osmium_ore", "base": "stone",
     "mod": "mekanism",
     "tiers": {"stone": "osmium_ore", "deepslate": "deepslate_osmium_ore"}},
    {"name": "mek_tin", "overlay": "mek_tin", "source": "tin_ore", "base": "stone",
     "mod": "mekanism",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    {"name": "mek_uranium", "overlay": "mek_uranium", "source": "uranium_ore", "base": "stone",
     "mod": "mekanism",
     "tiers": {"stone": "uranium_ore", "deepslate": "deepslate_uranium_ore"}},
    # Oreganized (NeoForge at 1.21.1; Forge and Fabric at 1.20.1). Lead and silver, both on the
    # vanilla replaceables tags, so all four overworld hosts restyle and none invents ore. Its ore
    # blocks copy gold ore (3/3, 4.5/3 in deepslate) with ConstantInt 0 experience, so the
    # convention covers them. Prefixed because lead and silver are taken on this branch. The
    # overlays are the owner's, shared byte for byte with the pack.
    {"name": "oreganized_lead", "overlay": "oreganized_lead", "source": "lead_ore", "base": "stone",
     "mod": "oreganized",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "oreganized_silver", "overlay": "oreganized_silver", "source": "silver_ore", "base": "stone",
     "mod": "oreganized",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # Malum (NeoForge at 1.21.1; Forge and Fabric at 1.20.1). Soulstone, natural quartz and brilliance
    # sit on the vanilla replaceables tags and blazing quartz on base_stone_nether, so every host is a
    # restyle. Natural quartz's deepslate form is deepslate_quartz_ore, and brilliance's blocks are
    # brilliant_stone / brilliant_deepslate. The overlays are the owner's (brilliant and blazing_quartz
    # are the ores' own glow layers). No cthonic gold: see OreType.
    {"name": "soulstone", "overlay": "soulstone", "source": "soulstone_ore", "base": "stone",
     "mod": "malum", "texture_dir": "ores",
     "tiers": {"stone": "soulstone_ore", "deepslate": "deepslate_soulstone_ore"}},
    {"name": "natural_quartz", "overlay": "natural_quartz", "source": "natural_quartz_ore", "base": "stone",
     "mod": "malum", "texture_dir": "ores",
     "tiers": {"stone": "natural_quartz_ore", "deepslate": "deepslate_quartz_ore"}},
    {"name": "brilliance", "overlay": "brilliant", "source": "brilliant_stone", "base": "stone",
     "mod": "malum", "texture_dir": "ores",
     "tiers": {"stone": "brilliant_stone", "deepslate": "brilliant_deepslate"}},
    {"name": "blazing_quartz", "overlay": "blazing_quartz", "source": "blazing_quartz_ore", "base": "netherrack",
     "mod": "malum", "texture_dir": "ores",
     "tiers": {"nether": "blazing_quartz_ore"}},
    # Nether ores that ADD ore: each targets netherrack only, so basalt and blackstone variants put
    # ore where the mod places none. Behind that mod's own nether switch, and thinned by the same
    # netherOreRarity / netherVeinSize dials as our gold and quartz.
    {"name": "cinnabar", "overlay": "cinnabar", "source": "cinnabar_ore", "base": "netherrack",
     "mod": "techreborn",
     "tiers": {"nether": "cinnabar_ore"}},
    {"name": "pyrite", "overlay": "pyrite", "source": "pyrite_ore", "base": "netherrack",
     "mod": "techreborn",
     "tiers": {"nether": "pyrite_ore"}},
    {"name": "sphalerite", "overlay": "sphalerite", "source": "sphalerite_ore", "base": "netherrack",
     "mod": "techreborn",
     "tiers": {"nether": "sphalerite_ore"}},
    {"name": "benitoite", "overlay": "benitoite", "source": "benitoite_ore", "base": "netherrack",
     "mod": "bigreactors",
     "tiers": {"nether": "benitoite_ore"}},
    # Cobblemon (Fabric and NeoForge at 1.21.1). Each stone has a TRANSLUCENT edge ring over the rock,
    # so, like opal, every host gets its own precomposited overlay (host_overlays, set below the
    # table). Fire stone also has a netherrack-only ore that shares the same art, so it is one entry
    # carrying all three tiers. Dripstone moon stone and terracotta sun stone sit on rocks that are
    # not our hosts.
    {"name": "dawn_stone", "overlay": "dawn_stone", "source": "dawn_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "dawn_stone_ore", "deepslate": "deepslate_dawn_stone_ore"}},
    {"name": "dusk_stone", "overlay": "dusk_stone", "source": "dusk_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "dusk_stone_ore", "deepslate": "deepslate_dusk_stone_ore"}},
    {"name": "fire_stone", "overlay": "fire_stone", "source": "fire_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "fire_stone_ore", "deepslate": "deepslate_fire_stone_ore", "nether": "nether_fire_stone_ore"}},
    {"name": "ice_stone", "overlay": "ice_stone", "source": "ice_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "ice_stone_ore", "deepslate": "deepslate_ice_stone_ore"}},
    {"name": "leaf_stone", "overlay": "leaf_stone", "source": "leaf_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "leaf_stone_ore", "deepslate": "deepslate_leaf_stone_ore"}},
    # Cobblemon ships its own dripstone_moon_stone_ore, so ours would take that host over.
    {"name": "moon_stone", "overlay": "moon_stone", "source": "moon_stone_ore", "base": "stone",
     "skip_hosts": ["dripstone"],
     "mod": "cobblemon",
     "tiers": {"stone": "moon_stone_ore", "deepslate": "deepslate_moon_stone_ore"}},
    {"name": "shiny_stone", "overlay": "shiny_stone", "source": "shiny_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "shiny_stone_ore", "deepslate": "deepslate_shiny_stone_ore"}},
    {"name": "sun_stone", "overlay": "sun_stone", "source": "sun_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "sun_stone_ore", "deepslate": "deepslate_sun_stone_ore"}},
    {"name": "thunder_stone", "overlay": "thunder_stone", "source": "thunder_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "thunder_stone_ore", "deepslate": "deepslate_thunder_stone_ore"}},
    {"name": "water_stone", "overlay": "water_stone", "source": "water_stone_ore", "base": "stone",
     "mod": "cobblemon",
     "tiers": {"stone": "water_stone_ore", "deepslate": "deepslate_water_stone_ore"}},
    # Silent's Gems opal is TRANSLUCENT: painted at partial opacity over each rock, so it takes the
    # colour of the rock behind it. One overlay per host, precomposited from the solved layer (see
    # the pack's solve_translucent_ore.py). Its nether feature places nothing (size 0, count 0).
    {"name": "opal", "overlay": "opal", "source": "opal_ore", "base": "stone",
     "mod": "silentgems", "raw_drop": "silentgems:opal",
     "host_overlays": {"granite": "opal_granite", "diorite": "opal_diorite", "andesite": "opal_andesite", "tuff": "opal_tuff",
                       "dripstone": "opal_dripstone"},
     "tiers": {"stone": "opal_ore", "deepslate": "deepslate_opal_ore"}},
    # Born in Chaos (All Rights Reserved, its author's permission, 20 Oct 2026): infected diamond, a trap that
    # looks like diamond ore (its models draw the game's diamond textures) and drops nothing. Deepslate form
    # only: tuff is the one game rock the geology rule lets keep diamond. It ADDS ore (OreType.addsOre).
    {"name": "infected_diamond", "overlay": "diamond", "key": "infected_diamond",
     "source": "infected_deepslate_diamond_ore", "base": "deepslate", "mod": "born_in_chaos_v1", "untagged": True,
     "name_style": "§3",  # dark aqua, as Born in Chaos names its own block
     "tiers": {"deepslate": "infected_deepslate_diamond_ore"}},
    # --- Create Propulsion: Simulated (mod id createpropulsion, MIT): platinum, iron convention, no XP. NeoForge at 1.21.1 ---
    {"name": "createpropulsion_platinum", "overlay": "createpropulsion_platinum", "source": "platinum_ore", "base": "stone",
     "mod": "createpropulsion",
     "tiers": {"stone": "platinum_ore", "deepslate": "deepslate_platinum_ore"}},
    # --- Hazen 'N Stuff (mod id hazennstuff, PolyForm Shield 1.0.0): strength 3.0, 2 to 4 XP; zenalite generates in the End only; solar core is a Nether ore in netherrack and blackstone (the blackstone form is the mod's own, so no blackstone variant). NeoForge at 1.21.1 ---
    {"name": "chlorophyte", "overlay": "chlorophyte", "source": "chlorophyte_ore", "base": "stone",
     "mod": "hazennstuff",
     "tiers": {"stone": "chlorophyte_ore"}},
    {"name": "dreadstone", "overlay": "dreadstone", "source": "dreadstone_ore", "base": "deepslate",
     "mod": "hazennstuff",
     "tiers": {"deepslate": "dreadstone_ore"}},
    {"name": "solar_core", "overlay": "solar_core", "source": "solar_core_netherrack_ore", "base": "netherrack",
     "mod": "hazennstuff", "skip_hosts": ["blackstone"],
     "tiers": {"nether": "solar_core_netherrack_ore"}},
    # --- Actually Additions (mod id actuallyadditions, MIT): black quartz, stone's properties at 1.5 hardness, 10.0 blast resistance, no XP. NeoForge at 1.21.1 ---
    {"name": "black_quartz", "overlay": "black_quartz", "source": "black_quartz_ore", "base": "stone",
     "mod": "actuallyadditions",
     "tiers": {"stone": "black_quartz_ore"}},
    # --- Superb Warfare (mod id superbwarfare, GPL-3.0): 3.0 hardness, 5.0 blast resistance (8.0 deep), no XP ---
    {"name": "superbwarfare_galena", "overlay": "superbwarfare_galena", "source": "galena_ore", "base": "stone",
     "mod": "superbwarfare",
     "tiers": {"stone": "galena_ore", "deepslate": "deepslate_galena_ore"}},
    {"name": "superbwarfare_scheelite", "overlay": "superbwarfare_scheelite", "source": "scheelite_ore", "base": "stone",
     "mod": "superbwarfare",
     "tiers": {"stone": "scheelite_ore", "deepslate": "deepslate_scheelite_ore"}},
    {"name": "superbwarfare_silver", "overlay": "superbwarfare_silver", "source": "silver_ore", "base": "stone",
     "mod": "superbwarfare",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # --- Epic Paladins (mod id epicpaladins, LGPL-3.0): diamond ore's properties at strength 4.0, 3 to 7 XP; jade is End only (no host) ---
    {"name": "arclight", "overlay": "arclight", "source": "arclight_ore", "base": "stone",
     "mod": "epicpaladins",
     "tiers": {"stone": "arclight_ore", "deepslate": "deepslate_arclight_ore"}},
    {"name": "epicpaladins_bloodstone", "overlay": "epicpaladins_bloodstone", "source": "bloodstone_ore", "base": "stone",
     "mod": "epicpaladins",
     "tiers": {"stone": "bloodstone_ore", "deepslate": "deepslate_bloodstone_ore"}},
    {"name": "cryorium", "overlay": "cryorium", "source": "cryorium_ore", "base": "stone",
     "mod": "epicpaladins",
     "tiers": {"stone": "cryorium_ore", "deepslate": "deepslate_cryorium_ore"}},
    {"name": "moonlight", "overlay": "moonlight", "source": "moonlight_ore", "base": "netherrack",
     "mod": "epicpaladins",
     "tiers": {"nether": "moonlight_ore"}},
    # --- RFTools Base (mod id rftoolsbase, MIT): dimensional shard, 3.0 hardness, 5.0 blast resistance, no XP ---
    {"name": "dimensional_shard", "overlay": "dimensional_shard", "source": "dimensionalshard_overworld", "base": "stone",
     "mod": "rftoolsbase",
     "tiers": {"stone": "dimensionalshard_overworld"}},
    {"name": "nether_dimensional_shard", "key": "nether_dimensional_shard", "overlay": "dimensional_shard", "source": "dimensionalshard_nether", "base": "netherrack",
     "mod": "rftoolsbase",
     "tiers": {"nether": "dimensionalshard_nether"}},
    # --- Expanded Delight (mod id expandeddelight, MIT): salt, iron convention, 0 to 2 XP. Fabric at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "expandeddelight_salt", "overlay": "expandeddelight_salt", "source": "salt_ore", "base": "stone",
     "mod": "expandeddelight",
     "tiers": {"stone": "salt_ore", "deepslate": "deepslate_salt_ore"}},
    # --- Theurgy (mod id theurgy; its art is CC BY-SA 4.0): sal ammoniac, iron convention, 2 to 5 XP ---
    {"name": "sal_ammoniac", "overlay": "sal_ammoniac", "source": "sal_ammoniac_ore", "base": "stone",
     "mod": "theurgy",
     "tiers": {"stone": "sal_ammoniac_ore", "deepslate": "deepslate_sal_ammoniac_ore"}},
    # --- EvilCraft (mod id evilcraft; its images are CC BY 4.0): dark ore glows when touched and drops 1 to 5 XP, as redstone ore does; 3.0 ---
    {"name": "dark", "overlay": "dark", "source": "dark_ore", "base": "stone",
     "mod": "evilcraft",
     "tiers": {"stone": "dark_ore", "deepslate": "dark_ore_deepslate"}},
    # --- Electrodynamics (mod id electrodynamics; its art may be redistributed with credit to its author and a link to its page): 17 minerals, placed by its own rule test ---
    {"name": "electrodynamics_aluminum", "overlay": "electrodynamics_aluminum", "source": "orealuminum", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orealuminum", "deepslate": "deepslateorealuminum"}},
    {"name": "electrodynamics_chromium", "overlay": "electrodynamics_chromium", "source": "orechromium", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orechromium", "deepslate": "deepslateorechromium"}},
    {"name": "electrodynamics_fluorite", "overlay": "electrodynamics_fluorite", "source": "orefluorite", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orefluorite", "deepslate": "deepslateorefluorite"}},
    {"name": "electrodynamics_lead", "overlay": "electrodynamics_lead", "source": "orelead", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orelead", "deepslate": "deepslateorelead"}},
    {"name": "electrodynamics_lithium", "overlay": "electrodynamics_lithium", "deepslate_overlay": "electrodynamics_lithium_deepslate", "source": "orelithium", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orelithium", "deepslate": "deepslateorelithium"}},
    {"name": "electrodynamics_molybdenum", "overlay": "electrodynamics_molybdenum", "source": "oremolybdenum", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oremolybdenum", "deepslate": "deepslateoremolybdenum"}},
    {"name": "electrodynamics_monazite", "overlay": "electrodynamics_monazite", "source": "oremonazite", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oremonazite", "deepslate": "deepslateoremonazite"}},
    {"name": "electrodynamics_niter", "overlay": "electrodynamics_niter", "source": "oreniter", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oreniter", "deepslate": "deepslateoreniter"}},
    {"name": "electrodynamics_salt", "overlay": "electrodynamics_salt", "source": "oresalt", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oresalt", "deepslate": "deepslateoresalt"}},
    {"name": "electrodynamics_silver", "overlay": "electrodynamics_silver", "source": "oresilver", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oresilver", "deepslate": "deepslateoresilver"}},
    {"name": "electrodynamics_sulfur", "overlay": "electrodynamics_sulfur", "source": "oresulfur", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oresulfur", "deepslate": "deepslateoresulfur"}},
    {"name": "electrodynamics_sylvite", "overlay": "electrodynamics_sylvite", "source": "oresylvite", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oresylvite", "deepslate": "deepslateoresylvite"}},
    {"name": "electrodynamics_thorium", "overlay": "electrodynamics_thorium", "source": "orethorium", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orethorium", "deepslate": "deepslateorethorium"}},
    {"name": "electrodynamics_tin", "overlay": "electrodynamics_tin", "source": "oretin", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oretin", "deepslate": "deepslateoretin"}},
    {"name": "electrodynamics_titanium", "overlay": "electrodynamics_titanium", "source": "oretitanium", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oretitanium", "deepslate": "deepslateoretitanium"}},
    {"name": "electrodynamics_uranium", "overlay": "electrodynamics_uranium", "source": "oreuranium", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "oreuranium", "deepslate": "deepslateoreuranium"}},
    {"name": "electrodynamics_vanadium", "overlay": "electrodynamics_vanadium", "source": "orevanadium", "base": "stone",
     "mod": "electrodynamics",
     "tiers": {"stone": "orevanadium", "deepslate": "deepslateorevanadium"}},
    # --- BetterNether (mod id betternether; MIT): cincinnasite, nether lapis, redstone and ruby, all in netherrack ---
    {"name": "betternether_cincinnasite", "overlay": "betternether_cincinnasite", "source": "cincinnasite_ore", "base": "netherrack",
     "mod": "betternether",
     "tiers": {"nether": "cincinnasite_ore"}},
    {"name": "betternether_nether_lapis", "overlay": "betternether_nether_lapis", "source": "nether_lapis_ore", "base": "netherrack",
     "mod": "betternether",
     "tiers": {"nether": "nether_lapis_ore"}},
    {"name": "betternether_nether_redstone", "overlay": "betternether_nether_redstone", "source": "nether_redstone_ore", "base": "netherrack",
     "mod": "betternether",
     "tiers": {"nether": "nether_redstone_ore"}},
    {"name": "betternether_nether_ruby", "overlay": "betternether_nether_ruby", "source": "nether_ruby_ore", "base": "netherrack",
     "mod": "betternether",
     "tiers": {"nether": "nether_ruby_ore"}},
    # --- Dense Ores (mod id denseores; art shipped under AGPL-3.0, its Modrinth licence): the game's ores, denser ---
    {"name": "denseores_coal", "overlay": "denseores_coal", "deepslate_overlay": "denseores_coal_deepslate", "source": "dense_coal_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_coal_ore", "deepslate": "dense_deepslate_coal_ore"}},
    {"name": "denseores_copper", "overlay": "denseores_copper", "source": "dense_copper_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_copper_ore", "deepslate": "dense_deepslate_copper_ore"}},
    {"name": "denseores_iron", "overlay": "denseores_iron", "source": "dense_iron_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_iron_ore", "deepslate": "dense_deepslate_iron_ore"}},
    {"name": "denseores_gold", "overlay": "denseores_gold", "source": "dense_gold_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_gold_ore", "deepslate": "dense_deepslate_gold_ore"}},
    {"name": "denseores_lapis", "overlay": "denseores_lapis", "source": "dense_lapis_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_lapis_ore", "deepslate": "dense_deepslate_lapis_ore"}},
    {"name": "denseores_redstone", "overlay": "denseores_redstone", "source": "dense_redstone_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_redstone_ore", "deepslate": "dense_deepslate_redstone_ore"}},
    {"name": "denseores_diamond", "overlay": "denseores_diamond", "source": "dense_diamond_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_diamond_ore", "deepslate": "dense_deepslate_diamond_ore"}},
    {"name": "denseores_emerald", "overlay": "denseores_emerald", "source": "dense_emerald_ore", "base": "stone",
     "mod": "denseores",
     "tiers": {"stone": "dense_emerald_ore", "deepslate": "dense_deepslate_emerald_ore"}},
    {"name": "denseores_nether_gold", "overlay": "denseores_nether_gold", "source": "dense_nether_gold_ore", "base": "netherrack",
     "mod": "denseores",
     "tiers": {"nether": "dense_nether_gold_ore"}},
    {"name": "denseores_nether_quartz", "overlay": "denseores_nether_quartz", "source": "dense_nether_quartz_ore", "base": "netherrack",
     "mod": "denseores",
     "tiers": {"nether": "dense_nether_quartz_ore"}},
    {"name": "denseores_ancient_nether", "overlay": "denseores_ancient_nether", "source": "ancient_nether_ore", "base": "netherrack",
     "mod": "denseores",
     "tiers": {"nether": "ancient_nether_ore"}},
    # End forms of the ores above (25 Oct 2026): End-only types, keyed apart, for the End stones
    # other mods lay. Facts per form in references/tools/ore-mod-adder/add_end_forms.py.
    {"name": "end_alexandrite", "key": "end_alexandrite", "overlay": "alexandrite", "source": "end_alexandrite_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_alexandrite_ore"}},
    {"name": "end_ammolite", "key": "end_ammolite", "overlay": "ammolite", "source": "end_ammolite_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_ammolite_ore"}},
    {"name": "end_black_diamond", "key": "end_black_diamond", "overlay": "black_diamond", "source": "end_black_diamond_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_black_diamond_ore"}},
    {"name": "end_carnelian", "key": "end_carnelian", "overlay": "carnelian", "source": "end_carnelian_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_carnelian_ore"}},
    {"name": "end_silents_citrine", "key": "end_silents_citrine", "overlay": "silents_citrine", "source": "end_citrine_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_citrine_ore"}},
    {"name": "end_heliodor", "key": "end_heliodor", "overlay": "heliodor", "source": "end_heliodor_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_heliodor_ore"}},
    {"name": "end_iolite", "key": "end_iolite", "overlay": "iolite", "source": "end_iolite_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_iolite_ore"}},
    {"name": "end_kyanite", "key": "end_kyanite", "overlay": "kyanite", "source": "end_kyanite_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_kyanite_ore"}},
    {"name": "end_moldavite", "key": "end_moldavite", "overlay": "moldavite", "source": "end_moldavite_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_moldavite_ore"}},
    {"name": "end_silents_peridot", "key": "end_silents_peridot", "overlay": "silents_peridot", "source": "end_peridot_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_peridot_ore"}},
    {"name": "end_rose_quartz", "key": "end_rose_quartz", "overlay": "rose_quartz", "source": "end_rose_quartz_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_rose_quartz_ore"}},
    {"name": "end_silents_ruby", "key": "end_silents_ruby", "overlay": "silents_ruby", "source": "end_ruby_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_ruby_ore"}},
    {"name": "end_silents_sapphire", "key": "end_silents_sapphire", "overlay": "silents_sapphire", "source": "end_sapphire_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_sapphire_ore"}},
    {"name": "end_silents_topaz", "key": "end_silents_topaz", "overlay": "silents_topaz", "source": "end_topaz_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_topaz_ore"}},
    {"name": "end_turquoise", "key": "end_turquoise", "overlay": "turquoise", "source": "end_turquoise_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_turquoise_ore"}},
    {"name": "end_white_diamond", "key": "end_white_diamond", "overlay": "white_diamond", "source": "end_white_diamond_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_white_diamond_ore"}},
    {"name": "end_silents_aquamarine", "key": "end_silents_aquamarine", "overlay": "silents_aquamarine", "source": "end_aquamarine_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_aquamarine_ore"}},
    {"name": "end_garnet", "key": "end_garnet", "overlay": "garnet", "source": "end_garnet_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_garnet_ore"}},
    {"name": "end_opal", "key": "end_opal", "overlay": "opal", "source": "end_opal_ore", "base": "end_stone",
     "mod": "silentgems", "raw_drop": "silentgems:opal", "tiers": {"end": "end_opal_ore"}},
    {"name": "end_pearl", "key": "end_pearl", "overlay": "pearl", "source": "end_pearl_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_pearl_ore"}},
    {"name": "end_tanzanite", "key": "end_tanzanite", "overlay": "tanzanite", "source": "end_tanzanite_ore", "base": "end_stone",
     "mod": "silentgems", "tiers": {"end": "end_tanzanite_ore"}},
    {"name": "techreborn_peridot", "key": "techreborn_peridot", "overlay": "techreborn_peridot", "source": "peridot_ore", "base": "end_stone",
     "mod": "techreborn", "tiers": {"end": "peridot_ore"}},
    {"name": "sheldonite", "key": "sheldonite", "overlay": "sheldonite", "source": "sheldonite_ore", "base": "end_stone",
     "mod": "techreborn", "tiers": {"end": "sheldonite_ore"}},
    {"name": "sodalite", "key": "sodalite", "overlay": "sodalite", "source": "sodalite_ore", "base": "end_stone",
     "mod": "techreborn", "tiers": {"end": "sodalite_ore"}},
    {"name": "techreborn_tungsten", "key": "techreborn_tungsten", "overlay": "techreborn_tungsten", "source": "tungsten_ore", "base": "end_stone",
     "mod": "techreborn", "tiers": {"end": "tungsten_ore"}},
    {"name": "azure_silver", "key": "azure_silver", "overlay": "azure_silver", "source": "azure_silver_ore", "base": "end_stone",
     "mod": "silentgear", "tiers": {"end": "azure_silver_ore"}},
    {"name": "anglesite", "key": "anglesite", "overlay": "anglesite", "source": "anglesite_ore", "base": "end_stone",
     "mod": "bigreactors", "tiers": {"end": "anglesite_ore"}},
    {"name": "epicpaladins_jade", "key": "epicpaladins_jade", "overlay": "epicpaladins_jade", "source": "jade_ore", "base": "end_stone",
     "mod": "epicpaladins", "tiers": {"end": "jade_ore"}},
    {"name": "jade", "key": "jade", "overlay": "jade", "source": "jade_ore", "base": "end_stone",
     "mod": "mythicupgrades", "tiers": {"end": "jade_ore"}},
    {"name": "end_starrite", "key": "end_starrite", "overlay": "starrite", "source": "end_stone_starrite_ore", "base": "end_stone",
     "mod": "mythicmetals", "tiers": {"end": "end_stone_starrite_ore"}},
    {"name": "zenalite", "key": "zenalite", "overlay": "zenalite", "source": "zenalite_end_stone_ore", "base": "end_stone",
     "mod": "hazennstuff", "tiers": {"end": "zenalite_end_stone_ore"}},
    # --- Basic Nether Ores (mod id bno, MIT, cScotPlay): Nether ores in netherrack, 3.0 hardness and resistance (BNOBlocks); emerald and diamond 3 to 7 experience, lapis 2 to 5, coal 0 to 2, the rest none. The game's ores take our own overlays (owner). Fabric only at 1.21.1 (its NeoForge and Forge builds ask for 1.21 only); it ships its own basalt forms there, so no basalt variant ---
    {"name": "bno_coal", "key": "bno_coal", "overlay": "coal", "skip_hosts": ["basalt"], "source": "nether_coal_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_coal_ore"}},
    {"name": "bno_copper", "key": "bno_copper", "overlay": "copper", "skip_hosts": ["basalt"], "source": "nether_copper_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_copper_ore"}},
    {"name": "bno_diamond", "key": "bno_diamond", "overlay": "diamond", "skip_hosts": ["basalt"], "source": "nether_diamond_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_diamond_ore"}},
    {"name": "bno_emerald", "key": "bno_emerald", "overlay": "emerald", "skip_hosts": ["basalt"], "source": "nether_emerald_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_emerald_ore"}},
    {"name": "bno_iron", "key": "bno_iron", "overlay": "iron", "skip_hosts": ["basalt"], "source": "nether_iron_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_iron_ore"}},
    {"name": "bno_lapis", "key": "bno_lapis", "overlay": "lapis", "skip_hosts": ["basalt"], "source": "nether_lapis_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_lapis_ore"}},
    {"name": "bno_redstone", "key": "bno_redstone", "overlay": "redstone", "skip_hosts": ["basalt"], "source": "nether_redstone_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_redstone_ore"}},
    {"name": "bno_aluminum", "overlay": "bno_aluminum", "skip_hosts": ["basalt"], "source": "nether_aluminum_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_aluminum_ore"}},
    {"name": "bno_lead", "overlay": "bno_lead", "skip_hosts": ["basalt"], "source": "nether_lead_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_lead_ore"}},
    {"name": "bno_nickel", "overlay": "bno_nickel", "skip_hosts": ["basalt"], "source": "nether_nickel_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_nickel_ore"}},
    {"name": "bno_osmium", "overlay": "bno_osmium", "skip_hosts": ["basalt"], "source": "nether_osmium_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_osmium_ore"}},
    {"name": "bno_silver", "overlay": "bno_silver", "skip_hosts": ["basalt"], "source": "nether_silver_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_silver_ore"}},
    {"name": "bno_tin", "overlay": "bno_tin", "skip_hosts": ["basalt"], "source": "nether_tin_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_tin_ore"}},
    {"name": "bno_uranium", "overlay": "bno_uranium", "skip_hosts": ["basalt"], "source": "nether_uranium_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_uranium_ore"}},
    {"name": "bno_zinc", "overlay": "bno_zinc", "skip_hosts": ["basalt"], "source": "nether_zinc_ore", "base": "netherrack",
     "mod": "bno",
     "tiers": {"nether": "nether_zinc_ore"}},
    # --- Werewolves (mod id werewolves, LGPL-3.0): silver, strength 3.0/5.0, 4.5/3.0 in deepslate, no XP. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "werewolves_silver", "overlay": "werewolves_silver", "deepslate_overlay": "werewolves_silver_deepslate", "source": "silver_ore", "base": "stone",
     "mod": "werewolves",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # --- Elemental Craft (mod id elementalcraft, LGPL-2.1): inert crystal, a copy of iron ore's strength (3.0/3.0, 4.5/3.0 in deepslate), 0 to 3 XP. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "elementalcraft_inert_crystal", "overlay": "elementalcraft_inert_crystal", "deepslate_overlay": "elementalcraft_inert_crystal_deepslate", "source": "inert_crystal_ore", "base": "stone",
     "mod": "elementalcraft",
     "tiers": {"stone": "inert_crystal_ore", "deepslate": "deepslate_inert_crystal_ore"}},
    # --- Treasure2 (mod id treasure2, OSL-3.0): strength not read. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "treasure2_onyx", "overlay": "treasure2_onyx", "source": "onyx_ore", "base": "stone",
     "mod": "treasure2",
     "tiers": {"stone": "onyx_ore", "deepslate": "deepslate_onyx_ore"}},
    {"name": "treasure2_ruby", "overlay": "treasure2_ruby", "source": "ruby_ore", "base": "stone",
     "mod": "treasure2",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "treasure2_sapphire", "overlay": "treasure2_sapphire", "source": "sapphire_ore", "base": "stone",
     "mod": "treasure2",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    {"name": "treasure2_topaz", "overlay": "treasure2_topaz", "source": "topaz_ore", "base": "stone",
     "mod": "treasure2",
     "tiers": {"stone": "topaz_ore", "deepslate": "deepslate_topaz_ore"}},
    # --- Sulfur and Potassium (mod id sulfurpotassiummod, CC0): sulfur lives in deepslate and in netherrack, potassium in stone. Fabric at 1.21.1 ---
    {"name": "sulfurpotassiummod_potassium", "overlay": "sulfurpotassiummod_potassium", "source": "potassium_ore", "base": "stone",
     "mod": "sulfurpotassiummod",
     "tiers": {"stone": "potassium_ore"}},
    {"name": "sulfurpotassiummod_sulfur", "overlay": "sulfurpotassiummod_sulfur", "source": "sulfur_ore", "base": "deepslate",
     "mod": "sulfurpotassiummod",
     "tiers": {"deepslate": "sulfur_ore"}},
    {"name": "sulfurpotassiummod_nether_sulfur", "key": "sulfurpotassiummod_nether_sulfur", "overlay": "sulfurpotassiummod_sulfur", "source": "sulfur_nether_ore", "base": "netherrack",
     "mod": "sulfurpotassiummod",
     "tiers": {"nether": "sulfur_nether_ore"}},
    # --- Railcraft Reborn (mod id railcraft, its own licence: art may be used alongside it with attribution and a link): firestone and saltpeter are disks, so no variants. Forge at 1.20.1, NeoForge at 1.21.1 and 26.1 ---
    {"name": "railcraft_lead", "overlay": "railcraft_lead", "source": "lead_ore", "base": "stone",
     "mod": "railcraft",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "railcraft_nickel", "overlay": "railcraft_nickel", "source": "nickel_ore", "base": "stone",
     "mod": "railcraft",
     "tiers": {"stone": "nickel_ore", "deepslate": "deepslate_nickel_ore"}},
    {"name": "railcraft_silver", "overlay": "railcraft_silver", "source": "silver_ore", "base": "stone",
     "mod": "railcraft",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    {"name": "railcraft_sulfur", "overlay": "railcraft_sulfur", "source": "sulfur_ore", "base": "stone",
     "mod": "railcraft",
     "tiers": {"stone": "sulfur_ore", "deepslate": "deepslate_sulfur_ore"}},
    {"name": "railcraft_tin", "overlay": "railcraft_tin", "source": "tin_ore", "base": "stone",
     "mod": "railcraft",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    {"name": "railcraft_zinc", "overlay": "railcraft_zinc", "source": "zinc_ore", "base": "stone",
     "mod": "railcraft",
     "tiers": {"stone": "zinc_ore", "deepslate": "deepslate_zinc_ore"}},
    # --- Project Red Exploration (mod id projectred_exploration, MIT): strength 3.0/3.0, 4.5/3.0 in deepslate. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "projectred_exploration_electrotine", "overlay": "projectred_exploration_electrotine", "source": "electrotine_ore", "base": "stone",
     "mod": "projectred_exploration",
     "tiers": {"stone": "electrotine_ore", "deepslate": "deepslate_electrotine_ore"}},
    {"name": "projectred_exploration_peridot", "overlay": "projectred_exploration_peridot", "source": "peridot_ore", "base": "stone",
     "mod": "projectred_exploration",
     "tiers": {"stone": "peridot_ore", "deepslate": "deepslate_peridot_ore"}},
    {"name": "projectred_exploration_ruby", "overlay": "projectred_exploration_ruby", "source": "ruby_ore", "base": "stone",
     "mod": "projectred_exploration",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "projectred_exploration_sapphire", "overlay": "projectred_exploration_sapphire", "source": "sapphire_ore", "base": "stone",
     "mod": "projectred_exploration",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    {"name": "projectred_exploration_silver", "overlay": "projectred_exploration_silver", "source": "silver_ore", "base": "stone",
     "mod": "projectred_exploration",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    {"name": "projectred_exploration_tin", "overlay": "projectred_exploration_tin", "source": "tin_ore", "base": "stone",
     "mod": "projectred_exploration",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    # --- Create: Gunsmithing (mod id cgs, GPL-3.0): lead, and sulfur in netherrack at strength 0.4. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "cgs_lead", "overlay": "cgs_lead", "deepslate_overlay": "cgs_lead_deepslate", "source": "lead_ore", "base": "stone",
     "mod": "cgs",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "cgs_sulfur", "overlay": "cgs_sulfur", "source": "sulfur_ore", "base": "netherrack",
     "mod": "cgs",
     "tiers": {"nether": "sulfur_ore"}},
    # --- Bronze (mod id bronze, GPL-3.0): tin. Fabric at 1.20.1; Fabric and NeoForge at 1.21.1, 1.21.11 and 26.1 ---
    {"name": "bronze_tin", "overlay": "bronze_tin", "deepslate_overlay": "bronze_tin_deepslate", "source": "tin_ore_block", "base": "stone",
     "mod": "bronze",
     "tiers": {"stone": "tin_ore_block", "deepslate": "deepslate_tin_ore_block"}},
    # --- Oritech (mod id oritech, CC BY 4.0): nickel, platinum in deepslate and end stone; its uranium is a patch feature, so no variants. Fabric and NeoForge at 1.21.1, NeoForge at 26.1 ---
    {"name": "oritech_nickel", "overlay": "oritech_nickel", "source": "nickel_ore", "base": "stone",
     "mod": "oritech",
     "tiers": {"stone": "nickel_ore", "deepslate": "deepslate_nickel_ore"}},
    {"name": "oritech_platinum", "overlay": "oritech_platinum", "source": "deepslate_platinum_ore", "base": "deepslate",
     "mod": "oritech",
     "tiers": {"deepslate": "deepslate_platinum_ore"}},
    {"name": "oritech_end_platinum", "overlay": "oritech_end_platinum", "source": "endstone_platinum_ore", "base": "end_stone",
     "mod": "oritech",
     "tiers": {"end": "endstone_platinum_ore"}},
    # --- The Silver Age (mod id thesilverage, MIT): silver, a copy of gold ore, no XP; drawn apart in deepslate. Fabric and Forge at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    {"name": "thesilverage_silver", "overlay": "thesilverage_silver", "deepslate_overlay": "thesilverage_silver_deepslate", "source": "silver_ore", "base": "stone",
     "mod": "thesilverage",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # --- The Lead Age (mod id theleadage, MIT): lead, a copy of iron ore. Fabric and Forge at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    {"name": "theleadage_lead", "overlay": "theleadage_lead", "source": "lead_ore", "base": "stone",
     "mod": "theleadage",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    # --- Gems and Crystals (mod id gemsandcrystals, MIT): five gems, 3 to 7 XP. Forge at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    {"name": "gemsandcrystals_amethyst", "overlay": "gemsandcrystals_amethyst", "source": "amethyst_ore", "base": "stone",
     "mod": "gemsandcrystals",
     "tiers": {"stone": "amethyst_ore", "deepslate": "deepslate_amethyst_ore"}},
    {"name": "gemsandcrystals_quartz", "overlay": "gemsandcrystals_quartz", "source": "quartz_ore", "base": "stone",
     "mod": "gemsandcrystals",
     "tiers": {"stone": "quartz_ore", "deepslate": "deepslate_quartz_ore"}},
    {"name": "gemsandcrystals_ruby", "overlay": "gemsandcrystals_ruby", "source": "ruby_ore", "base": "stone",
     "mod": "gemsandcrystals",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "gemsandcrystals_sapphire", "overlay": "gemsandcrystals_sapphire", "source": "sapphire_ore", "base": "stone",
     "mod": "gemsandcrystals",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    {"name": "gemsandcrystals_topaz", "overlay": "gemsandcrystals_topaz", "source": "topaz_ore", "base": "stone",
     "mod": "gemsandcrystals",
     "tiers": {"stone": "topaz_ore", "deepslate": "deepslate_topaz_ore"}},
    # --- Clutter (mod id clutter, MIT): silver, 4 to 8 XP; its sulphur only replaces basalt and blackstone, and its onyx lines geodes: no variants. Fabric at 1.20.1 and 1.21.1 ---
    {"name": "clutter_silver", "overlay": "clutter_silver", "source": "silver_ore", "base": "stone",
     "mod": "clutter",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # --- SimpleOres (mod id simpleores; SimpleOres2 is LGPL-3.0, its Recontinued line CC0 with the same block ids, so shipped as LGPL-3.0, the stricter): onyx is a Nether ore, its basalt form its own. Forge (SimpleOres2) and Fabric at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    {"name": "simpleores_tin", "overlay": "simpleores_tin", "source": "tin_ore", "base": "stone",
     "mod": "simpleores",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    {"name": "simpleores_mythril", "overlay": "simpleores_mythril", "source": "mythril_ore", "base": "stone",
     "mod": "simpleores",
     "tiers": {"stone": "mythril_ore", "deepslate": "deepslate_mythril_ore"}},
    {"name": "simpleores_adamantium", "overlay": "simpleores_adamantium", "source": "adamantium_ore", "base": "stone",
     "mod": "simpleores",
     "tiers": {"stone": "adamantium_ore", "deepslate": "deepslate_adamantium_ore"}},
    {"name": "simpleores_onyx", "overlay": "simpleores_onyx", "skip_hosts": ["basalt"], "source": "onyx_ore", "base": "netherrack",
     "mod": "simpleores",
     "tiers": {"nether": "onyx_ore"}},
    # --- Sky's Overworld Netherite (mod id overworld_netherite_ore, CC BY-NC 3.0, its author's yes, 25 Nov 2026): ancient debris ore in stone and in deepslate and tuff, strength 5 (6 in deepslate). Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "overworld_netherite_ore_ancient_debris", "overlay": "overworld_netherite_ore_ancient_debris", "end_overlay": "overworld_netherite_ore_ancient_debris_top", "source": "ancient_debris_ore", "base": "stone",
     "mod": "overworld_netherite_ore",
     "tiers": {"stone": "ancient_debris_ore", "deepslate": "deepslate_ancient_debris_ore"}},
    # --- Buddycards (mod id buddycards, All Rights Reserved, used with permission, Dec 2026): luminis, a copy of gold ore with 2 to 5 XP, drawn apart in deepslate. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "buddycards_luminis", "overlay": "buddycards_luminis", "deepslate_overlay": "buddycards_luminis_deepslate", "source": "luminis_ore", "base": "stone",
     "mod": "buddycards",
     "tiers": {"stone": "luminis_ore", "deepslate": "deepslate_luminis_ore"}},
    # --- Butchery (mod id butchery, All Rights Reserved, used with permission, 20 Nov 2026): sulfur, from a feature of its own on the ore configuration. Forge at 1.20.1, NeoForge at 1.21.1 and 26.1 ---
    {"name": "butchery_sulfur", "overlay": "butchery_sulfur", "source": "sulfur_ore", "base": "stone",
     "mod": "butchery",
     "tiers": {"stone": "sulfur_ore", "deepslate": "deepslate_sulfur_ore"}},
    # --- Create Nuclear (mod id createnuclear, All Rights Reserved, used with permission, 19 Nov 2026): lead, nitrate, thorium and uranium. Fabric and Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "createnuclear_lead", "overlay": "createnuclear_lead", "source": "lead_ore", "base": "stone",
     "mod": "createnuclear",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "createnuclear_nitrate", "overlay": "createnuclear_nitrate", "source": "nitrate_ore", "base": "stone",
     "mod": "createnuclear",
     "tiers": {"stone": "nitrate_ore", "deepslate": "deepslate_nitrate_ore"}},
    {"name": "createnuclear_thorium", "overlay": "createnuclear_thorium", "source": "thorium_ore", "base": "stone",
     "mod": "createnuclear",
     "tiers": {"stone": "thorium_ore", "deepslate": "deepslate_thorium_ore"}},
    {"name": "createnuclear_uranium", "overlay": "createnuclear_uranium", "source": "uranium_ore", "base": "stone",
     "mod": "createnuclear",
     "tiers": {"stone": "uranium_ore", "deepslate": "deepslate_uranium_ore"}},
    # --- DarkBlades (mod id darkblades, All Rights Reserved, used with permission, 18 Nov 2026): one dark ore block for stone and deepslate, strength 10. Fabric and Forge at 1.20.1, Fabric and NeoForge at 1.21.1, NeoForge on 26.x ---
    {"name": "darkblades_dark", "overlay": "darkblades_dark", "source": "dark_ore", "base": "stone",
     "mod": "darkblades",
     "tiers": {"stone": "dark_ore", "deepslate": "dark_ore"}},
    # --- DivineRPG (mod id divinerpg, its licence waived in writing for the ore textures, 18 Nov 2026): the overworld's arlemite, realmite and rupee (drawn apart in deepslate; realmite has its own andesite form) and the Nether's torridite and bloodgem. Its dimensions' ores lie in their own stone: no variants. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "divinerpg_arlemite", "overlay": "divinerpg_arlemite", "deepslate_overlay": "divinerpg_arlemite_deepslate", "source": "arlemite_ore", "base": "stone",
     "mod": "divinerpg",
     "tiers": {"stone": "arlemite_ore", "deepslate": "arlemite_ore_deepslate"}},
    {"name": "divinerpg_realmite", "overlay": "divinerpg_realmite", "deepslate_overlay": "divinerpg_realmite_deepslate", "skip_hosts": ["andesite"], "source": "realmite_ore", "base": "stone",
     "mod": "divinerpg",
     "tiers": {"stone": "realmite_ore", "deepslate": "realmite_ore_deepslate"}},
    {"name": "divinerpg_rupee", "overlay": "divinerpg_rupee", "deepslate_overlay": "divinerpg_rupee_deepslate", "source": "rupee_ore", "base": "stone",
     "mod": "divinerpg",
     "tiers": {"stone": "rupee_ore", "deepslate": "rupee_ore_deepslate"}},
    {"name": "divinerpg_torridite", "overlay": "divinerpg_torridite", "source": "torridite_ore", "base": "netherrack",
     "mod": "divinerpg",
     "tiers": {"nether": "torridite_ore"}},
    {"name": "divinerpg_bloodgem", "overlay": "divinerpg_bloodgem", "source": "bloodgem_ore", "base": "netherrack",
     "mod": "divinerpg",
     "tiers": {"nether": "bloodgem_ore"}},
    # --- Samurai Dynasty (mod id samurai_dynasty, LGPL-3.0, its author's yes, 19 Nov 2026): jade, a copy of diamond ore with 3 to 7 XP, on every line; aquamarine, onyx, ruby and silver on its 1.20.1 line only. Forge at 1.20.1, NeoForge at 1.21.1 and 26.3 ---
    {"name": "samurai_dynasty_jade", "overlay": "samurai_dynasty_jade", "source": "jade_ore", "base": "stone",
     "mod": "samurai_dynasty",
     "tiers": {"stone": "jade_ore", "deepslate": "deepslate_jade_ore"}},
    # --- Armageddon (mod id armageddon_mod, AFL-3.0, its author's yes, 25 Nov 2026): voiderite in end stone. Its elvenite and blooderite match deepslate alone: no variants. Forge at 1.20.1, NeoForge at 1.21.1 ---
    {"name": "armageddon_voiderite", "overlay": "armageddon_voiderite", "source": "voiderite_ore", "base": "end_stone",
     "mod": "armageddon_mod",
     "tiers": {"end": "voiderite_ore"}},
    # --- Just Enough Guns (mod id jeg, GPL-3.0): brimstone in stone and deepslate alike, its basalt and blackstone forms are its own. Forge at 1.20.1, NeoForge at 1.21.1 and 26.3 ---
    {"name": "jeg_brimstone", "overlay": "jeg_brimstone", "skip_hosts": ["basalt", "blackstone"], "source": "brimstone_ore", "base": "stone",
     "mod": "jeg",
     "tiers": {"stone": "brimstone_ore"}},
    {"name": "jeg_scrap", "overlay": "jeg_scrap", "deepslate_overlay": "jeg_scrap_deepslate", "source": "scrap_ore", "base": "stone",
     "mod": "jeg",
     "tiers": {"stone": "scrap_ore", "deepslate": "deepslate_scrap_ore"}},
    # --- Valoria (mod id valoria, assets CC BY-NC 4.0, its author's yes, 18 Nov 2026): amber, cobalt, ruby and sapphire in stone and deepslate, 0 to 2 XP. Its realm's ores lie in its own stone: no variants. Forge at 1.20.1 ---
    {"name": "valoria_amber", "overlay": "valoria_amber", "alt_overlays": ["valoria_amber_alt1"], "source": "amber_ore", "base": "stone",
     "mod": "valoria",
     "tiers": {"stone": "amber_ore", "deepslate": "deepslate_amber_ore"}},
    {"name": "valoria_cobalt", "overlay": "valoria_cobalt", "source": "cobalt_ore", "base": "stone",
     "mod": "valoria",
     "tiers": {"stone": "cobalt_ore", "deepslate": "deepslate_cobalt_ore"}},
    {"name": "valoria_ruby", "overlay": "valoria_ruby", "source": "ruby_ore", "base": "stone",
     "mod": "valoria",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "valoria_sapphire", "overlay": "valoria_sapphire", "source": "sapphire_ore", "base": "stone",
     "mod": "valoria",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    # --- Basic End Ores (mod id beo, MIT, cScotPlay): End ores only, all 3.0 hardness and 9.0 resistance (BEOBlocks); emerald and diamond 3 to 7 experience, lapis 2 to 5, coal 0 to 2, the rest none; its End gold has no loot table at 1.20.1, so no variant. Its 1.21 build asks for 1.21 exactly, so not on the 1.21.1 band. The game's ores take our own overlays (owner) ---
    {"name": "beo_coal", "key": "beo_coal", "overlay": "coal", "source": "end_coal_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_coal_ore"}},
    {"name": "beo_copper", "key": "beo_copper", "overlay": "copper", "source": "end_copper_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_copper_ore"}},
    {"name": "beo_diamond", "key": "beo_diamond", "overlay": "diamond", "source": "end_diamond_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_diamond_ore"}},
    {"name": "beo_emerald", "key": "beo_emerald", "overlay": "emerald", "source": "end_emerald_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_emerald_ore"}},
    {"name": "beo_iron", "key": "beo_iron", "overlay": "iron", "source": "end_iron_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_iron_ore"}},
    {"name": "beo_lapis", "key": "beo_lapis", "overlay": "lapis", "source": "end_lapis_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_lapis_ore"}},
    {"name": "beo_redstone", "key": "beo_redstone", "overlay": "redstone", "source": "end_redstone_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_redstone_ore"}},
    {"name": "beo_aluminum", "overlay": "beo_aluminum", "source": "end_aluminum_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_aluminum_ore"}},
    {"name": "beo_lead", "overlay": "beo_lead", "source": "end_lead_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_lead_ore"}},
    {"name": "beo_nickel", "overlay": "beo_nickel", "source": "end_nickel_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_nickel_ore"}},
    {"name": "beo_osmium", "overlay": "beo_osmium", "source": "end_osmium_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_osmium_ore"}},
    {"name": "beo_silver", "overlay": "beo_silver", "source": "end_silver_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_silver_ore"}},
    {"name": "beo_tin", "overlay": "beo_tin", "source": "end_tin_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_tin_ore"}},
    {"name": "beo_uranium", "overlay": "beo_uranium", "source": "end_uranium_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_uranium_ore"}},
    {"name": "beo_zinc", "overlay": "beo_zinc", "source": "end_zinc_ore", "base": "end_stone",
     "mod": "beo",
     "tiers": {"end": "end_zinc_ore"}},
    # --- HBM's Nuclear Tech: Continuum (mod id hbm, GPL-3.0): asked for in issue 10; the game's rock and the largest mods' stones only. Uranium leaks radon and asbestos its dust, clusters and two Nether ores pay their drops from code ---
    {"name": "hbm_uranium", "overlay": "hbm_uranium", "source": "ore_uranium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_uranium", "deepslate": "ore_uranium_deepslate"}},
    {"name": "hbm_thorium", "overlay": "hbm_thorium", "source": "ore_thorium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_thorium", "deepslate": "ore_thorium_deepslate"}},
    {"name": "hbm_titanium", "overlay": "hbm_titanium", "source": "ore_titanium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_titanium", "deepslate": "ore_titanium_deepslate"}},
    {"name": "hbm_sulfur", "overlay": "hbm_sulfur", "source": "ore_sulfur", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_sulfur", "deepslate": "ore_sulfur_deepslate"}},
    {"name": "hbm_aluminium", "overlay": "hbm_aluminium", "source": "ore_aluminium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_aluminium", "deepslate": "ore_aluminium_deepslate"}},
    {"name": "hbm_fluorite", "overlay": "hbm_fluorite", "source": "ore_fluorite", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_fluorite", "deepslate": "ore_fluorite_deepslate"}},
    {"name": "hbm_niter", "overlay": "hbm_niter", "source": "ore_niter", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_niter", "deepslate": "ore_niter_deepslate"}},
    {"name": "hbm_tungsten", "overlay": "hbm_tungsten", "source": "ore_tungsten", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_tungsten", "deepslate": "ore_tungsten_deepslate"}},
    {"name": "hbm_lead", "overlay": "hbm_lead", "source": "ore_lead", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_lead", "deepslate": "ore_lead_deepslate"}},
    {"name": "hbm_beryllium", "overlay": "hbm_beryllium", "source": "ore_beryllium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_beryllium", "deepslate": "ore_beryllium_deepslate"}},
    {"name": "hbm_rare_earth", "overlay": "hbm_rare_earth", "source": "ore_rare", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_rare", "deepslate": "ore_rare_deepslate"}},
    {"name": "hbm_lignite", "overlay": "hbm_lignite", "source": "ore_lignite", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_lignite", "deepslate": "ore_lignite_deepslate"}},
    {"name": "hbm_asbestos", "overlay": "hbm_asbestos", "source": "ore_asbestos", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_asbestos", "deepslate": "ore_asbestos_deepslate"}},
    {"name": "hbm_cinnabar", "overlay": "hbm_cinnabar", "source": "ore_cinnabar", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_cinnabar", "deepslate": "ore_cinnabar_deepslate"}},
    {"name": "hbm_cobalt", "overlay": "hbm_cobalt", "source": "ore_cobalt", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "ore_cobalt", "deepslate": "ore_cobalt_deepslate"}},
    {"name": "hbm_iron_cluster", "overlay": "hbm_iron_cluster", "own_loot": "none", "source": "cluster_iron", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "cluster_iron", "deepslate": "cluster_iron"}},
    {"name": "hbm_titanium_cluster", "overlay": "hbm_titanium_cluster", "own_loot": "none", "source": "cluster_titanium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "cluster_titanium", "deepslate": "cluster_titanium"}},
    {"name": "hbm_aluminium_cluster", "overlay": "hbm_aluminium_cluster", "own_loot": "none", "source": "cluster_aluminium", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "cluster_aluminium", "deepslate": "cluster_aluminium"}},
    {"name": "hbm_copper_cluster", "overlay": "hbm_copper_cluster", "own_loot": "none", "source": "cluster_copper", "base": "stone",
     "mod": "hbm",
     "tiers": {"stone": "cluster_copper", "deepslate": "cluster_copper"}},
    {"name": "hbm_nether_uranium", "overlay": "hbm_nether_uranium", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_uranium", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_uranium"}},
    {"name": "hbm_nether_tungsten", "overlay": "hbm_nether_tungsten", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_tungsten", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_tungsten"}},
    {"name": "hbm_nether_sulfur", "overlay": "hbm_nether_sulfur", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_sulfur", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_sulfur"}},
    {"name": "hbm_nether_phosphorus", "overlay": "hbm_nether_phosphorus", "own_loot": "none", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_fire", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_fire"}},
    {"name": "hbm_nether_coal", "overlay": "hbm_nether_coal", "own_loot": "none", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_coal", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_coal"}},
    {"name": "hbm_nether_cobalt", "overlay": "hbm_nether_cobalt", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_cobalt", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_cobalt"}},
    {"name": "hbm_nether_plutonium", "overlay": "hbm_nether_plutonium", "skip_hosts": ["basalt", "blackstone"], "source": "ore_nether_plutonium", "base": "netherrack",
     "mod": "hbm",
     "tiers": {"nether": "ore_nether_plutonium"}},
    # --- Iron's Spells 'n Spellbooks (mod id irons_spellbooks, All Rights Reserved, used with permission): mithril, rare, below y -38, strength 20, 1200 ---
    {"name": "irons_spellbooks_mithril", "overlay": "irons_spellbooks_mithril", "source": "mithril_ore", "base": "stone",
     "mod": "irons_spellbooks",
     "tiers": {"stone": "mithril_ore", "deepslate": "deepslate_mithril_ore"}},
    # --- Stargate Journey (mod id sgjourney, CC BY-NC-SA 4.0, used with permission): naquadah, in the Nether too, and trinium ---
    {"name": "sgjourney_naquadah", "overlay": "sgjourney_naquadah", "source": "naquadah_ore", "base": "stone",
     "mod": "sgjourney",
     "tiers": {"stone": "naquadah_ore", "deepslate": "deepslate_naquadah_ore"}},
    {"name": "sgjourney_nether_naquadah", "key": "sgjourney_nether_naquadah", "overlay": "sgjourney_naquadah", "source": "nether_naquadah_ore", "base": "netherrack",
     "mod": "sgjourney",
     "tiers": {"nether": "nether_naquadah_ore"}},
    {"name": "sgjourney_trinium", "overlay": "sgjourney_trinium", "source": "trinium_ore", "base": "stone",
     "mod": "sgjourney",
     "tiers": {"stone": "trinium_ore", "deepslate": "deepslate_trinium_ore"}},
    # --- Allomancy (mod id allomancy, GPL-3.0): seven metals ---
    {"name": "allomancy_aluminum", "overlay": "allomancy_aluminum", "source": "aluminum_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "aluminum_ore", "deepslate": "deepslate_aluminum_ore"}},
    {"name": "allomancy_cadmium", "overlay": "allomancy_cadmium", "source": "cadmium_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "cadmium_ore", "deepslate": "deepslate_cadmium_ore"}},
    {"name": "allomancy_chromium", "overlay": "allomancy_chromium", "source": "chromium_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "chromium_ore", "deepslate": "deepslate_chromium_ore"}},
    {"name": "allomancy_lead", "overlay": "allomancy_lead", "source": "lead_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "lead_ore", "deepslate": "deepslate_lead_ore"}},
    {"name": "allomancy_silver", "overlay": "allomancy_silver", "source": "silver_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    {"name": "allomancy_tin", "overlay": "allomancy_tin", "source": "tin_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    {"name": "allomancy_zinc", "overlay": "allomancy_zinc", "source": "zinc_ore", "base": "stone",
     "mod": "allomancy",
     "tiers": {"stone": "zinc_ore", "deepslate": "deepslate_zinc_ore"}},
    # --- Growthcraft Community Edition (mod id growthcraft, MPL-2.0, art CC BY-SA 4.0): salt in stone, deepslate, netherrack and end stone ---
    {"name": "growthcraft_salt", "overlay": "growthcraft_salt", "source": "salt_ore", "base": "stone",
     "mod": "growthcraft",
     "tiers": {"stone": "salt_ore", "deepslate": "salt_ore_deepslate"}},
    {"name": "growthcraft_nether_salt", "key": "growthcraft_nether_salt", "overlay": "growthcraft_salt", "source": "salt_ore_nether", "base": "netherrack",
     "mod": "growthcraft",
     "tiers": {"nether": "salt_ore_nether"}},
    {"name": "growthcraft_end_salt", "key": "growthcraft_end_salt", "overlay": "growthcraft_salt", "source": "salt_ore_end", "base": "end_stone",
     "mod": "growthcraft",
     "tiers": {"end": "salt_ore_end"}},
    # --- Primal Magick (mod id primalmagick, MIT): rock salt and quartz, one block each for stone and deepslate ---
    {"name": "primalmagick_rock_salt", "overlay": "primalmagick_rock_salt", "source": "rock_salt_ore", "base": "stone",
     "mod": "primalmagick",
     "tiers": {"stone": "rock_salt_ore", "deepslate": "rock_salt_ore"}},
    {"name": "primalmagick_quartz", "overlay": "primalmagick_quartz", "source": "quartz_ore", "base": "stone",
     "mod": "primalmagick",
     "tiers": {"stone": "quartz_ore", "deepslate": "quartz_ore"}},
    # --- Marium's Soulslike Weaponry (mod id soulsweapons, CC0-1.0): moonstone and verglas ---
    {"name": "soulsweapons_moonstone", "overlay": "soulsweapons_moonstone", "source": "moonstone_ore", "base": "stone",
     "mod": "soulsweapons",
     "tiers": {"stone": "moonstone_ore", "deepslate": "moonstone_ore_deepslate"}},
    {"name": "soulsweapons_verglas", "overlay": "soulsweapons_verglas", "source": "verglas_ore", "base": "stone",
     "mod": "soulsweapons",
     "tiers": {"stone": "verglas_ore", "deepslate": "verglas_ore_deepslate"}},
    # --- Witcher (RPG Series Plus) (mod id witcher_rpg, All Rights Reserved, used with permission): dark iron, in the Nether too, silver and meteorite ---
    {"name": "witcher_rpg_dark_iron", "overlay": "witcher_rpg_dark_iron", "source": "dark_iron_ore", "base": "stone",
     "mod": "witcher_rpg",
     "tiers": {"stone": "dark_iron_ore", "deepslate": "deepslate_dark_iron_ore"}},
    {"name": "witcher_rpg_nether_dark_iron", "overlay": "witcher_rpg_nether_dark_iron", "source": "nether_dark_iron_ore", "base": "netherrack",
     "mod": "witcher_rpg",
     "tiers": {"nether": "nether_dark_iron_ore"}},
    {"name": "witcher_rpg_silver", "overlay": "witcher_rpg_silver", "deepslate_overlay": "witcher_rpg_silver_deepslate", "source": "silver_ore", "base": "stone",
     "mod": "witcher_rpg",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    # --- Mana and Artifice (mod id mna, All Rights Reserved, used with permission): vinteum, one block for stone and deepslate, 3.5 ---
    {"name": "mna_vinteum", "overlay": "mna_vinteum", "source": "vinteum_ore", "base": "stone",
     "mod": "mna",
     "tiers": {"stone": "vinteum_ore", "deepslate": "vinteum_ore"}},
    # --- Deep Resonance (mod id deepresonance, MIT): resonating ore in stone, deepslate and netherrack ---
    {"name": "deepresonance_resonating", "overlay": "deepresonance_resonating", "source": "resonating_ore_stone", "base": "stone",
     "mod": "deepresonance",
     "tiers": {"stone": "resonating_ore_stone", "deepslate": "resonating_ore_deepslate"}},
    {"name": "deepresonance_nether_resonating", "overlay": "deepresonance_nether_resonating", "source": "resonating_ore_nether", "base": "netherrack",
     "mod": "deepresonance",
     "tiers": {"nether": "resonating_ore_nether"}},
    # --- Feywild (mod id feywild, MIT): fey gem, strength 4, 10 in both ---
    {"name": "feywild_fey_gem", "overlay": "feywild_fey_gem", "source": "fey_gem_ore", "base": "stone",
     "mod": "feywild",
     "tiers": {"stone": "fey_gem_ore", "deepslate": "fey_gem_ore_deep_slate"}},
    # --- Forestry: Community Edition (mod id forestry, LGPL-3.0): apatite and tin ---
    {"name": "forestry_apatite", "overlay": "forestry_apatite", "source": "apatite_ore", "base": "stone",
     "mod": "forestry",
     "tiers": {"stone": "apatite_ore", "deepslate": "deepslate_apatite_ore"}},
    {"name": "forestry_tin", "overlay": "forestry_tin", "source": "tin_ore", "base": "stone",
     "mod": "forestry",
     "tiers": {"stone": "tin_ore", "deepslate": "deepslate_tin_ore"}},
    # --- Evolved Mekanism (mod id evolvedmekanism, MIT): Mekanism's metals in netherrack; its noctis rozuli hides as lapis ore and has no variants ---
    {"name": "evolvedmekanism_nether_fluorite", "overlay": "evolvedmekanism_nether_fluorite", "source": "netherrack_fluorite_ore", "base": "netherrack",
     "mod": "evolvedmekanism",
     "tiers": {"nether": "netherrack_fluorite_ore"}},
    {"name": "evolvedmekanism_nether_lead", "overlay": "evolvedmekanism_nether_lead", "source": "netherrack_lead_ore", "base": "netherrack",
     "mod": "evolvedmekanism",
     "tiers": {"nether": "netherrack_lead_ore"}},
    {"name": "evolvedmekanism_nether_osmium", "overlay": "evolvedmekanism_nether_osmium", "source": "netherrack_osmium_ore", "base": "netherrack",
     "mod": "evolvedmekanism",
     "tiers": {"nether": "netherrack_osmium_ore"}},
    {"name": "evolvedmekanism_nether_tin", "overlay": "evolvedmekanism_nether_tin", "source": "netherrack_tin_ore", "base": "netherrack",
     "mod": "evolvedmekanism",
     "tiers": {"nether": "netherrack_tin_ore"}},
    {"name": "evolvedmekanism_nether_uranium", "overlay": "evolvedmekanism_nether_uranium", "source": "netherrack_uranium_ore", "base": "netherrack",
     "mod": "evolvedmekanism",
     "tiers": {"nether": "netherrack_uranium_ore"}},
    # --- NuclearCraft: Neoteric (mod id nuclearcraft, MIT): eleven metals and minerals ---
    {"name": "nuclearcraft_uranium", "overlay": "nuclearcraft_uranium", "deepslate_overlay": "nuclearcraft_uranium_deepslate", "source": "uranium_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "uranium_ore", "deepslate": "uranium_deepslate_ore"}},
    {"name": "nuclearcraft_thorium", "overlay": "nuclearcraft_thorium", "source": "thorium_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "thorium_ore", "deepslate": "thorium_deepslate_ore"}},
    {"name": "nuclearcraft_boron", "overlay": "nuclearcraft_boron", "source": "boron_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "boron_ore", "deepslate": "boron_deepslate_ore"}},
    {"name": "nuclearcraft_silver", "overlay": "nuclearcraft_silver", "source": "silver_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "silver_ore", "deepslate": "silver_deepslate_ore"}},
    {"name": "nuclearcraft_cobalt", "overlay": "nuclearcraft_cobalt", "source": "cobalt_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "cobalt_ore", "deepslate": "cobalt_deepslate_ore"}},
    {"name": "nuclearcraft_magnesium", "overlay": "nuclearcraft_magnesium", "source": "magnesium_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "magnesium_ore", "deepslate": "magnesium_deepslate_ore"}},
    {"name": "nuclearcraft_lead", "overlay": "nuclearcraft_lead", "source": "lead_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "lead_ore"}},
    {"name": "nuclearcraft_tin", "overlay": "nuclearcraft_tin", "source": "tin_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "tin_ore"}},
    {"name": "nuclearcraft_zinc", "overlay": "nuclearcraft_zinc", "source": "zinc_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "zinc_ore"}},
    {"name": "nuclearcraft_lithium", "overlay": "nuclearcraft_lithium", "source": "lithium_ore", "base": "stone",
     "mod": "nuclearcraft",
     "tiers": {"stone": "lithium_ore"}},
    {"name": "nuclearcraft_platinum", "overlay": "nuclearcraft_platinum", "source": "platinum_deepslate_ore", "base": "deepslate",
     "mod": "nuclearcraft",
     "tiers": {"deepslate": "platinum_deepslate_ore"}},
    # --- Pixelmon (mod id pixelmon, All Rights Reserved, used with permission): metals, gems and, from 1.21.1, evolution stones in stone and deepslate ---
    {"name": "pixelmon_bauxite", "overlay": "pixelmon_bauxite", "deepslate_overlay": "pixelmon_bauxite_deepslate", "source": "bauxite_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "bauxite_ore", "deepslate": "deepslate_bauxite_ore"}},
    {"name": "pixelmon_platinum", "overlay": "pixelmon_platinum", "deepslate_overlay": "pixelmon_platinum_deepslate", "source": "platinum_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "platinum_ore", "deepslate": "deepslate_platinum_ore"}},
    {"name": "pixelmon_ruby", "overlay": "pixelmon_ruby", "deepslate_overlay": "pixelmon_ruby_deepslate", "source": "ruby_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "ruby_ore", "deepslate": "deepslate_ruby_ore"}},
    {"name": "pixelmon_sapphire", "overlay": "pixelmon_sapphire", "deepslate_overlay": "pixelmon_sapphire_deepslate", "source": "sapphire_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "sapphire_ore", "deepslate": "deepslate_sapphire_ore"}},
    {"name": "pixelmon_silver", "overlay": "pixelmon_silver", "deepslate_overlay": "pixelmon_silver_deepslate", "source": "silver_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "silver_ore", "deepslate": "deepslate_silver_ore"}},
    {"name": "pixelmon_dawn_stone", "overlay": "pixelmon_dawn_stone", "deepslate_overlay": "pixelmon_dawn_stone_deepslate", "source": "dawn_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "dawn_stone_ore", "deepslate": "deepslate_dawn_stone_ore"}},
    {"name": "pixelmon_dusk_stone", "overlay": "pixelmon_dusk_stone", "deepslate_overlay": "pixelmon_dusk_stone_deepslate", "source": "dusk_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "dusk_stone_ore", "deepslate": "deepslate_dusk_stone_ore"}},
    {"name": "pixelmon_fire_stone", "overlay": "pixelmon_fire_stone", "deepslate_overlay": "pixelmon_fire_stone_deepslate", "source": "fire_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "fire_stone_ore", "deepslate": "deepslate_fire_stone_ore"}},
    {"name": "pixelmon_leaf_stone", "overlay": "pixelmon_leaf_stone", "deepslate_overlay": "pixelmon_leaf_stone_deepslate", "source": "leaf_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "leaf_stone_ore", "deepslate": "deepslate_leaf_stone_ore"}},
    {"name": "pixelmon_moon_stone", "overlay": "pixelmon_moon_stone", "deepslate_overlay": "pixelmon_moon_stone_deepslate", "source": "moon_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "moon_stone_ore", "deepslate": "deepslate_moon_stone_ore"}},
    {"name": "pixelmon_shiny_stone", "overlay": "pixelmon_shiny_stone", "deepslate_overlay": "pixelmon_shiny_stone_deepslate", "source": "shiny_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "shiny_stone_ore", "deepslate": "deepslate_shiny_stone_ore"}},
    {"name": "pixelmon_thunder_stone", "overlay": "pixelmon_thunder_stone", "deepslate_overlay": "pixelmon_thunder_stone_deepslate", "source": "thunder_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "thunder_stone_ore", "deepslate": "deepslate_thunder_stone_ore"}},
    {"name": "pixelmon_water_stone", "overlay": "pixelmon_water_stone", "deepslate_overlay": "pixelmon_water_stone_deepslate", "source": "water_stone_ore", "base": "stone",
     "mod": "pixelmon",
     "tiers": {"stone": "water_stone_ore", "deepslate": "deepslate_water_stone_ore"}},
    # --- Potassium 'n' Sulfur's Gunpowder (mod id psg, All Rights Reserved, used with permission): potassium, and sulphur, in the Nether too ---
    {"name": "psg_potassium", "overlay": "psg_potassium", "source": "potassium_ore", "base": "stone",
     "mod": "psg",
     "tiers": {"stone": "potassium_ore"}},
    {"name": "psg_sulphur", "overlay": "psg_sulphur", "source": "sulphur_ore", "base": "stone",
     "mod": "psg",
     "tiers": {"stone": "sulphur_ore", "deepslate": "deepslate_sulphur_ore"}},
    {"name": "psg_nether_sulphur", "overlay": "psg_nether_sulphur", "source": "nether_sulphur_ore", "base": "netherrack",
     "mod": "psg",
     "tiers": {"nether": "nether_sulphur_ore"}},
    # --- Crystals Overhauled (mod id crystals_overhauled, All Rights Reserved, used with permission): nine gems: four in stone, three in deepslate, one each in the Nether and the End ---
    {"name": "crystals_overhauled_azurite", "overlay": "crystals_overhauled_azurite", "source": "azurite_ore", "base": "netherrack",
     "mod": "crystals_overhauled",
     "tiers": {"nether": "azurite_ore"}},
    {"name": "crystals_overhauled_celestite", "overlay": "crystals_overhauled_celestite", "source": "celestite_ore", "base": "stone",
     "mod": "crystals_overhauled",
     "tiers": {"stone": "celestite_ore"}},
    {"name": "crystals_overhauled_citrine", "overlay": "crystals_overhauled_citrine", "source": "citrine_ore", "base": "stone",
     "mod": "crystals_overhauled",
     "tiers": {"stone": "citrine_ore"}},
    {"name": "crystals_overhauled_heliodor", "overlay": "crystals_overhauled_heliodor", "source": "heliodor_ore", "base": "stone",
     "mod": "crystals_overhauled",
     "tiers": {"stone": "heliodor_ore"}},
    {"name": "crystals_overhauled_malachite", "overlay": "crystals_overhauled_malachite", "source": "malachite_ore", "base": "stone",
     "mod": "crystals_overhauled",
     "tiers": {"stone": "malachite_ore"}},
    {"name": "crystals_overhauled_onyx", "overlay": "crystals_overhauled_onyx", "source": "onyx_ore", "base": "end_stone",
     "mod": "crystals_overhauled",
     "tiers": {"end": "onyx_ore"}},
    {"name": "crystals_overhauled_peridotite", "overlay": "crystals_overhauled_peridotite", "source": "peridotite_ore", "base": "deepslate",
     "mod": "crystals_overhauled",
     "tiers": {"deepslate": "peridotite_ore"}},
    {"name": "crystals_overhauled_rhodochrosite", "overlay": "crystals_overhauled_rhodochrosite", "source": "rhodochrosite_ore", "base": "deepslate",
     "mod": "crystals_overhauled",
     "tiers": {"deepslate": "rhodochrosite_ore"}},
    {"name": "crystals_overhauled_sapphire", "overlay": "crystals_overhauled_sapphire", "source": "saphire_ore", "base": "deepslate",
     "mod": "crystals_overhauled",
     "tiers": {"deepslate": "saphire_ore"}},
    # --- Advent of Ascension (mod id aoa3, All Rights Reserved, used with permission): its Overworld and Nether ores; those of its own dimensions stay in their own stones ---
    {"name": "aoa3_limonite", "overlay": "aoa3_limonite", "source": "limonite_ore", "base": "stone",
     "mod": "aoa3",
     "tiers": {"stone": "limonite_ore", "deepslate": "deepslate_limonite_ore"}},
    {"name": "aoa3_jade", "overlay": "aoa3_jade", "source": "jade_ore", "base": "stone",
     "mod": "aoa3",
     "tiers": {"stone": "jade_ore", "deepslate": "deepslate_jade_ore"}},
    {"name": "aoa3_runium", "overlay": "aoa3_runium", "source": "runium_ore", "base": "stone",
     "mod": "aoa3",
     "tiers": {"stone": "runium_ore", "deepslate": "deepslate_runium_ore"}},
    {"name": "aoa3_bone_fragments", "overlay": "aoa3_bone_fragments", "source": "bone_fragments_ore", "base": "stone",
     "mod": "aoa3",
     "tiers": {"stone": "bone_fragments_ore", "deepslate": "deepslate_bone_fragments_ore"}},
    {"name": "aoa3_nether_runium", "key": "aoa3_nether_runium", "overlay": "aoa3_runium", "source": "nether_runium_ore", "base": "netherrack",
     "mod": "aoa3",
     "tiers": {"nether": "nether_runium_ore"}},
    {"name": "aoa3_emberstone", "overlay": "aoa3_emberstone", "source": "emberstone_ore", "base": "netherrack",
     "mod": "aoa3",
     "tiers": {"nether": "emberstone_ore"}},
    # --- Legendary Monsters (mod id legendary_monsters, All Rights Reserved, used with permission): enderitium in end stone ---
    {"name": "legendary_monsters_enderitium", "overlay": "legendary_monsters_enderitium", "source": "enderitium_ore", "base": "end_stone",
     "mod": "legendary_monsters",
     "tiers": {"end": "enderitium_ore"}},
    # --- Geolosys (mod id geolosys, GPL-3.0): twenty-one minerals in stone and deepslate, gold and ancient debris in the Nether ---
    {"name": "geolosys_anthracite_coal", "overlay": "geolosys_anthracite_coal", "source": "anthracite_coal_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "anthracite_coal_ore", "deepslate": "deepslate_anthracite_coal_ore"}},
    {"name": "geolosys_autunite", "overlay": "geolosys_autunite", "source": "autunite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "autunite_ore", "deepslate": "deepslate_autunite_ore"}},
    {"name": "geolosys_azurite", "overlay": "geolosys_azurite", "source": "azurite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "azurite_ore", "deepslate": "deepslate_azurite_ore"}},
    {"name": "geolosys_bauxite", "overlay": "geolosys_bauxite", "source": "bauxite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "bauxite_ore", "deepslate": "deepslate_bauxite_ore"}},
    {"name": "geolosys_bituminous_coal", "overlay": "geolosys_bituminous_coal", "source": "bituminous_coal_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "bituminous_coal_ore", "deepslate": "deepslate_bituminous_coal_ore"}},
    {"name": "geolosys_cassiterite", "overlay": "geolosys_cassiterite", "source": "cassiterite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "cassiterite_ore", "deepslate": "deepslate_cassiterite_ore"}},
    {"name": "geolosys_cinnabar", "overlay": "geolosys_cinnabar", "source": "cinnabar_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "cinnabar_ore", "deepslate": "deepslate_cinnabar_ore"}},
    {"name": "geolosys_coal", "overlay": "geolosys_coal", "source": "coal_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "coal_ore", "deepslate": "deepslate_coal_ore"}},
    {"name": "geolosys_galena", "overlay": "geolosys_galena", "source": "galena_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "galena_ore", "deepslate": "deepslate_galena_ore"}},
    {"name": "geolosys_hematite", "overlay": "geolosys_hematite", "source": "hematite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "hematite_ore", "deepslate": "deepslate_hematite_ore"}},
    {"name": "geolosys_kimberlite", "overlay": "geolosys_kimberlite", "source": "kimberlite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "kimberlite_ore", "deepslate": "deepslate_kimberlite_ore"}},
    {"name": "geolosys_lapis", "overlay": "geolosys_lapis", "source": "lapis_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "lapis_ore", "deepslate": "deepslate_lapis_ore"}},
    {"name": "geolosys_lignite", "overlay": "geolosys_lignite", "source": "lignite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "lignite_ore", "deepslate": "deepslate_lignite_ore"}},
    {"name": "geolosys_malachite", "overlay": "geolosys_malachite", "source": "malachite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "malachite_ore", "deepslate": "deepslate_malachite_ore"}},
    {"name": "geolosys_quartz", "overlay": "geolosys_quartz", "source": "quartz_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "quartz_ore", "deepslate": "deepslate_quartz_ore"}},
    {"name": "geolosys_sphalerite", "overlay": "geolosys_sphalerite", "source": "sphalerite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "sphalerite_ore", "deepslate": "deepslate_sphalerite_ore"}},
    {"name": "geolosys_teallite", "overlay": "geolosys_teallite", "source": "teallite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "teallite_ore", "deepslate": "deepslate_teallite_ore"}},
    {"name": "geolosys_beryl", "overlay": "geolosys_beryl", "source": "beryl_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "beryl_ore", "deepslate": "deepslate_beryl_ore"}},
    {"name": "geolosys_gold", "overlay": "geolosys_gold", "deepslate_overlay": "geolosys_gold_deepslate", "source": "gold_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "gold_ore", "deepslate": "deepslate_gold_ore"}},
    {"name": "geolosys_limonite", "overlay": "geolosys_limonite", "source": "limonite_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "limonite_ore", "deepslate": "deepslate_limonite_ore"}},
    {"name": "geolosys_platinum", "overlay": "geolosys_platinum", "source": "platinum_ore", "base": "stone",
     "mod": "geolosys",
     "tiers": {"stone": "platinum_ore", "deepslate": "deepslate_platinum_ore"}},
    {"name": "geolosys_nether_gold", "overlay": "geolosys_nether_gold", "source": "nether_gold_ore", "base": "netherrack",
     "mod": "geolosys",
     "tiers": {"nether": "nether_gold_ore"}},
    {"name": "geolosys_ancient_debris", "overlay": "geolosys_ancient_debris", "source": "ancient_debris_ore", "base": "netherrack",
     "mod": "geolosys",
     "tiers": {"nether": "ancient_debris_ore"}},
]
# Only the ores whose art is finished (shared/tools/approved.py).
ORE_DEFS = approved.shipping(ORE_DEFS)

# Cobblemon's per-host overlays, precomposited from the solved edge ring (the pack's
# solve_cobblemon_translucency.py). Basalt and blackstone draw a different texture on their end faces,
# and the ring blends into whatever is behind it, so those two take a (side, end) pair.
for _ore in ORE_DEFS:
    if _ore.get("mod") == "cobblemon":
        _stone = _ore["name"]
        _ore["host_overlays"] = {h: f"{_stone}_{h}" for h in ("granite", "diorite", "andesite", "tuff")}
        if "dripstone" not in _ore.get("skip_hosts", ()):
            _ore["host_overlays"]["dripstone"] = f"{_stone}_dripstone"
        if "nether" in _ore["tiers"]:
            _ore["host_overlays"].update(basalt=(f"{_stone}_basalt_side", f"{_stone}_basalt_top"),
                                         blackstone=(f"{_stone}_blackstone", f"{_stone}_blackstone_top"))

# This generator writes ONE band of the 1.21 folder: everything it emits goes to
# <module>/src/<BAND>/resources, which only that band's build compiles (see settings.gradle).
BAND_LOADERS = {"1.21.1": ("fabric", "neoforge"),   # Forge retired at 6.0.0 (last on 5.1.0)
                "1.21.11": ("fabric", "neoforge")}[BAND]


# Every ore has a KEY, unique across the table: the id part in a stone another mod places and the geology
# rule's key. The overlay, unless set (placed.index_ores); Silent's Gems' Nether gems share the overlay of
# their overworld gem and are keyed nether_<gem>. Mirrors OreType.key() and OreType.silentNether.
for _ore in ORE_DEFS:
    if _ore.get("mod") == "silentgems" and set(_ore["tiers"]) == {"nether"}:
        _ore["key"] = f"nether_{_ore['name']}"

# A translucent ore takes the colour of the rock behind it, so on a stone another mod places it gets an
# overlay painted over that stone (placed.translucent_overlays), from the layer the pack's solvers
# recovered: shared/textures/layers.
LAYERS = os.path.join(os.path.dirname(POOL), "layers")
for _ore in ORE_DEFS:
    if _ore.get("mod") == "cobblemon" or _ore["overlay"] == "opal":
        _ore["translucent"] = os.path.join(LAYERS, f"{_ore['overlay']}_translucent_layer.png")

# The hosts, with the stones other mods place and the ores the pair model measured in them
# (references/tools/som-grid/older-bands, from the real jars, in modded_pairs.json), cut by the geology
# rule. shared/tools/placed.py.
HOSTS = placed.Hosts(HOST_TABLE, ORE_DEFS, os.path.join(os.path.dirname(os.path.abspath(__file__)), "modded_pairs.json"),
                     HOST_LOOK)


def repo_root():
    """The 1.21 folder: this file is 1.21/tools/<band>/generate_assets.py."""
    return os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))


def resources_dir():
    return os.path.join(repo_root(), "common", "src", BAND, "resources")


# Loader modules that can actually host a third-party ore on THIS Minecraft version.
#
# PER MOD, because the loader matrix is not the same for all of them. Getting this wrong is silent
# and serious in BOTH directions: a table written to a loader the mod cannot run on is harmless
# noise, but a table MISSING from a loader the mod CAN run on means our variants register there and
# drop NOTHING when broken.
#
# Verified on the Modrinth API for this branch (1.21 / 1.21.1):
#   create         neoforge only          (Create Fabric does not exist here)
#   mythicupgrades fabric + neoforge
#   mythicmetals   fabric only
#   silentgems     neoforge
CONDITIONAL_LOOT_MODULES_BY_MOD = {
    "minecraft": ('fabric', 'neoforge'),   # deep blackstone (Terralith): the game's rock, both loaders
    # Vanilla Backport 1.1.7.10 (cinnabar, its Sulfur Caves): Fabric and NeoForge at 1.21.1.
    "vanillabackport": ("fabric", "neoforge"),
    # VERIFIED PER MINECRAFT VERSION, not from the project-level "loaders" array: that array is the
    # UNION across every file a project has ever shipped and lies per version.
    #
    # Query per version instead:
    #   /v2/project/<slug>/version?game_versions=["1.21.1"]  -> union of that file set's loaders
    "create": ("neoforge",),
    "mythicupgrades": ("fabric", "neoforge"),
    "mythicmetals": ("fabric",),
    "silentgems": ("neoforge",),
    "densemekanism": ("neoforge",),   # no 1.21.1 file on Modrinth at all; the jar is neoforge.mods.toml
    "powah": ("neoforge",),
    "tfmg": ("neoforge",),
    "energizedpower": ("fabric", "neoforge"),
    "things": ("fabric",),
    "silentgear": ("neoforge",),
    "create_new_age": ("neoforge",),
    # Added Sept 2026, each queried per version for 1.21.1 on the Modrinth API:
    "techreborn": ("fabric",),
    "modern_industrialization": ("neoforge",),   # its 1.20.1 build is Fabric; the loader flips
    "occultism": ("neoforge",),
    "iceandfire": ("fabric", "neoforge"),   # Ice and Fire CE: NeoForge, and a Fabric beta (2.0-beta.15)
    "bigreactors": ("neoforge",),
    "mysticalagriculture": ("neoforge",),
    # Immersive Engineering, queried per version on the Modrinth API AND on CurseForge:
    # 1.20.1 Forge and NeoForge, 1.20.4 NeoForge, 1.21.1 NeoForge. Never Fabric, and nothing
    # above 1.21.1, which is why only two of our six bands carry it at all.
    "immersiveengineering": ("neoforge",),
    # Mekanism, queried per version on the Modrinth API and counted on BOTH platforms (Modrinth
    # 3.7M, CurseForge 175.4M): 1.20.1 Forge and NeoForge, 1.20.4 NeoForge, 1.21 and 1.21.1
    # NeoForge. Never Fabric, and nothing above 1.21.1, so the same two bands as IE carry it.
    # Oreganized, queried per version on the Modrinth API (2 Oct 2026): Forge 1.20.1, Fabric and
    # Quilt 1.20.1 (Modrinth only), NeoForge 1.21.1. Nothing else from 1.20.2 up.
    "oreganized": ("neoforge",),
    # Malum, on both platforms (Modrinth and CurseForge agree): Forge and Fabric 1.20.1, NeoForge 1.21.1.
    "malum": ("neoforge",),
    "mekanism": ("neoforge",),
    "cobblemon": ("fabric", "neoforge"),
    # The mods that place a host stone route the same way: a variant's table goes only to the loaders
    # that carry its stone's mod AND its ore's (loot_modules). Both platforms, per version (survey).
    "blockus": ('fabric',),
    "born_in_chaos_v1": ('neoforge',),   # Born in Chaos, both platforms: NeoForge only on this band
    "embellishcraft": ('neoforge',),   # EmbellishCraft: NeoForge only on this band
    "biomeswevegone": ("fabric", "neoforge"),   # Oh The Biomes We've Gone: Fabric and NeoForge
    "galosphere": ("fabric", "neoforge"),   # Galosphere: Fabric and NeoForge (its Forge build is 1.21 only)
    "atmospheric": ('neoforge',),   # Atmospheric: NeoForge
    "yungscavebiomes": ('fabric', 'neoforge'),   # YUNG's Cave Biomes: Fabric and NeoForge
    "darkerdepths": ('neoforge',),   # Darker Depths: NeoForge
    "natures_spirit": ('fabric', 'neoforge'),   # Nature's Spirit: Fabric and NeoForge
    "quark": ('neoforge',),   # Quark: NeoForge only on this band
    "nomansland": ('neoforge',),   # No Man's Land: NeoForge
    "spelunkers_charm": ('neoforge',),
    "forbidden_arcanus": ('neoforge',),
    "meadow": ('fabric', 'neoforge'),
    "promenade": ('fabric', 'neoforge'),   # 6.0.1, 11 Oct 2026: its first 1.21.1 and first NeoForge build
    "regions_unexplored": ("fabric", "neoforge"),   # Regions Unexplored: Fabric and NeoForge
    "spawn": ('neoforge',),
    "twigs": ('fabric', 'neoforge'),
    "wilderwild": ('fabric',),
    "createpropulsion": ('neoforge',),
    "hazennstuff": ('neoforge',),
    "actuallyadditions": ('neoforge',),
    "superbwarfare": ('neoforge',),
    "epicpaladins": ('neoforge',),
    "rftoolsbase": ('neoforge',),
    "expandeddelight": ('neoforge',),
    "theurgy": ('neoforge',),
    "evilcraft": ('neoforge',),
    "electrodynamics": ('neoforge',),
    "betternether": ('fabric',),
    "denseores": ('neoforge',),
    "bno": ('fabric', 'neoforge'),
    "betterend": ('fabric',),   # BetterEnd: Fabric
    "legendary_monsters": ('neoforge',),   # Legendary Monsters: NeoForge
    "unusualend": ('neoforge',),   # Unusual End: NeoForge
    "werewolves": ('neoforge',),
    "elementalcraft": ('neoforge',),
    "treasure2": ('neoforge',),
    "sulfurpotassiummod": ('fabric',),
    "railcraft": ('neoforge',),
    "projectred_exploration": ('neoforge',),
    "cgs": ('neoforge',),
    "bronze": ('fabric', 'neoforge'),
    "oritech": ('fabric', 'neoforge'),
    "thesilverage": ('fabric', 'neoforge'),
    "theleadage": ('fabric', 'neoforge'),
    "gemsandcrystals": ('fabric', 'neoforge'),
    "clutter": ('fabric',),
    "simpleores": ('fabric', 'neoforge'),
    "overworld_netherite_ore": ('neoforge',),
    "buddycards": ('neoforge',),
    "butchery": ('neoforge',),
    "createnuclear": ('neoforge',),
    "darkblades": ('fabric', 'neoforge'),
    "divinerpg": ('neoforge',),
    "samurai_dynasty": ('neoforge',),
    "armageddon_mod": ('neoforge',),
    "jeg": ('neoforge',),
    "valoria": ('neoforge',),
    "beo": ('fabric', 'neoforge'),
    "hbm": ('fabric', 'neoforge'),
    "irons_spellbooks": ('neoforge',),
    "sgjourney": ('neoforge',),
    "allomancy": ('neoforge',),
    "growthcraft": ('neoforge',),
    "primalmagick": ('neoforge',),
    "soulsweapons": ('fabric',),
    "witcher_rpg": ('fabric', 'neoforge'),
    "mna": ('neoforge',),
    "deepresonance": ('neoforge',),
    "feywild": ('neoforge',),
    "forestry": ('neoforge',),
    "evolvedmekanism": ('neoforge',),
    "nuclearcraft": ('neoforge',),
    "pixelmon": ('neoforge',),
    "psg": ('neoforge',),
    "crystals_overhauled": ('neoforge',),
    "aoa3": ('neoforge',),
    "geolosys": ('neoforge',),
}
DEFAULT_CONDITIONAL_LOOT_MODULES = ("fabric", "neoforge")


gate_of = placed.gate_of


def loot_modules(gate):
    """The loader modules every mod of a variant's gate ships for."""
    return placed.loot_modules(gate, CONDITIONAL_LOOT_MODULES_BY_MOD, DEFAULT_CONDITIONAL_LOOT_MODULES)


# The loaders each stone mod's variants register on (ModdedPairs.shipsHere): exactly those its loot goes to.
STONE_LOADERS = {c["placed_by"]: tuple(CONDITIONAL_LOOT_MODULES_BY_MOD.get(c["placed_by"], DEFAULT_CONDITIONAL_LOOT_MODULES))
                 for c in HOSTS.placed()}


def conditional_data_dir(module, namespace):
    return os.path.join(repo_root(), module, "src", BAND, "resources", "data", namespace)


def assets_dir():
    return os.path.join(resources_dir(), "assets", MOD_ID)


def data_dir(namespace):
    return os.path.join(resources_dir(), "data", namespace)


def variants():
    """Every (host, host config, ore def, source form, source tier) that actually exists (placed.py)."""
    return HOSTS.variants(cinnabar.FAMILY)


def overlay_for(ore, host_cfg, face="side"):
    return HOSTS.overlay_for(ore, host_cfg, face)


def all_overlay_keys():
    return HOSTS.overlay_keys(cinnabar.FAMILY)


def variant_name(host, ore):
    return HOSTS.name_of(host, ore)


def block_title(host, ore):
    return HOSTS.title_of(host, ore)

def generate_json():
    root = assets_dir()
    count = 0
    # Every file of these folders is written here, so one this run does not write is a variant that no
    # longer exists: cleared (assetgen.clear), so a host or ore taken out of the tables leaves nothing behind.
    for sub in (("blockstates",), ("models", "block"), ("models", "item"), ("items",)):
        assetgen.clear(os.path.join(root, *sub))
    painted = placed.translucent_overlays(HOSTS, os.path.join(root, "textures", "block"), STONE_JARS)
    if painted:
        print(f"  {painted} translucent overlays painted over the stones other mods place")

    for host, host_cfg, ore, _vanilla, _tier in variants():
            name = variant_name(host, ore)

            # Blockstate and models, in the host's look (assetgen.look_models). Two coincident full
            # cubes, following vanilla's own grass_block pattern: the opaque stone lands on the solid
            # layer, the overlay has alpha and must land on cutout, or its transparent pixels are
            # drawn opaque.
            #
            # THE RENDER TYPE MUST BE DECLARED BELOW 26.1. From 26.1 the chunk layer is DERIVED from
            # the texture's alpha and no per-loader API exists at all; here the game still routes
            # through ItemBlockRenderTypes, whose map is private and whose default is solid, so an
            # undeclared block renders as opaque garbage with NOTHING logged.
            #
            # "render_type" covers NeoForge and Forge only - both read it off the block model JSON.
            # Vanilla and Fabric ignore the key, so FABRIC IS HANDLED IN CODE by
            # SeamlessOresFabricClient calling BlockRenderLayerMap. Both halves are needed.
            state, block_models = look_models(name, host_cfg["look"], host_cfg["side"], host_cfg["end"],
                                              None, None, render_type="minecraft:cutout",
                                              overlays=HOSTS.overlays_of(ore, host_cfg), moss=host_cfg["moss"],
                                              bottom=host_cfg["bottom"], alts=ore.get("alt_overlays", ()))
            for model_name, model in block_models.items():
                write_json(os.path.join(root, "models", "block", f"{model_name}.json"), model)
            write_json(os.path.join(root, "blockstates", f"{name}.json"), state)

            # Item model. The assets/<ns>/items/ DEFINITION layer only arrives at 1.21.4, so at
            # 1.21/1.21.1 a block item is given its look the old way: a models/item/ file that
            # simply parents the block model. Writing an items/ file here would be read by nothing.
            write_json(
                os.path.join(root, "models", "item", f"{name}.json"),
                {"parent": f"{MOD_ID}:block/{name}"},
            )
            count += 1

    lang = {
        f"block.{MOD_ID}.{variant_name(host, ore)}": block_title(host, ore)
        for host, _cfg, ore, _v, _t in variants()
    }
    # Cloth Config / AutoConfig screen strings. The key shapes are fixed by AutoConfig:
    # text.autoconfig.<modid>.title / .option.<field> / .option.<field>.@Tooltip
    # A @Tooltip(count = n) needs n indexed keys instead of the bare one.
    lang.update({
        # Our own creative tab, so 295 variants stop burying vanilla's Natural Blocks.
        f"itemGroup.{MOD_ID}.ores": "Seamless Ores: Vanilla Stones",
        f"itemGroup.{MOD_ID}.modded_stones": "Seamless Ores: Modded Stones",
        f"text.autoconfig.{MOD_ID}.title": "Seamless Ores",

        # Category tabs. Split by dimension first, then by mod, so a Create or Mythic Upgrades
        # player finds everything about that mod in one place.
        f"text.autoconfig.{MOD_ID}.category.geolosys": "Geolosys",
        f"text.autoconfig.{MOD_ID}.category.legendary_monsters": "Legendary Monsters",
        f"text.autoconfig.{MOD_ID}.category.aoa3": "Advent of Ascension",
        f"text.autoconfig.{MOD_ID}.category.crystals_overhauled": "Crystals Overhauled",
        f"text.autoconfig.{MOD_ID}.category.psg": "Potassium 'n' Sulfur's Gunpowder",
        f"text.autoconfig.{MOD_ID}.category.pixelmon": "Pixelmon",
        f"text.autoconfig.{MOD_ID}.category.nuclearcraft": "NuclearCraft: Neoteric",
        f"text.autoconfig.{MOD_ID}.category.evolvedmekanism": "Evolved Mekanism",
        f"text.autoconfig.{MOD_ID}.category.forestry": "Forestry: Community Edition",
        f"text.autoconfig.{MOD_ID}.category.feywild": "Feywild",
        f"text.autoconfig.{MOD_ID}.category.deepresonance": "Deep Resonance",
        f"text.autoconfig.{MOD_ID}.category.mna": "Mana and Artifice",
        f"text.autoconfig.{MOD_ID}.category.witcher_rpg": "Witcher (RPG Series Plus)",
        f"text.autoconfig.{MOD_ID}.category.soulsweapons": "Marium's Soulslike Weaponry",
        f"text.autoconfig.{MOD_ID}.category.primalmagick": "Primal Magick",
        f"text.autoconfig.{MOD_ID}.category.growthcraft": "Growthcraft Community Edition",
        f"text.autoconfig.{MOD_ID}.category.allomancy": "Allomancy",
        f"text.autoconfig.{MOD_ID}.category.sgjourney": "Stargate Journey",
        f"text.autoconfig.{MOD_ID}.category.irons_spellbooks": "Iron's Spells 'n Spellbooks",
        f"text.autoconfig.{MOD_ID}.category.hbm": "HBM's Nuclear Tech: Continuum",
        f"text.autoconfig.{MOD_ID}.category.basic_end_ores": "Basic End Ores",
        f"text.autoconfig.{MOD_ID}.category.valoria": "Valoria",
        f"text.autoconfig.{MOD_ID}.category.justenoughguns": "Just Enough Guns",
        f"text.autoconfig.{MOD_ID}.category.armageddon": "Armageddon",
        f"text.autoconfig.{MOD_ID}.category.samuraidynasty": "Samurai Dynasty",
        f"text.autoconfig.{MOD_ID}.category.divinerpg": "DivineRPG",
        f"text.autoconfig.{MOD_ID}.category.darkblades": "DarkBlades",
        f"text.autoconfig.{MOD_ID}.category.createnuclear": "Create Nuclear",
        f"text.autoconfig.{MOD_ID}.category.butchery": "Butchery",
        f"text.autoconfig.{MOD_ID}.category.buddycards": "Buddycards",
        f"text.autoconfig.{MOD_ID}.category.overworldnetherite": "Sky's Overworld Netherite",
        f"text.autoconfig.{MOD_ID}.category.simpleores": "SimpleOres",
        f"text.autoconfig.{MOD_ID}.category.clutter": "Clutter",
        f"text.autoconfig.{MOD_ID}.category.gemsandcrystals": "Gems and Crystals",
        f"text.autoconfig.{MOD_ID}.category.theleadage": "The Lead Age",
        f"text.autoconfig.{MOD_ID}.category.thesilverage": "The Silver Age",
        f"text.autoconfig.{MOD_ID}.category.oritech": "Oritech",
        f"text.autoconfig.{MOD_ID}.category.bronze": "Bronze",
        f"text.autoconfig.{MOD_ID}.category.creategunsmithing": "Create: Gunsmithing",
        f"text.autoconfig.{MOD_ID}.category.projectredexploration": "Project Red Exploration",
        f"text.autoconfig.{MOD_ID}.category.railcraftreborn": "Railcraft Reborn",
        f"text.autoconfig.{MOD_ID}.category.sulfurandpotassium": "Sulfur and Potassium",
        f"text.autoconfig.{MOD_ID}.category.treasure2": "Treasure2",
        f"text.autoconfig.{MOD_ID}.category.werewolves": "Werewolves: Become a Beast",
        f"text.autoconfig.{MOD_ID}.category.basic_nether_ores": "Basic Nether Ores",
        f"text.autoconfig.{MOD_ID}.category.dense_ores": "Dense Ores",
        f"text.autoconfig.{MOD_ID}.category.betternether": "BetterNether",
        f"text.autoconfig.{MOD_ID}.category.electrodynamics": "Electrodynamics",
        f"text.autoconfig.{MOD_ID}.category.evilcraft": "EvilCraft",
        f"text.autoconfig.{MOD_ID}.category.theurgy": "Theurgy",
        f"text.autoconfig.{MOD_ID}.category.expanded_delight": "Expanded Delight",
        f"text.autoconfig.{MOD_ID}.category.rftools_base": "RFTools Base",
        f"text.autoconfig.{MOD_ID}.category.epic_paladins": "Epic Paladins",
        f"text.autoconfig.{MOD_ID}.category.superb_warfare": "Superb Warfare",
        f"text.autoconfig.{MOD_ID}.category.actually_additions": "Actually Additions",
        f"text.autoconfig.{MOD_ID}.category.hazen_n_stuff": "Hazen 'N Stuff",
        f"text.autoconfig.{MOD_ID}.category.create_propulsion": "Create: Propulsion",
        f"text.autoconfig.{MOD_ID}.category.overworld": "Overworld",
        f"text.autoconfig.{MOD_ID}.category.nether": "Nether",
        f"text.autoconfig.{MOD_ID}.category.create": "Create",
        f"text.autoconfig.{MOD_ID}.category.mythic_upgrades": "Mythic Upgrades",
        f"text.autoconfig.{MOD_ID}.category.mythic_metals": "Mythic Metals",
        # One category per supported mod, even where it holds a single switch. Finer control can
        # then be added later without moving anybody's existing setting to a different screen.
        f"text.autoconfig.{MOD_ID}.category.silents_gems": "Silent's Gems",
        f"text.autoconfig.{MOD_ID}.category.dense_mekanism": "Dense Mekanism",
        f"text.autoconfig.{MOD_ID}.category.powah": "Powah",
        f"text.autoconfig.{MOD_ID}.category.tfmg": "Create: TFMG",
        f"text.autoconfig.{MOD_ID}.category.energized_power": "Energized Power",
        f"text.autoconfig.{MOD_ID}.category.things": "Things",
        f"text.autoconfig.{MOD_ID}.category.silent_gear": "Silent Gear",
        f"text.autoconfig.{MOD_ID}.category.create_new_age": "Create: New Age",
        f"text.autoconfig.{MOD_ID}.category.extreme_reactors": "Extreme Reactors",
        f"text.autoconfig.{MOD_ID}.category.modern_industrialization": "Modern Industrialization",
        f"text.autoconfig.{MOD_ID}.category.mystical_agriculture": "Mystical Agriculture",
        f"text.autoconfig.{MOD_ID}.category.occultism": "Occultism",
        f"text.autoconfig.{MOD_ID}.category.ice_and_fire": "Ice and Fire",
        f"text.autoconfig.{MOD_ID}.category.born_in_chaos": "Born in Chaos",
        f"text.autoconfig.{MOD_ID}.category.tech_reborn": "Tech Reborn",
        f"text.autoconfig.{MOD_ID}.category.immersive_engineering": "Immersive Engineering",
        f"text.autoconfig.{MOD_ID}.category.oreganized": "Oreganized",
        f"text.autoconfig.{MOD_ID}.category.malum": "Malum",
        f"text.autoconfig.{MOD_ID}.category.mekanism": "Mekanism",
        f"text.autoconfig.{MOD_ID}.category.cobblemon": "Cobblemon",

        f"text.autoconfig.{MOD_ID}.option.geolosys": "Geolosys: variants",
        f"text.autoconfig.{MOD_ID}.option.geolosys.@Tooltip":
            "Generate host-matched mineral ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.legendaryMonsters": "Legendary Monsters: variants",
        f"text.autoconfig.{MOD_ID}.option.legendaryMonsters.@Tooltip":
            "Generate host-matched enderitium ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.aoa3": "Advent of Ascension: variants",
        f"text.autoconfig.{MOD_ID}.option.aoa3.@Tooltip":
            "Generate host-matched limonite, jade, runium, emberstone and bone fragment ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.crystalsOverhauled": "Crystals Overhauled: variants",
        f"text.autoconfig.{MOD_ID}.option.crystalsOverhauled.@Tooltip":
            "Generate host-matched gem ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.psg": "Potassium 'n' Sulfur's Gunpowder: variants",
        f"text.autoconfig.{MOD_ID}.option.psg.@Tooltip":
            "Generate host-matched potassium and sulphur ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.pixelmonMod": "Pixelmon: variants",
        f"text.autoconfig.{MOD_ID}.option.pixelmonMod.@Tooltip":
            "Generate host-matched gem, metal and evolution stone ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.nuclearcraft": "NuclearCraft: Neoteric: variants",
        f"text.autoconfig.{MOD_ID}.option.nuclearcraft.@Tooltip":
            "Generate host-matched nuclear and metal ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.evolvedmekanism": "Evolved Mekanism: variants",
        f"text.autoconfig.{MOD_ID}.option.evolvedmekanism.@Tooltip":
            "Generate host-matched Nether metal ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.forestryMod": "Forestry: Community Edition: variants",
        f"text.autoconfig.{MOD_ID}.option.forestryMod.@Tooltip":
            "Generate host-matched apatite and tin ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.feywild": "Feywild: variants",
        f"text.autoconfig.{MOD_ID}.option.feywild.@Tooltip":
            "Generate host-matched fey gem ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.deepresonance": "Deep Resonance: variants",
        f"text.autoconfig.{MOD_ID}.option.deepresonance.@Tooltip":
            "Generate host-matched resonating ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.mna": "Mana and Artifice: variants",
        f"text.autoconfig.{MOD_ID}.option.mna.@Tooltip":
            "Generate host-matched vinteum ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.witcherRpg": "Witcher (RPG Series Plus): variants",
        f"text.autoconfig.{MOD_ID}.option.witcherRpg.@Tooltip":
            "Generate host-matched dark iron, silver and meteorite ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.soulsweapons": "Marium's Soulslike Weaponry: variants",
        f"text.autoconfig.{MOD_ID}.option.soulsweapons.@Tooltip":
            "Generate host-matched moonstone and verglas ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.primalmagick": "Primal Magick: variants",
        f"text.autoconfig.{MOD_ID}.option.primalmagick.@Tooltip":
            "Generate host-matched rock salt and quartz ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.growthcraft": "Growthcraft Community Edition: variants",
        f"text.autoconfig.{MOD_ID}.option.growthcraft.@Tooltip":
            "Generate host-matched salt ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.allomancy": "Allomancy: variants",
        f"text.autoconfig.{MOD_ID}.option.allomancy.@Tooltip":
            "Generate host-matched metal ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.sgjourney": "Stargate Journey: variants",
        f"text.autoconfig.{MOD_ID}.option.sgjourney.@Tooltip":
            "Generate host-matched naquadah and trinium ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.ironsSpellbooks": "Iron's Spells 'n Spellbooks: variants",
        f"text.autoconfig.{MOD_ID}.option.ironsSpellbooks.@Tooltip":
            "Generate host-matched mithril ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.hbm": "HBM's Nuclear Tech: Continuum: variants",
        f"text.autoconfig.{MOD_ID}.option.hbm.@Tooltip":
            "Generate host-matched nuclear, metal and mineral ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.basicEndOres": "Basic End Ores: variants",
        f"text.autoconfig.{MOD_ID}.option.basicEndOres.@Tooltip":
            "Generate host-matched End ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.option.valoria": "Valoria: variants",
        f"text.autoconfig.{MOD_ID}.option.valoria.@Tooltip":
            "Generate host-matched amber, cobalt, ruby and sapphire ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.option.justEnoughGuns": "Just Enough Guns: variants",
        f"text.autoconfig.{MOD_ID}.option.justEnoughGuns.@Tooltip":
            "Generate host-matched brimstone and scrap ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.option.armageddon": "Armageddon: variants",
        f"text.autoconfig.{MOD_ID}.option.armageddon.@Tooltip":
            "Generate host-matched voiderite ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.samuraiDynasty": "Samurai Dynasty: variants",
        f"text.autoconfig.{MOD_ID}.option.samuraiDynasty.@Tooltip":
            "Generate host-matched jade ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.divineRpg": "DivineRPG: variants",
        f"text.autoconfig.{MOD_ID}.option.divineRpg.@Tooltip":
            "Generate host-matched arlemite, realmite, rupee, torridite and bloodgem ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.darkBlades": "DarkBlades: variants",
        f"text.autoconfig.{MOD_ID}.option.darkBlades.@Tooltip":
            "Generate host-matched dark ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.createNuclear": "Create Nuclear: variants",
        f"text.autoconfig.{MOD_ID}.option.createNuclear.@Tooltip":
            "Generate host-matched lead, nitrate, thorium and uranium ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.butchery": "Butchery: variants",
        f"text.autoconfig.{MOD_ID}.option.butchery.@Tooltip":
            "Generate host-matched sulfur ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.buddycards": "Buddycards: variants",
        f"text.autoconfig.{MOD_ID}.option.buddycards.@Tooltip":
            "Generate host-matched luminis ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.overworldNetherite": "Sky's Overworld Netherite: variants",
        f"text.autoconfig.{MOD_ID}.option.overworldNetherite.@Tooltip":
            "Generate host-matched ancient debris ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.simpleOres": "SimpleOres: variants",
        f"text.autoconfig.{MOD_ID}.option.simpleOres.@Tooltip":
            "Generate host-matched tin, mythril, adamantium and onyx ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.clutter": "Clutter: variants",
        f"text.autoconfig.{MOD_ID}.option.clutter.@Tooltip":
            "Generate host-matched silver ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.gemsAndCrystals": "Gems and Crystals: variants",
        f"text.autoconfig.{MOD_ID}.option.gemsAndCrystals.@Tooltip":
            "Generate host-matched amethyst, quartz, ruby, sapphire and topaz ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.theLeadAge": "The Lead Age: variants",
        f"text.autoconfig.{MOD_ID}.option.theLeadAge.@Tooltip":
            "Generate host-matched lead ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.theSilverAge": "The Silver Age: variants",
        f"text.autoconfig.{MOD_ID}.option.theSilverAge.@Tooltip":
            "Generate host-matched silver ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.oritech": "Oritech: variants",
        f"text.autoconfig.{MOD_ID}.option.oritech.@Tooltip":
            "Generate host-matched nickel and platinum ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.bronze": "Bronze: variants",
        f"text.autoconfig.{MOD_ID}.option.bronze.@Tooltip":
            "Generate host-matched tin ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.createGunsmithing": "Create: Gunsmithing: variants",
        f"text.autoconfig.{MOD_ID}.option.createGunsmithing.@Tooltip":
            "Generate host-matched lead and sulfur ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.projectRedExploration": "Project Red Exploration: variants",
        f"text.autoconfig.{MOD_ID}.option.projectRedExploration.@Tooltip":
            "Generate host-matched electrotine, peridot, ruby, sapphire, silver and tin ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.railcraftReborn": "Railcraft Reborn: variants",
        f"text.autoconfig.{MOD_ID}.option.railcraftReborn.@Tooltip":
            "Generate host-matched lead, nickel, silver, sulfur, tin and zinc ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.sulfurAndPotassium": "Sulfur and Potassium: variants",
        f"text.autoconfig.{MOD_ID}.option.sulfurAndPotassium.@Tooltip":
            "Generate host-matched sulfur and potassium ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.treasure2": "Treasure2: variants",
        f"text.autoconfig.{MOD_ID}.option.treasure2.@Tooltip":
            "Generate host-matched onyx, ruby, sapphire and topaz ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.werewolves": "Werewolves: Become a Beast: variants",
        f"text.autoconfig.{MOD_ID}.option.werewolves.@Tooltip":
            "Generate host-matched silver ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.category.elementalcraft": "Elemental Craft",
        f"text.autoconfig.{MOD_ID}.option.elementalcraft": "Elemental Craft: variants",
        f"text.autoconfig.{MOD_ID}.option.elementalcraft.@Tooltip":
            "Generate host-matched inert crystal ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.basicNetherOres": "Basic Nether Ores: variants",
        f"text.autoconfig.{MOD_ID}.option.basicNetherOres.@Tooltip":
            "Generate host-matched Nether ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.denseOres": "Dense Ores: variants",
        f"text.autoconfig.{MOD_ID}.option.denseOres.@Tooltip":
            "Generate host-matched Dense Ores ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.betterNether": "BetterNether: variants",
        f"text.autoconfig.{MOD_ID}.option.betterNether.@Tooltip":
            "Generate host-matched BetterNether ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.electrodynamics": "Electrodynamics: variants",
        f"text.autoconfig.{MOD_ID}.option.electrodynamics.@Tooltip":
            "Generate host-matched Electrodynamics ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.evilCraft": "EvilCraft: variants",
        f"text.autoconfig.{MOD_ID}.option.evilCraft.@Tooltip":
            "Generate host-matched dark ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.theurgy": "Theurgy: variants",
        f"text.autoconfig.{MOD_ID}.option.theurgy.@Tooltip":
            "Generate host-matched sal ammoniac ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.expandedDelight": "Expanded Delight: variants",
        f"text.autoconfig.{MOD_ID}.option.expandedDelight.@Tooltip":
            "Generate host-matched salt ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.rftoolsBase": "RFTools Base: variants",
        f"text.autoconfig.{MOD_ID}.option.rftoolsBase.@Tooltip":
            "Generate host-matched dimensional shard ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.epicPaladins": "Epic Paladins: variants",
        f"text.autoconfig.{MOD_ID}.option.epicPaladins.@Tooltip":
            "Generate host-matched arclight, bloodstone, cryorium and moonlight ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.superbWarfare": "Superb Warfare: variants",
        f"text.autoconfig.{MOD_ID}.option.superbWarfare.@Tooltip":
            "Generate host-matched galena, scheelite and silver ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.actuallyAdditions": "Actually Additions: variants",
        f"text.autoconfig.{MOD_ID}.option.actuallyAdditions.@Tooltip":
            "Generate host-matched black quartz ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.hazenNStuff": "Hazen 'N Stuff: variants",
        f"text.autoconfig.{MOD_ID}.option.hazenNStuff.@Tooltip":
            "Generate host-matched chlorophyte and dreadstone ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.createPropulsion": "Create: Propulsion: variants",
        f"text.autoconfig.{MOD_ID}.option.createPropulsion.@Tooltip":
            "Generate host-matched platinum ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.granite": "Granite variants",
        f"text.autoconfig.{MOD_ID}.option.granite.@Tooltip":
            "Generate granite-backed ore where granite would already contain ore.",
        f"text.autoconfig.{MOD_ID}.option.diorite": "Diorite variants",
        f"text.autoconfig.{MOD_ID}.option.diorite.@Tooltip":
            "Generate diorite-backed ore where diorite would already contain ore.",
        f"text.autoconfig.{MOD_ID}.option.andesite": "Andesite variants",
        f"text.autoconfig.{MOD_ID}.option.andesite.@Tooltip":
            "Generate andesite-backed ore where andesite would already contain ore.",
        f"text.autoconfig.{MOD_ID}.option.tuff": "Tuff variants",
        f"text.autoconfig.{MOD_ID}.option.tuff.@Tooltip":
            "Generate tuff-backed ore instead of the deepslate-textured ore vanilla puts in tuff.",
        f"text.autoconfig.{MOD_ID}.option.dripstone": "Dripstone variants",
        f"text.autoconfig.{MOD_ID}.option.dripstone.@Tooltip":
            "Dripstone caves cover their walls in dripstone around the ore. This makes that ore match.",
        f"text.autoconfig.{MOD_ID}.option.lushCaves": "Lush Caves clay and moss (removes ore)",
        f"text.autoconfig.{MOD_ID}.option.lushCaves.@Tooltip[0]":
            "Ore left bare in a Lush Caves clay floor or moss carpet becomes clay or moss, so a",
        f"text.autoconfig.{MOD_ID}.option.lushCaves.@Tooltip[1]":
            "little ore is removed there. Bone meal on moss works exactly as in vanilla.",
        f"text.autoconfig.{MOD_ID}.category.sulfur_caves": "Sulfur Caves",
        f"text.autoconfig.{MOD_ID}.option.cinnabar": "Cinnabar ores (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.cinnabar.@Tooltip[0]":
            "Gold, silver, iron, redstone and sulfide ores inside the Sulfur Caves' cinnabar,",
        f"text.autoconfig.{MOD_ID}.option.cinnabar.@Tooltip[1]":
            "where vanilla puts none.",
        f"text.autoconfig.{MOD_ID}.option.cinnabarAmount": "Cinnabar ore amount (percent)",
        f"text.autoconfig.{MOD_ID}.option.cinnabarAmount.@Tooltip[0]":
            "How much cinnabar ore forms, in percent of the default. 0 places none,",
        f"text.autoconfig.{MOD_ID}.option.cinnabarAmount.@Tooltip[1]":
            "300 places three times as much. Applies to newly generated chunks.",
        f"text.autoconfig.{MOD_ID}.option.sulfurCaves": "Sulfur Caves stay bare (removes ore)",
        f"text.autoconfig.{MOD_ID}.option.sulfurCaves.@Tooltip[0]":
            "No ore in or against the sulfur and cinnabar of the Sulfur Caves, including the large",
        f"text.autoconfig.{MOD_ID}.option.sulfurCaves.@Tooltip[1]":
            "copper and iron veins there.",
        f"text.autoconfig.{MOD_ID}.option.sulfurCaves.@Tooltip[2]":
            "On this version the Sulfur Caves come from Vanilla Backport.",

        f"text.autoconfig.{MOD_ID}.option.basalt": "Basalt variants (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.basalt.@Tooltip[0]":
            "Puts gold and quartz in basalt. Vanilla generates NEITHER there,",
        f"text.autoconfig.{MOD_ID}.option.basalt.@Tooltip[1]":
            "so this ADDS ore - most noticeably in basalt deltas. Turn off for vanilla amounts.",
        f"text.autoconfig.{MOD_ID}.option.blackstone": "Blackstone variants (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.blackstone.@Tooltip[0]":
            "Puts gold and quartz in blackstone. Vanilla generates NEITHER there,",
        f"text.autoconfig.{MOD_ID}.option.blackstone.@Tooltip[1]":
            "so this ADDS ore. Turn off for vanilla amounts.",

        f"text.autoconfig.{MOD_ID}.option.overworldCopper": "Copper amount",
        f"text.autoconfig.{MOD_ID}.option.overworldCopper.@Tooltip[0]":
            "How much copper generates, as a percent of vanilla. 100 leaves vanilla untouched.",
        f"text.autoconfig.{MOD_ID}.option.overworldCopper.@Tooltip[1]":
            "Reduces the NUMBER of veins rather than their size, so a vein you find is still",
        f"text.autoconfig.{MOD_ID}.option.overworldCopper.@Tooltip[2]":
            "worth mining out. This changes vanilla generation, unlike everything else here.",

        f"text.autoconfig.{MOD_ID}.option.dripstoneCopper": "Copper amount in dripstone caves",
        f"text.autoconfig.{MOD_ID}.option.dripstoneCopper.@Tooltip[0]":
            "Dripstone caves get a second, larger copper vein on top of the usual one, and no",
        f"text.autoconfig.{MOD_ID}.option.dripstoneCopper.@Tooltip[1]":
            "other biome does - roughly three times the copper anywhere else, in vanilla.",
        f"text.autoconfig.{MOD_ID}.option.dripstoneCopper.@Tooltip[2]":
            "0 gives dripstone caves exactly the same copper as every other biome.",

        f"text.autoconfig.{MOD_ID}.option.oreVeins": "Restyle large ore veins",
        f"text.autoconfig.{MOD_ID}.option.oreVeins.@Tooltip[0]":
            "The big copper and iron veins are packed with granite and tuff. This makes their ore",
        f"text.autoconfig.{MOD_ID}.option.oreVeins.@Tooltip[1]":
            "match that filler. Cosmetic only - the amount of ore is identical either way.",

        f"text.autoconfig.{MOD_ID}.option.geology": "Geology (removes ore)",
        f"text.autoconfig.{MOD_ID}.option.geology.@Tooltip[0]":
            "Keeps the game's own ores out of rock they could never form in, such as coal in granite",
        f"text.autoconfig.{MOD_ID}.option.geology.@Tooltip[1]":
            "or diamond in diorite: that ore stays plain rock, so there is less of it. Off by default.",
        f"text.autoconfig.{MOD_ID}.option.geology.@Tooltip[2]":
            "Ores from other mods always follow this rule. Applies to new chunks, from the next world load.",

        f"text.autoconfig.{MOD_ID}.option.createZinc": "Create: zinc variants",
        f"text.autoconfig.{MOD_ID}.option.createZinc.@Tooltip":
            "Generate host-matched zinc ore. Does nothing unless Create is installed.",

        f"text.autoconfig.{MOD_ID}.option.mythicUpgrades": "Mythic Upgrades: variants",
        f"text.autoconfig.{MOD_ID}.option.mythicMetals": "Mythic Metals: variants",
        f"text.autoconfig.{MOD_ID}.option.mythicMetals.@Tooltip":
            "Generate host-matched Mythic Metals ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.option.mythicUpgrades.@Tooltip":
            "Generate host-matched Mythic Upgrades ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.zincVeinSize": "Create: zinc vein size",
        f"text.autoconfig.{MOD_ID}.option.zincVeinSize.@Tooltip[0]":
            "How large each zinc vein is. Create's own value is 12; lower means less zinc.",
        f"text.autoconfig.{MOD_ID}.option.zincVeinSize.@Tooltip[1]":
            "Create spreads zinc evenly from Y -63 to 70, so it is equally common everywhere.",
        f"text.autoconfig.{MOD_ID}.option.zincVeinSize.@Tooltip[2]":
            "Set this to 12 to leave Create's generation completely untouched.",

        f"text.autoconfig.{MOD_ID}.option.netherGems": "Ruby and sapphire in deltas",
        f"text.autoconfig.{MOD_ID}.option.netherGems.@Tooltip[0]":
            "Scatter Mythic Upgrades ruby and sapphire through basalt deltas, as rarely as",
        f"text.autoconfig.{MOD_ID}.option.netherGems.@Tooltip[1]":
            "ancient debris. Ruby sits around Y 28, sapphire around Y 12, never surface exposed.",

        f"text.autoconfig.{MOD_ID}.option.netherGemSize": "Ruby and sapphire amount",
        f"text.autoconfig.{MOD_ID}.option.netherGemSize.@Tooltip[0]":
            "How many gems each find holds. 3 matches ancient debris exactly, 6 is double.",
        f"text.autoconfig.{MOD_ID}.option.netherGemSize.@Tooltip[1]":
            "Higher values make finds both larger and easier to come across.",

        f"text.autoconfig.{MOD_ID}.option.netherVeinSize": "Nether vein size",
        f"text.autoconfig.{MOD_ID}.option.netherVeinSize.@Tooltip[0]":
            "How big each nether gold or quartz vein is, as a percent of vanilla. 100 is vanilla.",
        f"text.autoconfig.{MOD_ID}.option.netherVeinSize.@Tooltip[1]":
            "Below its thin basalt crust a delta is netherrack, so some of what you dig through",
        f"text.autoconfig.{MOD_ID}.option.netherVeinSize.@Tooltip[2]":
            "there is vanilla's own ore. Unlike the rarity setting, this affects that too.",

        f"text.autoconfig.{MOD_ID}.option.netherOreRarity": "Nether ore rarity",
        f"text.autoconfig.{MOD_ID}.option.netherOreRarity.@Tooltip[0]":
            "One in this many basalt or blackstone veins becomes ore. 1 converts every vein.",
        f"text.autoconfig.{MOD_ID}.option.netherOreRarity.@Tooltip[1]":
            "Basalt deltas run twice the usual gold and quartz, and are almost all basalt,",
        f"text.autoconfig.{MOD_ID}.option.netherOreRarity.@Tooltip[2]":
            "so without this nearly every vein there converted. Vanilla ore is unaffected.",

        f"text.autoconfig.{MOD_ID}.option.bastionSafeNether": "Protect bastion remnants",
        f"text.autoconfig.{MOD_ID}.option.bastionSafeNether.@Tooltip[0]":
            "Keep basalt and blackstone ore out of bastion remnants.",
        f"text.autoconfig.{MOD_ID}.option.bastionSafeNether.@Tooltip[1]":
            "Bastions are built from those blocks, so without this their walls can",
        f"text.autoconfig.{MOD_ID}.option.bastionSafeNether.@Tooltip[2]":
            "turn into ore and invite you to mine the structure apart.",

        # Silent's Gems is the one mod with more than a single switch. Its overworld gems restyle
        # ore that already generates; its eight generating nether gems target netherrack only, so
        # our basalt and blackstone variants ADD ore exactly as our own gold and quartz do - and so
        # they get their own copies of the same two dials.
        f"text.autoconfig.{MOD_ID}.option.silentGems": "Silent's Gems: overworld variants",
        f"text.autoconfig.{MOD_ID}.option.silentGems.@Tooltip[0]":
            "Generate host-matched Silent's Gems ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.option.silentGems.@Tooltip[1]":
            "Purely a restyle: the amount of gem ore is identical either way.",

        f"text.autoconfig.{MOD_ID}.option.silentGemsNether": "Silent's Gems: nether variants (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNether.@Tooltip[0]":
            "Puts Silent's Gems nether gems in basalt and blackstone. That mod generates them in",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNether.@Tooltip[1]":
            "netherrack only, so this ADDS ore, most noticeably in basalt deltas.",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNether.@Tooltip[2]":
            "Turn off to leave the Nether exactly as Silent's Gems generates it.",

        f"text.autoconfig.{MOD_ID}.option.silentGemsNetherRarity": "Silent's Gems: nether rarity",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNetherRarity.@Tooltip[0]":
            "One in this many basalt or blackstone gem veins becomes ore. 1 converts every vein.",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNetherRarity.@Tooltip[1]":
            "Separate from the Nether page's dial, so gems and gold can be balanced apart.",

        f"text.autoconfig.{MOD_ID}.option.silentGemsNetherVeinSize": "Silent's Gems: nether vein size",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNetherVeinSize.@Tooltip[0]":
            "How big each nether gem vein is, as a percent of the mod's own value. 100 is untouched.",
        f"text.autoconfig.{MOD_ID}.option.silentGemsNetherVeinSize.@Tooltip[1]":
            "As on the Nether page, this also shrinks the mod's own netherrack veins.",

        # One switch per remaining mod. All of these are pure restyles - the mod's ore already
        # generates in these host stones, so only its appearance changes.
        f"text.autoconfig.{MOD_ID}.option.denseMekanism": "Dense Mekanism: variants",
        f"text.autoconfig.{MOD_ID}.option.denseMekanism.@Tooltip[0]":
            "Generate host-matched Dense Mekanism ore. Does nothing unless the mod is installed.",
        f"text.autoconfig.{MOD_ID}.option.denseMekanism.@Tooltip[1]":
            "Mekanism's own ore has its own setting, above.",

        f"text.autoconfig.{MOD_ID}.option.powah": "Powah: variants",
        f"text.autoconfig.{MOD_ID}.option.powah.@Tooltip":
            "Generate host-matched uraninite ore. Does nothing unless Powah is installed.",

        f"text.autoconfig.{MOD_ID}.option.tfmg": "Create: TFMG variants",
        f"text.autoconfig.{MOD_ID}.option.tfmg.@Tooltip":
            "Generate host-matched TFMG ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.energizedPower": "Energized Power: variants",
        f"text.autoconfig.{MOD_ID}.option.energizedPower.@Tooltip":
            "Generate host-matched tin ore. Does nothing unless Energized Power is installed.",

        f"text.autoconfig.{MOD_ID}.option.things": "Things: variants",
        f"text.autoconfig.{MOD_ID}.option.things.@Tooltip":
            "Generate host-matched gleaming ore. Does nothing unless Things is installed.",

        f"text.autoconfig.{MOD_ID}.option.silentGear": "Silent Gear: variants",
        f"text.autoconfig.{MOD_ID}.option.silentGear.@Tooltip":
            "Generate host-matched bort ore. Does nothing unless Silent Gear is installed.",

        f"text.autoconfig.{MOD_ID}.option.createNewAge": "Create: New Age variants",
        f"text.autoconfig.{MOD_ID}.option.createNewAge.@Tooltip":
            "Generate host-matched thorium ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.extremeReactors": "Extreme Reactors: variants",
        f"text.autoconfig.{MOD_ID}.option.extremeReactors.@Tooltip":
            "Generate host-matched yellorite ore. Does nothing unless Extreme Reactors is installed.",

        f"text.autoconfig.{MOD_ID}.option.modernIndustrialization": "Modern Industrialization: variants",
        f"text.autoconfig.{MOD_ID}.option.modernIndustrialization.@Tooltip":
            "Generate host-matched Modern Industrialization ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.mysticalAgriculture": "Mystical Agriculture: variants",
        f"text.autoconfig.{MOD_ID}.option.mysticalAgriculture.@Tooltip":
            "Generate host-matched inferium and prosperity ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.iceAndFire": "Ice and Fire: variants",
        f"text.autoconfig.{MOD_ID}.option.iceAndFire.@Tooltip":
            "Generate host-matched sapphire and silver ore. Does nothing unless the mod is installed.",

        f"text.autoconfig.{MOD_ID}.option.occultism": "Occultism: variants",
        f"text.autoconfig.{MOD_ID}.option.occultism.@Tooltip":
            "Generate host-matched silver ore. Does nothing unless Occultism is installed.",

        f"text.autoconfig.{MOD_ID}.option.techReborn": "Tech Reborn: variants",
        f"text.autoconfig.{MOD_ID}.option.techReborn.@Tooltip":
            "Generate host-matched Tech Reborn ore. Does nothing unless Tech Reborn is installed.",

        f"text.autoconfig.{MOD_ID}.option.techRebornNether": "Tech Reborn: nether variants (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.techRebornNether.@Tooltip[0]":
            "Puts cinnabar, pyrite and sphalerite in basalt and blackstone. Tech Reborn generates them",
        f"text.autoconfig.{MOD_ID}.option.techRebornNether.@Tooltip[1]":
            "in netherrack only, so this ADDS ore, thinned by the Nether tab's rarity and vein size.",
        f"text.autoconfig.{MOD_ID}.option.techRebornNether.@Tooltip[2]":
            "Turn off to leave the Nether exactly as Tech Reborn generates it.",

        f"text.autoconfig.{MOD_ID}.option.bornInChaosInfectedDiamond": "Infected diamond in tuff (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.bornInChaosInfectedDiamond.@Tooltip[0]":
            "Lets Born in Chaos' infected diamond form in tuff as well as deepslate, so this ADDS ore.",
        f"text.autoconfig.{MOD_ID}.option.bornInChaosInfectedDiamond.@Tooltip[1]":
            "It looks like diamond and behaves as Born in Chaos made it. Off by default.",
        f"text.autoconfig.{MOD_ID}.option.bornInChaosInfectedDiamond.@Tooltip[2]":
            "Applies to new chunks, from the next world load. Does nothing without Born in Chaos.",

        f"text.autoconfig.{MOD_ID}.option.extremeReactorsNether": "Extreme Reactors: nether variants (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.extremeReactorsNether.@Tooltip[0]":
            "Puts benitoite in basalt and blackstone. Extreme Reactors generates it in netherrack",
        f"text.autoconfig.{MOD_ID}.option.extremeReactorsNether.@Tooltip[1]":
            "only, so this ADDS ore, thinned by the Nether tab's rarity and vein size.",
        f"text.autoconfig.{MOD_ID}.option.extremeReactorsNether.@Tooltip[2]":
            "Turn off to leave the Nether exactly as Extreme Reactors generates it.",

        f"text.autoconfig.{MOD_ID}.option.malum": "Malum: variants",
        f"text.autoconfig.{MOD_ID}.option.malum.@Tooltip":
            "Generate host-matched soulstone, natural quartz, brilliance and blazing quartz ore."
            " Does nothing unless Malum is installed.",
        f"text.autoconfig.{MOD_ID}.option.oreganized": "Oreganized: variants",
        f"text.autoconfig.{MOD_ID}.option.oreganized.@Tooltip":
            "Generate host-matched lead and silver ore. Does nothing unless Oreganized is installed.",
        f"text.autoconfig.{MOD_ID}.option.mekanism": "Mekanism: variants",
        f"text.autoconfig.{MOD_ID}.option.mekanism.@Tooltip":
            "Generate host-matched Mekanism ore (osmium, tin, lead, uranium and fluorite). Does"
            " nothing unless Mekanism is installed.",
        f"text.autoconfig.{MOD_ID}.option.immersiveEngineering": "Immersive Engineering: variants",
        f"text.autoconfig.{MOD_ID}.option.immersiveEngineering.@Tooltip":
            "Generate host-matched aluminum, lead, nickel, silver and uranium ore. Does nothing"
            " unless Immersive Engineering is installed.",

        f"text.autoconfig.{MOD_ID}.option.cobblemon": "Cobblemon: variants",
        f"text.autoconfig.{MOD_ID}.option.cobblemon.@Tooltip":
            "Generate host-matched evolution stone ore. Does nothing unless Cobblemon is installed.",

        f"text.autoconfig.{MOD_ID}.option.cobblemonNether": "Cobblemon: nether variants (adds ore)",
        f"text.autoconfig.{MOD_ID}.option.cobblemonNether.@Tooltip[0]":
            "Puts fire stone ore in basalt and blackstone. Cobblemon generates it in netherrack",
        f"text.autoconfig.{MOD_ID}.option.cobblemonNether.@Tooltip[1]":
            "only, so this ADDS ore, thinned by the Nether tab's rarity and vein size.",
        f"text.autoconfig.{MOD_ID}.option.cobblemonNether.@Tooltip[2]":
            "Turn off to leave the Nether exactly as Cobblemon generates it.",
    })
    # One switch per stone another mod places, in the Modded Stones category (placed.switch_lang).
    lang.update(placed.switch_lang(HOSTS, STONE_MODS))
    assert_no_dashes(lang.items(), "lang entries")
    write_json(os.path.join(root, "lang", "en_us.json"), lang)

    # Animation metadata for the overlays that need it. Written next to the texture, which is where
    # the vanilla sprite loader looks; nothing else has to know.
    textures = os.path.join(root, "textures", "block")
    for overlay, animation in ANIMATED_OVERLAYS.items():
        if overlay in approved.HELD_OVERLAYS:
            continue
        if not texture_path(textures, f"{overlay}_overlay.png"):
            print(f"  !! {overlay}_overlay.png is missing, so its animation metadata was skipped")
            continue
        write_texture_json(textures, f"{overlay}_overlay.png.mcmeta", {"animation": animation})
    print(f"  {count} blockstates, {count} block models, {count} item models, "
          f"{len(ANIMATED_OVERLAYS)} animated overlays")
    print(f"  {len(lang)} lang entries")


def generate_data():
    """Loot tables and tags. Loot is TRANSFORMED from vanilla's own tables, never reconstructed."""

    # Every loot table of ours is written here, so one this run does not write is a variant that no
    # longer exists: cleared (assetgen.clear), as 26.x does, so a host or ore taken out leaves nothing behind.
    trees = [os.path.join(data_dir(MOD_ID), "loot_table")] + [
        os.path.join(conditional_data_dir(m, MOD_ID), "loot_table") for m in ("fabric", "neoforge")]
    # The cooking recipes beside them (parity.cooking_copies), cleared the same way.
    trees += [os.path.join(os.path.dirname(tree), "recipe") for tree in list(trees)]
    for tree in trees:
        assetgen.clear(tree)
    assetgen.clear_tags(resources_dir())

    if not os.path.exists(CLIENT_JAR):
        sys.exit(f"Client jar not found at {CLIENT_JAR} - needed to copy vanilla loot tables")

    ours = data_dir(MOD_ID)
    mc = data_dir("minecraft")
    conv = data_dir("c")
    mod_ore_tags, modded_tool_tags, mod_own_tool_tags = read_mod_tags(MOD_JARS, ORE_DEFS)
    untagged_ids = set()   # variants kept out of every convention ore tag ("untagged")

    mineable = []
    tool_tags = {}
    foreign_tool_tags = {}          # a source mod's OWN needs_* tags, mirrored for our variants
    conv_block = {}
    conv_item = {}
    ores_in_ground = {}
    copied_tags = {}    # (kind, tag) -> entries: every other tag the source ore is in (parity.py)
    tags_of_sources = parity.SourceTags([CLIENT_JAR] + sorted(set(MOD_JARS.values())))

    with assetgen.open_jar(CLIENT_JAR) as jar:

        # Read the real vanilla tool tags once, then mirror membership per variant. NOT hardcoded
        # per ore, because it is not uniform by ore: overworld gold_ore is in needs_iron_tool but
        # nether_gold_ore is in none of them (wooden pickaxe), and coal is in none either.
        # A modded ore's tier comes from ITS jar (read_mod_tags, nested references resolved): zinc is
        # needs_iron_tool via Create's own data, and Powah lists its tiers as #c:ores/uraninite.
        vanilla = jar_tags(jar, "block")
        vanilla_tool_tags = {tag: vanilla.get(f"minecraft:{tag}", set()) for tag in TOOL_TAGS}
        for host, host_cfg, ore, vanilla, source_tier in variants():
                name = variant_name(host, ore)
                our_id = f"{MOD_ID}:{name}"
                mod = ore.get("mod")
                vanilla_id = f"{mod}:{vanilla}" if mod else f"minecraft:{vanilla}"
                gate = gate_of(host_cfg, ore)

                # --- loot table -------------------------------------------------------------
                if mod is None:
                    # Read vanilla's table and swap only the identity bits. Ore loot is NOT uniform:
                    # copper is uniform 2-5, lapis 4-9, redstone 4-5 with uniform_bonus_count rather
                    # than ore_drops. Copying the real table is the only way to guarantee parity.
                    with jar.open(f"data/minecraft/loot_table/blocks/{vanilla}.json") as handle:
                        table = json.load(handle)
                    silk_touch_to(table, vanilla_id, our_id, name, BAND)
                    # Non-Silk-Touch drops run the source ore's own table, so pack edits to it carry over.
                    table = defer_to_source(table, vanilla_id, our_id, "value")
                    table["random_sequence"] = f"{MOD_ID}:blocks/{name}"
                elif ore.get("own_loot") == "none":
                    # The source ore has no table: its block pays everything from code, and the variant hands it
                    # that call (SourceBehaviour: DROPS or HARVESTED).
                    table = {"type": "minecraft:block", "pools": [], "random_sequence": f"{MOD_ID}:blocks/{name}"}
                else:
                    # Third-party ore: TRANSFORM THAT MOD'S OWN TABLE, exactly as we do for vanilla.
                    #
                    # This replaced "write our own in the vanilla iron_ore shape", which was correct
                    # only while zinc was the only modded ore, because Create's zinc table IS that
                    # shape. Mythic Metals' are not: set_count uniform 1-2 on the raw drop (so our
                    # own table would give HALF the yield), bonus_rolls, and rare secondary drops
                    # behind their own mythicmetals:random_chance_with_luck condition. Writing our
                    # own would be a visible balance break across every variant. All three mods we
                    # cover are MIT, and we credit them.
                    #
                    # Hard error rather than a fallback if the jar is missing: silently shipping a
                    # table with the wrong yield is exactly the class of bug this project keeps
                    # finding, and a generator run is a dev-time step where failing loudly is free.
                    mod_jar_path = MOD_JARS.get(mod)
                    if not mod_jar_path or not os.path.exists(mod_jar_path):
                        raise SystemExit(
                            f"  !! cannot generate the loot table for {name}: the {mod} jar is "
                            f"required to transform its own table and was not found at "
                            f"{mod_jar_path}. Set the matching *_JAR environment variable."
                        )
                    with assetgen.open_jar(mod_jar_path) as mod_zip:
                        loot_path = f"data/{mod}/loot_table/blocks/{vanilla}.json"
                        try:
                            with mod_zip.open(loot_path) as handle:
                                table = json.load(handle)
                        except KeyError:
                            raise SystemExit(f"  !! {mod} jar has no {loot_path} (needed by {name})")
                    silk_touch_to(table, vanilla_id, our_id, name, BAND)
                    # Non-Silk-Touch drops run the source ore's own table, so pack edits to it carry over.
                    table = defer_to_source(table, vanilla_id, our_id, "value")
                    table["random_sequence"] = f"{MOD_ID}:blocks/{name}"
                # The source ore's own smelting and blasting recipes, taking the variant: written beside
                # its loot table, under the same conditions, so it exists exactly where the variant does.
                recipes = parity.cooking_copies(CLIENT_JAR if mod is None else MOD_JARS[mod], vanilla_id, our_id, name)
                if gate:
                    # Both loaders' conditions keep it inert without the mods of its gate (the
                    # one that places its stone, the ore's own); each loader ignores the other
                    # keys. NEVER neoforge:item_exists - removed at 26.2. A variant in a stone another
                    # mod places tests for its own block, which exists only with all of them.
                    conditions = {
                        "fabric:load_conditions": [
                            {"condition": "fabric:registry_contains", "registry": "minecraft:block",
                             "values": [our_id if host_cfg["placed_by"] or host_cfg["backported_by"] else vanilla_id]}
                        ],
                        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": m} for m in gate],
                    }
                    if "jeg" in gate:       # two mods have this id, one without ores (OreType.isLoaded)
                        conditions["neoforge:conditions"].append({"type": "neoforge:item_exists", "item": our_id})
                    table = {**conditions, **table}
                    modules = loot_modules(gate)
                    # Conditional table: goes to the loaders that can host every mod of its gate.
                    for module in modules:
                        write_json(os.path.join(conditional_data_dir(module, MOD_ID),
                                                "loot_table", "blocks", f"{name}.json"), table)
                        for stem, recipe in recipes.items():
                            write_json(os.path.join(conditional_data_dir(module, MOD_ID), "recipe", f"{stem}.json"),
                                       {**conditions, **recipe})
                else:
                    write_json(os.path.join(ours, "loot_table", "blocks", f"{name}.json"), table)
                    for stem, recipe in recipes.items():
                        write_json(os.path.join(ours, "recipe", f"{stem}.json"), recipe)

                # --- tags -------------------------------------------------------------------
                # A modded variant's block only exists when its mod is loaded, so its tag entries
                # are optional objects - a plain string would log a tag error without the mod.
                entry = {"id": our_id, "required": False} if gate else our_id
                mineable.append(entry)
                source_tags = modded_tool_tags if mod else vanilla_tool_tags
                for tag, members in source_tags.items():
                    if vanilla_id in members:
                        tool_tags.setdefault(tag, []).append(entry)
                # A mod's own tier tag can list the game's ores too (Silent Gear puts gold and redstone ore in
                # silentgear:needs_copper_tool), so it applies to every variant, as it does to the ore it stands in for.
                for tag_key, members in mod_own_tool_tags.items():
                    if vanilla_id in members:
                        foreign_tool_tags.setdefault(tag_key, []).append(entry)
                # An ore its own mod keeps out of every convention tag (a trap meant to pass for
                # diamond) stays out of them as a variant too: an ore finder would give it away.
                untagged = ore.get("untagged", False)
                if untagged:
                    untagged_ids.add(our_id)
                if not untagged:
                    conv_block.setdefault(ore["name"], []).append(entry)
                    conv_item.setdefault(ore["name"], []).append(entry)
                # Every other tag the source ore is in, as reviewed in source_tags.json: piglins guard a
                # gold variant, the drills of Tech Reborn and Mythic Metals mine it. Not for an ore its
                # own mod keeps out of every convention tag ("untagged").
                if not ore.get("untagged", False):
                    parity.add_tag_entries(copied_tags, tags_of_sources.tags_for(vanilla_id), entry)
                # TAG PARITY with the ore we stand in for: every c:ores/<x> tag its counterpart is in,
                # read from that mod's own jar. The name-keyed tag above stays, so nothing a published
                # release put into a tag is ever taken back out, but on its own it was WRONG for every
                # prefixed name: energized_tin sat in c:ores/energized_tin and never c:ores/tin, so a
                # machine matching c:ores/tin refused a silk-touched variant. It also misses ores the
                # source mod lists twice (Extreme Reactors' yellorite is c:ores/uranium as well).
                if mod:
                    for kind, target in (("block", conv_block), ("item", conv_item)):
                        for tag_name in sorted(mod_ore_tags[kind].get(vanilla_id, ())):
                            if tag_name != ore["name"]:
                                target.setdefault(tag_name, []).append(entry)
                # c:ores_in_ground/<stone|deepslate|netherrack> - keyed on the ore we stand in for,
                # so consumers treat a variant exactly like its counterpart.
                # A cinnabar variant stands in no ground the tag names.
                if host_cfg["tier"] != "cinnabar" and not untagged:
                    # An End form has no ground tag: the convention names only stone, deepslate and netherrack.
                    ground = {"stone": "stone", "deepslate": "deepslate", "nether": "netherrack"}.get(source_tier)
                    if ground:
                        ores_in_ground.setdefault(ground, []).append(entry)

    # Tags MERGE with vanilla's by default (no "replace": true), so these add to the existing lists
    # rather than clobbering them. Getting this wrong would unregister 417 vanilla pickaxe entries.
    write_json(os.path.join(mc, "tags", "block", "mineable", "pickaxe.json"), {"values": mineable})
    for tag, values in tool_tags.items():
        write_json(os.path.join(mc, "tags", "block", f"{tag}.json"), {"values": values})
    # The source mods' own tier tags. These merge with that mod's file, and every entry is optional,
    # so the file is inert on an instance without the mod.
    for (namespace, tag), values in foreign_tool_tags.items():
        write_json(os.path.join(data_dir(namespace), "tags", "block", f"{tag}.json"),
                   {"values": values})

    all_ids = sorted((e for e in mineable if (e["id"] if isinstance(e, dict) else e) not in untagged_ids),
                     key=lambda e: e["id"] if isinstance(e, dict) else e)
    write_json(os.path.join(conv, "tags", "block", "ores.json"), {"values": all_ids})
    write_json(os.path.join(conv, "tags", "item", "ores.json"), {"values": all_ids})
    for ore, values in conv_block.items():
        write_json(os.path.join(conv, "tags", "block", "ores", f"{ore}.json"), {"values": values})
    for ore, values in conv_item.items():
        write_json(os.path.join(conv, "tags", "item", "ores", f"{ore}.json"), {"values": values})
    tags_of_sources.check()
    for (kind, tag), values in sorted(copied_tags.items()):
        namespace, path = tag.split(":", 1)
        write_json(os.path.join(data_dir(namespace), "tags", kind, f"{path}.json"), {"values": values})
    for ground, values in ores_in_ground.items():
        write_json(
            os.path.join(conv, "tags", "block", "ores_in_ground", f"{ground}.json"),
            {"values": values},
        )
    # LushCavesInjector points the Lush Caves clay and moss patches at these: the vanilla tag plus
    # every ore. The vanilla tags themselves stay untouched, because bone meal on moss reads
    # #moss_replaceable and must not start eating ore.
    ours = data_dir(MOD_ID)
    for name, vanilla_tag in (("lush_clay_replaceable", "#minecraft:lush_ground_replaceable"),
                              ("lush_moss_replaceable", "#minecraft:moss_replaceable")):
        write_json(os.path.join(ours, "tags", "block", f"{name}.json"),
                   {"values": [vanilla_tag, {"id": "#c:ores", "required": False}]})

    # Vanilla Backport's Sulfur Caves: the mirrored cinnabar veins, attached on NeoForge by biome
    # modifier (Fabric attaches them in code, from CinnabarVeins), and the tag no ore may touch.
    written, report = cinnabar.write(
        variants(), variant_name, gate_of, {"minecraft": CLIENT_JAR, **MOD_JARS}, data_dir(MOD_ID),
        lambda gate: os.path.join(conditional_data_dir("neoforge", MOD_ID), "neoforge", "biome_modifier")
        if "neoforge" in loot_modules(gate) else None,
        "neoforge:add_features", "#c:is_cave", "neoforge:conditions")
    print(f"  cinnabar: {len(written)} mirrored veins, Sulfur Caves only")
    for line in report:
        print("    " + line)

    print(f"  {len(mineable)} loot tables")
    print(f"  tags: mineable/pickaxe, {', '.join(sorted(tool_tags))}, "
          f"c:ores (+{len(conv_block)} per-ore), c:ores_in_ground ({', '.join(sorted(ores_in_ground))})")


def generate_textures():
    try:
        from PIL import Image
    except ImportError:
        sys.exit("Pillow is required for --textures. Run this with 'py -3.14'.")

    if not os.path.exists(CLIENT_JAR):
        sys.exit(f"Client jar not found at {CLIENT_JAR}")

    # Into the shared pool: every band's models read the overlays from there.
    band_textures = os.path.join(assets_dir(), "textures", "block")
    out_dir = POOL
    os.makedirs(out_dir, exist_ok=True)

    # Each overlay is diffed against its OWN base: overworld ores against stone, nether ores against
    # netherrack. Diffing nether gold against stone would keep almost every pixel and produce a
    # texture that hides the host stone entirely. Modded ore textures come from THEIR jar.
    needed = {}
    for ore in ORE_DEFS:
        if ore.get("mod") and not os.path.exists(MOD_JARS.get(ore["mod"], "")):
            print(f"  !! {ore['mod']} jar not found - skipping {ore['overlay']}_overlay extraction")
            continue
        needed[ore["overlay"]] = (ore["source"], ore["base"], ore.get("mod"), ore.get("texture_dir", ""))

    # The scratch file a source texture is written to. NAMESPACED BY MOD, because a source file name
    # is NOT unique across mods: Tech Reborn and Occultism both ship silver_ore.png, and Tech Reborn
    # and Modern Industrialization both ship lead_ore.png and tin_ore.png. Keyed on the bare file
    # name, the second jar read silently overwrote the first and BOTH overlays were then derived
    # from whichever mod happened to be read last. The basename is taken because a source may carry
    # a subfolder (Immersive Engineering keeps its ore art under block/metal/).
    def scratch(source, mod):
        return f"{mod}__{os.path.basename(source)}.png" if mod else f"{source}.png"

    with tempfile.TemporaryDirectory() as tmp:
        with assetgen.open_jar(CLIENT_JAR) as jar:
            wanted = ({f"{s}.png" for s, _, m, _d in needed.values() if not m}
                      | {f"{b}.png" for _, b, _, _d in needed.values()})
            for filename in sorted(wanted):
                member = f"assets/minecraft/textures/block/{filename}"
                with jar.open(member) as src, open(os.path.join(tmp, filename), "wb") as dst:
                    dst.write(src.read())
        modded_sources = {(s, m, d) for s, _, m, d in needed.values() if m}
        for needed_mod in sorted({m for _s, m, _d in modded_sources}):
            if not os.path.exists(MOD_JARS.get(needed_mod, "")):
                continue
            with zipfile.ZipFile(MOD_JARS[needed_mod]) as create_jar:
                for source, mod, subdir in sorted(e for e in modded_sources if e[1] == needed_mod):
                    folder = f"{subdir}/" if subdir else ""
                    member = f"assets/{mod}/textures/block/{folder}{source}.png"
                    try:
                        data = create_jar.read(member)
                    except KeyError:
                        # Not every source is a plain sprite in its mod's jar. Cobblemon draws its
                        # evolution stone ores from elsewhere and their overlays are precomposited by
                        # hand anyway, so a miss here is a skip and a line, not a dead run.
                        print(f"  !! {member} is not in the {mod} jar - skipped")
                        continue
                    with open(os.path.join(tmp, scratch(source, mod)), "wb") as dst:
                        dst.write(data)

        for overlay_name, (source, base_name, _mod, _subdir) in sorted(needed.items()):
            # NEVER overwrite an overlay that already exists. Most of them have been hand cleaned
            # after extraction, and silently replacing that work with a fresh machine diff is a
            # one-way loss - the old behaviour made --textures a destructive flag nobody could run
            # safely. Delete the PNG to force a re-extraction of that one. (Carried over from the
            # 1.20.1 branch, which got this guard first.)
            if texture_path(band_textures, f"{overlay_name}_overlay.png"):
                continue
            if not os.path.exists(os.path.join(tmp, scratch(source, _mod))):
                continue                    # its source was not in the jar; already reported above
            base = Image.open(os.path.join(tmp, f"{base_name}.png")).convert("RGBA")
            ore_img = Image.open(os.path.join(tmp, scratch(source, _mod))).convert("RGBA")
            if ore_img.size != base.size:
                print(f"  !! {source}.png is {ore_img.size}, {base_name} is {base.size} - skipped")
                continue

            overlay = Image.new("RGBA", ore_img.size, (0, 0, 0, 0))
            kept = 0
            for y in range(ore_img.height):
                for x in range(ore_img.width):
                    pixel = ore_img.getpixel((x, y))
                    reference = base.getpixel((x, y))
                    if sum(abs(a - b) for a, b in zip(pixel[:3], reference[:3])) > THRESHOLD:
                        overlay.putpixel((x, y), pixel)
                        kept += 1

            overlay.save(os.path.join(out_dir, f"{overlay_name}_overlay.png"))
            print(f"  {overlay_name}_overlay.png  {kept}/{ore_img.width * ore_img.height} px kept"
                  f"  (from {source} over {base_name})")


OVERWORLD_HOSTS = ["granite", "diorite", "andesite", "tuff", "dripstone", "cinnabar"]
NETHER_HOSTS = ["basalt", "blackstone"]


def _table(hosts, rows):
    """A markdown table: one column per host, one row per (label, {host: block id})."""
    out = ["| | " + " | ".join(hosts) + " |",
           "|---|" + "---|" * len(hosts)]
    for label, ids in rows:
        cells = [f"`{ids[h]}`" if h in ids else " " for h in hosts]
        out.append(f"| {label} | " + " | ".join(cells) + " |")
    return out


def _block_list():
    """The full block list, grouped by the mod that owns the ore.

    GENERATED rather than hand written, and that is the point. The list ran to 295 ids across twelve
    sources while the README still said 64, because nothing forced the two to agree. Anything here
    that a human would have to retype when an ore is added belongs in this function instead.
    """
    # source mod id (None = vanilla) -> list of (ore def, {host: block id}), in ORE_DEFS order
    grouped = {}
    for host, host_cfg, ore, _vanilla, _tier in variants():
        if host_cfg["placed_by"]:
            continue
        entry = grouped.setdefault(ore.get("mod"), {}).setdefault(id(ore), (ore, {}))
        entry[1][host] = variant_name(host, ore)

    order = [None] + [m for m in MODS if m in grouped]
    unknown = [m for m in grouped if m is not None and m not in MODS]
    if unknown:
        raise SystemExit(f"ORE_DEFS names mod(s) missing from MODS: {sorted(unknown)}")

    own = sum(1 for _h, c, _o, _s, _t in variants() if not c["placed_by"])
    lines = [f"**{own} blocks** in the game's own rock, in the `{MOD_ID}` namespace.", ""]
    for mod in order:
        if mod not in grouped:
            continue
        entries = list(grouped[mod].values())
        if mod is None:
            heading, note = "Vanilla", ""
        else:
            heading = MODS[mod]["display"]
            note = f", requires `{mod}`"

        for hosts, suffix in ((OVERWORLD_HOSTS, "Overworld"), (NETHER_HOSTS, "Nether")):
            rows = [(title(ore["name"]), {h: i for h, i in ids.items() if h in hosts})
                    for ore, ids in entries]
            rows = [r for r in rows if r[1]]
            if not rows:
                continue
            used = [h for h in hosts if any(h in ids for _l, ids in rows)]
            lines.append(f"**{heading}, {suffix}{note}**")
            lines.append("")
            lines += _table(used, rows)
            lines.append("")
    return lines + _loader_counts()


def _loader_counts():
    """How many blocks each loader can actually reach, from the same per-version mod/loader matrix
    that decides where the conditional loot tables ship.

    Derived rather than written down because it is the single most version-specific fact in this
    README: which mods have a build for a given loader flips between Minecraft versions, and a
    number copied forward from another branch is wrong without looking wrong.
    """
    per_mod = {}
    for _host, cfg, ore, _v, _t in variants():
        if cfg["placed_by"]:
            continue
        per_mod[ore.get("mod")] = per_mod.get(ore.get("mod"), 0) + 1
    vanilla = per_mod.pop(None, 0)

    rows = []
    for loader in ("fabric", "neoforge"):
        total = vanilla
        available = []
        for mod, count in per_mod.items():
            modules = CONDITIONAL_LOOT_MODULES_BY_MOD.get(mod, DEFAULT_CONDITIONAL_LOOT_MODULES)
            if loader in modules:
                total += count
                available.append(MODS[mod]["display"])
        rows.append((loader, total, sorted(available)))

    lines = [
        "A variant is registered only when the mod that owns its ore is installed, so how many of",
        "these you can actually see depends on which mods have a build for your loader at this",
        "Minecraft version:",
        "",
        "| Loader | Blocks | Supported mods available here |",
        "|---|---|---|",
    ]
    # Spelled out rather than capitalize()d: that would give "Neoforge".
    display = {"fabric": "Fabric", "neoforge": "NeoForge"}
    for loader, total, available in rows:
        names = ", ".join(available) if available else "none at this Minecraft version"
        lines.append(f"| {display[loader]} | {total} | {names} |")
    return lines + [
        "",
        "The registered block set is derived from which mods are loaded rather than from config, so",
        "a client and a server running the same mods always agree and nobody is kicked on join.",
        "",
    ]


def _overlay_list():
    """Every overlay texture a resource pack would need to replace, and how many there are."""
    overlays = all_overlay_keys()
    return [
        f"Every variant of one ore shares a single overlay texture, so covering all "
        f"{len(list(variants()))} blocks takes **{len(overlays)} PNG files**:",
        "",
        "```",
        f"assets/{MOD_ID}/textures/block/<ore>_overlay.png",
        "```",
        "",
        "where `<ore>` is one of:",
        "",
    ] + ["".join(f"`{o}` " for o in overlays).strip(), ""]


def _credits():
    """Attribution for the derived overlay art, per mod, with the licence read from its own jar."""
    used = {ore.get("mod") for ore in ORE_DEFS} - {None}
    lines = [
        "The vanilla ore overlays are derived from Minecraft's own textures and remain Mojang's",
        "property. Each supported mod's overlay is derived from that mod's own ore texture, so it",
        "is theirs and is used under the licence shown:",
        "",
        "| Mod | Author | Licence |",
        "|---|---|---|",
    ]
    for mod in MODS:
        if mod not in used:
            continue
        info = MODS[mod]
        # A bare "-" for an unstated author. A dash is normally banned from public-facing text, but
        # a column rule / not-applicable marker inside a markdown table is the documented exception.
        # A mod whose permission was given on the condition of a credit WITH A LINK BACK carries
        # a 'link'; its name is then rendered as one. Immersive Engineering is the case this exists
        # for, and the condition is binding, so do not drop the link when editing this table.
        name = f"[{info['display']}]({info['link']})" if info.get("link") else info["display"]
        lines.append(f"| {name} | {info['author'] or '-'} | {info['licence']} |")
    return lines + [""]


def generate_readme():
    """Rewrites the generated sections of README.md in place, leaving the prose alone.

    Only the regions between the markers are touched, so hand-written explanation survives. A
    marker that goes missing is an error rather than a silent no-op: the failure mode otherwise is
    a README that quietly stops being updated, which is exactly how it came to claim 64 blocks.
    """
    path = os.path.join(repo_root(), "README-%s.md" % BAND)
    with open(path, encoding="utf-8") as handle:
        text = handle.read()

    sections = {
        "block-list": _block_list(),
        "modded-stone-list": placed.modded_stone_list(HOSTS, STONE_MODS, MODS, cinnabar.FAMILY),
        "overlay-list": _overlay_list(),
        "credits": _credits(),
    }
    assert_no_dashes(((name, line) for name, lines in sections.items() for line in lines),
                     "README lines")
    for name, lines in sections.items():
        begin, end = f"<!-- BEGIN GENERATED {name} -->", f"<!-- END GENERATED {name} -->"
        if begin not in text or end not in text:
            raise SystemExit(f"README.md is missing the '{name}' markers")
        head, rest = text.split(begin, 1)
        _stale, tail = rest.split(end, 1)
        text = head + begin + "\n" + "\n".join(lines).rstrip() + "\n" + end + tail

    with open(path, "w", encoding="utf-8", newline="") as handle:
        handle.write(text)
    print(f"  README.md: {len(list(variants()))} blocks, "
          f"{len(all_overlay_keys())} overlays, "
          f"{len({o.get('mod') for o in ORE_DEFS} - {None})} mods credited")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--textures",
        action="store_true",
        help="also re-extract the overlay PNGs (DESTRUCTIVE: overwrites hand-cleaned art)",
    )
    args = parser.parse_args()

    print("Generating client assets...")
    generate_json()
    print("Generating loot tables and tags...")
    generate_data()
    # Ids an earlier release registered and this one no longer builds: placeholders drawn as their stone.
    print(f"  retired ids: {retired.write(os.path.join(os.path.dirname(os.path.abspath(__file__)), "retired_ids.json"), HOSTS, assets_dir(), resources_dir())} placeholders")
    # Every variant's id for the Java side, and the shipped ids 6.0.0 renamed (aliased on load).
    print(f"  renamed ids: {renamed.write(HOSTS, list(variants()), os.path.join(os.path.dirname(os.path.abspath(__file__)), "retired_ids.json"), resources_dir())} aliased")
    assetgen.drop_old()
    print("Updating README...")
    generate_readme()
    print(f"  THIRD_PARTY_ART.txt: {assetgen.write_art_notice(os.path.join(resources_dir(), 'THIRD_PARTY_ART.txt'), ORE_DEFS, MODS)} mods")
    print("Generating the Java tables...")
    cases = placed.write_java(HOSTS, os.path.dirname(HOST_TABLE), os.path.join(repo_root(), "cloth-config", "src", BAND, "java", "com", "chillpavz", MOD_ID, "config",
                     "SeamlessOresConfigData.java"), STONE_LOADERS)
    print(f"  Java: modded pairs for {cases} stones, the shared geology rule, {len(HOSTS)} host switches")

    if args.textures:
        print("Extracting overlay textures...")
        generate_textures()
    else:
        print("Skipped textures (pass --textures to regenerate; it overwrites hand edits).")


if __name__ == "__main__":
    main()
