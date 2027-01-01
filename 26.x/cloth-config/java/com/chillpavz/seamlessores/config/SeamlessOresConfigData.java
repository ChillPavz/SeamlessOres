package com.chillpavz.seamlessores.config;

import com.chillpavz.seamlessores.Constants;
import com.chillpavz.seamlessores.SeamlessOresConfig;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.minecraft.world.InteractionResult;


/**
 * Cloth Config data class.
 *
 * <p><b>One copy for both loaders, in cloth-config/java, which each loader module compiles.</b>
 * It cannot live in {@code common} because cloth-config is a loader
 * dependency and common compiles against vanilla only. The values are pushed into
 * {@link SeamlessOresConfig}, which is where the worldgen code reads them.
 *
 * <p>All three loaders use cloth here. Only the 1.21.11 branch hand-writes a Forge screen, because
 * that is the one version with no official cloth Forge build — cloth ships one at 1.21.x and 1.20.x
 * alike, so do NOT copy 1.21.11's screen backwards into this branch.
 *
 * <p>Everything here gates <i>generation</i>, never registration — see {@link SeamlessOresConfig}.
 * A disabled mod's blocks still exist, in the creative tab and in every tag; they simply stop being
 * injected into worldgen. That is what makes a client and a server unable to disagree.
 */
@Config(name = Constants.MOD_ID)
public class SeamlessOresConfigData implements ConfigData {

    // Category ORDER is field declaration order: AutoConfig walks the declared fields and creates
    // each category the first time it sees one. So Overworld and Nether come first because they are
    // declared first, and the per-mod categories that follow are in ALPHABETICAL order by their
    // display name. Keep it that way when adding a mod - the sort is by the English name in
    // en_us.json, not by mod id, so "Create: New Age" sorts before "Create: TFMG" and
    // "Silent Gear" before "Silent's Gems" (space sorts before apostrophe).
    //
    // Which of them are SHOWN is decided at runtime by SeamlessOresConfigScreenFactory, which drops
    // the category of any mod that is not installed. Nothing is removed from the config FILE, so a
    // setting survives uninstalling and reinstalling a mod.

    // --- Overworld ------------------------------------------------------------------------------

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip
    public boolean granite = true;

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip
    public boolean diorite = true;

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip
    public boolean andesite = true;

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip
    public boolean tuff = true;

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip
    public boolean dripstone = true;

    // Removes the ore it touches rather than restyling it; see SeamlessOresConfig.lushCaves.
    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean lushCaves = true;

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean oreVeins = true;

    // Removes ore: an ore that could never form in granite, diorite, andesite or tuff stays that
    // rock instead. Off by default; see SeamlessOresConfig.geology.
    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip(count = 3)
    public boolean geology = false;


    // Copper. The ONLY overworld settings that change how much ore there is rather than how it
    // looks - see SeamlessOresConfig and the store page. 100 is vanilla exactly.
    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip(count = 3)
    @ConfigEntry.BoundedDiscrete(min = 25, max = 100)
    public int overworldCopper = 75;

    @ConfigEntry.Category("overworld")
    @ConfigEntry.Gui.Tooltip(count = 3)
    @ConfigEntry.BoundedDiscrete(min = 0, max = 100)
    public int dripstoneCopper = 50;

    // --- Sulfur Caves (26.2 and up) ---------------------------------------------------------------
    // The screen factory drops this tab where the biome does not exist, like a missing mod's tab.

    // ADDS ore, like basalt and blackstone: see OreTier.CINNABAR.
    @ConfigEntry.Category("sulfur_caves")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean cinnabar = true;

    // Percent of the default amount; see SeamlessOresConfig.cinnabarAmount.
    @ConfigEntry.Category("sulfur_caves")
    @ConfigEntry.Gui.Tooltip(count = 2)
    @ConfigEntry.BoundedDiscrete(min = 0, max = 300)
    public int cinnabarAmount = 100;

    // Removes ore as well; see SeamlessOresConfig.sulfurCaves.
    @ConfigEntry.Category("sulfur_caves")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean sulfurCaves = true;

    // --- Nether ---------------------------------------------------------------------------------

    /** Adds gold and quartz where vanilla has none - see the tooltip. */
    @ConfigEntry.Category("nether")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean basalt = true;

    /** Adds gold and quartz where vanilla has none - see the tooltip. */
    @ConfigEntry.Category("nether")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean blackstone = true;

    @ConfigEntry.Category("nether")
    @ConfigEntry.Gui.Tooltip(count = 3)
    public boolean bastionSafeNether = true;

    @ConfigEntry.Category("nether")
    @ConfigEntry.Gui.Tooltip(count = 3)
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int netherOreRarity = 2;

    @ConfigEntry.Category("nether")
    @ConfigEntry.Gui.Tooltip(count = 3)
    @ConfigEntry.BoundedDiscrete(min = 25, max = 100)
    public int netherVeinSize = 80;

    // --- Modded Stones ----------------------------------------------------------------------------
    // One switch per stone that another mod adds (Blockus, Create, Mythic Upgrades and so on), for the
    // ores that end up inside it. The screen factory hides the switch of a stone whose mod is absent.

    // BEGIN GENERATED modded stone switches (tools/generate_assets.py, from the host table)
    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean minecraftBlackstone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean blockusLimestone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean blockusMarble = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean blockusBluestone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean blockusViridite = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createAsurine = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createCrimsite = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createLimestone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createOchrum = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createScorchia = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createScoria = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean createVeridium = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean minecraftCalcite = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean minecraftSmoothBasalt = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean forbiddenArcanusDarkstone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicupgradesAquamarineSchist = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicupgradesCitrineSchist = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicupgradesPeridotSchist = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicupgradesTopazSchist = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicupgradesSapphireSchist = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicupgradesJadeSchist = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean regionsUnexploredMossyStone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean regionsUnexploredArgillite = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean regionsUnexploredChalk = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean promenadeAsphalt = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean promenadeBlunite = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean wilderwildGabbro = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean yungscavebiomesAncientSandstone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean naturesSpiritChert = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean naturesSpiritTravertine = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean naturesSpiritWhiteChalk = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean naturesSpiritPinkSandstone = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean primalmagickMarble = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean samuraiDynastySpiritStone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean hbmStoneResourceLimestone = true;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendFlavolite = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendViolecite = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendSulphuricRock = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendBrimstone = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendUmbralith = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendAzureJadestone = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendSandyJadestone = false;

    @ConfigEntry.Category("modded_stones")
    @ConfigEntry.Gui.Tooltip
    public boolean betterendViridJadestone = false;
    // END GENERATED modded stone switches

    // --- Create ---------------------------------------------------------------------------------

    @ConfigEntry.Category("create")
    @ConfigEntry.Gui.Tooltip
    public boolean createZinc = true;

    @ConfigEntry.Category("create")
    @ConfigEntry.Gui.Tooltip(count = 3)
    @ConfigEntry.BoundedDiscrete(min = 6, max = 12)
    public int zincVeinSize = 10;

    // --- Create: New Age ------------------------------------------------------------------------

    @ConfigEntry.Category("create_new_age")
    @ConfigEntry.Gui.Tooltip
    public boolean createNewAge = true;

    // --- Create: TFMG ---------------------------------------------------------------------------

    @ConfigEntry.Category("tfmg")
    @ConfigEntry.Gui.Tooltip
    public boolean tfmg = true;

    // --- Dense Mekanism -------------------------------------------------------------------------

    @ConfigEntry.Category("dense_mekanism")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean denseMekanism = true;

    // --- Energized Power ------------------------------------------------------------------------

    @ConfigEntry.Category("energized_power")
    @ConfigEntry.Gui.Tooltip
    public boolean energizedPower = true;

    // --- Mystical Agriculture -------------------------------------------------------------------

    @ConfigEntry.Category("mystical_agriculture")
    @ConfigEntry.Gui.Tooltip
    public boolean mysticalAgriculture = true;

    // --- Mythic Metals --------------------------------------------------------------------------

    @ConfigEntry.Category("mythic_metals")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicMetals = true;

    // --- Mythic Upgrades ------------------------------------------------------------------------

    @ConfigEntry.Category("mythic_upgrades")
    @ConfigEntry.Gui.Tooltip
    public boolean mythicUpgrades = true;

    @ConfigEntry.Category("mythic_upgrades")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean netherGems = true;

    @ConfigEntry.Category("mythic_upgrades")
    @ConfigEntry.Gui.Tooltip(count = 2)
    @ConfigEntry.BoundedDiscrete(min = 3, max = 6)
    public int netherGemSize = 4;

    // --- Occultism ------------------------------------------------------------------------------

    @ConfigEntry.Category("occultism")
    @ConfigEntry.Gui.Tooltip
    public boolean occultism = true;

    // --- Ice and Fire ---------------------------------------------------------------------------

    @ConfigEntry.Category("ice_and_fire")
    @ConfigEntry.Gui.Tooltip
    public boolean iceAndFire = true;

    // --- Powah ----------------------------------------------------------------------------------

    @ConfigEntry.Category("powah")
    @ConfigEntry.Gui.Tooltip
    public boolean powah = true;

    // --- Silent Gear ----------------------------------------------------------------------------

    @ConfigEntry.Category("silent_gear")
    @ConfigEntry.Gui.Tooltip
    public boolean silentGear = true;

    // --- Silent's Gems --------------------------------------------------------------------------
    // The one mod that gets more than a single switch, because its two halves are different kinds
    // of change. The overworld gems restyle ore that already generates in granite, diorite,
    // andesite and tuff - balance-neutral. The eight generating nether gems target c:netherracks
    // only, so our basalt and blackstone variants ADD ore, exactly as our own gold and quartz do,
    // and they therefore need the same two dials. Both default to the global nether values so the
    // shipped behaviour is consistent rather than arbitrary.

    @ConfigEntry.Category("silents_gems")
    @ConfigEntry.Gui.Tooltip(count = 2)
    public boolean silentGems = true;

    @ConfigEntry.Category("silents_gems")
    @ConfigEntry.Gui.Tooltip(count = 3)
    public boolean silentGemsNether = true;

    @ConfigEntry.Category("silents_gems")
    @ConfigEntry.Gui.Tooltip(count = 2)
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int silentGemsNetherRarity = 2;

    @ConfigEntry.Category("silents_gems")
    @ConfigEntry.Gui.Tooltip(count = 2)
    @ConfigEntry.BoundedDiscrete(min = 25, max = 100)
    public int silentGemsNetherVeinSize = 80;

    // --- Tech Reborn ----------------------------------------------------------------------------

    @ConfigEntry.Category("tech_reborn")
    @ConfigEntry.Gui.Tooltip
    public boolean techReborn = true;

    @ConfigEntry.Category("tech_reborn")
    @ConfigEntry.Gui.Tooltip(count = 3)
    public boolean techRebornNether = true;

    // --- Things ---------------------------------------------------------------------------------

    @ConfigEntry.Category("things")
    @ConfigEntry.Gui.Tooltip
    public boolean things = true;

    // --- Theurgy -------------------------------------------------------------------------------------

    @ConfigEntry.Category("theurgy")
    @ConfigEntry.Gui.Tooltip
    public boolean theurgy = true;

    // --- EvilCraft -----------------------------------------------------------------------------------

    @ConfigEntry.Category("evilcraft")
    @ConfigEntry.Gui.Tooltip
    public boolean evilCraft = true;

    // --- BetterNether --------------------------------------------------------------------------------

    @ConfigEntry.Category("betternether")
    @ConfigEntry.Gui.Tooltip
    public boolean betterNether = true;

    // --- Dense Ores ----------------------------------------------------------------------------------

    @ConfigEntry.Category("dense_ores")
    @ConfigEntry.Gui.Tooltip
    public boolean denseOres = true;

    // --- Railcraft Reborn ----------------------------------------------------------------------------

    @ConfigEntry.Category("railcraftreborn")
    @ConfigEntry.Gui.Tooltip
    public boolean railcraftReborn = true;

    // --- Bronze --------------------------------------------------------------------------------------

    @ConfigEntry.Category("bronze")
    @ConfigEntry.Gui.Tooltip
    public boolean bronze = true;

    // --- Oritech -------------------------------------------------------------------------------------

    @ConfigEntry.Category("oritech")
    @ConfigEntry.Gui.Tooltip
    public boolean oritech = true;

    // --- The Silver Age ------------------------------------------------------------------------------

    @ConfigEntry.Category("thesilverage")
    @ConfigEntry.Gui.Tooltip
    public boolean theSilverAge = true;

    // --- The Lead Age --------------------------------------------------------------------------------

    @ConfigEntry.Category("theleadage")
    @ConfigEntry.Gui.Tooltip
    public boolean theLeadAge = true;

    // --- Gems and Crystals ---------------------------------------------------------------------------

    @ConfigEntry.Category("gemsandcrystals")
    @ConfigEntry.Gui.Tooltip
    public boolean gemsAndCrystals = true;

    // --- Stellaris -----------------------------------------------------------------------------------

    @ConfigEntry.Category("stellaris")
    @ConfigEntry.Gui.Tooltip
    public boolean stellaris = true;

    // --- SimpleOres ----------------------------------------------------------------------------------

    @ConfigEntry.Category("simpleores")
    @ConfigEntry.Gui.Tooltip
    public boolean simpleOres = true;

    // --- Butchery ------------------------------------------------------------------------------------

    @ConfigEntry.Category("butchery")
    @ConfigEntry.Gui.Tooltip
    public boolean butchery = true;

    // --- DarkBlades ----------------------------------------------------------------------------------

    @ConfigEntry.Category("darkblades")
    @ConfigEntry.Gui.Tooltip
    public boolean darkBlades = true;

    // --- Treasure2 -----------------------------------------------------------------------------------

    @ConfigEntry.Category("treasure2")
    @ConfigEntry.Gui.Tooltip
    public boolean treasure2 = true;

    // --- Just Enough Guns ----------------------------------------------------------------------------

    @ConfigEntry.Category("justenoughguns")
    @ConfigEntry.Gui.Tooltip
    public boolean justEnoughGuns = true;

    // --- Electrodynamics -----------------------------------------------------------------------------

    @ConfigEntry.Category("electrodynamics")
    @ConfigEntry.Gui.Tooltip
    public boolean electrodynamics = true;

    // --- Mekanism ------------------------------------------------------------------------------------

    @ConfigEntry.Category("mekanism")
    @ConfigEntry.Gui.Tooltip
    public boolean mekanism = true;

    // --- RFTools Base --------------------------------------------------------------------------------

    @ConfigEntry.Category("rftools_base")
    @ConfigEntry.Gui.Tooltip
    public boolean rftoolsBase = true;

    // --- Werewolves: Become a Beast ------------------------------------------------------------------

    @ConfigEntry.Category("werewolves")
    @ConfigEntry.Gui.Tooltip
    public boolean werewolves = true;

    // --- HBM's Nuclear Tech: Continuum ---------------------------------------------------------------

    @ConfigEntry.Category("hbm")
    @ConfigEntry.Gui.Tooltip
    public boolean hbm = true;

    // --- Allomancy -----------------------------------------------------------------------------------

    @ConfigEntry.Category("allomancy")
    @ConfigEntry.Gui.Tooltip
    public boolean allomancy = true;

    // --- Growthcraft Community Edition ---------------------------------------------------------------

    @ConfigEntry.Category("growthcraft")
    @ConfigEntry.Gui.Tooltip
    public boolean growthcraft = true;

    // --- Primal Magick -------------------------------------------------------------------------------

    @ConfigEntry.Category("primalmagick")
    @ConfigEntry.Gui.Tooltip
    public boolean primalmagick = true;

    // --- Deep Resonance ------------------------------------------------------------------------------

    @ConfigEntry.Category("deepresonance")
    @ConfigEntry.Gui.Tooltip
    public boolean deepresonance = true;

    // --- NuclearCraft: Neoteric ----------------------------------------------------------------------

    @ConfigEntry.Category("nuclearcraft")
    @ConfigEntry.Gui.Tooltip
    public boolean nuclearcraft = true;

    // --- Crystals Overhauled -------------------------------------------------------------------------

    @ConfigEntry.Category("crystals_overhauled")
    @ConfigEntry.Gui.Tooltip
    public boolean crystalsOverhauled = true;

    // --- Samurai Dynasty -----------------------------------------------------------------------------

    @ConfigEntry.Category("samuraidynasty")
    @ConfigEntry.Gui.Tooltip
    public boolean samuraiDynasty = true;


    /** Registers the config and wires it to the common holder. Safe on client and dedicated server. */
    public static void register() {
        AutoConfig.register(SeamlessOresConfigData.class, GsonConfigSerializer::new);
        AutoConfig.getConfigHolder(SeamlessOresConfigData.class).registerSaveListener((holder, data) -> {
            data.push();
            return InteractionResult.SUCCESS;
        });
        AutoConfig.getConfigHolder(SeamlessOresConfigData.class).getConfig().push();
    }

    /**
     * Copies these values into the loader-agnostic holder that worldgen reads.
     *
     * <p>Assigned BY NAME into {@link SeamlessOresConfig.Values} rather than passed positionally.
     * With two dozen settings, half of them {@code boolean} and half {@code int}, a positional call
     * lets any two neighbours be transposed and still compile — and the symptom would be a silently
     * wrong worldgen dial, which is the least visible kind of bug this mod can have.
     */
    public void push() {
        final SeamlessOresConfig.Values values = new SeamlessOresConfig.Values();

        values.cinnabarAmount = cinnabarAmount;
        values.lushCaves = lushCaves;
        values.sulfurCaves = sulfurCaves;
        // BEGIN GENERATED host switches (tools/generate_assets.py, from the host table)
        values.hosts.put("granite", granite);
        values.hosts.put("diorite", diorite);
        values.hosts.put("andesite", andesite);
        values.hosts.put("tuff", tuff);
        values.hosts.put("dripstone", dripstone);
        values.hosts.put("cinnabar", cinnabar);
        values.hosts.put("basalt", basalt);
        values.hosts.put("blackstone", blackstone);
        values.hosts.put("minecraft_blackstone", minecraftBlackstone);
        values.hosts.put("blockus_limestone", blockusLimestone);
        values.hosts.put("blockus_marble", blockusMarble);
        values.hosts.put("blockus_bluestone", blockusBluestone);
        values.hosts.put("blockus_viridite", blockusViridite);
        values.hosts.put("create_asurine", createAsurine);
        values.hosts.put("create_crimsite", createCrimsite);
        values.hosts.put("create_limestone", createLimestone);
        values.hosts.put("create_ochrum", createOchrum);
        values.hosts.put("create_scorchia", createScorchia);
        values.hosts.put("create_scoria", createScoria);
        values.hosts.put("create_veridium", createVeridium);
        values.hosts.put("minecraft_calcite", minecraftCalcite);
        values.hosts.put("minecraft_smooth_basalt", minecraftSmoothBasalt);
        values.hosts.put("forbidden_arcanus_darkstone", forbiddenArcanusDarkstone);
        values.hosts.put("mythicupgrades_aquamarine_schist", mythicupgradesAquamarineSchist);
        values.hosts.put("mythicupgrades_citrine_schist", mythicupgradesCitrineSchist);
        values.hosts.put("mythicupgrades_peridot_schist", mythicupgradesPeridotSchist);
        values.hosts.put("mythicupgrades_topaz_schist", mythicupgradesTopazSchist);
        values.hosts.put("mythicupgrades_sapphire_schist", mythicupgradesSapphireSchist);
        values.hosts.put("mythicupgrades_jade_schist", mythicupgradesJadeSchist);
        values.hosts.put("regions_unexplored_mossy_stone", regionsUnexploredMossyStone);
        values.hosts.put("regions_unexplored_argillite", regionsUnexploredArgillite);
        values.hosts.put("regions_unexplored_chalk", regionsUnexploredChalk);
        values.hosts.put("promenade_asphalt", promenadeAsphalt);
        values.hosts.put("promenade_blunite", promenadeBlunite);
        values.hosts.put("wilderwild_gabbro", wilderwildGabbro);
        values.hosts.put("yungscavebiomes_ancient_sandstone", yungscavebiomesAncientSandstone);
        values.hosts.put("natures_spirit_chert", naturesSpiritChert);
        values.hosts.put("natures_spirit_travertine", naturesSpiritTravertine);
        values.hosts.put("natures_spirit_white_chalk", naturesSpiritWhiteChalk);
        values.hosts.put("natures_spirit_pink_sandstone", naturesSpiritPinkSandstone);
        values.hosts.put("primalmagick_marble", primalmagickMarble);
        values.hosts.put("samurai_dynasty_spirit_stone", samuraiDynastySpiritStone);
        values.hosts.put("hbm_stone_resource_limestone", hbmStoneResourceLimestone);
        values.hosts.put("betterend_flavolite", betterendFlavolite);
        values.hosts.put("betterend_violecite", betterendViolecite);
        values.hosts.put("betterend_sulphuric_rock", betterendSulphuricRock);
        values.hosts.put("betterend_brimstone", betterendBrimstone);
        values.hosts.put("betterend_umbralith", betterendUmbralith);
        values.hosts.put("betterend_azure_jadestone", betterendAzureJadestone);
        values.hosts.put("betterend_sandy_jadestone", betterendSandyJadestone);
        values.hosts.put("betterend_virid_jadestone", betterendViridJadestone);
        // END GENERATED host switches
        values.oreVeins = oreVeins;
        values.geology = geology;

        values.bastionSafeNether = bastionSafeNether;
        values.netherOreRarity = netherOreRarity;
        values.netherVeinSize = netherVeinSize;

        values.overworldCopper = overworldCopper;
        values.dripstoneCopper = dripstoneCopper;
        values.createZinc = createZinc;
        values.zincVeinSize = zincVeinSize;

        values.mythicUpgrades = mythicUpgrades;
        values.netherGems = netherGems;
        values.netherGemSize = netherGemSize;

        values.mythicMetals = mythicMetals;

        values.silentGems = silentGems;
        values.silentGemsNether = silentGemsNether;
        values.silentGemsNetherRarity = silentGemsNetherRarity;
        values.silentGemsNetherVeinSize = silentGemsNetherVeinSize;

        values.denseMekanism = denseMekanism;
        values.powah = powah;
        values.tfmg = tfmg;
        values.energizedPower = energizedPower;
        values.techReborn = techReborn;
        values.techRebornNether = techRebornNether;
        values.occultism = occultism;
        values.iceAndFire = iceAndFire;
        values.mysticalAgriculture = mysticalAgriculture;
        values.things = things;
        values.silentGear = silentGear;
        values.createNewAge = createNewAge;
        values.theurgy = theurgy;
        values.evilCraft = evilCraft;
        values.betterNether = betterNether;
        values.denseOres = denseOres;
        values.railcraftReborn = railcraftReborn;
        values.bronze = bronze;
        values.oritech = oritech;
        values.theSilverAge = theSilverAge;
        values.theLeadAge = theLeadAge;
        values.gemsAndCrystals = gemsAndCrystals;
        values.stellaris = stellaris;
        values.simpleOres = simpleOres;
        values.butchery = butchery;
        values.darkBlades = darkBlades;
        values.treasure2 = treasure2;
        values.justEnoughGuns = justEnoughGuns;
        values.electrodynamics = electrodynamics;
        values.mekanism = mekanism;
        values.rftoolsBase = rftoolsBase;
        values.werewolves = werewolves;
        values.hbm = hbm;
        values.allomancy = allomancy;
        values.growthcraft = growthcraft;
        values.primalmagick = primalmagick;
        values.deepresonance = deepresonance;
        values.nuclearcraft = nuclearcraft;
        values.crystalsOverhauled = crystalsOverhauled;
        values.samuraiDynasty = samuraiDynasty;

        SeamlessOresConfig.apply(values);
    }
}
