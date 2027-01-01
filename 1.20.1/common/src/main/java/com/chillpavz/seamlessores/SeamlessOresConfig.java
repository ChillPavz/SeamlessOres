package com.chillpavz.seamlessores;

import com.chillpavz.seamlessores.content.HostStone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plain values holder that worldgen reads.
 *
 * <p>This lives in {@code common} deliberately and holds no library types. Cloth Config's annotated
 * {@code @Config} class cannot live here — loader dependencies are not on common's classpath — so
 * each loader module owns its own annotated copy and pushes the values in here through
 * {@link #apply}. Keep the two loader copies identical.
 *
 * <p><b>Config affects worldgen only, never registration.</b> The registered block set is derived
 * from the loaded mod set so a client and a server always agree; if config could add or remove
 * blocks, a mismatch would kick players on join. Disabling something here only means it never
 * generates — the blocks still exist, in the creative tab and in every tag.
 *
 * <p>Changes take effect the next time a world loads, because the injection runs at server start.
 * Already-generated chunks never change either way.
 */
public final class SeamlessOresConfig {

    private SeamlessOresConfig() {}

    /** Host stones whose variants are switched off, by {@code HostStone.name()}. */
    private static Set<String> disabledHosts = Set.of();

    /**
     * Whether the large copper/iron vein ores are restyled (see {@code VeinOreInjector}).
     * Balance-neutral either way; purely a look.
     */
    public static boolean oreVeins = true;

    /**
     * Whether one of the game's own ores is refused in a rock of the game's own it could never form in
     * (granite, diorite, andesite, tuff, dripstone, basalt, blackstone).
     *
     * <p><b>This REMOVES ore</b>, so it is off by default: where the ore feature would have placed a
     * refused ore, the rock stays rock. Worldgen only; every block stays registered. See
     * {@code content.OreGeology} for the rule set. Modded ores in that rock, and every ore in the
     * stones other mods place, follow the same rule fixed, whatever this says.
     */
    public static boolean geology = false;

    /**
     * Whether ore left standing in a Lush Caves clay or moss patch becomes clay or moss.
     *
     * <p><b>This REMOVES a little ore</b>, the one overworld setting besides copper that changes how
     * much ore there is: the patches are laid after the ores and skip them, so the ore is turned into
     * the patch's own block instead of being restyled. Worldgen only; bone-mealed moss still leaves
     * ore alone. See {@code LushCavesInjector}.
     */
    public static boolean lushCaves = true;

    /**
     * Whether Vanilla Backport's Sulfur Caves keep ore out of their sulfur and cinnabar. Like
     * {@link #lushCaves} this REMOVES ore: the large veins are not built inside the biome, and no ore
     * feature places a block that would touch sulfur or cinnabar. See {@code SulfurCaves}.
     */
    public static boolean sulfurCaves = true;

    /** The top of the cinnabar amount slider; the veins' data counts are the default times this / 100. */
    public static final int CINNABAR_AMOUNT_MAX = 300;

    /**
     * How much cinnabar ore forms, in percent of the default (0 to {@link #CINNABAR_AMOUNT_MAX}).
     * Each cinnabar vein in the data is attempted at three times the default count and kept with
     * probability amount / 300, so 100 is the default and 0 places none. See {@code CinnabarOreFeature}.
     */
    public static int cinnabarAmount = 100;

    /**
     * Ordinary overworld copper, as a percentage of vanilla's vein count.
     *
     * <p>Vanilla runs {@code ore_copper} at 16 attempts per chunk of size 10, in every biome. This
     * scales the COUNT rather than the size, on the same reasoning as {@link #netherOreRarity}: a
     * vein you find should still be worth mining out, so it is better to have fewer of them than to
     * make every one small.
     *
     * <p><b>This changes VANILLA generation and is not a restyle</b> - the first setting in the mod
     * that touches overworld ore amounts, so it has to be disclosed on the store page exactly like
     * {@link #netherVeinSize}. 100 leaves vanilla completely untouched.
     */
    public static int overworldCopper = 75;

    /**
     * Dripstone-cave copper, as a percentage of vanilla's vein count.
     *
     * <p>Separate from {@link #overworldCopper} because it is a different feature and a much bigger
     * outlier. {@code ore_copper_large} is 16 attempts per chunk at size 20 and appears in
     * <b>dripstone caves and nowhere else</b> - one biome of 64 - on top of the ordinary copper
     * every biome gets. That is roughly three times the copper of anywhere else, which is why
     * dripstone caves read as solid copper.
     *
     * <p>0 removes the large veins entirely, leaving dripstone caves with exactly the same copper as
     * every other biome. 100 leaves vanilla untouched.
     */
    public static int dripstoneCopper = 50;

    /** Whether Create's zinc variants generate. */
    public static boolean createZinc = true;

    /** Whether Mythic Upgrades variants generate. */
    public static boolean mythicUpgrades = true;

    /** Whether Mythic Metals variants generate. */
    public static boolean mythicMetals = true;

    /** Whether Silent's Gems OVERWORLD variants generate. Balance-neutral: a pure restyle. */
    public static boolean silentGems = true;

    /**
     * Whether Silent's Gems NETHER variants generate — a separate switch from {@link #silentGems}
     * because the two are not the same kind of change.
     *
     * <p>Silent's Gems targets {@code c:netherracks} only, so its eight generating nether gems never
     * appear in basalt or blackstone in that mod alone. Our variants therefore <b>ADD</b> ore there,
     * exactly as our own gold and quartz do, while the overworld gems are a pure restyle of ore that
     * already generates. Two different balance stories deserve two different switches.
     */
    public static boolean silentGemsNether = true;

    /** Whether Dense Mekanism variants generate. Pure restyle. */
    public static boolean denseMekanism = true;

    /** Whether Powah variants generate. Pure restyle. */
    public static boolean powah = true;

    /** Whether Create: The Factory Must Grow variants generate. Pure restyle. */
    public static boolean tfmg = true;

    /** Whether Energized Power variants generate. Pure restyle. */
    public static boolean energizedPower = true;

    /** Whether Exp Ores variants generate. Pure restyle, in the Nether too. */
    public static boolean expOres = true;

    /** Whether Ice and Fire variants generate. Pure restyle. */
    public static boolean iceAndFire = true;

    /** Whether Tech Reborn variants generate. Pure restyle. */
    public static boolean techReborn = true;

    /**
     * Whether Tech Reborn's nether ores get basalt and blackstone variants. They generate in netherrack
     * only, so this ADDS ore, where its overworld variants are a pure restyle. Two balance stories,
     * two switches, as with Silent's Gems.
     */
    public static boolean techRebornNether = true;

    /**
     * Whether Born in Chaos' infected diamond gets a tuff variant. Its own feature matches deepslate only,
     * so this ADDS ore; off by default, as everything that adds ore is. Only tuff: by the geology rule
     * it is the one rock of the game's own that keeps diamond.
     */
    public static boolean bornInChaosInfectedDiamond = false;

    /** Whether Modern Industrialization variants generate. Pure restyle. */
    public static boolean modernIndustrialization = true;

    /** Whether Occultism variants generate. Pure restyle. */
    public static boolean occultism = true;

    /** Whether Immersive Engineering variants generate. Pure restyle: all five sit on the
     * replaceables tags, so no ore is added anywhere. */
    public static boolean immersiveEngineering = true;

    /** Whether Mekanism variants generate. Pure restyle: all five sit on the replaceables tags,
     * so no ore is added anywhere. */
    public static boolean mekanism = true;

    /** Whether Oreganized variants generate. Pure restyle: lead and silver sit on the replaceables
     * tags, so no ore is added anywhere. */
    public static boolean oreganized = true;

    /** Whether Malum variants generate. Pure restyle: its ores sit on the replaceables tags and blazing
     * quartz on base_stone_nether, so no ore is added anywhere. */
    public static boolean malum = true;

    /** Whether Extreme Reactors variants generate. Pure restyle. */
    public static boolean extremeReactors = true;

    /**
     * Whether Extreme Reactors's nether ores get basalt and blackstone variants. They generate in netherrack
     * only, so this ADDS ore, where its overworld variants are a pure restyle. Two balance stories,
     * two switches, as with Silent's Gems.
     */
    public static boolean extremeReactorsNether = true;

    /** Whether Cobblemon variants generate. Pure restyle. */
    public static boolean cobblemon = true;

    /**
     * Whether Cobblemon's nether ores get basalt and blackstone variants. They generate in netherrack
     * only, so this ADDS ore, where its overworld variants are a pure restyle. Two balance stories,
     * two switches, as with Silent's Gems.
     */
    public static boolean cobblemonNether = true;

    /** Whether Mystical Agriculture variants generate. Pure restyle. */
    public static boolean mysticalAgriculture = true;

    /** Whether Things variants generate. Pure restyle. */
    public static boolean things = true;

    /** Whether Silent Gear variants generate. Pure restyle. */
    public static boolean silentGear = true;

    /** Whether Create: New Age variants generate. Pure restyle. */
    public static boolean createNewAge = true;

    /** Whether Bigger Reactors variants generate. Pure restyle. */
    public static boolean biggerReactors = true;

    /** Whether Embers Rekindled variants generate. Pure restyle. */
    public static boolean embersRekindled = true;

    /** Whether Create: Tank Defenses variants generate. Pure restyle. */
    public static boolean createTankDefenses = true;

    /** Whether Ores Above Diamonds variants generate. Pure restyle. */
    public static boolean oresAboveDiamonds = true;

    /** Whether Scaling Health variants generate. Pure restyle. */
    public static boolean scalingHealth = true;

    /** Whether Scorched Guns variants generate. Pure restyle. */
    public static boolean scorchedGuns = true;

    /** Whether Silent Gear Compat variants generate. Pure restyle. */
    public static boolean silentGearCompat = true;

    /** Whether Sully's Mod variants generate. Pure restyle. */
    public static boolean sullysMod = true;

    /** Whether Superb Warfare variants generate. Pure restyle. */
    public static boolean superbWarfare = true;

    /** Whether Epic Paladins variants generate. Pure restyle. */
    public static boolean epicPaladins = true;

    /** Whether RFTools Base variants generate. Pure restyle. */
    public static boolean rftoolsBase = true;

    /** Whether Expanded Delight variants generate. Pure restyle. */
    public static boolean expandedDelight = true;

    /** Whether Theurgy variants generate. Pure restyle. */
    public static boolean theurgy = true;

    /** Whether EvilCraft variants generate. Pure restyle. */
    public static boolean evilCraft = true;

    /** Whether Iter RPG variants generate. Pure restyle. */
    public static boolean iterRpg = true;

    /** Whether Electrodynamics variants generate. Pure restyle. */
    public static boolean electrodynamics = true;

    /** Whether Dense Ores variants generate. Pure restyle. */
    public static boolean denseOres = true;

    /** Whether Basic End Ores variants generate. Pure restyle. */
    public static boolean basicEndOres = true;

    /** Whether Basic Nether Ores variants generate. Pure restyle. */
    public static boolean basicNetherOres = true;

    /** Whether Werewolves: Become a Beast variants generate. Pure restyle. */
    public static boolean werewolves = true;

    /** Whether Elemental Craft variants generate. Pure restyle. */
    public static boolean elementalcraft = true;

    /** Whether Treasure2 variants generate. Pure restyle. */
    public static boolean treasure2 = true;

    /** Whether Tinkers' Construct variants generate. Pure restyle. */
    public static boolean tinkersConstruct = true;

    /** Whether Rubinated Nether variants generate. Pure restyle. */
    public static boolean rubinatedNether = true;

    /** Whether Railcraft Reborn variants generate. Pure restyle. */
    public static boolean railcraftReborn = true;

    /** Whether Project Red Exploration variants generate. Pure restyle. */
    public static boolean projectRedExploration = true;

    /** Whether Just Enough Guns variants generate. Pure restyle. */
    public static boolean justEnoughGuns = true;

    /** Whether Create: Gunsmithing variants generate. Pure restyle. */
    public static boolean createGunsmithing = true;

    /** Whether Bronze variants generate. Pure restyle. */
    public static boolean bronze = true;

    /** Whether Mining Master variants generate. Pure restyle. */
    public static boolean miningMaster = true;

    /** Whether The Silver Age variants generate. Pure restyle. */
    public static boolean theSilverAge = true;

    /** Whether The Lead Age variants generate. Pure restyle. */
    public static boolean theLeadAge = true;

    /** Whether Gems and Crystals variants generate. Pure restyle. */
    public static boolean gemsAndCrystals = true;

    /** Whether Clutter variants generate. Pure restyle. */
    public static boolean clutter = true;

    /** Whether SimpleOres variants generate. Pure restyle. */
    public static boolean simpleOres = true;

    /** Whether The Deep Void variants generate. Pure restyle. */
    public static boolean theDeepVoid = true;

    /** Whether Valoria variants generate. Pure restyle. */
    public static boolean valoria = true;

    /** Whether Sky's Overworld Netherite variants generate. Pure restyle. */
    public static boolean overworldNetherite = true;

    /** Whether Buddycards variants generate. Pure restyle. */
    public static boolean buddycards = true;

    /** Whether Butchery variants generate. Pure restyle. */
    public static boolean butchery = true;

    /** Whether Create: Love and War variants generate. Pure restyle. */
    public static boolean createLoveAndWar = true;

    /** Whether Create Nuclear variants generate. Pure restyle. */
    public static boolean createNuclear = true;

    /** Whether DarkBlades variants generate. Pure restyle. */
    public static boolean darkBlades = true;

    /** Whether DivineRPG variants generate. Pure restyle. */
    public static boolean divineRpg = true;


    /** Whether Fossils and Archeology: Revival variants generate. Pure restyle. */
    public static boolean fossil = true;

    /** Whether Samurai Dynasty variants generate. Pure restyle. */
    public static boolean samuraiDynasty = true;

    /** Whether Survival Instinct variants generate. Pure restyle. */
    public static boolean survivalInstinct = true;

    /** Whether Terramity variants generate. Pure restyle. */
    public static boolean terramity = true;

    /** Whether The Box of Horrors variants generate. Pure restyle. */
    public static boolean boxOfHorrors = true;

    /** Whether Armageddon variants generate. Pure restyle. */
    public static boolean armageddon = true;

    /** Whether Hazen 'N Stuff variants generate. Pure restyle. */
    public static boolean hazenNStuff = true;

    /** Whether Overworld Netherite Ore Fabric variants generate. Pure restyle. */
    public static boolean overworldNetheriteFabric = true;

    /** Whether HBM's Nuclear Tech: Continuum variants generate. Pure restyle. */
    public static boolean hbm = true;

    /** Whether Iron's Spells 'n Spellbooks variants generate. Pure restyle. */
    public static boolean ironsSpellbooks = true;

    /** Whether Stargate Journey variants generate. Pure restyle. */
    public static boolean sgjourney = true;

    /** Whether Allomancy variants generate. Pure restyle. */
    public static boolean allomancy = true;

    /** Whether Blue Power variants generate. Pure restyle. */
    public static boolean bluepower = true;

    /** Whether Growthcraft Community Edition variants generate. Pure restyle. */
    public static boolean growthcraft = true;

    /** Whether Roundabout: The JoJo Mod variants generate. Pure restyle. */
    public static boolean roundabout = true;

    /** Whether Primal Magick variants generate. Pure restyle. */
    public static boolean primalmagick = true;

    /** Whether Marium's Soulslike Weaponry variants generate. Pure restyle. */
    public static boolean soulsweapons = true;

    /** Whether Legendary Monsters variants generate. Pure restyle. */
    public static boolean legendaryMonsters = true;

    /** Whether Witcher (RPG Series Plus) variants generate. Pure restyle. */
    public static boolean witcherRpg = true;

    /** Whether Mana and Artifice variants generate. Pure restyle. */
    public static boolean mna = true;

    /** Whether Deep Resonance variants generate. Pure restyle. */
    public static boolean deepresonance = true;

    /** Whether Feywild variants generate. Pure restyle. */
    public static boolean feywild = true;

    /** Whether Forestry: Community Edition variants generate. Pure restyle. */
    public static boolean forestryMod = true;

    /** Whether Evolved Mekanism variants generate. Pure restyle. */
    public static boolean evolvedmekanism = true;

    /** Whether NuclearCraft: Neoteric variants generate. Pure restyle. */
    public static boolean nuclearcraft = true;

    /** Whether Pixelmon variants generate. Pure restyle. */
    public static boolean pixelmonMod = true;

    /** Whether Dungeons and Combat variants generate. Pure restyle. */
    public static boolean dungeonsAndCombat = true;

    /** Whether Potassium 'n' Sulfur's Gunpowder variants generate. Pure restyle. */
    public static boolean psg = true;

    /** Whether Crystals Overhauled variants generate. Pure restyle. */
    public static boolean crystalsOverhauled = true;

    /** Whether Advent of Ascension variants generate. Pure restyle. */
    public static boolean aoa3 = true;

    /** Whether Salt variants generate. Pure restyle. */
    public static boolean saltMod = true;

    /** Whether Geolosys variants generate. Pure restyle. */
    public static boolean geolosys = true;

    /**
     * Whether a third-party ore's variants may be injected into worldgen.
     *
     * <p>Keyed on mod id rather than a single flag, because the injector used to gate EVERY modded
     * ore on the zinc toggle, which was fine while zinc was the only one and silently wrong the
     * moment a second mod arrived. A mod with no toggle of its own defaults to enabled.
     *
     * <p><b>{@code netherHost} exists for Silent's Gems alone</b>, which is the one mod whose
     * overworld and nether variants differ in kind: the overworld ones restyle ore that already
     * generates, the nether ones add ore that does not. Every other mod ignores the flag. Passing it
     * rather than splitting the mod id keeps {@code OreType} free of a distinction only the config
     * cares about.
     *
     * <p>This gates GENERATION only. Registration stays derived from the loaded mod set, so a client
     * and a server always register the same blocks whatever their configs say.
     */
    public static boolean isModOreEnabled(String modId, boolean netherHost) {
        return switch (modId) {
            case "create" -> createZinc;
            case "mythicupgrades" -> mythicUpgrades;
            case "mythicmetals" -> mythicMetals;
            case "silentgems" -> netherHost ? silentGemsNether : silentGems;
            case "densemekanism" -> denseMekanism;
            case "powah" -> powah;
            case "tfmg" -> tfmg;
            case "energizedpower" -> energizedPower;
            case "expores" -> expOres;
            case "iceandfire" -> iceAndFire;
            case "techreborn" -> netherHost ? techRebornNether : techReborn;
            // Its only ore adds ore (OreType.addsOre), so the injector always asks with true.
            case "born_in_chaos_v1" -> !netherHost || bornInChaosInfectedDiamond;
            case "modern_industrialization" -> modernIndustrialization;
            case "occultism" -> occultism;
            case "immersiveengineering" -> immersiveEngineering;
            case "mekanism" -> mekanism;
            case "oreganized" -> oreganized;
            case "malum" -> malum;
            case "bigreactors" -> netherHost ? extremeReactorsNether : extremeReactors;
            case "cobblemon" -> netherHost ? cobblemonNether : cobblemon;
            case "mysticalagriculture" -> mysticalAgriculture;
            case "things" -> things;
            case "silentgear" -> silentGear;
            case "create_new_age" -> createNewAge;
            case "biggerreactors" -> biggerReactors;
            case "embers" -> embersRekindled;
            case "create_tank_defenses" -> createTankDefenses;
            case "oresabovediamonds" -> oresAboveDiamonds;
            case "scalinghealth" -> scalingHealth;
            case "scguns" -> scorchedGuns;
            case "silentcompat" -> silentGearCompat;
            case "sullysmod" -> sullysMod;
            case "superbwarfare" -> superbWarfare;
            case "epicpaladins" -> epicPaladins;
            case "rftoolsbase" -> rftoolsBase;
            case "expandeddelight" -> expandedDelight;
            case "theurgy" -> theurgy;
            case "evilcraft" -> evilCraft;
            case "iter_rpg" -> iterRpg;
            case "electrodynamics" -> electrodynamics;
            case "denseores" -> denseOres;
            case "beo" -> basicEndOres;
            case "bno" -> basicNetherOres;
            case "werewolves" -> werewolves;
            case "elementalcraft" -> elementalcraft;
            case "treasure2" -> treasure2;
            case "tconstruct" -> tinkersConstruct;
            case "rubinated_nether" -> rubinatedNether;
            case "railcraft" -> railcraftReborn;
            case "projectred_exploration" -> projectRedExploration;
            case "jeg" -> justEnoughGuns;
            case "cgs" -> createGunsmithing;
            case "bronze" -> bronze;
            case "miningmaster" -> miningMaster;
            case "thesilverage" -> theSilverAge;
            case "theleadage" -> theLeadAge;
            case "gemsandcrystals" -> gemsAndCrystals;
            case "clutter" -> clutter;
            case "simpleores" -> simpleOres;
            case "the_deep_void" -> theDeepVoid;
            case "valoria" -> valoria;
            case "overworld_netherite_ore" -> overworldNetherite;
            case "buddycards" -> buddycards;
            case "butchery" -> butchery;
            case "createloveandwar" -> createLoveAndWar;
            case "createnuclear" -> createNuclear;
            case "darkblades" -> darkBlades;
            case "divinerpg" -> divineRpg;
            case "fossil" -> fossil;
            case "samurai_dynasty" -> samuraiDynasty;
            case "survival_instinct" -> survivalInstinct;
            case "terramity" -> terramity;
            case "boh" -> boxOfHorrors;
            case "armageddon_mod" -> armageddon;
            case "hazennstuff" -> hazenNStuff;
            case "overworldnetheriteoremodfabric" -> overworldNetheriteFabric;
            case "hbm" -> hbm;
            case "irons_spellbooks" -> ironsSpellbooks;
            case "sgjourney" -> sgjourney;
            case "allomancy" -> allomancy;
            case "bluepower" -> bluepower;
            case "growthcraft" -> growthcraft;
            case "roundabout" -> roundabout;
            case "primalmagick" -> primalmagick;
            case "soulsweapons" -> soulsweapons;
            case "legendary_monsters" -> legendaryMonsters;
            case "witcher_rpg" -> witcherRpg;
            case "mna" -> mna;
            case "deepresonance" -> deepresonance;
            case "feywild" -> feywild;
            case "forestry" -> forestryMod;
            case "evolvedmekanism" -> evolvedmekanism;
            case "nuclearcraft" -> nuclearcraft;
            case "pixelmon" -> pixelmonMod;
            case "dungeons_and_combat" -> dungeonsAndCombat;
            case "psg" -> psg;
            case "crystals_overhauled" -> crystalsOverhauled;
            case "aoa3" -> aoa3;
            case "salt" -> saltMod;
            case "geolosys" -> geolosys;
            default -> true;
        };
    }

    /** Create's own value for its zinc feature; {@link #zincVeinSize} of this means "unchanged". */
    public static final int CREATE_ZINC_VEIN_SIZE = 12;

    /**
     * Vein size for Create's zinc feature. {@value #CREATE_ZINC_VEIN_SIZE} is Create's own value, so
     * setting it there is a true no-op and nothing is rebound.
     *
     * <p><b>This is the one setting in the mod that changes ANOTHER MOD'S balance</b>, so it is worth
     * being clear about why it exists. Create's zinc is 8 attempts per chunk at size 12 across
     * y −63..70 with a <i>uniform</i> height distribution — there is no depth at which it peaks, so
     * it is equally common everywhere and finding it never reads as a discovery. Create's own config
     * offers only a single {@code disable} flag that removes all of its worldgen, so there is no
     * gentler dial available anywhere else.
     *
     * <p>Note this is NOT compensating for our zinc variants: those are a pure restyle (Create's
     * feature already targets the same replaceables tags we do), so the amount of zinc with our mod
     * installed is identical to Create alone. Only its appearance is more varied.
     */
    public static int zincVeinSize = 10;

    /**
     * Keep the nether variants out of bastion remnants.
     *
     * <p>Bastions are built largely from the two blocks we convert — plain {@code blackstone} appears
     * in 125 of vanilla's 167 bastion structure files and {@code basalt} in 103 — and structures are
     * placed at the {@code surface_structures} step, which runs BEFORE {@code underground_ores}. So
     * without this, an ore feature can turn a bastion's own walls and floors into gold or quartz ore
     * and invite players to mine the structure apart. Vanilla never does this because its nether ore
     * features match {@code netherrack} only.
     */
    public static boolean bastionSafeNether = true;

    /**
     * Vein size for the nether ore features we patch, as a percentage of vanilla's own value.
     *
     * <p>Separate from {@link #netherOreRarity}, which controls HOW MANY veins convert. This one
     * controls how big each one is: gold is size 10 and quartz 14 in vanilla, so 60 gives 6 and 8.
     *
     * <p><b>Unlike the rarity dial, this one does touch vanilla ore.</b> A delta is netherrack below
     * its thin basalt crust, so a good share of what you dig through down there is vanilla's own
     * netherrack gold and quartz, and size is a property of the whole feature rather than of our
     * added targets. 100 leaves everything exactly as vanilla.
     */
    public static int netherVeinSize = 80;

    /**
     * How many basalt/blackstone vein attempts produce ore: one in this many. 1 converts every
     * vein, which is what shipped in 1.0.0.
     *
     * <p>Basalt deltas use denser features than the rest of the Nether - {@code ore_gold_deltas} is
     * count 20 against {@code ore_gold_nether}'s 10, and quartz is 32 against 16 - and a delta is
     * almost entirely basalt and blackstone, so nearly all 52 attempts per chunk converted. Against
     * ancient debris at 2 attempts of about 5 blocks, that is roughly a hundredfold difference, and
     * it read as scenery rather than as a find.
     *
     * <p>Declining a vein places NOTHING, because vanilla's targets are netherrack-only and a delta
     * has no netherrack. That is precisely vanilla's own behaviour there, so this dial only ever
     * removes ore WE added and never touches netherrack gold or quartz anywhere in the Nether.
     *
     * <p>Deliberately reduces the NUMBER of veins rather than their size: a vein you find is then
     * still worth mining out.
     *
     * <p>Default history: 5, raised to 8 after testing (the ore concentrates below the lava sea,
     * where a delta is solid, so digging is where density is felt; 8 gave roughly 25 gold and 56
     * quartz a chunk against 130 at rarity 5), then lowered to 2 with netherVeinSize 60 to 80 because
     * the Nether felt empty at 8 in play. AutoConfig keeps a value saved by an older version, so a
     * player updating from one keeps that number until they change it.
     */
    public static int netherOreRarity = 2;

    /**
     * Whether ruby and sapphire generate in basalt deltas.
     *
     * <p><b>This is the only thing in the mod that adds generation with no existing feature to
     * extend.</b> Mythic Upgrades restricts ruby and sapphire ore to its own {@code mythic_rifts}
     * biome, so without this our basalt and blackstone variants have nowhere to appear at all. It is
     * defensible because that mod already puts its ruby and sapphire GEODES in every Nether biome,
     * so this extends its intent rather than contradicting it - but it is still an addition, and it
     * gets its own switch for that reason.
     *
     * <p>Checked inside {@code NetherGemFeature}, not by the injector, because the feature arrives
     * through biome injection which the injector never sees.
     */
    public static boolean netherGems = true;

    /**
     * How many ruby or sapphire blocks {@code scattered_ore} scatters per attempt.
     *
     * <p>Expressed as the REAL size rather than a multiplier, so the numbers mean something: 3 is
     * ancient debris' own value exactly, and 6 is double it. Tested at 6 and it was far too much,
     * so the default sits just above debris parity — 4 reads as "a little better than debris",
     * which is what a rarer, deeper gem should feel like.
     */
    public static int netherGemSize = 4;

    /**
     * {@link #netherOreRarity}, but for Silent's Gems' nether gems.
     *
     * <p>They add ore on exactly the same terms as our gold and quartz, so they get the same dial —
     * but a separate copy of it, because eight gems and two common ores are not worth balancing
     * together. Defaults to the same value as the global one so the shipped behaviour is consistent
     * rather than arbitrary.
     */
    public static int silentGemsNetherRarity = 2;

    /** {@link #netherVeinSize}, but for Silent's Gems' nether gems. See {@link #silentGemsNetherRarity}. */
    public static int silentGemsNetherVeinSize = 80;

    /**
     * Which rarity dial governs a nether variant, by the mod that owns the ore.
     *
     * @param modId owning mod id, or {@code null} for a vanilla ore (gold and quartz)
     * @return one in this many veins converts; 1 means every vein, i.e. no thinning
     */
    public static int netherRarityFor(String modId) {
        if (modId == null) {
            return netherOreRarity;                 // our own gold and quartz
        }
        if ("silentgems".equals(modId)) {
            return silentGemsNetherRarity;
        }
        // Plain netherrack ore features, placed exactly like our own gold and quartz: the same dial.
        if ("techreborn".equals(modId) || "bigreactors".equals(modId) || "cobblemon".equals(modId)) {
            return netherOreRarity;
        }
        // Everything else - Mythic Upgrades' ruby and sapphire, Mythic Metals' four - is exempt.
        // Ruby and sapphire already have their own far rarer placement through NetherGemFeature, and
        // stacking a second thinning on top of that puts them near one in a hundred chunks.
        return 1;
    }

    /** Which vein-size dial governs a nether feature, as a percentage of the feature's own size. */
    public static int netherVeinSizeFor(String modId) {
        return "silentgems".equals(modId) ? silentGemsNetherVeinSize : netherVeinSize;
    }

    /**
     * Every value a loader's config layer pushes in, by NAME.
     *
     * <p>This replaced a positional {@code apply(...)}. With eleven settings that was merely ugly;
     * at twenty-four it is a bug waiting to happen, because any two adjacent parameters of the same
     * type can be swapped and still compile — and the symptom would be a silently wrong worldgen
     * dial, which is the hardest class of bug to notice in this mod.
     *
     * <p>The host switches arrive as a map and become the disabled set here, so that derivation exists
     * once instead of in each loader module.
     */
    public static final class Values {
        /** One switch per host stone, by {@code HostStone.name()}. */
        public final Map<String, Boolean> hosts = new HashMap<>();
        public boolean lushCaves = true;
        public boolean oreVeins = true;
        public boolean geology = false;
        public boolean sulfurCaves = true;
        public int cinnabarAmount = 100;
        public boolean bastionSafeNether = true;
        public int netherOreRarity = 2;
        public int netherVeinSize = 80;
        public boolean netherGems = true;
        public int netherGemSize = 4;
        public int overworldCopper = 75;
        public int dripstoneCopper = 50;
        public boolean createZinc = true;
        public int zincVeinSize = 10;
        public boolean mythicUpgrades = true;
        public boolean mythicMetals = true;
        public boolean silentGems = true;
        public boolean silentGemsNether = true;
        public int silentGemsNetherRarity = 2;
        public int silentGemsNetherVeinSize = 80;
        public boolean denseMekanism = true;
        public boolean powah = true;
        public boolean tfmg = true;
        public boolean energizedPower = true;
        public boolean expOres = true;
        public boolean iceAndFire = true;
        public boolean techReborn = true;
        public boolean techRebornNether = true;
        public boolean bornInChaosInfectedDiamond = false;
        public boolean modernIndustrialization = true;
        public boolean occultism = true;
        public boolean immersiveEngineering = true;
        public boolean mekanism = true;
        public boolean oreganized = true;
        public boolean malum = true;
        public boolean extremeReactors = true;
        public boolean extremeReactorsNether = true;
        public boolean cobblemon = true;
        public boolean cobblemonNether = true;
        public boolean mysticalAgriculture = true;
        public boolean things = true;
        public boolean silentGear = true;
        public boolean createNewAge = true;
        public boolean biggerReactors = true;
        public boolean embersRekindled = true;
        public boolean createTankDefenses = true;
        public boolean oresAboveDiamonds = true;
        public boolean scalingHealth = true;
        public boolean scorchedGuns = true;
        public boolean silentGearCompat = true;
        public boolean sullysMod = true;
        public boolean superbWarfare = true;
        public boolean epicPaladins = true;
        public boolean rftoolsBase = true;
        public boolean expandedDelight = true;
        public boolean theurgy = true;
        public boolean evilCraft = true;
        public boolean iterRpg = true;
        public boolean electrodynamics = true;
        public boolean denseOres = true;
        public boolean basicEndOres = true;
        public boolean basicNetherOres = true;
        public boolean werewolves = true;
        public boolean elementalcraft = true;
        public boolean treasure2 = true;
        public boolean tinkersConstruct = true;
        public boolean rubinatedNether = true;
        public boolean railcraftReborn = true;
        public boolean projectRedExploration = true;
        public boolean justEnoughGuns = true;
        public boolean createGunsmithing = true;
        public boolean bronze = true;
        public boolean miningMaster = true;
        public boolean theSilverAge = true;
        public boolean theLeadAge = true;
        public boolean gemsAndCrystals = true;
        public boolean clutter = true;
        public boolean simpleOres = true;
        public boolean theDeepVoid = true;
        public boolean valoria = true;
        public boolean overworldNetherite = true;
        public boolean buddycards = true;
        public boolean butchery = true;
        public boolean createLoveAndWar = true;
        public boolean createNuclear = true;
        public boolean darkBlades = true;
        public boolean divineRpg = true;
        public boolean fossil = true;
        public boolean samuraiDynasty = true;
        public boolean survivalInstinct = true;
        public boolean terramity = true;
        public boolean boxOfHorrors = true;
        public boolean armageddon = true;
        public boolean hazenNStuff = true;
        public boolean overworldNetheriteFabric = true;
        public boolean hbm = true;
        public boolean ironsSpellbooks = true;
        public boolean sgjourney = true;
        public boolean allomancy = true;
        public boolean bluepower = true;
        public boolean growthcraft = true;
        public boolean roundabout = true;
        public boolean primalmagick = true;
        public boolean soulsweapons = true;
        public boolean legendaryMonsters = true;
        public boolean witcherRpg = true;
        public boolean mna = true;
        public boolean deepresonance = true;
        public boolean feywild = true;
        public boolean forestryMod = true;
        public boolean evolvedmekanism = true;
        public boolean nuclearcraft = true;
        public boolean pixelmonMod = true;
        public boolean dungeonsAndCombat = true;
        public boolean psg = true;
        public boolean crystalsOverhauled = true;
        public boolean aoa3 = true;
        public boolean saltMod = true;
        public boolean geolosys = true;
    }

    /** Called by each loader's config layer whenever the config loads or is saved. */
    public static void apply(Values values) {
        // Every host has a switch: the loader's config class carries one per host, pushed by a block the
        // generator writes from the host table. A host without one stays on and the log says so, which
        // means the generator was not re-run after the table changed.
        final Set<String> disabled = new HashSet<>();
        final List<String> missing = new ArrayList<>();
        for (HostStone host : HostStone.ALL) {
            final Boolean enabled = values.hosts.get(host.name());
            if (enabled == null) {
                missing.add(host.name());
            } else if (!enabled) {
                disabled.add(host.name());
            }
        }
        disabledHosts = Set.copyOf(disabled);
        if (!missing.isEmpty()) {
            Constants.LOG.warn("Config: no switch for {}, generated as normal", missing);
        }

        oreVeins = values.oreVeins;
        geology = values.geology;
        sulfurCaves = values.sulfurCaves;
        cinnabarAmount = Math.max(0, Math.min(CINNABAR_AMOUNT_MAX, values.cinnabarAmount));
        lushCaves = values.lushCaves;
        bastionSafeNether = values.bastionSafeNether;
        netherOreRarity = values.netherOreRarity;
        netherVeinSize = values.netherVeinSize;
        netherGems = values.netherGems;
        netherGemSize = values.netherGemSize;
        overworldCopper = values.overworldCopper;
        dripstoneCopper = values.dripstoneCopper;
        createZinc = values.createZinc;
        zincVeinSize = values.zincVeinSize;
        mythicUpgrades = values.mythicUpgrades;
        mythicMetals = values.mythicMetals;
        silentGems = values.silentGems;
        silentGemsNether = values.silentGemsNether;
        silentGemsNetherRarity = values.silentGemsNetherRarity;
        silentGemsNetherVeinSize = values.silentGemsNetherVeinSize;
        denseMekanism = values.denseMekanism;
        powah = values.powah;
        tfmg = values.tfmg;
        energizedPower = values.energizedPower;
        expOres = values.expOres;
        iceAndFire = values.iceAndFire;
        techReborn = values.techReborn;
        techRebornNether = values.techRebornNether;
        bornInChaosInfectedDiamond = values.bornInChaosInfectedDiamond;
        modernIndustrialization = values.modernIndustrialization;
        occultism = values.occultism;
        immersiveEngineering = values.immersiveEngineering;
        mekanism = values.mekanism;
        oreganized = values.oreganized;
        malum = values.malum;
        extremeReactors = values.extremeReactors;
        extremeReactorsNether = values.extremeReactorsNether;
        cobblemon = values.cobblemon;
        cobblemonNether = values.cobblemonNether;
        mysticalAgriculture = values.mysticalAgriculture;
        things = values.things;
        silentGear = values.silentGear;
        createNewAge = values.createNewAge;
        biggerReactors = values.biggerReactors;
        embersRekindled = values.embersRekindled;
        createTankDefenses = values.createTankDefenses;
        oresAboveDiamonds = values.oresAboveDiamonds;
        scalingHealth = values.scalingHealth;
        scorchedGuns = values.scorchedGuns;
        silentGearCompat = values.silentGearCompat;
        sullysMod = values.sullysMod;
        superbWarfare = values.superbWarfare;
        epicPaladins = values.epicPaladins;
        rftoolsBase = values.rftoolsBase;
        expandedDelight = values.expandedDelight;
        theurgy = values.theurgy;
        evilCraft = values.evilCraft;
        iterRpg = values.iterRpg;
        electrodynamics = values.electrodynamics;
        denseOres = values.denseOres;
        basicEndOres = values.basicEndOres;
        basicNetherOres = values.basicNetherOres;
        werewolves = values.werewolves;
        elementalcraft = values.elementalcraft;
        treasure2 = values.treasure2;
        tinkersConstruct = values.tinkersConstruct;
        rubinatedNether = values.rubinatedNether;
        railcraftReborn = values.railcraftReborn;
        projectRedExploration = values.projectRedExploration;
        justEnoughGuns = values.justEnoughGuns;
        createGunsmithing = values.createGunsmithing;
        bronze = values.bronze;
        miningMaster = values.miningMaster;
        theSilverAge = values.theSilverAge;
        theLeadAge = values.theLeadAge;
        gemsAndCrystals = values.gemsAndCrystals;
        clutter = values.clutter;
        simpleOres = values.simpleOres;
        theDeepVoid = values.theDeepVoid;
        valoria = values.valoria;
        overworldNetherite = values.overworldNetherite;
        buddycards = values.buddycards;
        butchery = values.butchery;
        createLoveAndWar = values.createLoveAndWar;
        createNuclear = values.createNuclear;
        darkBlades = values.darkBlades;
        divineRpg = values.divineRpg;
        fossil = values.fossil;
        samuraiDynasty = values.samuraiDynasty;
        survivalInstinct = values.survivalInstinct;
        terramity = values.terramity;
        boxOfHorrors = values.boxOfHorrors;
        armageddon = values.armageddon;
        hazenNStuff = values.hazenNStuff;
        overworldNetheriteFabric = values.overworldNetheriteFabric;
        hbm = values.hbm;
        ironsSpellbooks = values.ironsSpellbooks;
        sgjourney = values.sgjourney;
        allomancy = values.allomancy;
        bluepower = values.bluepower;
        growthcraft = values.growthcraft;
        roundabout = values.roundabout;
        primalmagick = values.primalmagick;
        soulsweapons = values.soulsweapons;
        legendaryMonsters = values.legendaryMonsters;
        witcherRpg = values.witcherRpg;
        mna = values.mna;
        deepresonance = values.deepresonance;
        feywild = values.feywild;
        forestryMod = values.forestryMod;
        evolvedmekanism = values.evolvedmekanism;
        nuclearcraft = values.nuclearcraft;
        pixelmonMod = values.pixelmonMod;
        dungeonsAndCombat = values.dungeonsAndCombat;
        psg = values.psg;
        crystalsOverhauled = values.crystalsOverhauled;
        aoa3 = values.aoa3;
        saltMod = values.saltMod;
        geolosys = values.geolosys;

        Constants.LOG.debug("Config applied: disabled hosts={}, oreVeins={}, createZinc={}, "
                        + "zincVeinSize={}, bastionSafeNether={}, mythicUpgrades={}, mythicMetals={}, "
                        + "silentGems={}/{} (rarity {}, vein {}%)",
                disabledHosts, oreVeins, createZinc, zincVeinSize, bastionSafeNether, mythicUpgrades,
                mythicMetals, silentGems, silentGemsNether, silentGemsNetherRarity,
                silentGemsNetherVeinSize);
    }

    public static boolean isHostEnabled(String hostName) {
        return !disabledHosts.contains(hostName);
    }
}
