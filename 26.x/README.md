# Seamless Ores

Ore blocks whose background matches the stone they generate in. Granite, diorite, andesite and tuff
variants for every overworld ore, dripstone variants for the ore that dripstone caves wrap in their
walls, basalt and blackstone in the Nether, and the same treatment for the ores of thirteen other mods.

**It adds almost no ore.** The same veins, in the same places, drawn to fit their surroundings.
Two config gated exceptions add ore: the Nether variants, and a few rare ores in the cinnabar of the
Sulfur Caves (26.2 and up).
Lush Caves go the other way: ore left bare in a clay floor or a moss carpet becomes clay or moss,
which removes a little ore there. That is config gated too, and bone meal on moss works exactly as
in vanilla. The Sulfur Caves stay bare the same way: no ore, and none of the large copper and iron
veins, sits in or against their sulfur and cinnabar, which removes ore there (config gated, 26.2 and
up).

| | |
|---|---|
| Minecraft | 26.1, 26.1.1, 26.1.2, 26.2 and 26.3 in one jar per loader, 26.4 and 26.4.1 in another |
| Loaders | Fabric, NeoForge, Quilt (untested) |
| Wiki | https://chillpavz.com/seamless-ores |
| Licence | All Rights Reserved, see `LICENSE` |

An original mod. Not a fork or a port of any other project.

Which third-party mods have a build differs between these Minecraft versions, and a mod's variants
stay inert until it is installed. The block table further down lists, per version and loader, which
of them a player can actually see.

## Companion resource pack

**Seamless Glowing Ores** makes every ore glow, with an optional connected outline that joins
touching ore of the same type across different host stones.

## Block list

<details>
<summary>Show the full block list</summary>

<!-- BEGIN GENERATED block-list -->
**1304 blocks** in the `seamlessores` namespace.

**Vanilla, Overworld**

| | granite | diorite | andesite | tuff | dripstone | cinnabar |
|---|---|---|---|---|---|---|
| Coal | `granite_coal_ore` | `diorite_coal_ore` | `andesite_coal_ore` | `tuff_coal_ore` | `dripstone_coal_ore` |   |
| Iron | `granite_iron_ore` | `diorite_iron_ore` | `andesite_iron_ore` | `tuff_iron_ore` | `dripstone_iron_ore` | `cinnabar_iron_ore` |
| Copper | `granite_copper_ore` | `diorite_copper_ore` | `andesite_copper_ore` | `tuff_copper_ore` | `dripstone_copper_ore` |   |
| Gold | `granite_gold_ore` | `diorite_gold_ore` | `andesite_gold_ore` | `tuff_gold_ore` | `dripstone_gold_ore` | `cinnabar_gold_ore` |
| Lapis Lazuli | `granite_lapis_ore` | `diorite_lapis_ore` | `andesite_lapis_ore` | `tuff_lapis_ore` | `dripstone_lapis_ore` |   |
| Diamond | `granite_diamond_ore` | `diorite_diamond_ore` | `andesite_diamond_ore` | `tuff_diamond_ore` | `dripstone_diamond_ore` |   |
| Emerald | `granite_emerald_ore` | `diorite_emerald_ore` | `andesite_emerald_ore` | `tuff_emerald_ore` | `dripstone_emerald_ore` |   |
| Redstone | `granite_redstone_ore` | `diorite_redstone_ore` | `andesite_redstone_ore` | `tuff_redstone_ore` | `dripstone_redstone_ore` | `cinnabar_redstone_ore` |

**Vanilla, Nether**

| | basalt | blackstone |
|---|---|---|
| Gold | `basalt_nether_gold_ore` | `blackstone_nether_gold_ore` |
| Quartz | `basalt_nether_quartz_ore` | `blackstone_nether_quartz_ore` |

**Create, Overworld, requires `create`**

| | granite | diorite | andesite | tuff | dripstone | cinnabar |
|---|---|---|---|---|---|---|
| Zinc | `granite_create_zinc_ore` | `diorite_create_zinc_ore` | `andesite_create_zinc_ore` | `tuff_create_zinc_ore` | `dripstone_create_zinc_ore` | `cinnabar_create_zinc_ore` |

**Create: New Age, Overworld, requires `create_new_age`**

| | granite |
|---|---|
| Thorium | `granite_create_new_age_thorium_ore` |

**Create: TFMG, Overworld, requires `tfmg`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Lead | `granite_tfmg_lead_ore` | `diorite_tfmg_lead_ore` | `andesite_tfmg_lead_ore` | `tuff_tfmg_lead_ore` | `dripstone_tfmg_lead_ore` |
| Lithium | `granite_tfmg_lithium_ore` |   |   | `tuff_tfmg_lithium_ore` |   |

**Dense Mekanism, Overworld, requires `densemekanism`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Dense Fluorite | `granite_densemekanism_dense_fluorite_ore` |   |   | `tuff_densemekanism_dense_fluorite_ore` | `dripstone_densemekanism_dense_fluorite_ore` |
| Dense Lead | `granite_densemekanism_dense_lead_ore` | `diorite_densemekanism_dense_lead_ore` | `andesite_densemekanism_dense_lead_ore` | `tuff_densemekanism_dense_lead_ore` | `dripstone_densemekanism_dense_lead_ore` |
| Dense Tin | `granite_densemekanism_dense_tin_ore` |   |   |   |   |
| Dense Uranium | `granite_densemekanism_dense_uranium_ore` | `diorite_densemekanism_dense_uranium_ore` | `andesite_densemekanism_dense_uranium_ore` | `tuff_densemekanism_dense_uranium_ore` | `dripstone_densemekanism_dense_uranium_ore` |

**Energized Power, Overworld, requires `energizedpower`**

| | granite |
|---|---|
| Tin | `granite_energizedpower_tin_ore` |

**Mythic Metals, Overworld, requires `mythicmetals`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Adamantite | `granite_mythicmetals_adamantite_ore` | `diorite_mythicmetals_adamantite_ore` |   | `tuff_mythicmetals_adamantite_ore` |   |
| Carmot | `granite_mythicmetals_carmot_ore` | `diorite_mythicmetals_carmot_ore` |   |   |   |
| Morkite | `granite_mythicmetals_morkite_ore` |   |   | `tuff_mythicmetals_morkite_ore` |   |
| Mythril | `granite_mythicmetals_mythril_ore` | `diorite_mythicmetals_mythril_ore` |   | `tuff_mythicmetals_mythril_ore` |   |
| Runite | `granite_mythicmetals_runite_ore` | `diorite_mythicmetals_runite_ore` |   |   |   |
| Manganese | `granite_mythicmetals_manganese_ore` | `diorite_mythicmetals_manganese_ore` | `andesite_mythicmetals_manganese_ore` |   | `dripstone_mythicmetals_manganese_ore` |
| Quadrillum | `granite_mythicmetals_quadrillum_ore` | `diorite_mythicmetals_quadrillum_ore` |   |   |   |
| Silver | `granite_mythicmetals_silver_ore` | `diorite_mythicmetals_silver_ore` | `andesite_mythicmetals_silver_ore` |   |   |
| Starrite | `granite_mythicmetals_starrite_ore` | `diorite_mythicmetals_starrite_ore` |   |   |   |
| Tin | `granite_mythicmetals_tin_ore` |   |   |   |   |
| Aquarium |   |   | `andesite_mythicmetals_aquarium_ore` |   |   |
| Banglum |   |   | `andesite_mythicmetals_banglum_ore` |   |   |
| Kyber |   |   | `andesite_mythicmetals_kyber_ore` |   | `dripstone_mythicmetals_kyber_ore` |
| Orichalcum |   |   | `andesite_mythicmetals_orichalcum_ore` |   |   |
| Prometheum |   |   |   | `tuff_mythicmetals_prometheum_ore` |   |
| Unobtainium |   |   |   | `tuff_mythicmetals_unobtainium_ore` |   |

**Mythic Metals, Nether, requires `mythicmetals`**

| | basalt | blackstone |
|---|---|---|
| Banglum | `basalt_mythicmetals_nether_banglum_ore` | `blackstone_mythicmetals_nether_banglum_ore` |
| Midas Gold | `basalt_mythicmetals_midas_gold_ore` | `blackstone_mythicmetals_midas_gold_ore` |
| Palladium | `basalt_mythicmetals_palladium_ore` | `blackstone_mythicmetals_palladium_ore` |
| Stormyx | `basalt_mythicmetals_stormyx_ore` |   |

**Mythic Upgrades, Overworld, requires `mythicupgrades`**

| | granite | diorite | andesite | tuff |
|---|---|---|---|---|
| Aquamarine | `granite_mythicupgrades_aquamarine_ore` |   |   |   |
| Citrine | `granite_mythicupgrades_citrine_ore` | `diorite_mythicupgrades_citrine_ore` | `andesite_mythicupgrades_citrine_ore` | `tuff_mythicupgrades_citrine_ore` |
| Topaz | `granite_mythicupgrades_topaz_ore` |   |   |   |
| Necoium | `granite_mythicupgrades_necoium_ore` |   |   | `tuff_mythicupgrades_necoium_ore` |

**Mythic Upgrades, Nether, requires `mythicupgrades`**

| | basalt | blackstone |
|---|---|---|
| Ruby | `basalt_mythicupgrades_ruby_ore` | `blackstone_mythicupgrades_ruby_ore` |
| Sapphire | `basalt_mythicupgrades_sapphire_ore` | `blackstone_mythicupgrades_sapphire_ore` |

**Powah, Overworld, requires `powah`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Uraninite | `granite_powah_uraninite_ore` | `diorite_powah_uraninite_ore` | `andesite_powah_uraninite_ore` | `tuff_powah_uraninite_ore` | `dripstone_powah_uraninite_ore` |
| Uraninite Poor | `granite_powah_uraninite_poor_ore` | `diorite_powah_uraninite_poor_ore` | `andesite_powah_uraninite_poor_ore` | `tuff_powah_uraninite_poor_ore` | `dripstone_powah_uraninite_poor_ore` |
| Uraninite Dense | `granite_powah_uraninite_dense_ore` | `diorite_powah_uraninite_dense_ore` | `andesite_powah_uraninite_dense_ore` | `tuff_powah_uraninite_dense_ore` | `dripstone_powah_uraninite_dense_ore` |

**Silent Gear, Overworld, requires `silentgear`**

| | tuff |
|---|---|
| Bort | `tuff_silentgear_bort_ore` |

**Silent's Gems, Overworld, requires `silentgems`**

| | granite | diorite | andesite | tuff | cinnabar |
|---|---|---|---|---|---|
| Garnet | `granite_silentgems_garnet_ore` |   |   |   |   |
| Heliodor | `granite_silentgems_heliodor_ore` |   |   |   |   |
| Aquamarine | `granite_silentgems_aquamarine_ore` |   |   |   |   |
| Citrine | `granite_silentgems_citrine_ore` | `diorite_silentgems_citrine_ore` | `andesite_silentgems_citrine_ore` | `tuff_silentgems_citrine_ore` |   |
| Topaz | `granite_silentgems_topaz_ore` |   |   |   |   |
| Silver | `granite_silentgems_silver_ore` | `diorite_silentgems_silver_ore` | `andesite_silentgems_silver_ore` | `tuff_silentgems_silver_ore` | `cinnabar_silentgems_silver_ore` |
| Carnelian |   |   | `andesite_silentgems_carnelian_ore` | `tuff_silentgems_carnelian_ore` |   |
| Chaos |   |   | `andesite_silentgems_chaos_ore` | `tuff_silentgems_chaos_ore` |   |
| Turquoise |   |   | `andesite_silentgems_turquoise_ore` | `tuff_silentgems_turquoise_ore` |   |
| Black Diamond |   |   |   | `tuff_silentgems_black_diamond_ore` |   |
| White Diamond |   |   |   | `tuff_silentgems_white_diamond_ore` |   |
| Opal |   |   |   | `tuff_silentgems_opal_ore` |   |

**Silent's Gems, Nether, requires `silentgems`**

| | basalt | blackstone |
|---|---|---|
| Carnelian | `basalt_silentgems_nether_carnelian_ore` | `blackstone_silentgems_nether_carnelian_ore` |
| Citrine | `basalt_silentgems_nether_citrine_ore` | `blackstone_silentgems_nether_citrine_ore` |

**Things, Overworld, requires `things`**

| | diorite | tuff |
|---|---|---|
| Gleaming | `diorite_things_gleaming_ore` | `tuff_things_gleaming_ore` |

**Tech Reborn, Overworld, requires `techreborn`**

| | granite | diorite | andesite | tuff | dripstone | cinnabar |
|---|---|---|---|---|---|---|
| Bauxite | `granite_techreborn_bauxite_ore` | `diorite_techreborn_bauxite_ore` | `andesite_techreborn_bauxite_ore` | `tuff_techreborn_bauxite_ore` | `dripstone_techreborn_bauxite_ore` |   |
| Galena | `granite_techreborn_galena_ore` | `diorite_techreborn_galena_ore` | `andesite_techreborn_galena_ore` | `tuff_techreborn_galena_ore` | `dripstone_techreborn_galena_ore` | `cinnabar_techreborn_galena_ore` |
| Lead | `granite_techreborn_lead_ore` | `diorite_techreborn_lead_ore` | `andesite_techreborn_lead_ore` | `tuff_techreborn_lead_ore` | `dripstone_techreborn_lead_ore` | `cinnabar_techreborn_lead_ore` |
| Silver | `granite_techreborn_silver_ore` | `diorite_techreborn_silver_ore` | `andesite_techreborn_silver_ore` | `tuff_techreborn_silver_ore` |   | `cinnabar_techreborn_silver_ore` |
| Tin | `granite_techreborn_tin_ore` |   |   |   |   |   |
| Uranium | `granite_techreborn_uranium_ore` | `diorite_techreborn_uranium_ore` | `andesite_techreborn_uranium_ore` | `tuff_techreborn_uranium_ore` | `dripstone_techreborn_uranium_ore` |   |
| Pyrite |   |   |   |   |   | `cinnabar_techreborn_pyrite_ore` |
| Sphalerite |   |   |   |   |   | `cinnabar_techreborn_sphalerite_ore` |

**Tech Reborn, Nether, requires `techreborn`**

| | basalt | blackstone |
|---|---|---|
| Pyrite | `basalt_techreborn_pyrite_ore` | `blackstone_techreborn_pyrite_ore` |
| Sphalerite | `basalt_techreborn_sphalerite_ore` | `blackstone_techreborn_sphalerite_ore` |
| Cinnabar | `basalt_techreborn_cinnabar_ore` | `blackstone_techreborn_cinnabar_ore` |

**Occultism, Overworld, requires `occultism`**

| | granite | diorite | andesite | tuff | cinnabar |
|---|---|---|---|---|---|
| Silver | `granite_occultism_silver_ore` | `diorite_occultism_silver_ore` | `andesite_occultism_silver_ore` | `tuff_occultism_silver_ore` | `cinnabar_occultism_silver_ore` |

**Ice and Fire, Overworld, requires `iceandfire`**

| | granite | diorite | andesite | tuff |
|---|---|---|---|---|
| Silver | `granite_iceandfire_silver_ore` | `diorite_iceandfire_silver_ore` | `andesite_iceandfire_silver_ore` | `tuff_iceandfire_silver_ore` |

**Mystical Agriculture, Overworld, requires `mysticalagriculture`**

| | granite | diorite | tuff |
|---|---|---|---|
| Prosperity | `granite_mysticalagriculture_prosperity_ore` | `diorite_mysticalagriculture_prosperity_ore` |   |
| Inferium |   |   | `tuff_mysticalagriculture_inferium_ore` |

**Theurgy, Overworld, requires `theurgy`**

| | andesite | tuff |
|---|---|---|
| Sal Ammoniac | `andesite_theurgy_sal_ammoniac_ore` | `tuff_theurgy_sal_ammoniac_ore` |

**EvilCraft, Overworld, requires `evilcraft`**

| | andesite | tuff |
|---|---|---|
| Dark | `andesite_evilcraft_dark_ore` | `tuff_evilcraft_dark_ore` |

**BetterNether, Nether, requires `betternether`**

| | basalt | blackstone |
|---|---|---|
| Cincinnasite | `basalt_betternether_cincinnasite_ore` | `blackstone_betternether_cincinnasite_ore` |
| Nether Ruby | `basalt_betternether_nether_ruby_ore` | `blackstone_betternether_nether_ruby_ore` |

**Dense Ores, Overworld, requires `denseores`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Dense Copper | `granite_denseores_dense_copper_ore` | `diorite_denseores_dense_copper_ore` | `andesite_denseores_dense_copper_ore` | `tuff_denseores_dense_copper_ore` | `dripstone_denseores_dense_copper_ore` |
| Dense Iron | `granite_denseores_dense_iron_ore` | `diorite_denseores_dense_iron_ore` | `andesite_denseores_dense_iron_ore` | `tuff_denseores_dense_iron_ore` | `dripstone_denseores_dense_iron_ore` |
| Dense Gold | `granite_denseores_dense_gold_ore` | `diorite_denseores_dense_gold_ore` | `andesite_denseores_dense_gold_ore` | `tuff_denseores_dense_gold_ore` |   |
| Dense Lapis Lazuli | `granite_denseores_dense_lapis_ore` | `diorite_denseores_dense_lapis_ore` |   |   |   |
| Dense Redstone | `granite_denseores_dense_redstone_ore` | `diorite_denseores_dense_redstone_ore` | `andesite_denseores_dense_redstone_ore` | `tuff_denseores_dense_redstone_ore` |   |
| Dense Emerald | `granite_denseores_dense_emerald_ore` | `diorite_denseores_dense_emerald_ore` |   |   |   |
| Dense Coal |   |   |   | `tuff_denseores_dense_coal_ore` |   |
| Dense Diamond |   |   |   | `tuff_denseores_dense_diamond_ore` |   |

**Dense Ores, Nether, requires `denseores`**

| | basalt | blackstone |
|---|---|---|
| Dense Nether Gold | `basalt_denseores_dense_nether_gold_ore` | `blackstone_denseores_dense_nether_gold_ore` |
| Dense Nether Quartz | `basalt_denseores_dense_nether_quartz_ore` | `blackstone_denseores_dense_nether_quartz_ore` |
| Ancient Nether | `basalt_denseores_ancient_nether_ore` | `blackstone_denseores_ancient_nether_ore` |

**Railcraft Reborn, Overworld, requires `railcraft`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Lead | `granite_railcraft_lead_ore` | `diorite_railcraft_lead_ore` | `andesite_railcraft_lead_ore` | `tuff_railcraft_lead_ore` | `dripstone_railcraft_lead_ore` |
| Silver | `granite_railcraft_silver_ore` | `diorite_railcraft_silver_ore` | `andesite_railcraft_silver_ore` | `tuff_railcraft_silver_ore` |   |
| Tin | `granite_railcraft_tin_ore` |   |   |   |   |
| Zinc | `granite_railcraft_zinc_ore` | `diorite_railcraft_zinc_ore` | `andesite_railcraft_zinc_ore` | `tuff_railcraft_zinc_ore` | `dripstone_railcraft_zinc_ore` |
| Sulfur |   |   | `andesite_railcraft_sulfur_ore` | `tuff_railcraft_sulfur_ore` |   |

**Bronze, Overworld, requires `bronze`**

| | granite |
|---|---|
| Tin | `granite_bronze_tin_block_ore` |

**The Silver Age, Overworld, requires `thesilverage`**

| | granite | diorite | andesite | tuff |
|---|---|---|---|---|
| Silver | `granite_thesilverage_silver_ore` | `diorite_thesilverage_silver_ore` | `andesite_thesilverage_silver_ore` | `tuff_thesilverage_silver_ore` |

**The Lead Age, Overworld, requires `theleadage`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Lead | `granite_theleadage_lead_ore` | `diorite_theleadage_lead_ore` | `andesite_theleadage_lead_ore` | `tuff_theleadage_lead_ore` | `dripstone_theleadage_lead_ore` |

**Gems and Crystals, Overworld, requires `gemsandcrystals`**

| | granite | diorite | andesite | tuff |
|---|---|---|---|---|
| Amethyst | `granite_gemsandcrystals_amethyst_ore` |   | `andesite_gemsandcrystals_amethyst_ore` | `tuff_gemsandcrystals_amethyst_ore` |
| Quartz | `granite_gemsandcrystals_quartz_ore` | `diorite_gemsandcrystals_quartz_ore` | `andesite_gemsandcrystals_quartz_ore` | `tuff_gemsandcrystals_quartz_ore` |
| Topaz | `granite_gemsandcrystals_topaz_ore` |   |   |   |

**Stellaris, Overworld, requires `stellaris`**

| | diorite | andesite |
|---|---|---|
| Titanium | `diorite_stellaris_titanium_ore` | `andesite_stellaris_titanium_ore` |

**SimpleOres, Overworld, requires `simpleores`**

| | granite | diorite | tuff |
|---|---|---|---|
| Tin | `granite_simpleores_tin_ore` |   |   |
| Mythril | `granite_simpleores_mythril_ore` | `diorite_simpleores_mythril_ore` | `tuff_simpleores_mythril_ore` |
| Adamantium | `granite_simpleores_adamantium_ore` | `diorite_simpleores_adamantium_ore` | `tuff_simpleores_adamantium_ore` |

**SimpleOres, Nether, requires `simpleores`**

| | blackstone |
|---|---|
| Onyx | `blackstone_simpleores_onyx_ore` |

**Butchery, Overworld, requires `butchery`**

| | andesite | tuff |
|---|---|---|
| Sulfur | `andesite_butchery_sulfur_ore` | `tuff_butchery_sulfur_ore` |

**DarkBlades, Overworld, requires `darkblades`**

| | andesite | tuff |
|---|---|---|
| Dark | `andesite_darkblades_dark_ore` | `tuff_darkblades_dark_ore` |

**Treasure2, Overworld, requires `treasure2`**

| | granite | andesite |
|---|---|---|
| Topaz | `granite_treasure2_topaz_ore` |   |
| Onyx |   | `andesite_treasure2_onyx_ore` |

**Just Enough Guns, Overworld, requires `jeg`**

| | andesite | tuff |
|---|---|---|
| Brimstone | `andesite_jeg_brimstone_ore` |   |
| Scrap |   | `tuff_jeg_scrap_ore` |

**Electrodynamics, Overworld, requires `electrodynamics`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Aluminum | `granite_electrodynamics_aluminum_ore` | `diorite_electrodynamics_aluminum_ore` | `andesite_electrodynamics_aluminum_ore` | `tuff_electrodynamics_aluminum_ore` | `dripstone_electrodynamics_aluminum_ore` |
| Fluorite | `granite_electrodynamics_fluorite_ore` |   |   | `tuff_electrodynamics_fluorite_ore` | `dripstone_electrodynamics_fluorite_ore` |
| Lead | `granite_electrodynamics_lead_ore` | `diorite_electrodynamics_lead_ore` | `andesite_electrodynamics_lead_ore` | `tuff_electrodynamics_lead_ore` | `dripstone_electrodynamics_lead_ore` |
| Lithium | `granite_electrodynamics_lithium_ore` |   |   | `tuff_electrodynamics_lithium_ore` |   |
| Molybdenum | `granite_electrodynamics_molybdenum_ore` |   | `andesite_electrodynamics_molybdenum_ore` |   |   |
| Monazite | `granite_electrodynamics_monazite_ore` |   |   |   |   |
| Silver | `granite_electrodynamics_silver_ore` | `diorite_electrodynamics_silver_ore` | `andesite_electrodynamics_silver_ore` | `tuff_electrodynamics_silver_ore` |   |
| Thorium | `granite_electrodynamics_thorium_ore` |   |   |   |   |
| Tin | `granite_electrodynamics_tin_ore` |   |   |   |   |
| Uranium | `granite_electrodynamics_uranium_ore` | `diorite_electrodynamics_uranium_ore` | `andesite_electrodynamics_uranium_ore` | `tuff_electrodynamics_uranium_ore` | `dripstone_electrodynamics_uranium_ore` |
| Titanium |   | `diorite_electrodynamics_titanium_ore` | `andesite_electrodynamics_titanium_ore` |   |   |
| Vanadium |   | `diorite_electrodynamics_vanadium_ore` |   |   |   |
| Sulfur |   |   | `andesite_electrodynamics_sulfur_ore` | `tuff_electrodynamics_sulfur_ore` |   |
| Niter |   |   |   |   | `dripstone_electrodynamics_niter_ore` |
| Salt |   |   |   |   | `dripstone_electrodynamics_salt_ore` |
| Sylvite |   |   |   |   | `dripstone_electrodynamics_sylvite_ore` |

**Mekanism, Overworld, requires `mekanism`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Fluorite | `granite_mekanism_fluorite_ore` |   |   | `tuff_mekanism_fluorite_ore` | `dripstone_mekanism_fluorite_ore` |
| Lead | `granite_mekanism_lead_ore` | `diorite_mekanism_lead_ore` | `andesite_mekanism_lead_ore` | `tuff_mekanism_lead_ore` | `dripstone_mekanism_lead_ore` |
| Tin | `granite_mekanism_tin_ore` |   |   |   |   |
| Uranium | `granite_mekanism_uranium_ore` | `diorite_mekanism_uranium_ore` | `andesite_mekanism_uranium_ore` | `tuff_mekanism_uranium_ore` | `dripstone_mekanism_uranium_ore` |

**RFTools Base, Overworld, requires `rftoolsbase`**

| | granite | diorite |
|---|---|---|
| Dimensional Shard | `granite_rftoolsbase_dimensionalshard_overworld_ore` | `diorite_rftoolsbase_dimensionalshard_overworld_ore` |

**RFTools Base, Nether, requires `rftoolsbase`**

| | basalt | blackstone |
|---|---|---|
| Nether Dimensional Shard | `basalt_rftoolsbase_dimensionalshard_nether_ore` | `blackstone_rftoolsbase_dimensionalshard_nether_ore` |

**Werewolves: Become a Beast, Overworld, requires `werewolves`**

| | granite | diorite | andesite | tuff |
|---|---|---|---|---|
| Silver | `granite_werewolves_silver_ore` | `diorite_werewolves_silver_ore` | `andesite_werewolves_silver_ore` | `tuff_werewolves_silver_ore` |

**Allomancy, Overworld, requires `allomancy`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Aluminum | `granite_allomancy_aluminum_ore` | `diorite_allomancy_aluminum_ore` | `andesite_allomancy_aluminum_ore` | `tuff_allomancy_aluminum_ore` | `dripstone_allomancy_aluminum_ore` |
| Cadmium | `granite_allomancy_cadmium_ore` | `diorite_allomancy_cadmium_ore` | `andesite_allomancy_cadmium_ore` | `tuff_allomancy_cadmium_ore` | `dripstone_allomancy_cadmium_ore` |
| Lead | `granite_allomancy_lead_ore` | `diorite_allomancy_lead_ore` | `andesite_allomancy_lead_ore` | `tuff_allomancy_lead_ore` | `dripstone_allomancy_lead_ore` |
| Silver | `granite_allomancy_silver_ore` | `diorite_allomancy_silver_ore` | `andesite_allomancy_silver_ore` | `tuff_allomancy_silver_ore` |   |
| Tin | `granite_allomancy_tin_ore` |   |   |   |   |
| Zinc | `granite_allomancy_zinc_ore` | `diorite_allomancy_zinc_ore` | `andesite_allomancy_zinc_ore` | `tuff_allomancy_zinc_ore` | `dripstone_allomancy_zinc_ore` |

**Growthcraft Community Edition, Overworld, requires `growthcraft`**

| | dripstone |
|---|---|
| Salt | `dripstone_growthcraft_salt_ore` |

**Growthcraft Community Edition, Nether, requires `growthcraft`**

| | basalt | blackstone |
|---|---|---|
| Nether Salt | `basalt_growthcraft_salt_nether_ore` | `blackstone_growthcraft_salt_nether_ore` |

**Primal Magick, Overworld, requires `primalmagick`**

| | granite | dripstone |
|---|---|---|
| Quartz | `granite_primalmagick_quartz_ore` |   |
| Rock Salt |   | `dripstone_primalmagick_rock_salt_ore` |

**Deep Resonance, Overworld, requires `deepresonance`**

| | granite | diorite |
|---|---|---|
| Resonating | `granite_deepresonance_resonating_ore` | `diorite_deepresonance_resonating_ore` |

**Deep Resonance, Nether, requires `deepresonance`**

| | basalt | blackstone |
|---|---|---|
| Nether Resonating | `basalt_deepresonance_resonating_nether_ore` | `blackstone_deepresonance_resonating_nether_ore` |

**Crystals Overhauled, Overworld, requires `crystals_overhauled`**

| | granite | diorite | andesite | tuff | dripstone |
|---|---|---|---|---|---|
| Citrine | `granite_crystals_overhauled_citrine_ore` | `diorite_crystals_overhauled_citrine_ore` | `andesite_crystals_overhauled_citrine_ore` |   |   |
| Heliodor | `granite_crystals_overhauled_heliodor_ore` |   |   |   |   |
| Malachite | `granite_crystals_overhauled_malachite_ore` | `diorite_crystals_overhauled_malachite_ore` | `andesite_crystals_overhauled_malachite_ore` |   | `dripstone_crystals_overhauled_malachite_ore` |
| Rhodochrosite |   |   |   | `tuff_crystals_overhauled_rhodochrosite_ore` |   |

**Crystals Overhauled, Nether, requires `crystals_overhauled`**

| | basalt | blackstone |
|---|---|---|
| Azurite | `basalt_crystals_overhauled_azurite_ore` | `blackstone_crystals_overhauled_azurite_ore` |

A variant is registered only when the mod that owns its ore is installed, so how many of
these (in the game's own rock) you can actually see depends on which mods have a build for
your loader at your Minecraft version:

| Minecraft | Loader | Blocks | Supported mods available here |
|---|---|---|---|
| 26.1 to 26.1.2 | Fabric | 200 | BetterNether, Bronze, Create, Crystals Overhauled, Deep Resonance, Dense Ores, Energized Power, Gems and Crystals, Mythic Metals, RFTools Base, SimpleOres, Stellaris, Tech Reborn, The Lead Age, The Silver Age |
| 26.1 to 26.1.2 | NeoForge | 272 | Allomancy, Bronze, Butchery, Crystals Overhauled, DarkBlades, Deep Resonance, Dense Ores, Electrodynamics, Energized Power, EvilCraft, Gems and Crystals, Growthcraft Community Edition, Ice and Fire, Mystical Agriculture, Occultism, Powah, Primal Magick, RFTools Base, Railcraft Reborn, Silent Gear, Silent's Gems, SimpleOres, Stellaris, The Lead Age, The Silver Age, Theurgy, Treasure2, Werewolves: Become a Beast |
| 26.2 | Fabric | 180 | BetterNether, Create, Crystals Overhauled, Deep Resonance, Dense Ores, Energized Power, Gems and Crystals, Mythic Upgrades, RFTools Base, SimpleOres, Tech Reborn, The Lead Age, The Silver Age |
| 26.2 | NeoForge | 249 | Allomancy, Crystals Overhauled, DarkBlades, Deep Resonance, Dense Ores, Electrodynamics, Energized Power, EvilCraft, Gems and Crystals, Mythic Upgrades, Occultism, Powah, RFTools Base, Silent Gear, Silent's Gems, SimpleOres, The Lead Age, The Silver Age, Theurgy |
| 26.3 | Fabric | 144 | BetterNether, Crystals Overhauled, Deep Resonance, Energized Power, Gems and Crystals, Mythic Upgrades, RFTools Base, SimpleOres, Tech Reborn, The Lead Age, The Silver Age |
| 26.3 | NeoForge | 198 | Allomancy, BetterNether, Crystals Overhauled, DarkBlades, Deep Resonance, Electrodynamics, Energized Power, EvilCraft, Gems and Crystals, Just Enough Guns, Mythic Upgrades, Occultism, Powah, RFTools Base, SimpleOres, The Lead Age, The Silver Age, Theurgy |
| 26.4 | Fabric | 84 | Energized Power, Tech Reborn |
| 26.4 | NeoForge | 87 | Allomancy, Energized Power, Mekanism |

The registered block set is derived from which mods are loaded rather than from config, so
a client and a server running the same mods always agree and nobody is kicked on join.
<!-- END GENERATED block-list -->

</details>

Some ores are deliberately absent rather than overlooked. Mythic Upgrades' ametrine and jade, and
Silent's Gems' end gems, are `block_match end_stone`: the End has no second stone type, so there is
nothing to be seamless with. Thirteen of Silent's Gems' nether gems have a placement count of zero,
so they are registered by that mod but never generate, and a variant would invent ore that does not
exist. Ten of Mythic Metals' ores never generate in tuff, so they get three host stones rather than
four.

Mekanism itself is not supported. It registers its own `mekanism:ore` feature type whose
configuration is not an `OreConfiguration`, so the target list this mod extends is not there to
extend. Dense Mekanism uses a plain `minecraft:ore` and works normally.

## Ores in modded stones

Stones that other mods add, such as Blockus' limestone or Create's layers, are placed after the
ores and swallow them. These blocks give that ore the look of the stone around it. They were a
separate mod, Seamless Ores: Matrix, until it became part of this one; its old block ids convert to
these on load.

An ore that could never form in a stone (coal in marble, diamond in limestone) gets no block there:
that ore becomes the stone instead, so no seam is left. Create's asurine, crimsite, ochrum and
veridium each keep only the ore Create ties them to.

<details>
<summary>Show the blocks in modded stones</summary>

<!-- BEGIN GENERATED modded-stone-list -->
**891 blocks**, plus the dripstone ones listed above. Each exists only when the mod that places its stone is installed, and one of another mod's ore only with that mod as well. A block's id is `<stone>_<ore>_ore`, from the two columns below: `blockus_limestone` and `iron` make `blockus_limestone_iron_ore`.

**Terralith** (its mod or datapack, every 26.x version, both loaders)

Stones: Deep Blackstone `minecraft_blackstone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Deep Blackstone |
| Copper | `copper` |  | Deep Blackstone |
| Gold | `gold` |  | Deep Blackstone |
| Redstone | `redstone` |  | Deep Blackstone |
| Zinc | `zinc` | Create `create` | Deep Blackstone |
| Citrine | `citrine` | Mythic Upgrades `mythicupgrades` | Deep Blackstone |
| Peridot | `peridot` | Mythic Upgrades `mythicupgrades` | Deep Blackstone |
| Morkite | `morkite` | Mythic Metals `mythicmetals` | Deep Blackstone |
| Aquarium | `aquarium` | Mythic Metals `mythicmetals` | Deep Blackstone |
| Manganese | `manganese` | Mythic Metals `mythicmetals` | Deep Blackstone |
| Silver | `silver` | Mythic Metals `mythicmetals` | Deep Blackstone |
| Orichalcum | `orichalcum` | Mythic Metals `mythicmetals` | Deep Blackstone |
| Chaos | `chaos` | Silent's Gems `silentgems` | Deep Blackstone |
| Ruby | `silents_ruby` | Silent's Gems `silentgems` | Deep Blackstone |
| Sapphire | `silents_sapphire` | Silent's Gems `silentgems` | Deep Blackstone |
| Peridot | `silents_peridot` | Silent's Gems `silentgems` | Deep Blackstone |
| Silver | `silents_silver` | Silent's Gems `silentgems` | Deep Blackstone |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | Deep Blackstone |
| Galena | `galena` | Tech Reborn `techreborn` | Deep Blackstone |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Deep Blackstone |
| Ruby | `techreborn_ruby` | Tech Reborn `techreborn` | Deep Blackstone |
| Sapphire | `techreborn_sapphire` | Tech Reborn `techreborn` | Deep Blackstone |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | Deep Blackstone |
| Silver | `occultism_silver` | Occultism `occultism` | Deep Blackstone |
| Sapphire | `iceandfire_sapphire` | Ice and Fire `iceandfire` | Deep Blackstone |
| Silver | `iceandfire_silver` | Ice and Fire `iceandfire` | Deep Blackstone |
| Sal Ammoniac | `sal_ammoniac` | Theurgy `theurgy` | Deep Blackstone |
| Dark | `dark` | EvilCraft `evilcraft` | Deep Blackstone |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | Deep Blackstone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | Deep Blackstone |
| Dense Redstone | `denseores_redstone` | Dense Ores `denseores` | Deep Blackstone |
| Lead | `railcraft_lead` | Railcraft Reborn `railcraft` | Deep Blackstone |
| Silver | `railcraft_silver` | Railcraft Reborn `railcraft` | Deep Blackstone |
| Sulfur | `railcraft_sulfur` | Railcraft Reborn `railcraft` | Deep Blackstone |
| Zinc | `railcraft_zinc` | Railcraft Reborn `railcraft` | Deep Blackstone |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Deep Blackstone |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Deep Blackstone |
| Quartz | `gemsandcrystals_quartz` | Gems and Crystals `gemsandcrystals` | Deep Blackstone |
| Ruby | `gemsandcrystals_ruby` | Gems and Crystals `gemsandcrystals` | Deep Blackstone |
| Sapphire | `gemsandcrystals_sapphire` | Gems and Crystals `gemsandcrystals` | Deep Blackstone |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Deep Blackstone |
| Sulfur | `butchery_sulfur` | Butchery `butchery` | Deep Blackstone |
| Dark | `darkblades_dark` | DarkBlades `darkblades` | Deep Blackstone |
| Onyx | `treasure2_onyx` | Treasure2 `treasure2` | Deep Blackstone |
| Ruby | `treasure2_ruby` | Treasure2 `treasure2` | Deep Blackstone |
| Sapphire | `treasure2_sapphire` | Treasure2 `treasure2` | Deep Blackstone |
| Brimstone | `jeg_brimstone` | Just Enough Guns `jeg` | Deep Blackstone |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Deep Blackstone |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Deep Blackstone |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Deep Blackstone |
| Sulfur | `electrodynamics_sulfur` | Electrodynamics `electrodynamics` | Deep Blackstone |
| Titanium | `electrodynamics_titanium` | Electrodynamics `electrodynamics` | Deep Blackstone |
| Vanadium | `electrodynamics_vanadium` | Electrodynamics `electrodynamics` | Deep Blackstone |
| Lead | `mek_lead` | Mekanism `mekanism` | Deep Blackstone |
| Silver | `werewolves_silver` | Werewolves: Become a Beast `werewolves` | Deep Blackstone |
| Cadmium | `allomancy_cadmium` | Allomancy `allomancy` | Deep Blackstone |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Deep Blackstone |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Deep Blackstone |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Deep Blackstone |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Deep Blackstone |

**Blockus, requires `blockus`** (Fabric, 26.1.x to 26.4)

Stones: Limestone `blockus_limestone`, Marble `blockus_marble`, Bluestone `blockus_bluestone`, Viridite `blockus_viridite`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Coal | `coal` |  | Limestone |
| Iron | `iron` |  | every stone |
| Copper | `copper` |  | Limestone, Marble, Bluestone |
| Gold | `gold` |  | every stone |
| Lapis Lazuli | `lapis` |  | Marble |
| Emerald | `emerald` |  | Limestone, Marble |
| Redstone | `redstone` |  | Bluestone |
| Zinc | `zinc` | Create `create` | Limestone, Marble |
| Citrine | `citrine` | Mythic Upgrades `mythicupgrades` | every stone |
| Peridot | `peridot` | Mythic Upgrades `mythicupgrades` | Bluestone, Viridite |
| Adamantite | `adamantite` | Mythic Metals `mythicmetals` | Bluestone |
| Morkite | `morkite` | Mythic Metals `mythicmetals` | Bluestone |
| Mythril | `mythril` | Mythic Metals `mythicmetals` | Marble, Bluestone |
| Prometheum | `prometheum` | Mythic Metals `mythicmetals` | Limestone |
| Runite | `runite` | Mythic Metals `mythicmetals` | Marble, Bluestone |
| Aquarium | `aquarium` | Mythic Metals `mythicmetals` | Limestone |
| Banglum | `banglum` | Mythic Metals `mythicmetals` | Limestone |
| Manganese | `manganese` | Mythic Metals `mythicmetals` | Limestone, Marble |
| Silver | `silver` | Mythic Metals `mythicmetals` | Limestone, Marble |
| Tin | `tin` | Mythic Metals `mythicmetals` | Limestone, Marble |
| Tin | `energized_tin` | Energized Power `energizedpower` | Limestone, Marble |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | every stone |
| Galena | `galena` | Tech Reborn `techreborn` | Limestone, Marble |
| Iridium | `iridium` | Tech Reborn `techreborn` | Bluestone, Viridite |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Limestone, Marble |
| Ruby | `techreborn_ruby` | Tech Reborn `techreborn` | Marble |
| Sapphire | `techreborn_sapphire` | Tech Reborn `techreborn` | Marble |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | every stone |
| Tin | `techreborn_tin` | Tech Reborn `techreborn` | Limestone, Marble |
| Uranium | `techreborn_uranium` | Tech Reborn `techreborn` | Limestone, Marble |
| Dense Coal | `denseores_coal` | Dense Ores `denseores` | Limestone |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | every stone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | every stone |
| Dense Lapis Lazuli | `denseores_lapis` | Dense Ores `denseores` | Marble |
| Dense Redstone | `denseores_redstone` | Dense Ores `denseores` | Bluestone |
| Dense Emerald | `denseores_emerald` | Dense Ores `denseores` | Limestone, Marble |
| Tin | `bronze_tin` | Bronze `bronze` | Limestone, Marble |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | every stone |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Limestone, Marble |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Bluestone |
| Tin | `simpleores_tin` | SimpleOres `simpleores` | Limestone, Marble |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Marble, Bluestone |
| Adamantium | `simpleores_adamantium` | SimpleOres `simpleores` | Bluestone |
| Dimensional Shard | `dimensional_shard` | RFTools Base `rftoolsbase` | Marble, Bluestone |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Marble, Bluestone |
| Celestite | `crystals_overhauled_celestite` | Crystals Overhauled `crystals_overhauled` | Limestone |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Limestone, Marble, Bluestone |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Limestone, Marble, Bluestone |

**Create, requires `create`** (Create Fly, Fabric, 26.1.2 and 26.2)

Stones: Asurine `create_asurine`, Crimsite `create_crimsite`, Limestone `create_limestone`, Ochrum `create_ochrum`, Scorchia `create_scorchia`, Scoria `create_scoria`, Veridium `create_veridium`, Calcite `minecraft_calcite`, Smooth Basalt `minecraft_smooth_basalt`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Coal | `coal` |  | Limestone |
| Iron | `iron` |  | Crimsite, Limestone, Scoria, Calcite, Smooth Basalt |
| Copper | `copper` |  | Limestone, Scoria, Veridium, Calcite, Smooth Basalt |
| Gold | `gold` |  | Limestone, Ochrum, Scoria, Calcite, Smooth Basalt |
| Lapis Lazuli | `lapis` |  | Calcite |
| Emerald | `emerald` |  | Limestone, Calcite |
| Redstone | `redstone` |  | Crimsite, Scoria, Smooth Basalt |
| Nether Gold | `nether_gold` |  | Scorchia, Scoria, Smooth Basalt |
| Quartz | `quartz` |  | Scorchia, Scoria, Smooth Basalt |
| Zinc | `zinc` |  | Asurine, Limestone, Scoria, Calcite, Smooth Basalt |
| Citrine | `citrine` | Mythic Upgrades `mythicupgrades` | Limestone, Scoria, Calcite, Smooth Basalt |
| Peridot | `peridot` | Mythic Upgrades `mythicupgrades` | Scoria, Smooth Basalt |
| Necoium | `necoium` | Mythic Upgrades `mythicupgrades` | Crimsite |
| Ruby | `ruby` | Mythic Upgrades `mythicupgrades` | Scorchia, Scoria, Smooth Basalt |
| Sapphire | `sapphire` | Mythic Upgrades `mythicupgrades` | Scorchia, Scoria, Smooth Basalt |
| Adamantite | `adamantite` | Mythic Metals `mythicmetals` | Crimsite |
| Carmot | `carmot` | Mythic Metals `mythicmetals` | Crimsite |
| Morkite | `morkite` | Mythic Metals `mythicmetals` | Asurine, Scoria, Smooth Basalt |
| Mythril | `mythril` | Mythic Metals `mythicmetals` | Asurine |
| Prometheum | `prometheum` | Mythic Metals `mythicmetals` | Limestone, Veridium |
| Aquarium | `aquarium` | Mythic Metals `mythicmetals` | Asurine, Limestone, Scoria, Smooth Basalt |
| Banglum | `banglum` | Mythic Metals `mythicmetals` | Limestone, Scoria, Smooth Basalt |
| Kyber | `kyber` | Mythic Metals `mythicmetals` | Asurine, Scoria, Calcite, Smooth Basalt |
| Manganese | `manganese` | Mythic Metals `mythicmetals` | Limestone, Scoria, Calcite, Smooth Basalt |
| Quadrillum | `quadrillum` | Mythic Metals `mythicmetals` | Crimsite |
| Silver | `silver` | Mythic Metals `mythicmetals` | Limestone, Scoria, Calcite, Smooth Basalt |
| Tin | `tin` | Mythic Metals `mythicmetals` | Limestone |
| Orichalcum | `orichalcum` | Mythic Metals `mythicmetals` | Scoria, Veridium, Smooth Basalt |
| Nether Banglum | `nether_banglum` | Mythic Metals `mythicmetals` | Scorchia, Scoria, Smooth Basalt |
| Midas Gold | `midas_gold` | Mythic Metals `mythicmetals` | Scorchia, Scoria, Smooth Basalt |
| Palladium | `palladium` | Mythic Metals `mythicmetals` | Scorchia, Scoria, Smooth Basalt |
| Stormyx | `stormyx` | Mythic Metals `mythicmetals` | Scorchia, Scoria, Smooth Basalt |
| Tin | `energized_tin` | Energized Power `energizedpower` | Limestone |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | Limestone, Scoria, Calcite, Smooth Basalt |
| Galena | `galena` | Tech Reborn `techreborn` | Limestone, Scoria, Calcite, Smooth Basalt |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Limestone, Scoria, Calcite, Smooth Basalt |
| Ruby | `techreborn_ruby` | Tech Reborn `techreborn` | Scoria, Smooth Basalt |
| Sapphire | `techreborn_sapphire` | Tech Reborn `techreborn` | Scoria, Smooth Basalt |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | Limestone, Scoria, Calcite, Smooth Basalt |
| Tin | `techreborn_tin` | Tech Reborn `techreborn` | Limestone |
| Uranium | `techreborn_uranium` | Tech Reborn `techreborn` | Limestone, Calcite |
| Cinnabar | `cinnabar` | Tech Reborn `techreborn` | Scorchia, Scoria, Smooth Basalt |
| Pyrite | `pyrite` | Tech Reborn `techreborn` | Scorchia, Scoria, Smooth Basalt |
| Sphalerite | `sphalerite` | Tech Reborn `techreborn` | Scorchia, Scoria, Smooth Basalt |
| Cincinnasite | `betternether_cincinnasite` | BetterNether `betternether` | Scorchia, Scoria, Smooth Basalt |
| Nether Ruby | `betternether_nether_ruby` | BetterNether `betternether` | Scorchia, Scoria, Smooth Basalt |
| Dense Coal | `denseores_coal` | Dense Ores `denseores` | Limestone |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | Limestone, Scoria, Calcite, Smooth Basalt |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | Limestone, Scoria, Calcite, Smooth Basalt |
| Dense Gold | `denseores_gold` | Dense Ores `denseores` | Scorchia, Scoria, Smooth Basalt |
| Dense Lapis Lazuli | `denseores_lapis` | Dense Ores `denseores` | Calcite |
| Dense Redstone | `denseores_redstone` | Dense Ores `denseores` | Crimsite, Scoria, Smooth Basalt |
| Dense Emerald | `denseores_emerald` | Dense Ores `denseores` | Limestone, Calcite |
| Dense Nether Gold | `denseores_nether_gold` | Dense Ores `denseores` | Scorchia, Scoria, Smooth Basalt |
| Dense Nether Quartz | `denseores_nether_quartz` | Dense Ores `denseores` | Scorchia, Scoria, Smooth Basalt |
| Ancient Nether | `denseores_ancient_nether` | Dense Ores `denseores` | Scorchia, Scoria, Smooth Basalt |
| Tin | `bronze_tin` | Bronze `bronze` | Limestone |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Limestone, Scoria, Calcite, Smooth Basalt |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Limestone, Scoria, Calcite, Smooth Basalt |
| Amethyst | `gemsandcrystals_amethyst` | Gems and Crystals `gemsandcrystals` | Limestone, Scoria, Smooth Basalt |
| Quartz | `gemsandcrystals_quartz` | Gems and Crystals `gemsandcrystals` | Limestone, Scoria, Calcite, Smooth Basalt |
| Ruby | `gemsandcrystals_ruby` | Gems and Crystals `gemsandcrystals` | Scoria, Smooth Basalt |
| Sapphire | `gemsandcrystals_sapphire` | Gems and Crystals `gemsandcrystals` | Scoria, Smooth Basalt |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Scoria, Smooth Basalt |
| Tin | `simpleores_tin` | SimpleOres `simpleores` | Limestone |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Asurine |
| Adamantium | `simpleores_adamantium` | SimpleOres `simpleores` | Crimsite |
| Onyx | `simpleores_onyx` | SimpleOres `simpleores` | Scorchia, Scoria, Smooth Basalt |
| Nether Dimensional Shard | `nether_dimensional_shard` | RFTools Base `rftoolsbase` | Scorchia, Scoria, Smooth Basalt |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Calcite |
| Nether Resonating | `deepresonance_nether_resonating` | Deep Resonance `deepresonance` | Scorchia, Scoria, Smooth Basalt |
| Azurite | `crystals_overhauled_azurite` | Crystals Overhauled `crystals_overhauled` | Scorchia, Scoria, Smooth Basalt |
| Celestite | `crystals_overhauled_celestite` | Crystals Overhauled `crystals_overhauled` | Limestone |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Limestone, Scoria, Calcite, Smooth Basalt |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Limestone, Scoria, Calcite, Smooth Basalt |

**Forbidden and Arcanus, requires `forbidden_arcanus`** (NeoForge, 26.1.2 to 26.3)

Stones: Darkstone `forbidden_arcanus_darkstone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Darkstone |
| Gold | `gold` |  | Darkstone |
| Redstone | `redstone` |  | Darkstone |
| Peridot | `silents_peridot` | Silent's Gems `silentgems` | Darkstone |
| Silver | `silents_silver` | Silent's Gems `silentgems` | Darkstone |
| Silver | `occultism_silver` | Occultism `occultism` | Darkstone |
| Dark | `dark` | EvilCraft `evilcraft` | Darkstone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | Darkstone |
| Dense Redstone | `denseores_redstone` | Dense Ores `denseores` | Darkstone |
| Nickel | `railcraft_nickel` | Railcraft Reborn `railcraft` | Darkstone |
| Silver | `railcraft_silver` | Railcraft Reborn `railcraft` | Darkstone |
| Nickel | `oritech_nickel` | Oritech `oritech` | Darkstone |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Darkstone |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Darkstone |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Darkstone |
| Adamantium | `simpleores_adamantium` | SimpleOres `simpleores` | Darkstone |
| Dark | `darkblades_dark` | DarkBlades `darkblades` | Darkstone |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Darkstone |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Darkstone |

**Mythic Upgrades, requires `mythicupgrades`** (Fabric and NeoForge, 26.2 and 26.3)

Stones: Aquamarine Schist `mythicupgrades_aquamarine_schist`, Citrine Schist `mythicupgrades_citrine_schist`, Peridot Schist `mythicupgrades_peridot_schist`, Topaz Schist `mythicupgrades_topaz_schist`, Sapphire Schist `mythicupgrades_sapphire_schist`, Jade Schist `mythicupgrades_jade_schist`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Aquamarine Schist, Citrine Schist, Peridot Schist, Topaz Schist |
| Copper | `copper` |  | Aquamarine Schist, Citrine Schist, Peridot Schist, Topaz Schist |
| Gold | `gold` |  | Aquamarine Schist, Citrine Schist, Peridot Schist, Topaz Schist |
| Redstone | `redstone` |  | Aquamarine Schist, Citrine Schist, Peridot Schist, Topaz Schist |
| Aquamarine | `aquamarine` |  | Peridot Schist |
| Citrine | `citrine` |  | Topaz Schist |
| Necoium | `necoium` |  | Aquamarine Schist, Citrine Schist, Peridot Schist, Topaz Schist |
| Ruby | `ruby` |  | Sapphire Schist |
| Ametrine | `ametrine` |  | Jade Schist |

**Regions Unexplored, requires `regions_unexplored`** (Fabric and NeoForge, 26.1.x)

Stones: Mossy Stone `regions_unexplored_mossy_stone`, Argillite `regions_unexplored_argillite`, Chalk `regions_unexplored_chalk`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Coal | `coal` |  | every stone |
| Iron | `iron` |  | every stone |
| Copper | `copper` |  | every stone |
| Gold | `gold` |  | every stone |
| Lapis Lazuli | `lapis` |  | Mossy Stone |
| Emerald | `emerald` |  | Mossy Stone, Chalk |
| Zinc | `zinc` | Create `create` | Mossy Stone, Argillite |
| Prometheum | `prometheum` | Mythic Metals `mythicmetals` | Argillite |
| Aquarium | `aquarium` | Mythic Metals `mythicmetals` | Mossy Stone, Argillite |
| Banglum | `banglum` | Mythic Metals `mythicmetals` | Mossy Stone |
| Manganese | `manganese` | Mythic Metals `mythicmetals` | Argillite |
| Osmium | `osmium` | Mythic Metals `mythicmetals` | Mossy Stone |
| Silver | `silver` | Mythic Metals `mythicmetals` | Argillite |
| Starrite | `starrite` | Mythic Metals `mythicmetals` | Mossy Stone |
| Tin | `tin` | Mythic Metals `mythicmetals` | Mossy Stone, Chalk |
| Silver | `silents_silver` | Silent's Gems `silentgems` | Argillite |
| Uraninite | `uraninite` | Powah `powah` | Argillite |
| Uraninite Poor | `uraninite_poor` | Powah `powah` | Mossy Stone, Argillite |
| Tin | `energized_tin` | Energized Power `energizedpower` | Mossy Stone, Chalk |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | Argillite |
| Galena | `galena` | Tech Reborn `techreborn` | Argillite |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Argillite |
| Ruby | `techreborn_ruby` | Tech Reborn `techreborn` | Mossy Stone |
| Sapphire | `techreborn_sapphire` | Tech Reborn `techreborn` | Mossy Stone |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | Argillite |
| Tin | `techreborn_tin` | Tech Reborn `techreborn` | Mossy Stone, Chalk |
| Uranium | `techreborn_uranium` | Tech Reborn `techreborn` | Argillite |
| Silver | `occultism_silver` | Occultism `occultism` | every stone |
| Sapphire | `iceandfire_sapphire` | Ice and Fire `iceandfire` | Mossy Stone |
| Silver | `iceandfire_silver` | Ice and Fire `iceandfire` | every stone |
| Inferium | `inferium` | Mystical Agriculture `mysticalagriculture` | Mossy Stone, Argillite |
| Sal Ammoniac | `sal_ammoniac` | Theurgy `theurgy` | Mossy Stone, Argillite |
| Dark | `dark` | EvilCraft `evilcraft` | Mossy Stone, Argillite |
| Dense Coal | `denseores_coal` | Dense Ores `denseores` | every stone |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | every stone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | every stone |
| Dense Emerald | `denseores_emerald` | Dense Ores `denseores` | every stone |
| Lead | `railcraft_lead` | Railcraft Reborn `railcraft` | Argillite |
| Nickel | `railcraft_nickel` | Railcraft Reborn `railcraft` | Mossy Stone |
| Silver | `railcraft_silver` | Railcraft Reborn `railcraft` | Argillite |
| Sulfur | `railcraft_sulfur` | Railcraft Reborn `railcraft` | Mossy Stone, Chalk |
| Tin | `railcraft_tin` | Railcraft Reborn `railcraft` | Mossy Stone, Chalk |
| Zinc | `railcraft_zinc` | Railcraft Reborn `railcraft` | Argillite |
| Tin | `bronze_tin` | Bronze `bronze` | Mossy Stone, Chalk |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Argillite |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Mossy Stone, Argillite |
| Tin | `simpleores_tin` | SimpleOres `simpleores` | Mossy Stone, Chalk |
| Sulfur | `butchery_sulfur` | Butchery `butchery` | Mossy Stone |
| Dark | `darkblades_dark` | DarkBlades `darkblades` | Mossy Stone, Argillite |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Argillite |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Argillite |
| Niter | `electrodynamics_niter` | Electrodynamics `electrodynamics` | Argillite |
| Salt | `electrodynamics_salt` | Electrodynamics `electrodynamics` | Mossy Stone |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Argillite |
| Tin | `electrodynamics_tin` | Electrodynamics `electrodynamics` | Mossy Stone, Chalk |
| Uranium | `electrodynamics_uranium` | Electrodynamics `electrodynamics` | Argillite |
| Vanadium | `electrodynamics_vanadium` | Electrodynamics `electrodynamics` | Argillite |
| Silver | `werewolves_silver` | Werewolves: Become a Beast `werewolves` | Argillite |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | Mossy Stone, Chalk |
| Cadmium | `allomancy_cadmium` | Allomancy `allomancy` | Argillite |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Argillite |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Argillite |
| Tin | `allomancy_tin` | Allomancy `allomancy` | Mossy Stone, Chalk |
| Zinc | `allomancy_zinc` | Allomancy `allomancy` | Mossy Stone, Chalk |
| Salt | `growthcraft_salt` | Growthcraft Community Edition `growthcraft` | Mossy Stone |
| Rock Salt | `primalmagick_rock_salt` | Primal Magick `primalmagick` | Mossy Stone |
| Quartz | `primalmagick_quartz` | Primal Magick `primalmagick` | Mossy Stone |
| Celestite | `crystals_overhauled_celestite` | Crystals Overhauled `crystals_overhauled` | Argillite |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Argillite |
| Heliodor | `crystals_overhauled_heliodor` | Crystals Overhauled `crystals_overhauled` | Mossy Stone |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Argillite |

**Promenade, requires `promenade`** (Fabric on every 26.x version, NeoForge on 26.3)

Stones: Asphalt `promenade_asphalt`, Blunite `promenade_blunite`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Coal | `coal` |  | Asphalt |
| Iron | `iron` |  | every stone |
| Copper | `copper` |  | every stone |
| Gold | `gold` |  | every stone |
| Redstone | `redstone` |  | Blunite |
| Zinc | `zinc` | Create `create` | Asphalt |
| Citrine | `citrine` | Mythic Upgrades `mythicupgrades` | every stone |
| Peridot | `peridot` | Mythic Upgrades `mythicupgrades` | Blunite |
| Morkite | `morkite` | Mythic Metals `mythicmetals` | Blunite |
| Mythril | `mythril` | Mythic Metals `mythicmetals` | Blunite |
| Prometheum | `prometheum` | Mythic Metals `mythicmetals` | Asphalt |
| Runite | `runite` | Mythic Metals `mythicmetals` | Blunite |
| Banglum | `banglum` | Mythic Metals `mythicmetals` | Asphalt |
| Manganese | `manganese` | Mythic Metals `mythicmetals` | Asphalt |
| Osmium | `osmium` | Mythic Metals `mythicmetals` | Blunite |
| Platinum | `platinum` | Mythic Metals `mythicmetals` | Blunite |
| Quadrillum | `quadrillum` | Mythic Metals `mythicmetals` | Blunite |
| Silver | `silver` | Mythic Metals `mythicmetals` | every stone |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | every stone |
| Galena | `galena` | Tech Reborn `techreborn` | Asphalt |
| Iridium | `iridium` | Tech Reborn `techreborn` | Blunite |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Asphalt |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | every stone |
| Uranium | `techreborn_uranium` | Tech Reborn `techreborn` | Asphalt |
| Silver | `occultism_silver` | Occultism `occultism` | every stone |
| Sal Ammoniac | `sal_ammoniac` | Theurgy `theurgy` | Asphalt |
| Dark | `dark` | EvilCraft `evilcraft` | every stone |
| Dense Coal | `denseores_coal` | Dense Ores `denseores` | Asphalt |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | every stone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | every stone |
| Dense Redstone | `denseores_redstone` | Dense Ores `denseores` | Blunite |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | every stone |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Asphalt |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Blunite |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Blunite |
| Adamantium | `simpleores_adamantium` | SimpleOres `simpleores` | Blunite |
| Scrap | `jeg_scrap` | Just Enough Guns `jeg` | Asphalt |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | every stone |
| Chromium | `electrodynamics_chromium` | Electrodynamics `electrodynamics` | Blunite |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Asphalt |
| Molybdenum | `electrodynamics_molybdenum` | Electrodynamics `electrodynamics` | Blunite |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | every stone |
| Vanadium | `electrodynamics_vanadium` | Electrodynamics `electrodynamics` | Blunite |
| Dimensional Shard | `dimensional_shard` | RFTools Base `rftoolsbase` | Blunite |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | every stone |
| Cadmium | `allomancy_cadmium` | Allomancy `allomancy` | Asphalt |
| Chromium | `allomancy_chromium` | Allomancy `allomancy` | Blunite |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Asphalt |
| Silver | `allomancy_silver` | Allomancy `allomancy` | every stone |
| Zinc | `allomancy_zinc` | Allomancy `allomancy` | Asphalt |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Blunite |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | every stone |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | every stone |

**Wilder Wild, requires `wilderwild`** (Fabric 26.1.x to 26.3, NeoForge 26.2 and 26.3)

Stones: Gabbro `wilderwild_gabbro`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Gabbro |
| Copper | `copper` |  | Gabbro |
| Gold | `gold` |  | Gabbro |
| Redstone | `redstone` |  | Gabbro |
| Adamantite | `adamantite` | Mythic Metals `mythicmetals` | Gabbro |
| Morkite | `morkite` | Mythic Metals `mythicmetals` | Gabbro |
| Mythril | `mythril` | Mythic Metals `mythicmetals` | Gabbro |
| Runite | `runite` | Mythic Metals `mythicmetals` | Gabbro |
| Osmium | `osmium` | Mythic Metals `mythicmetals` | Gabbro |
| Platinum | `platinum` | Mythic Metals `mythicmetals` | Gabbro |
| Quadrillum | `quadrillum` | Mythic Metals `mythicmetals` | Gabbro |
| Silver | `silver` | Mythic Metals `mythicmetals` | Gabbro |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | Gabbro |
| Iridium | `iridium` | Tech Reborn `techreborn` | Gabbro |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | Gabbro |
| Silver | `occultism_silver` | Occultism `occultism` | Gabbro |
| Dark | `dark` | EvilCraft `evilcraft` | Gabbro |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | Gabbro |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | Gabbro |
| Dense Redstone | `denseores_redstone` | Dense Ores `denseores` | Gabbro |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Gabbro |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Gabbro |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Gabbro |
| Adamantium | `simpleores_adamantium` | SimpleOres `simpleores` | Gabbro |
| Dark | `darkblades_dark` | DarkBlades `darkblades` | Gabbro |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Gabbro |
| Chromium | `electrodynamics_chromium` | Electrodynamics `electrodynamics` | Gabbro |
| Molybdenum | `electrodynamics_molybdenum` | Electrodynamics `electrodynamics` | Gabbro |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Gabbro |
| Titanium | `electrodynamics_titanium` | Electrodynamics `electrodynamics` | Gabbro |
| Vanadium | `electrodynamics_vanadium` | Electrodynamics `electrodynamics` | Gabbro |
| Dimensional Shard | `dimensional_shard` | RFTools Base `rftoolsbase` | Gabbro |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | Gabbro |
| Chromium | `allomancy_chromium` | Allomancy `allomancy` | Gabbro |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Gabbro |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Gabbro |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Gabbro |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Gabbro |

**YUNG's Cave Biomes, requires `yungscavebiomes`** (Fabric and NeoForge, 26.1.x)

Stones: Ancient Sandstone `yungscavebiomes_ancient_sandstone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Ancient Sandstone |
| Copper | `copper` |  | Ancient Sandstone |
| Gold | `gold` |  | Ancient Sandstone |
| Zinc | `zinc` | Create `create` | Ancient Sandstone |
| Silver | `silver` | Mythic Metals `mythicmetals` | Ancient Sandstone |
| Silver | `silents_silver` | Silent's Gems `silentgems` | Ancient Sandstone |
| Uraninite | `uraninite` | Powah `powah` | Ancient Sandstone |
| Uraninite Poor | `uraninite_poor` | Powah `powah` | Ancient Sandstone |
| Uraninite Dense | `uraninite_dense` | Powah `powah` | Ancient Sandstone |
| Bauxite | `techreborn_bauxite` | Tech Reborn `techreborn` | Ancient Sandstone |
| Galena | `galena` | Tech Reborn `techreborn` | Ancient Sandstone |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Ancient Sandstone |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | Ancient Sandstone |
| Uranium | `techreborn_uranium` | Tech Reborn `techreborn` | Ancient Sandstone |
| Silver | `occultism_silver` | Occultism `occultism` | Ancient Sandstone |
| Silver | `iceandfire_silver` | Ice and Fire `iceandfire` | Ancient Sandstone |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | Ancient Sandstone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | Ancient Sandstone |
| Lead | `railcraft_lead` | Railcraft Reborn `railcraft` | Ancient Sandstone |
| Silver | `railcraft_silver` | Railcraft Reborn `railcraft` | Ancient Sandstone |
| Zinc | `railcraft_zinc` | Railcraft Reborn `railcraft` | Ancient Sandstone |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Ancient Sandstone |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Ancient Sandstone |
| Titanium | `stellaris_titanium` | Stellaris `stellaris` | Ancient Sandstone |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Niter | `electrodynamics_niter` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Salt | `electrodynamics_salt` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Sylvite | `electrodynamics_sylvite` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Titanium | `electrodynamics_titanium` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Uranium | `electrodynamics_uranium` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Vanadium | `electrodynamics_vanadium` | Electrodynamics `electrodynamics` | Ancient Sandstone |
| Silver | `werewolves_silver` | Werewolves: Become a Beast `werewolves` | Ancient Sandstone |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | Ancient Sandstone |
| Cadmium | `allomancy_cadmium` | Allomancy `allomancy` | Ancient Sandstone |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Ancient Sandstone |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Ancient Sandstone |
| Zinc | `allomancy_zinc` | Allomancy `allomancy` | Ancient Sandstone |
| Salt | `growthcraft_salt` | Growthcraft Community Edition `growthcraft` | Ancient Sandstone |
| Rock Salt | `primalmagick_rock_salt` | Primal Magick `primalmagick` | Ancient Sandstone |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Ancient Sandstone |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Ancient Sandstone |

**Nature's Spirit, requires `natures_spirit`** (Fabric and NeoForge, 26.1.x)

Stones: Chert `natures_spirit_chert`, Travertine `natures_spirit_travertine`, White Chalk `natures_spirit_white_chalk`, Pink Sandstone `natures_spirit_pink_sandstone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Coal | `coal` |  | Travertine, White Chalk |
| Iron | `iron` |  | Travertine, White Chalk, Pink Sandstone |
| Copper | `copper` |  | Travertine, White Chalk, Pink Sandstone |
| Gold | `gold` |  | Travertine, White Chalk, Pink Sandstone |
| Zinc | `zinc` | Create `create` | every stone |
| Aquarium | `aquarium` | Mythic Metals `mythicmetals` | Chert, Travertine, White Chalk |
| Banglum | `banglum` | Mythic Metals `mythicmetals` | Travertine, White Chalk |
| Manganese | `manganese` | Mythic Metals `mythicmetals` | Chert |
| Silver | `silver` | Mythic Metals `mythicmetals` | Chert |
| Tin | `tin` | Mythic Metals `mythicmetals` | Travertine, White Chalk |
| Silver | `silents_silver` | Silent's Gems `silentgems` | Chert |
| Uraninite Poor | `uraninite_poor` | Powah `powah` | Travertine, Pink Sandstone |
| Tin | `energized_tin` | Energized Power `energizedpower` | Travertine, White Chalk |
| Galena | `galena` | Tech Reborn `techreborn` | Chert |
| Lead | `techreborn_lead` | Tech Reborn `techreborn` | Chert |
| Silver | `techreborn_silver` | Tech Reborn `techreborn` | Chert |
| Tin | `techreborn_tin` | Tech Reborn `techreborn` | Travertine, White Chalk |
| Silver | `occultism_silver` | Occultism `occultism` | every stone |
| Silver | `iceandfire_silver` | Ice and Fire `iceandfire` | every stone |
| Inferium | `inferium` | Mystical Agriculture `mysticalagriculture` | Travertine, White Chalk |
| Dense Coal | `denseores_coal` | Dense Ores `denseores` | Travertine, White Chalk |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | every stone |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | every stone |
| Dense Emerald | `denseores_emerald` | Dense Ores `denseores` | Travertine, White Chalk |
| Lead | `railcraft_lead` | Railcraft Reborn `railcraft` | Chert |
| Silver | `railcraft_silver` | Railcraft Reborn `railcraft` | Chert |
| Sulfur | `railcraft_sulfur` | Railcraft Reborn `railcraft` | Travertine, White Chalk |
| Tin | `railcraft_tin` | Railcraft Reborn `railcraft` | Travertine, White Chalk |
| Zinc | `railcraft_zinc` | Railcraft Reborn `railcraft` | Chert |
| Tin | `bronze_tin` | Bronze `bronze` | Travertine, White Chalk |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Chert |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | every stone |
| Tin | `simpleores_tin` | SimpleOres `simpleores` | Travertine, White Chalk |
| Sulfur | `butchery_sulfur` | Butchery `butchery` | Travertine |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Chert |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Chert |
| Salt | `electrodynamics_salt` | Electrodynamics `electrodynamics` | Travertine, White Chalk, Pink Sandstone |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Chert |
| Tin | `electrodynamics_tin` | Electrodynamics `electrodynamics` | Travertine, White Chalk |
| Silver | `werewolves_silver` | Werewolves: Become a Beast `werewolves` | Chert |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | every stone |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Chert |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Chert |
| Tin | `allomancy_tin` | Allomancy `allomancy` | Travertine, White Chalk |
| Zinc | `allomancy_zinc` | Allomancy `allomancy` | every stone |
| Salt | `growthcraft_salt` | Growthcraft Community Edition `growthcraft` | Travertine, Pink Sandstone |
| Rock Salt | `primalmagick_rock_salt` | Primal Magick `primalmagick` | Travertine, White Chalk, Pink Sandstone |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Chert |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Chert |

**Primal Magick, requires `primalmagick`** (NeoForge, 26.1.x)

Stones: Marble `primalmagick_marble`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Marble |
| Copper | `copper` |  | Marble |
| Gold | `gold` |  | Marble |
| Lapis Lazuli | `lapis` |  | Marble |
| Emerald | `emerald` |  | Marble |
| Garnet | `garnet` | Silent's Gems `silentgems` | Marble |
| Ruby | `silents_ruby` | Silent's Gems `silentgems` | Marble |
| Sapphire | `silents_sapphire` | Silent's Gems `silentgems` | Marble |
| Silver | `silents_silver` | Silent's Gems `silentgems` | Marble |
| Uraninite | `uraninite` | Powah `powah` | Marble |
| Uraninite Poor | `uraninite_poor` | Powah `powah` | Marble |
| Uraninite Dense | `uraninite_dense` | Powah `powah` | Marble |
| Tin | `energized_tin` | Energized Power `energizedpower` | Marble |
| Silver | `occultism_silver` | Occultism `occultism` | Marble |
| Sapphire | `iceandfire_sapphire` | Ice and Fire `iceandfire` | Marble |
| Silver | `iceandfire_silver` | Ice and Fire `iceandfire` | Marble |
| Dense Copper | `denseores_copper` | Dense Ores `denseores` | Marble |
| Dense Iron | `denseores_iron` | Dense Ores `denseores` | Marble |
| Dense Lapis Lazuli | `denseores_lapis` | Dense Ores `denseores` | Marble |
| Dense Emerald | `denseores_emerald` | Dense Ores `denseores` | Marble |
| Lead | `railcraft_lead` | Railcraft Reborn `railcraft` | Marble |
| Silver | `railcraft_silver` | Railcraft Reborn `railcraft` | Marble |
| Tin | `railcraft_tin` | Railcraft Reborn `railcraft` | Marble |
| Zinc | `railcraft_zinc` | Railcraft Reborn `railcraft` | Marble |
| Tin | `bronze_tin` | Bronze `bronze` | Marble |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Marble |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Marble |
| Tin | `simpleores_tin` | SimpleOres `simpleores` | Marble |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Marble |
| Ruby | `treasure2_ruby` | Treasure2 `treasure2` | Marble |
| Sapphire | `treasure2_sapphire` | Treasure2 `treasure2` | Marble |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Marble |
| Fluorite | `electrodynamics_fluorite` | Electrodynamics `electrodynamics` | Marble |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Marble |
| Molybdenum | `electrodynamics_molybdenum` | Electrodynamics `electrodynamics` | Marble |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Marble |
| Tin | `electrodynamics_tin` | Electrodynamics `electrodynamics` | Marble |
| Dimensional Shard | `dimensional_shard` | RFTools Base `rftoolsbase` | Marble |
| Silver | `werewolves_silver` | Werewolves: Become a Beast `werewolves` | Marble |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | Marble |
| Cadmium | `allomancy_cadmium` | Allomancy `allomancy` | Marble |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Marble |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Marble |
| Tin | `allomancy_tin` | Allomancy `allomancy` | Marble |
| Zinc | `allomancy_zinc` | Allomancy `allomancy` | Marble |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Marble |
| Citrine | `crystals_overhauled_citrine` | Crystals Overhauled `crystals_overhauled` | Marble |
| Malachite | `crystals_overhauled_malachite` | Crystals Overhauled `crystals_overhauled` | Marble |

**Samurai Dynasty, requires `samurai_dynasty`** (NeoForge, 26.3)

Stones: Spirit Stone `samurai_dynasty_spirit_stone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Iron | `iron` |  | Spirit Stone |
| Copper | `copper` |  | Spirit Stone |
| Gold | `gold` |  | Spirit Stone |
| Emerald | `emerald` |  | Spirit Stone |
| Redstone | `redstone` |  | Spirit Stone |
| Aquamarine | `aquamarine` | Mythic Upgrades `mythicupgrades` | Spirit Stone |
| Citrine | `citrine` | Mythic Upgrades `mythicupgrades` | Spirit Stone |
| Necoium | `necoium` | Mythic Upgrades `mythicupgrades` | Spirit Stone |
| Silver | `occultism_silver` | Occultism `occultism` | Spirit Stone |
| Silver | `thesilverage_silver` | The Silver Age `thesilverage` | Spirit Stone |
| Lead | `theleadage_lead` | The Lead Age `theleadage` | Spirit Stone |
| Mythril | `simpleores_mythril` | SimpleOres `simpleores` | Spirit Stone |
| Adamantium | `simpleores_adamantium` | SimpleOres `simpleores` | Spirit Stone |
| Aluminum | `electrodynamics_aluminum` | Electrodynamics `electrodynamics` | Spirit Stone |
| Lead | `electrodynamics_lead` | Electrodynamics `electrodynamics` | Spirit Stone |
| Lithium | `electrodynamics_lithium` | Electrodynamics `electrodynamics` | Spirit Stone |
| Monazite | `electrodynamics_monazite` | Electrodynamics `electrodynamics` | Spirit Stone |
| Silver | `electrodynamics_silver` | Electrodynamics `electrodynamics` | Spirit Stone |
| Thorium | `electrodynamics_thorium` | Electrodynamics `electrodynamics` | Spirit Stone |
| Titanium | `electrodynamics_titanium` | Electrodynamics `electrodynamics` | Spirit Stone |
| Uranium | `electrodynamics_uranium` | Electrodynamics `electrodynamics` | Spirit Stone |
| Dimensional Shard | `dimensional_shard` | RFTools Base `rftoolsbase` | Spirit Stone |
| Aluminum | `allomancy_aluminum` | Allomancy `allomancy` | Spirit Stone |
| Cadmium | `allomancy_cadmium` | Allomancy `allomancy` | Spirit Stone |
| Lead | `allomancy_lead` | Allomancy `allomancy` | Spirit Stone |
| Silver | `allomancy_silver` | Allomancy `allomancy` | Spirit Stone |
| Zinc | `allomancy_zinc` | Allomancy `allomancy` | Spirit Stone |
| Resonating | `deepresonance_resonating` | Deep Resonance `deepresonance` | Spirit Stone |
| Jade | `samurai_dynasty_jade` |  | Spirit Stone |

**HBM's Nuclear Tech: Continuum, requires `hbm`** (Fabric and NeoForge, 26.1.x)

Stones: Limestone `hbm_stone_resource_limestone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Coal | `coal` |  | Limestone |
| Iron | `iron` |  | Limestone |
| Copper | `copper` |  | Limestone |
| Gold | `gold` |  | Limestone |
| Emerald | `emerald` |  | Limestone |
| Zinc | `zinc` | Create `create` | Limestone |
| Inferium | `inferium` | Mystical Agriculture `mysticalagriculture` | Limestone |

**BetterEnd, requires `betterend`** (Fabric 26.1.x to 26.4.1, NeoForge 26.3)

Stones: Flavolite `betterend_flavolite`, Violecite `betterend_violecite`, Sulphuric Rock `betterend_sulphuric_rock`, Brimstone `betterend_brimstone`, Umbralith `betterend_umbralith`, Azure Jadestone `betterend_azure_jadestone`, Sandy Jadestone `betterend_sandy_jadestone`, Virid Jadestone `betterend_virid_jadestone`

| Ore | `<ore>` | Also requires | In |
|---|---|---|---|
| Ametrine | `ametrine` | Mythic Upgrades `mythicupgrades` | Flavolite, Violecite, Azure Jadestone, Sandy Jadestone, Virid Jadestone |
| Peridot | `techreborn_peridot` | Tech Reborn `techreborn` | Flavolite, Violecite, Azure Jadestone, Sandy Jadestone, Virid Jadestone |
| Sheldonite | `sheldonite` | Tech Reborn `techreborn` | Flavolite, Sulphuric Rock, Brimstone, Umbralith |
| Sodalite | `sodalite` | Tech Reborn `techreborn` | Flavolite, Violecite, Azure Jadestone, Sandy Jadestone, Virid Jadestone |
| Tungsten | `techreborn_tungsten` | Tech Reborn `techreborn` | Flavolite, Sulphuric Rock, Brimstone, Umbralith |
| Jade | `jade` | Mythic Upgrades `mythicupgrades` | Flavolite, Violecite, Azure Jadestone, Sandy Jadestone, Virid Jadestone |
| Starrite | `end_starrite` | Mythic Metals `mythicmetals` | Flavolite, Violecite, Azure Jadestone, Sandy Jadestone, Virid Jadestone |
| Onyx | `crystals_overhauled_onyx` | Crystals Overhauled `crystals_overhauled` | Flavolite, Violecite, Azure Jadestone, Sandy Jadestone, Virid Jadestone |
<!-- END GENERATED modded-stone-list -->

</details>

## Configuration

Every setting gates **worldgen only, never registration**, which is what makes a client and a server
structurally unable to disagree. Disabling something means it stops generating; the blocks still
exist, in the creative tab and in every tag, and chunks that already generated never change.

Each supported mod has its own category with a single switch, and the category is hidden when the
mod is not installed. Silent's Gems is the exception and gets four settings, because its overworld
gems restyle ore that already generates while its nether gems add ore that does not, so the two
halves are switched and tuned separately.

Settings take effect the next time a world is loaded, because the injection runs at server start.

## For resource pack authors

<!-- BEGIN GENERATED overlay-list -->
Every variant of one ore shares a single overlay texture, so covering all 1304 blocks takes **183 PNG files**:

```
assets/seamlessores/textures/block/<ore>_overlay.png
```

where `<ore>` is one of:

`adamantite` `allomancy_aluminum` `allomancy_cadmium` `allomancy_chromium` `allomancy_lead` `allomancy_silver` `allomancy_tin` `allomancy_zinc` `ametrine` `aquamarine` `aquarium` `banglum` `betternether_cincinnasite` `betternether_nether_ruby` `black_diamond` `bort` `bronze_tin` `butchery_sulfur` `carmot` `carnelian` `chaos` `cinnabar` `citrine` `coal` `copper` `crystals_overhauled_azurite` `crystals_overhauled_celestite` `crystals_overhauled_citrine` `crystals_overhauled_heliodor` `crystals_overhauled_malachite` `crystals_overhauled_onyx` `crystals_overhauled_rhodochrosite` `dark` `darkblades_dark` `deepresonance_nether_resonating` `deepresonance_resonating` `dense_fluorite` `dense_lead` `dense_tin` `dense_uranium` `denseores_ancient_nether` `denseores_coal` `denseores_coal_deepslate` `denseores_copper` `denseores_diamond` `denseores_emerald` `denseores_gold` `denseores_iron` `denseores_lapis` `denseores_nether_gold` `denseores_nether_quartz` `denseores_redstone` `diamond` `dimensional_shard` `electrodynamics_aluminum` `electrodynamics_chromium` `electrodynamics_fluorite` `electrodynamics_lead` `electrodynamics_lithium` `electrodynamics_lithium_deepslate` `electrodynamics_molybdenum` `electrodynamics_monazite` `electrodynamics_niter` `electrodynamics_salt` `electrodynamics_silver` `electrodynamics_sulfur` `electrodynamics_sylvite` `electrodynamics_thorium` `electrodynamics_tin` `electrodynamics_titanium` `electrodynamics_uranium` `electrodynamics_vanadium` `emerald` `energized_tin` `galena` `garnet` `gemsandcrystals_amethyst` `gemsandcrystals_quartz` `gemsandcrystals_ruby` `gemsandcrystals_sapphire` `gemsandcrystals_topaz` `gleaming` `gold` `growthcraft_salt` `heliodor` `iceandfire_deepslate_silver` `iceandfire_sapphire` `iceandfire_silver` `inferium` `iridium` `iron` `jade` `jeg_brimstone` `jeg_scrap` `jeg_scrap_deepslate` `kyber` `lapis` `lead` `lithium` `manganese` `mek_fluorite` `mek_lead` `mek_tin` `mek_uranium` `midas_gold` `morkite` `mythril` `necoium` `nether_banglum` `nether_gold` `occultism_silver` `opal_tuff` `orichalcum` `oritech_nickel` `osmium` `palladium` `peridot` `platinum` `primalmagick_quartz` `primalmagick_rock_salt` `prometheum` `prosperity` `pyrite` `quadrillum` `quartz` `railcraft_lead` `railcraft_nickel` `railcraft_silver` `railcraft_sulfur` `railcraft_tin` `railcraft_zinc` `redstone` `ruby` `runite` `sal_ammoniac` `samurai_dynasty_jade` `sapphire` `sheldonite` `silents_aquamarine` `silents_citrine` `silents_peridot` `silents_ruby` `silents_sapphire` `silents_silver` `silents_topaz` `silver` `simpleores_adamantium` `simpleores_mythril` `simpleores_onyx` `simpleores_tin` `sodalite` `sphalerite` `starrite` `stellaris_titanium` `stormyx` `techreborn_bauxite` `techreborn_lead` `techreborn_peridot` `techreborn_ruby` `techreborn_sapphire` `techreborn_silver` `techreborn_tin` `techreborn_tungsten` `techreborn_uranium` `theleadage_lead` `thesilverage_silver` `thesilverage_silver_deepslate` `thorium` `tin` `topaz` `treasure2_onyx` `treasure2_ruby` `treasure2_sapphire` `treasure2_topaz` `turquoise` `unobtainium_deepslate` `uraninite` `uraninite_dense` `uraninite_poor` `werewolves_silver` `werewolves_silver_deepslate` `white_diamond` `zinc`
<!-- END GENERATED overlay-list -->

Each file is the ore layer only, blobs on transparency. The host stone is the vanilla texture at its
usual path, so you do not supply it. A pack that replaces that texture restyles the stone of these
blocks too.

## Building

Requires JDK 25 and Python 3.

One jar per loader serves every 26.x version. It is made from two builds, one against the oldest
version and one against 26.3, joined by a script:

```
./gradlew build -Pmc=26.3
./gradlew build -Pmc=26.1.x
python tools/merge_bands.py
```

`-Pmc` picks a file in `versions/`, which holds everything that changes with the Minecraft version.
The script leaves `seamlessores-<loader>-26.x-<version>.jar` in `fabric/build/libs` and
`neoforge/build/libs` and removes the two per-version jars; it stops if the builds differ anywhere
they should not. Take the plain jar, not the `-sources` or `-javadoc` one. Fabric Loader rejects the
sources jar, because its metadata still holds unexpanded build placeholders.

Assets, loot tables, tags and this README's block list are generated rather than hand written:

```
py -3.14 tools/generate_assets.py
```

It is idempotent and does not touch textures unless you pass `--textures`, which overwrites the hand
cleaned overlays.

## Project layout

| Path | What it holds |
|---|---|
| `common/` | Everything shared: content registration, worldgen injection, config holder |
| `common/src/era261`, `common/src/era263` | The worldgen code whose Minecraft API changed at 26.3, one folder per side |
| `*/src/main/resources/mc26.1`, `mc26.2`, `mc26.3` | Each version's loot tables, as pack overlays chosen by data format |
| `fabric/`, `neoforge/` | Loader entry points |
| `cloth-config/` | The Cloth Config data class and screen, one copy compiled by both loaders |
| `versions/` | Minecraft, loader and dependency versions per build |
| `tools/generate_assets.py` | Generates blockstates, models, lang, loot tables, tags and the block list above |
| `tools/merge_bands.py` | Joins the two builds into the one jar per loader |

The Cloth Config classes sit in `cloth-config/`, outside `common`, because loader dependencies are not
on its classpath; both loader modules compile that one copy.

## How it works, briefly

Seamless Ores does not add worldgen features. At server start it extends the target lists of the ore
features that already exist, adding one entry per host stone ahead of vanilla's. The game then picks
the ore texture from the block that was actually at each position, which is why distribution is
unchanged and why veins blend across a stone boundary by themselves.

Patching the live registry rather than shipping replacement JSON files is deliberate: it composes
with worldgen overhauls and ore datapacks instead of overwriting them.

Dripstone variants are a one for one swap: an ore that a dripstone cave's wall surrounds becomes the
dripstone variant of the same ore, so the amount of ore stays the same.

The exceptions, all config gated and all stated on the store page: Lush Caves clay and moss take the
ore stranded in them, which removes it; the Sulfur Caves keep ore and the large veins out of their
sulfur and cinnabar, which removes it too; the cinnabar ores add ore, because nothing in vanilla
generates in cinnabar; basalt and blackstone gold and
quartz add ore, because vanilla's Nether features match netherrack only; Silent's Gems' nether gems
and Tech Reborn's cinnabar, pyrite and sphalerite do the same, because those mods target netherrack
only as well; and Mythic Upgrades' ruby and sapphire in basalt deltas are placed by a feature this
mod adds, because Mythic Upgrades restricts its own ore to a single biome and there was nothing to
extend.

Full detail is on the wiki.

## Credits

<!-- BEGIN GENERATED credits -->
The vanilla ore overlays are derived from Minecraft's own textures and remain Mojang's
property. Each supported mod's overlay is derived from that mod's own ore texture, so it
is theirs and is used under the licence shown:

| Mod | Author | Licence |
|---|---|---|
| Create | - | MIT |
| Create: New Age | Antarctic Gardens | BSD-3-Clause |
| Create: TFMG | DrMangoTea, Pepa, Luna | MIT |
| Dense Mekanism | - | MIT |
| Energized Power | JDDev0 | MIT |
| Mythic Metals | Noaaan | MIT |
| Mythic Upgrades | TriQue | MIT |
| Powah | owmii, Technici4n, shartte | LGPL-3.0 |
| Silent Gear | SilentChaos512 | MIT |
| Silent's Gems | SilentChaos512 | MIT |
| Things | glisco | MIT |
| Tech Reborn | Team Reborn, modmuss50, drcrazy | MIT |
| Occultism | Kli Kli | MIT |
| Ice and Fire | Alexthe666, the Community Edition by IAFEnvoy | LGPL-3.0 |
| Mystical Agriculture | BlakeBr0 | MIT |
| Theurgy | Kli Kli | CC BY-SA 4.0 (art) |
| EvilCraft | rubensworks | CC BY 4.0 (art) |
| BetterNether | quiqueck, paulevs | MIT |
| Dense Ores | NewJumperr | AGPL-3.0 (art, as its Modrinth page) |
| Railcraft Reborn | Sm0keySa1m0n, Edivad99 | Railcraft Reborn License |
| Bronze | Khazoda | GPL-3.0 |
| Oritech | Rearth | CC-BY-4.0 |
| The Silver Age | PhantomWing | MIT |
| The Lead Age | PhantomWing | MIT |
| Gems and Crystals | Coliwogg | MIT |
| Stellaris | Exodus Studio | MIT |
| SimpleOres | AleXndrTheGr8st, Sinhika, Paint_Ninja, Paulem | LGPL-3.0 |
| [Butchery](https://modrinth.com/mod/butchery) | Jmods | All Rights Reserved, used with permission |
| [DarkBlades](https://modrinth.com/mod/darkblades) | GamerPotion | All Rights Reserved, used with permission |
| Treasure2 | gottsch | OSL-3.0 |
| Just Enough Guns | MigaMi | GPL-3.0 |
| [Electrodynamics](https://www.curseforge.com/minecraft/mc-mods/electrodynamics) | Sebastian Siljuholtet Johansen (aurilisdev), skip999 | Aurilisdev licence, used with credit to Sebastian Siljuholtet Johansen and a link to its official download page |
| [Mekanism](https://modrinth.com/mod/mekanism) | Aidan C. Brady | MIT |
| RFTools Base | McJty | MIT |
| Werewolves: Become a Beast | Cheaterpaul, Maxanier, RebelT | LGPL-3.0 |
| [Allomancy](https://modrinth.com/mod/allomancy) | legobmw99 | GPL-3.0 |
| [Growthcraft Community Edition](https://www.curseforge.com/minecraft/mc-mods/growthcraft-community-edition) | Alatyami and the Growthcraft team | MPL-2.0, art CC BY-SA 4.0 |
| [Primal Magick](https://modrinth.com/mod/primal-magick) | daedalus4096 | MIT |
| [Deep Resonance](https://modrinth.com/mod/deep-resonance) | McJty | MIT |
| [Crystals Overhauled](https://modrinth.com/mod/crystals-overhauled) | superscratch4 | All Rights Reserved, used with permission |
| [Samurai Dynasty](https://modrinth.com/mod/epic-samurais) | VeroxUniverse | LGPL-3.0, used with permission |
<!-- END GENERATED credits -->

Built on [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by jaredlll08.
