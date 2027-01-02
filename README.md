# Seamless Ores

Ore variants matched to the stone around them. Iron in granite looks like iron in granite rather than
iron in a grey stone block pasted into granite. For Minecraft **1.20** through **26.4.1** on **Fabric**,
**NeoForge** and **Forge**: see [Versions](#versions) for exactly which.

## How it works

- **The ore stays where it was.** Veins are not added, moved or made more common. A block that becomes
  granite iron ore was already going to be iron ore; only its look changes.
- **Vanilla stones**: granite, diorite, andesite, tuff and dripstone, plus basalt and blackstone in the
  Nether, the Sulfur Caves' cinnabar (26.2 to 26.4, and with Vanilla Backport on 1.21.1 and 1.20.1),
  and the deep blackstone Terralith lays in its caves.
- **Other mods' stones**: Atmospheric, Blockus, Blue Power, Born in Chaos, Create, Create Nuclear,
  Create: TFMG, Darker Depths, EmbellishCraft, Forbidden and Arcanus, Fossils and Archeology: Revival,
  Galosphere, HBM's Nuclear Tech: Continuum, Let's Do Meadow, Mythic Upgrades, Nature's Spirit, No Man's
  Land, Oh The Biomes We've Gone, Primal Magick, Promenade, Quark, Railcraft Reborn, Regions Unexplored,
  Samurai Dynasty, Scorched Guns, Spawn, Spelunker's Charm II, Subterrous, Terramity, Twigs, Valoria,
  Wilder Wild and YUNG's Cave Biomes, each with the ores that really form inside it, on the versions and
  loaders those mods exist for.
- **Other mods' ores**: Actually Additions, Allomancy, Armageddon, Basic End Ores, Basic Nether Ores,
  BetterNether, Bigger Reactors, Blue Power, Born in Chaos, The Box of Horrors, Bronze, Buddycards,
  Butchery, Clutter, Cobblemon, Create, Create Nuclear, Create Propulsion: Simulated, Create:
  Gunsmithing, Create: Love and War, Create: New Age, Create: Tank Defenses, Create: TFMG, Crystals
  Overhauled, DarkBlades, Deep Resonance, The Deep Void, Dense Mekanism, Dense Ores, DivineRPG, Dungeons
  and Combat, Electrodynamics, Elemental Craft, Embers Rekindled, Energized Power, Epic Paladins,
  EvilCraft, Evolved Mekanism, Exp Ores, Expanded Delight, Extreme Reactors, Forestry: Community Edition,
  Fossils and Archeology: Revival, Gems and Crystals, Geolosys, Growthcraft Community Edition, Hazen 'N
  Stuff, Ice and Fire (Community Edition), Immersive Engineering, Iron's Spells 'n Spellbooks, Iter RPG,
  Just Enough Guns, The Lead Age, Legendary Monsters, Malum, Marium's Soulslike Weaponry, Mekanism,
  Mining Master, Modern Industrialization, Mystical Agriculture, Mythic Metals, Mythic Upgrades,
  Occultism, Oreganized, Ores Above Diamonds, Potassium 'n' Sulfur's Gunpowder, Powah, Primal Magick,
  Project Red Exploration, Railcraft Reborn, RFTools Base, Roundabout: The JoJo Mod, Rubinated Nether,
  Salt, Samurai Dynasty, Scaling Health, Scorched Guns, Silent Gear, Silent Gear Compat, Silent's Gems,
  The Silver Age, SimpleOres, Sky's Overworld Netherite, Stargate Journey, Stellaris, Sulfur and
  Potassium, Superb Warfare, Survival Instinct, Tech Reborn, Terramity, Theurgy, Things, Tinkers'
  Construct, Treasure2, Valoria, Werewolves: Become a Beast and Witcher (RPG Series Plus).
- **A modded block exists only when its mods are installed.** Each variant copies the tags, drops,
  experience, hardness and mining level of the ore it replaces.
- **What changes the amount of ore** has its own switch: copper thinning, Lush Caves clay and moss,
  the Sulfur Caves, cinnabar ores, the Nether's basalt and blackstone ores, and the Geology option
  (off by default), which stops ore forming in vanilla stones it could never form in. Ores in other
  mods' stones always follow a fixed geology rule.

The full block list of each version, with ids, is in that version's README (table below).

## Seamless Ores: Matrix

Matrix, the separate mod for other mods' stones, is now part of Seamless Ores. Its block ids are
carried over: once Matrix is removed, its blocks and items in a world become Seamless Ores' own. While
both are installed, Seamless Ores leaves Matrix's stones to Matrix, so nothing generates twice.

## Versions

| Minecraft | Loaders | Source folder | Block list |
|---|---|---|---|
| 26.1, 26.2, 26.3, 26.4, 26.4.1 | Fabric, NeoForge | `26.x` | [26.x/README.md](26.x/README.md) |
| 1.21.11 | Fabric, NeoForge | `1.21` | [1.21/README-1.21.11.md](1.21/README-1.21.11.md) |
| 1.21, 1.21.1 | Fabric, NeoForge | `1.21` | [1.21/README-1.21.1.md](1.21/README-1.21.1.md) |
| 1.20, 1.20.1 | Fabric, Forge (also runs on NeoForge 47.1) | `1.20.1` | [1.20.1/README.md](1.20.1/README.md) |

Minecraft 1.21.11 has no build of 6.4.0: its last release is 6.3.0, which stays available.
Minecraft 1.21.4 to 1.21.10 are no longer updated: their last release is 5.1.0, which stays available.
Forge on Minecraft 1.21, 1.21.1 and 1.21.11 is no longer updated either: its last release is 5.1.0,
which stays available.

Cloth Config is required on every loader.

## Building

Each folder is its own Gradle build, because each needs a different Gradle, plugin set or JDK. Code,
tools and overlay art that every version shares live once, in `shared/`.

| Folder | JDK to run Gradle | Command |
|---|---|---|
| `26.x` | 25 | `./gradlew build -Pmc=26.3`, `./gradlew build -Pmc=26.1.x`, then `python tools/merge_bands.py`; 26.4 is its own jar, `./gradlew build -Pmc=26.4` |
| `1.21` | 24 | `./gradlew build -Pmc=1.21.1` (and `1.21.11`), or `py -3 tools/build_all.py` |
| `1.20.1` | 22 | `./gradlew build` |

`26.x` makes one jar per loader for every 26.x version from two builds. `1.21` builds two bands from
one tree: what differs lives in `src/<band>` inside each module, and `versions/<band>.properties`
holds every version number. Block models, loot tables, tags and the block lists are generated by
each folder's `tools/generate_assets.py`. Jars land in each loader's `build/libs`.

## Credits and licence

Used with their authors' permission: [Armageddon](https://modrinth.com/mod/armageddon), [Born in Chaos](https://modrinth.com/mod/borninchaos), [The Box of Horrors](https://modrinth.com/mod/the-box-of-horrors), [Buddycards](https://modrinth.com/mod/buddycards), [Butchery](https://modrinth.com/mod/butchery), [Create Nuclear](https://modrinth.com/mod/createnuclear), [Create: Love and War](https://modrinth.com/mod/create-love-war), [Crystals Overhauled](https://modrinth.com/mod/crystals-overhauled), [DarkBlades](https://modrinth.com/mod/darkblades), [DivineRPG](https://modrinth.com/mod/divinerpg), [Dungeons and Combat](https://modrinth.com/mod/dungeons-and-combat), [Fossils and Archeology: Revival](https://modrinth.com/mod/fossils-and-archeology-revival), [Immersive Engineering](https://modrinth.com/mod/immersiveengineering), [Iron's Spells 'n Spellbooks](https://modrinth.com/mod/irons-spells-n-spellbooks), [Legendary Monsters](https://modrinth.com/mod/legendary-monsters), [Malum](https://modrinth.com/mod/malum), [Oreganized](https://modrinth.com/mod/oreganized), [Samurai Dynasty](https://modrinth.com/mod/epic-samurais), [Sky's Overworld Netherite](https://modrinth.com/mod/skys-overworld-netherite), [Stargate Journey](https://modrinth.com/mod/sgjourney), [Survival Instinct](https://modrinth.com/mod/survival-instinct), [Terramity](https://modrinth.com/mod/terramity), [Valoria](https://modrinth.com/mod/valoria) and [Witcher (RPG Series Plus)](https://modrinth.com/mod/witcher-rpg-class).

Credited by name, as their authors ask: [Electrodynamics](https://modrinth.com/mod/electrodynamics) by Sebastian Siljuholtet Johansen, under its own
licence, and [Potassium 'n' Sulfur's Gunpowder](https://modrinth.com/mod/potassium-sulfur-gunpowder-psg) by Alessandra 🏳️‍⚧️, used with permission.

All Rights Reserved, see `LICENSE`. An unmodified build may go into any modpack without asking. Every overlay derived from another mod's ore textures is credited,
with that mod's authors and licence, in each version's README and in the `THIRD_PARTY_ART.txt` every jar
carries.

An original mod, written from scratch. Not a fork or a port.
