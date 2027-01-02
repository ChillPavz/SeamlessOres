package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.Constants;
import com.chillpavz.seamlessores.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An ore we produce host-matched variants of.
 *
 * <p>Ores are declared by <b>ResourceLocation, not Block reference</b>, so third-party ores can be
 * declared without compiling against their mod. The ids resolve at two different times:
 * <ul>
 *   <li><b>Registration</b> (before other mods may have registered): vanilla ids are resolved for
 *       {@code ofLegacyCopy}; modded ores never resolve here — their block properties are baked by
 *       tier instead, because mod load order is not ours to rely on.</li>
 *   <li><b>Worldgen injection</b> (server start, every registry complete): all ids resolve.</li>
 * </ul>
 *
 * <p>An ore only applies to a host stone if it has a vanilla equivalent for that host's tier, so
 * quartz never pairs with granite and iron never pairs with basalt. <b>This is also what stops us
 * inventing ore for third-party mods:</b> an ore that targets only
 * {@code stone_ore_replaceables} gets a null {@code deepslateOre}, so it produces granite, diorite
 * and andesite variants but no tuff one, because it never generates in tuff to begin with.
 *
 * @param name             id suffix in the game's own rock, e.g. {@code iron} -> {@code granite_iron_ore}.
 *                         Unique per host only: Nether gold is also {@code gold}, because no such rock
 *                         takes both
 * @param key              unique across the table, the id suffix in a stone another mod places (one of
 *                         those can take both golds: {@code create_scoria_nether_gold_ore}) and the key
 *                         of the geology rule. The overlay key, except for Silent's Gems' Nether gems,
 *                         which share their overworld gem's art
 * @param overlay          texture key, {@code seamlessores:block/<overlay>_overlay}. Separate from
 *                         {@code name} because overworld and nether gold are different <i>textures</i>
 * @param deepslateOverlay overlay for DEEPSLATE-tier hosts when the mod draws that tier
 *                         differently, or null to reuse {@code overlay}. Only Mythic Metals'
 *                         unobtainium needs it: its deepslate ore is animated and its stone one is not
 * @param requiredModId    mod that must be loaded for this ore's variants to exist, or null for
 *                         vanilla. The registered block set stays derived: both sides have the mod or
 *                         neither, so client and server always agree
 * @param stoneOre         id of the ore this stands in for in stone-tier hosts, or null
 * @param deepslateOre     id for deepslate-tier hosts, or null
 * @param netherOre        id for nether-tier hosts, or null
 * @param xp               experience dropped on break, for stone and nether tiers
 * @param deepslateXp      experience for DEEPSLATE-tier hosts, or null to reuse {@code xp}. Only
 *                         Mythic Metals' morkite needs it: 1-2 in stone but 1-3 in deepslate
 * @param redstoneLike     redstone ore is a {@code RedStoneOreBlock} (lit state, random ticks), not a
 *                         plain {@code DropExperienceBlock}, and handles its own xp internally
 * @param skipHosts        host names to leave alone because the ore's own mod already ships a
 *                         seamless variant for them. Ours would otherwise take that host over: the
 *                         injector prepends its targets, so it would win against the mod's own entry
 * @param strength         hardness and blast resistance where the ore's own mod sets them, or null for
 *                         the vanilla ore convention, which the vanilla block a variant copies carries
 * @param endOre           id of the ore's End form, or null. No host of the game's own takes it (the End
 *                         has only end stone); it pairs with the End stones other mods place, which
 *                         take it as "the first form the ore has"
 */
public record OreType(String name, String key, String overlay, String deepslateOverlay, String requiredModId,
                      ResourceLocation stoneOre, ResourceLocation deepslateOre, ResourceLocation netherOre,
                      IntProvider xp, IntProvider deepslateXp, boolean redstoneLike,
                      Set<String> skipHosts, Strength strength, ResourceLocation endOre) {

    private static final IntProvider NONE = ConstantInt.of(0);

    /** Hardness and blast resistance in a stone or Nether host, then in a deepslate-tier one. */
    public record Strength(float hardness, float resistance, float deepHardness, float deepResistance) {}

    /** An ore keyed by its overlay, at the vanilla ore strength. */
    private static OreType ore(String name, String overlay, String deepslateOverlay, String requiredModId,
                               ResourceLocation stoneOre, ResourceLocation deepslateOre, ResourceLocation netherOre,
                               IntProvider xp, IntProvider deepslateXp, boolean redstoneLike,
                               Set<String> skipHosts) {
        return new OreType(name, overlay, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre,
                netherOre, xp, deepslateXp, redstoneLike, skipHosts, null, null);
    }

    /** The same ore with the strength its own mod sets, read from that mod's jar. */
    private OreType withStrength(float hardness, float resistance, float deepHardness, float deepResistance) {
        return new OreType(name, key, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre, netherOre,
                xp, deepslateXp, redstoneLike, skipHosts,
                new Strength(hardness, resistance, deepHardness, deepResistance), endOre);
    }

    /** An ore with no deepslate form: stone tier only, or Nether only. */
    private OreType withStrength(float hardness, float resistance) {
        return withStrength(hardness, resistance, hardness, resistance);
    }

    /** The same ore under another key. */
    private OreType withKey(String key) {
        return new OreType(name, key, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre, netherOre,
                xp, deepslateXp, redstoneLike, skipHosts, strength, endOre);
    }

    /** The same ore, given no variant in the named hosts (see {@code skipHosts}). */
    private OreType skipping(String... hosts) {
        return new OreType(name, key, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre, netherOre,
                xp, deepslateXp, redstoneLike, Set.of(hosts), strength, endOre);
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    private static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    private static OreType overworld(String name, IntProvider xp) {
        return ore(name, name, null, null,
                mc(name + "_ore"), mc("deepslate_" + name + "_ore"), null, xp, null, false, Set.of());
    }

    private static OreType nether(String name, String overlay, String oreId, IntProvider xp) {
        return ore(name, overlay, null, null, null, null, mc(oreId), xp, null, false, Set.of());
    }

    // XP values verified against Blocks.java in the decompiled source. Vanilla uses the SAME
    // value for a stone ore and its deepslate counterpart, so host rock never changes xp - do not
    // "improve" on this without reading the mechanics section of the maintainer notes first.
    public static final OreType COAL = overworld("coal", UniformInt.of(0, 2));
    public static final OreType IRON = overworld("iron", ConstantInt.of(0));
    public static final OreType COPPER = overworld("copper", ConstantInt.of(0));
    public static final OreType GOLD = overworld("gold", ConstantInt.of(0));
    public static final OreType LAPIS = overworld("lapis", UniformInt.of(2, 5));
    public static final OreType DIAMOND = overworld("diamond", UniformInt.of(3, 7));
    // No dripstone emerald: emerald generates in the mountains only, where dripstone caves never reach.
    public static final OreType EMERALD = overworld("emerald", UniformInt.of(3, 7)).skipping("dripstone");
    public static final OreType REDSTONE = ore("redstone", "redstone", null, null,
            mc("redstone_ore"), mc("deepslate_redstone_ore"), null, ConstantInt.of(0), null, true, Set.of());

    // Nether. NETHER_GOLD is separate from GOLD despite the same block-name suffix: different
    // overlay textures (gold over stone vs over netherrack), and they never share a host.
    public static final OreType NETHER_GOLD = nether("gold", "nether_gold", "nether_gold_ore", UniformInt.of(0, 1));
    public static final OreType QUARTZ = nether("quartz", "quartz", "nether_quartz_ore", UniformInt.of(2, 5));

    /**
     * The first modded ore, and the proof of the data-driven design. Facts verified against the real
     * Create jar (mod id {@code create}): blocks {@code create:zinc_ore} /
     * {@code create:deepslate_zinc_ore}; loot drops {@code create:raw_zinc} in the vanilla iron
     * shape; worldgen is a plain {@code minecraft:ore} feature on the SAME two replaceables tags as
     * vanilla — so our injection restyles existing zinc generation, balance-neutral; tool tier is
     * {@code needs_iron_tool} (NOT stone, unlike iron/copper). XP 0 by raw-metal convention.
     */
    public static final OreType ZINC = ore("zinc", "zinc", null, "create",
            of("create", "zinc_ore"), of("create", "deepslate_zinc_ore"),
            null, ConstantInt.of(0), null, false, Set.of());

    // --- Mythic Upgrades (mod id mythicupgrades, MIT) -------------------------------------------
    // The five overworld ores target the SAME replaceables tags as vanilla, so injecting them is a
    // pure restyle at zero balance cost. Ruby and sapphire are block_match netherrack only, so their
    // basalt/blackstone variants ADD ore, the same caveat as our nether gold and quartz, and ride
    // the same host toggles and bastion protection. Ametrine and jade are End ores (end_stone only).
    // Ametrine has an End form for one host: Mythic Upgrades' own jade schist, laid over the ametrine
    // its End biome placed first. Jade has none: nothing places a stone over it.
    private static OreType mythic(String name, IntProvider xp) {
        return ore(name, name, null, "mythicupgrades",
                of("mythicupgrades", name + "_ore"), of("mythicupgrades", "deepslate_" + name + "_ore"),
                null, xp, null, false, Set.of());
    }

    private static OreType mythicEnd(String name, IntProvider xp) {
        return new OreType(name, name, name, null, "mythicupgrades", null, null, null, xp, null, false,
                Set.of(), null, of("mythicupgrades", name + "_ore"));
    }

    private static OreType mythicNether(String name, IntProvider xp) {
        return ore(name, name, null, "mythicupgrades", null, null,
                of("mythicupgrades", name + "_ore"), xp, null, false, Set.of());
    }

    public static final OreType AQUAMARINE = mythic("aquamarine", UniformInt.of(6, 14));
    public static final OreType CITRINE = mythic("citrine", UniformInt.of(6, 14));
    public static final OreType PERIDOT = mythic("peridot", UniformInt.of(6, 14));
    public static final OreType TOPAZ = mythic("topaz", UniformInt.of(6, 14));
    public static final OreType NECOIUM = mythic("necoium", ConstantInt.of(0));
    public static final OreType RUBY = mythicNether("ruby", UniformInt.of(4, 10));
    public static final OreType SAPPHIRE = mythicNether("sapphire", UniformInt.of(4, 10));
    // XP 6-14, hardness 3.0 and blast resistance 9.0 (end stone's), read from MythicBlocks on every band.
    public static final OreType AMETRINE = mythicEnd("ametrine", UniformInt.of(6, 14)).withStrength(3.0F, 9.0F);

    // --- Mythic Metals (mod id mythicmetals, MIT) -----------------------------------------------
    // Every fact here was read out of the real jar; see the mapping table in the maintainer notes.
    //
    // THE RULE THAT STOPS US INVENTING ORE: ten of these target stone_ore_replaceables ONLY, so they
    // generate in granite, diorite and andesite but NEVER in tuff, which lives in
    // deepslate_ore_replaceables. Those get a null deepslateOre and so produce three variants, not
    // four. Giving them a tuff variant would add ore that does not exist.
    //
    // XP: only morkite, stormyx and unobtainium drop any at all - the rest are registered through
    // MythicBlocks' createOre overload that takes no experience provider. Morkite is also the reason
    // deepslateXp exists: 1-2 in stone but 1-3 in deepslate.
    private static OreType mmBoth(String name, IntProvider xp, IntProvider deepslateXp) {
        return ore(name, name, null, "mythicmetals",
                of("mythicmetals", name + "_ore"), of("mythicmetals", "deepslate_" + name + "_ore"),
                null, xp, deepslateXp, false, Set.of());
    }

    /** Stone tier only: generates in granite, diorite and andesite, never in tuff. */
    private static OreType mmStone(String name) {
        return mmStone(name, NONE);
    }

    private static OreType mmStone(String name, IntProvider xp) {
        return ore(name, name, null, "mythicmetals",
                of("mythicmetals", name + "_ore"), null, null, xp, null, false, Set.of());
    }

    private static OreType mmNether(String name, String overlay, String oreId, IntProvider xp,
                                    Set<String> skipHosts) {
        return ore(name, overlay, null, "mythicmetals", null, null,
                of("mythicmetals", oreId), xp, null, false, skipHosts);
    }

    // Both tiers: granite, diorite, andesite and tuff.
    public static final OreType ADAMANTITE = mmBoth("adamantite", NONE, null)
            .withStrength(4.0F, 5.0F, 6.0F, 12.0F);
    public static final OreType CARMOT = mmBoth("carmot", NONE, null)
            .withStrength(5.5F, 6.5F, 6.5F, 12.0F);
    public static final OreType MORKITE = mmBoth("morkite", UniformInt.of(1, 2), UniformInt.of(1, 3))
            .withStrength(3.0F, 4.0F, 3.0F, 4.0F);
    public static final OreType MYTHRIL = mmBoth("mythril", NONE, null)
            .withStrength(5.0F, 6.0F, 5.5F, 6.5F);
    public static final OreType PROMETHEUM = mmBoth("prometheum", NONE, null)
            .withStrength(5.0F, 6.0F, 6.0F, 7.0F);
    public static final OreType RUNITE = mmBoth("runite", NONE, null)
            .withStrength(8.0F, 9.0F, 9.0F, 10.0F);
    /** Unobtainium's DEEPSLATE ore is animated (4 frames) while its stone one is a still image. */
    public static final OreType UNOBTAINIUM = ore("unobtainium", "unobtainium",
            "unobtainium_deepslate", "mythicmetals",
            of("mythicmetals", "unobtainium_ore"), of("mythicmetals", "deepslate_unobtainium_ore"),
            null, NONE, UniformInt.of(4, 7), false, Set.of())
            .withStrength(16.0F, 13000.0F, 21.0F, 14000.0F);

    // Stone tier only.
    public static final OreType AQUARIUM = mmStone("aquarium")
            .withStrength(4.0F, 5.0F);
    public static final OreType BANGLUM = mmStone("banglum")
            .withStrength(5.0F, 5.5F);
    public static final OreType KYBER = mmStone("kyber")
            .withStrength(3.0F, 4.0F);
    public static final OreType MANGANESE = mmStone("manganese")
            .withStrength(3.0F, 4.0F);
    public static final OreType OSMIUM = mmStone("osmium")
            .withStrength(4.0F, 5.0F);
    public static final OreType PLATINUM = mmStone("platinum")
            .withStrength(3.5F, 4.5F);
    public static final OreType QUADRILLUM = mmStone("quadrillum")
            .withStrength(3.5F, 4.5F);
    public static final OreType SILVER = mmStone("silver")
            .withStrength(2.5F, 3.5F);
    public static final OreType STARRITE = mmStone("starrite", UniformInt.of(3, 6))
            .withStrength(5.0F, 6.0F);
    public static final OreType TIN = mmStone("tin")
            .withStrength(2.0F, 3.0F);
    /**
     * Orichalcum targets both replaceables tags, but Mythic Metals ships its OWN
     * {@code tuff_orichalcum_ore} through an explicit {@code block_match tuff} target that sits
     * ahead of its deepslate tag entry. Tuff is therefore already seamless, and a variant of ours
     * would take that host away from it, because the injector prepends. So tuff is skipped, while
     * the deepslate form is still this ore wherever another mod's stone swallows it.
     */
    public static final OreType ORICHALCUM = mmBoth("orichalcum", NONE, null).skipping("tuff")
            .withStrength(5.5F, 6.5F, 6.0F, 7.0F);

    // Nether. Like our own gold and quartz these ADD ore, so they ride the basalt and blackstone
    // host toggles and the bastion protection. BANGLUM's nether form reuses the plain name for the
    // same reason NETHER_GOLD does: the host already disambiguates, since the overworld form only
    // pairs with stone-tier hosts and this one only with nether hosts.
    public static final OreType NETHER_BANGLUM =
            mmNether("banglum", "nether_banglum", "nether_banglum_ore", NONE, Set.of())
            .withStrength(5.0F, 5.5F);
    public static final OreType MIDAS_GOLD = mmNether("midas_gold", "midas_gold", "midas_gold_ore", NONE, Set.of())
            .withStrength(4.0F, 5.0F);
    public static final OreType PALLADIUM = mmNether("palladium", "palladium", "palladium_ore", NONE, Set.of())
            .withStrength(5.0F, 6.0F);
    /** Mythic Metals already ships {@code blackstone_stormyx_ore}, so we only add the basalt one. */
    public static final OreType STORMYX =
            mmNether("stormyx", "stormyx", "stormyx_ore", UniformInt.of(2, 4), Set.of("blackstone"))
            .withStrength(5.0F, 6.0F);

    // --- Silent's Gems (mod id silentgems, MIT) -------------------------------------------------
    // Every gem targets BOTH replaceables tags, so all four host stones apply and injecting them is
    // a pure restyle. Loot is the plain vanilla shape (silk touch returns the block, otherwise the
    // gem with the ore_drops fortune formula), so the generator transforms their tables directly.
    //
    // XP was read out of the jar rather than assumed, and generalising would have been wrong twice:
    // GemOreBlock's constructor hardcodes UniformInt.of(1, 5) for the twenty gems, but silver is
    // ConstantInt.of(0) and chaos is UniformInt.of(3, 7), each built by its own factory method.
    //
    // NAME PREFIXES ARE LOAD BEARING. Our block id is <host>_<name>_ore, and five of these ores
    // share a name with one we already ship: aquamarine, citrine, peridot and topaz collide with
    // Mythic Upgrades, and silver with Mythic Metals. With both mods installed the same id would be
    // registered twice. Those five carry a `silents_` prefix; the rest keep the plain name.
    // Ruby and sapphire need NO prefix even though Mythic Upgrades has both: theirs are netherrack
    // only, so they never share a host with these (and from 6.0.0 an id carries the ore's mod). Different hosts,
    // no clash. The overlay key follows the name, so the prefixed five need their own art files.
    private static OreType silentGem(String name, IntProvider xp) {
        final String plain = name.startsWith("silents_") ? name.substring("silents_".length()) : name;
        return ore(name, name, null, "silentgems",
                of("silentgems", plain + "_ore"), of("silentgems", "deepslate_" + plain + "_ore"),
                null, xp, null, false, Set.of());
    }

    private static final IntProvider GEM_XP = UniformInt.of(1, 5);

    public static final OreType SG_ALEXANDRITE = silentGem("alexandrite", GEM_XP);
    public static final OreType SG_AMMOLITE = silentGem("ammolite", GEM_XP);
    public static final OreType SG_BLACK_DIAMOND = silentGem("black_diamond", GEM_XP);
    public static final OreType SG_CARNELIAN = silentGem("carnelian", GEM_XP);
    public static final OreType SG_GARNET = silentGem("garnet", GEM_XP);
    public static final OreType SG_HELIODOR = silentGem("heliodor", GEM_XP);
    public static final OreType SG_IOLITE = silentGem("iolite", GEM_XP);
    public static final OreType SG_KYANITE = silentGem("kyanite", GEM_XP);
    public static final OreType SG_MOLDAVITE = silentGem("moldavite", GEM_XP);
    public static final OreType SG_PEARL = silentGem("pearl", GEM_XP);
    public static final OreType SG_ROSE_QUARTZ = silentGem("rose_quartz", GEM_XP);
    // Same block names as Mythic Upgrades' nether ruby and sapphire, but their own art: the overlay
    // key differs, or both mods' variants would share one texture.
    public static final OreType SG_RUBY = ore("ruby", "silents_ruby", null, "silentgems",
            of("silentgems", "ruby_ore"), of("silentgems", "deepslate_ruby_ore"), null, GEM_XP, null, false, Set.of());
    public static final OreType SG_SAPPHIRE = ore("sapphire", "silents_sapphire", null, "silentgems",
            of("silentgems", "sapphire_ore"), of("silentgems", "deepslate_sapphire_ore"), null, GEM_XP, null, false, Set.of());
    public static final OreType SG_TANZANITE = silentGem("tanzanite", GEM_XP);
    public static final OreType SG_TURQUOISE = silentGem("turquoise", GEM_XP);
    public static final OreType SG_WHITE_DIAMOND = silentGem("white_diamond", GEM_XP);
    // Prefixed to avoid a block id clash, see above.
    public static final OreType SG_AQUAMARINE = silentGem("silents_aquamarine", GEM_XP);
    public static final OreType SG_CITRINE = silentGem("silents_citrine", GEM_XP);
    public static final OreType SG_PERIDOT = silentGem("silents_peridot", GEM_XP);
    public static final OreType SG_TOPAZ = silentGem("silents_topaz", GEM_XP);
    /** A metal, not a gem: drops raw_silver and gives no experience. */
    public static final OreType SG_SILVER = silentGem("silents_silver", NONE);
    /** Chaos drops chaos_essence and is the only one of these with its own experience range. */
    public static final OreType SG_CHAOS = silentGem("chaos", UniformInt.of(3, 7))
            .withStrength(5.0F, 3.0F, 6.0F, 3.0F);

    // --- Seven more third-party mods ------------------------------------------------------------
    // All target both replaceables tags (so all four hosts) except Create: New Age's thorium, which
    // is stone tier only. XP was read from each jar rather than assumed, and "it is a metal so it
    // gives nothing" would have been wrong for two of them:
    //   Dense Mekanism  fluorite UniformInt(1, 4), the other four nothing
    //   Powah           all three uraninite grades ConstantInt(0)
    //   Energized Power ConstantInt(0)
    //   TFMG, Things, Create: New Age  no DropExperienceBlock anywhere in the jar, so nothing
    //   Silent Gear     bort UniformInt(3, 7)  <- INFERRED, not proven; see the maintainer notes
    //
    // Loot is TRANSFORMED from each mod's own tables (the generator entries carry no raw_drop),
    // because Dense Mekanism and Powah both use set_count and a hand-built vanilla-shape table
    // would change their yields. Same call as Mythic Metals.
    private static OreType modded(String name, String modId, String namespace, String plain,
                                  IntProvider xp) {
        return ore(name, name, null, modId,
                of(namespace, plain + "_ore"), of(namespace, "deepslate_" + plain + "_ore"),
                null, xp, null, false, Set.of());
    }

    // Dense Mekanism. Its blocks are dense_<ore>_ore / dense_deepslate_<ore>_ore, so the plain name
    // does not follow the usual pattern and each is spelled out.
    private static OreType dmek(String ore, IntProvider xp) {
        return ore("dense_" + ore, "dense_" + ore, null, "densemekanism",
                of("densemekanism", "dense_" + ore + "_ore"),
                of("densemekanism", "dense_deepslate_" + ore + "_ore"),
                null, xp, null, false, Set.of());
    }

    public static final OreType DENSE_FLUORITE = dmek("fluorite", UniformInt.of(1, 4))
            .withStrength(5.0F, 9.0F, 6.0F, 9.0F);
    public static final OreType DENSE_LEAD = dmek("lead", NONE)
            .withStrength(5.0F, 9.0F, 6.0F, 9.0F);
    public static final OreType DENSE_OSMIUM = dmek("osmium", NONE)
            .withStrength(7.5F, 12.0F, 8.5F, 12.0F);
    public static final OreType DENSE_TIN = dmek("tin", NONE)
            .withStrength(5.0F, 6.0F, 6.0F, 6.0F);
    public static final OreType DENSE_URANIUM = dmek("uranium", NONE)
            .withStrength(5.0F, 9.0F, 6.0F, 9.0F);

    // Powah. Three grades of the same ore, named uraninite_ore_poor / _dense in the mod.
    private static OreType powah(String name, String plain) {
        return ore(name, name, null, "powah",
                of("powah", plain), of("powah", "deepslate_" + plain), null, NONE, null, false, Set.of());
    }

    public static final OreType URANINITE = powah("uraninite", "uraninite_ore")
            .withStrength(3.2F, 8.0F, 4.5F, 3.0F);
    public static final OreType URANINITE_POOR = powah("uraninite_poor", "uraninite_ore_poor")
            .withStrength(3.0F, 8.0F, 4.5F, 3.0F);
    public static final OreType URANINITE_DENSE = powah("uraninite_dense", "uraninite_ore_dense")
            .withStrength(4.0F, 8.0F, 4.5F, 3.0F);

    // Create: The Factory Must Grow. Its bauxite, galena, lignite and fireclay are NOT ores, they
    // are striated deposit blocks placed by create:layered_ore, so only these three apply.
    public static final OreType TFMG_LEAD = modded("lead", "tfmg", "tfmg", "lead", NONE);
    public static final OreType TFMG_LITHIUM = modded("lithium", "tfmg", "tfmg", "lithium", NONE);
    public static final OreType TFMG_NICKEL = modded("nickel", "tfmg", "tfmg", "nickel", NONE);

    /** Prefixed: plain {@code tin} is already Mythic Metals', and both are stone-tier hosts. */
    public static final OreType ENERGIZED_TIN =
            modded("energized_tin", "energizedpower", "energizedpower", "tin", NONE);

    public static final OreType GLEAMING = modded("gleaming", "things", "things", "gleaming", NONE);
    public static final OreType BORT =
            modded("bort", "silentgear", "silentgear", "bort", UniformInt.of(3, 7))
            .withStrength(4.0F, 10.0F, 4.0F, 10.0F);

    /**
     * Create: New Age targets {@code stone_ore_replaceables} only, so thorium generates in granite,
     * diorite and andesite but never tuff. Its magnetite_block is excluded: a whole-block deposit at
     * 15 veins per chunk, not an ore with blobs on a host stone.
     */
    public static final OreType THORIUM = ore("thorium", "thorium", null, "create_new_age",
            of("create_new_age", "thorium_ore"), null, null, NONE, null, false, Set.of())
            .withStrength(3.5F, 3.5F);

    // Silent's Gems in the NETHER. Like our own gold and quartz these ADD ore, because the mod
    // targets c:netherracks only, so they ride the basalt and blackstone host toggles, the nether
    // rarity and vein-size dials, and the bastion protection.
    //
    // ONLY EIGHT OF THE TWENTY-ONE NETHER GEMS ARE HERE, and that is the whole point: the other
    // thirteen (ammolite, aquamarine, garnet, heliodor, kyanite, opal, peridot, rose_quartz, ruby,
    // sapphire, topaz, turquoise, white_diamond) have count 0 AND size 0 in their placed features,
    // so they are registered but place nothing. Giving those a variant would invent ore outright.
    // A feature can target the right tag and still be inert - check the placement counts too.
    //
    // These reuse the overworld overlay rather than needing new art: measured against the mod's own
    // nether textures, the existing masks land 96-100% on the gem pixels, because Silent's Gems
    // draws the same blobs on netherrack that it draws on stone.
    //
    // Air exposure is INHERITED from the mod's feature (discard 0.0, so they do show on exposed
    // faces). That is deliberate: we extend their target list rather than adding a feature, and a
    // gem visible in a netherrack wall should still be visible when the wall is basalt. Contrast
    // Mythic Upgrades' ruby and sapphire, which are genuinely new veins through NetherGemFeature at
    // discard 1.0, copied from ancient debris.
    private static OreType silentNether(String name, String plain) {
        return ore(name, name, null, "silentgems", null, null,
                of("silentgems", "nether_" + plain + "_ore"), GEM_XP, null, false, Set.of())
                .withKey("nether_" + name);
    }

    public static final OreType SG_N_ALEXANDRITE = silentNether("alexandrite", "alexandrite")
            .withStrength(4.0F, 4.0F);
    public static final OreType SG_N_BLACK_DIAMOND = silentNether("black_diamond", "black_diamond")
            .withStrength(4.0F, 4.0F);
    public static final OreType SG_N_CARNELIAN = silentNether("carnelian", "carnelian")
            .withStrength(4.0F, 4.0F);
    public static final OreType SG_N_CITRINE = silentNether("silents_citrine", "citrine")
            .withStrength(4.0F, 4.0F);
    public static final OreType SG_N_IOLITE = silentNether("iolite", "iolite")
            .withStrength(4.0F, 4.0F);
    public static final OreType SG_N_MOLDAVITE = silentNether("moldavite", "moldavite")
            .withStrength(4.0F, 4.0F);
    public static final OreType SG_N_PEARL = silentNether("pearl", "pearl")
            .withStrength(4.0F, 4.0F);
    // --- Ice and Fire Community Edition (mod id iceandfire, LGPL-3.0). NeoForge only at 1.21.1 ----
    // The same PREFIXED ids as 1.20.1 (Silent's Gems has its own sapphire and silver). Sapphire has no
    // deepslate tier (its feature targets stone_ore_replaceables only). Read from IafBlocks 2.1.4:
    // silver 3.0/3.0 with 2 experience (CE's change; the 1.20.1 build drops none), sapphire 4.0/3.0
    // with 3 to 7. The deepslate silver ore has specks of its own, so its own overlay.
    public static final OreType IAF_SAPPHIRE = ore(
            "iceandfire_sapphire", "iceandfire_sapphire", null, "iceandfire",
            of("iceandfire", "sapphire_ore"), null, null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 3.0F);
    public static final OreType IAF_SILVER = ore(
            "iceandfire_silver", "iceandfire_silver", "iceandfire_deepslate_silver", "iceandfire",
            of("iceandfire", "silver_ore"), of("iceandfire", "deepslate_silver_ore"), null,
            ConstantInt.of(2), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);
    public static final OreType SG_N_TANZANITE = silentNether("tanzanite", "tanzanite")
            .withStrength(4.0F, 4.0F);

    // --- Tech Reborn (Fabric only at 1.21.1) ------------------------------------------------------
    // XP read from TR's OreDistribution enum, which hands each ore block its range: ruby and sapphire
    // 2-6, every other ore 0. There is no uranium at 1.21.1. Prefixed where the plain name is taken,
    // and bauxite because Modern Industrialization has one too.
    public static final OreType TR_BAUXITE = modded("techreborn_bauxite", "techreborn", "techreborn", "bauxite", NONE);
    public static final OreType TR_GALENA = modded("galena", "techreborn", "techreborn", "galena", NONE);
    public static final OreType TR_IRIDIUM = modded("iridium", "techreborn", "techreborn", "iridium", NONE);
    public static final OreType TR_LEAD = modded("techreborn_lead", "techreborn", "techreborn", "lead", NONE);
    public static final OreType TR_RUBY =
            modded("techreborn_ruby", "techreborn", "techreborn", "ruby", UniformInt.of(2, 6));
    public static final OreType TR_SAPPHIRE =
            modded("techreborn_sapphire", "techreborn", "techreborn", "sapphire", UniformInt.of(2, 6));
    public static final OreType TR_SILVER = modded("techreborn_silver", "techreborn", "techreborn", "silver", NONE);
    public static final OreType TR_TIN = modded("techreborn_tin", "techreborn", "techreborn", "tin", NONE);

    // --- Modern Industrialization (NeoForge only at 1.21.1) ----------------------------------------
    // XP read from MIMaterials: bauxite and monazite 1-4, salt 1-3, lignite coal 0-2. The rest take
    // OrePart's default, UniformInt.of(0, 0).
    /**
     * Modern Industrialization builds each ore as a full copy of its host rock ({@code stone} or
     * {@code deepslate}) and then raises only the hardness, by 1.5: the vanilla ore hardness, the
     * rock's blast resistance of 6.0. Read from this version's jar; its 1.20.1 build sets 3.0.
     */
    private static OreType mi(String name, String plain, IntProvider xp) {
        return modded(name, "modern_industrialization", "modern_industrialization", plain, xp)
                .withStrength(3.0F, 6.0F, 4.5F, 6.0F);
    }

    public static final OreType MI_ANTIMONY = mi("antimony", "antimony", NONE);
    public static final OreType MI_BAUXITE = mi("mi_bauxite", "bauxite", UniformInt.of(1, 4));
    public static final OreType MI_LEAD = mi("mi_lead", "lead", NONE);
    public static final OreType MI_LIGNITE_COAL = mi("lignite_coal", "lignite_coal", UniformInt.of(0, 2));
    public static final OreType MI_MONAZITE = mi("monazite", "monazite", UniformInt.of(1, 4));
    public static final OreType MI_NICKEL = mi("mi_nickel", "nickel", NONE);
    public static final OreType MI_SALT = mi("salt", "salt", UniformInt.of(1, 3));
    public static final OreType MI_TIN = mi("mi_tin", "tin", NONE);
    public static final OreType MI_TUNGSTEN = mi("tungsten", "tungsten", NONE);
    public static final OreType MI_URANIUM = mi("uranium", "uranium", NONE);

    /**
     * Occultism puts the tier word LAST ({@code silver_ore_deepslate}), so this cannot use
     * {@link #modded}. Its silver ore is a plain {@code Block}: no experience.
     */
    public static final OreType OCCULTISM_SILVER = ore("occultism_silver", "occultism_silver", null,
            "occultism", of("occultism", "silver_ore"), of("occultism", "silver_ore_deepslate"),
            null, NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);

    /** Extreme Reactors registers yellorite with an xp range of 0, 0. Its overlay animates. */
    public static final OreType YELLORITE = modded("yellorite", "bigreactors", "bigreactors", "yellorite", NONE)
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);

    /** Mystical Agriculture: Cucumber's BaseOreBlock with 2-5 on both tiers. */
    public static final OreType INFERIUM =
            modded("inferium", "mysticalagriculture", "mysticalagriculture", "inferium", UniformInt.of(2, 5));
    public static final OreType PROSPERITY =
            modded("prosperity", "mysticalagriculture", "mysticalagriculture", "prosperity", UniformInt.of(2, 5));

    // --- Immersive Engineering (NeoForge only at 1.21.1) --------------------------------------
    // Five ores, and every one of its features targets stone_ore_replaceables AND
    // deepslate_ore_replaceables, so each gets all four overworld hosts and none of them invents ore.
    //
    // This cannot use modded(): IE puts the tier word FIRST (ore_lead, deepslate_ore_lead), the
    // opposite of Occultism's trailing one. Its ore blocks are plain Blocks with no experience
    // provider, so no XP, and their properties are vanilla's own (3.0/3.0 in stone, 4.5/3.0 in
    // deepslate), read from IEBlocks$Metals rather than assumed.
    //
    // Lead, nickel, silver and uranium are prefixed because those names are already taken on this
    // branch. Aluminum is free and is prefixed anyway, so that all five line up with the pack's
    // family keys and with the one overlay file the mod and the pack share. Block ids are a one-way
    // door, so these names are now fixed.
    //
    // ITS FEATURES ARE NOT minecraft:ore. They are immersiveengineering:ie_ore, whose config is IE's
    // own record rather than an OreConfiguration, which is why the band worldgen has a foreign
    // config path - see ForeignOreTargets. Art used with BluSunrize's permission (14 Sept 2026);
    // crediting Immersive Engineering and BluSunrize is a condition of it.
    private static OreType immersiveEngineering(String name, String metal) {
        return ore(name, name, null, "immersiveengineering",
                of("immersiveengineering", "ore_" + metal),
                of("immersiveengineering", "deepslate_ore_" + metal),
                null, NONE, null, false, Set.of());
    }

    public static final OreType IE_ALUMINUM = immersiveEngineering("ie_aluminum", "aluminum");
    public static final OreType IE_LEAD = immersiveEngineering("ie_lead", "lead");
    public static final OreType IE_NICKEL = immersiveEngineering("ie_nickel", "nickel");
    public static final OreType IE_SILVER = immersiveEngineering("ie_silver", "silver");
    public static final OreType IE_URANIUM = immersiveEngineering("ie_uranium", "uranium");

    // Mekanism (MIT, Aidan C. Brady). Five ores, all five on stone_ore_replaceables plus
    // deepslate_ore_replaceables, so every overworld host is a pure restyle.
    //
    // ITS FEATURES ARE NOT minecraft:ore either: mekanism:ore, configured by its own record
    // ResizableOreFeatureConfig, so it goes through the same ForeignOreTargets path IE needed.
    // Read from its jar rather than assumed: BlockOre is strength(3, 3) and the deepslate form
    // 4.5 / 3, which is exactly the convention createBlock bakes, so no STRENGTH_OVERRIDES entry.
    // Tool tier is stone for all ten blocks. XP is the one place they differ from each other:
    // OreType carries minExp/maxExp and only FLUORITE passes any, 1 to 4.
    private static OreType mekanism(String name, String ore, IntProvider xp) {
        return ore(name, name, null, "mekanism",
                of("mekanism", ore + "_ore"), of("mekanism", "deepslate_" + ore + "_ore"),
                null, xp, null, false, Set.of());
    }

    public static final OreType MEK_FLUORITE = mekanism("mek_fluorite", "fluorite", UniformInt.of(1, 4));
    public static final OreType MEK_LEAD = mekanism("mek_lead", "lead", NONE);
    public static final OreType MEK_OSMIUM = mekanism("mek_osmium", "osmium", NONE);
    public static final OreType MEK_TIN = mekanism("mek_tin", "tin", NONE);
    public static final OreType MEK_URANIUM = mekanism("mek_uranium", "uranium", NONE);

    // --- Oreganized ------------------------------------------------------------------------------
    // Lead and silver, both on the replaceables tags, so a pure restyle. Its ore blocks copy gold
    // ore (3/3, 4.5/3 in deepslate) with no experience, which is the convention, so no override.
    // Prefixed because lead and silver are taken on this branch; the overlay is shared with the pack.
    public static final OreType OREGANIZED_LEAD = modded("oreganized_lead", "oreganized", "oreganized", "lead", NONE);
    public static final OreType OREGANIZED_SILVER = modded("oreganized_silver", "oreganized", "oreganized", "silver", NONE);

    // --- Malum, 1.21.1 (NeoForge, Malum 1.8.2) --------------------------------------------------------
    // Its ore art is used with SammySemicolon's permission (8 Oct 2026; the jar says All Rights
    // Reserved), credited in the README as Immersive Engineering is. Read from the jars: every feature
    // below is plain minecraft:ore on the vanilla replaceables tags (blazing quartz on
    // base_stone_nether), so all of it is a pure restyle. Cthonic gold has NO variant: its own feature
    // reads its first target to decide whether to grow clusters (see the maintainer notes).
    // Strength from MalumBlockProperties (stone / deepslate, resistance 3 throughout); no
    // needs_*_tool tags, so any pickaxe, as the vanilla convention our variants copy.
    private static OreType malum(String name, String overlay, String stoneId, String deepslateId, IntProvider xp,
                                 IntProvider deepslateXp) {
        return ore(name, overlay, null, "malum", of("malum", stoneId), of("malum", deepslateId), null,
                xp, deepslateXp, false, Set.of());
    }

    /** Soulstone: a DropExperienceBlock of UniformInt.of(14, 18) on both tiers. */
    public static final OreType MALUM_SOULSTONE =
            malum("soulstone", "soulstone", "soulstone_ore", "deepslate_soulstone_ore", UniformInt.of(14, 18), null)
                    .withStrength(5.0F, 3.0F, 7.0F, 3.0F);
    /** Natural quartz; its deepslate form is deepslate_quartz_ore. One overlay serves both tiers. */
    public static final OreType MALUM_NATURAL_QUARTZ =
            malum("natural_quartz", "natural_quartz", "natural_quartz_ore", "deepslate_quartz_ore",
                    UniformInt.of(1, 4), UniformInt.of(2, 5))
                    .withStrength(4.0F, 3.0F, 6.0F, 3.0F);
    /** Brilliance: brilliant_stone and brilliant_deepslate. The overlay is the ore's own glow layer. */
    public static final OreType MALUM_BRILLIANCE =
            malum("brilliance", "brilliant", "brilliant_stone", "brilliant_deepslate",
                    UniformInt.of(14, 18), UniformInt.of(16, 26))
                    .withStrength(3.0F, 3.0F, 5.0F, 3.0F);
    /**
     * Blazing quartz: Nether only, and its feature already targets base_stone_nether, so basalt and
     * blackstone are a restyle like the overworld hosts (no ore added). Light 6, as the ore.
     */
    public static final OreType MALUM_BLAZING_QUARTZ =
            ore("blazing_quartz", "blazing_quartz", null, "malum", null, null, of("malum", "blazing_quartz_ore"),
                    UniformInt.of(4, 7), null, false, Set.of())
                    .withStrength(3.0F, 3.0F);

    // --- Nether ores that ADD ore (Sept 2026) -----------------------------------------------------
    // Each targets netherrack only, so basalt and blackstone variants put ore where the mod places
    // none. Behind the owning mod's own nether switch and thinned by netherOreRarity, like our gold
    // and quartz.
    private static OreType netherOnlyModded(String name, String modId, String oreId, IntProvider xp) {
        return ore(name, name, null, modId, null, null, of(modId, oreId), xp, null, false, Set.of());
    }

    /** Tech Reborn's three: OreDistribution passes them no experience. */
    public static final OreType TR_CINNABAR = netherOnlyModded("cinnabar", "techreborn", "cinnabar_ore", NONE);
    public static final OreType TR_PYRITE = netherOnlyModded("pyrite", "techreborn", "pyrite_ore", NONE);
    public static final OreType TR_SPHALERITE = netherOnlyModded("sphalerite", "techreborn", "sphalerite_ore", NONE);

    /** Extreme Reactors registers benitoite through the two-argument registerOreBlock, which passes 3, 5. */
    public static final OreType BENITOITE =
            netherOnlyModded("benitoite", "bigreactors", "benitoite_ore", UniformInt.of(3, 5));

    /**
     * Silent's Gems' opal: a {@code GemOreBlock} like every other gem, so {@link #GEM_XP}. It is
     * TRANSLUCENT, painted at partial opacity over each rock, so every host carries its own
     * precomposited overlay (the generator's {@code host_overlays}). Its nether feature places
     * nothing (size 0, count 0), so there are no basalt or blackstone variants.
     */
    public static final OreType SG_OPAL = silentGem("opal", GEM_XP);

    // --- Cobblemon (Fabric and NeoForge at 1.21.1) --------------------------------------------------
    // Every evolution stone ore comes from Cobblemon's evolutionStoneOre helpers: a DropExperienceBlock
    // with UniformInt.of(1, 2), stone and deepslate alike, and the nether fire stone the same. Fire
    // stone is the one type carrying all three tiers, because its nether ore shares the art.
    private static final IntProvider COBBLEMON_XP = UniformInt.of(1, 2);

    // Five of them also give off light: the lightLevel argument of those same helpers, identical on
    // stone and deepslate, and the nether fire stone sets 10 directly. A variant that did not match
    // would go dark the moment it replaced Cobblemon's ore.
    private static final Map<String, Integer> LIGHT = Map.ofEntries(
            Map.entry("gleaming", 5),
            Map.entry("darkblades_dark", 15),
            Map.entry("buddycards_luminis", 3),
            Map.entry("crystals_overhauled_azurite", 2),
            Map.entry("crystals_overhauled_celestite", 2),
            Map.entry("crystals_overhauled_citrine", 2),
            Map.entry("crystals_overhauled_heliodor", 2),
            Map.entry("crystals_overhauled_malachite", 2),
            Map.entry("crystals_overhauled_onyx", 2),
            Map.entry("crystals_overhauled_peridotite", 2),
            Map.entry("crystals_overhauled_rhodochrosite", 2),
            Map.entry("crystals_overhauled_sapphire", 2),
            Map.entry("psg_nether_sulphur", 1),
            Map.entry("soulsweapons_moonstone", 9),
            Map.entry("irons_spellbooks_mithril", 9),
            Map.entry("hbm_nether_coal", 10),
            Map.entry("dawn_stone", 7), Map.entry("fire_stone", 10), Map.entry("shiny_stone", 12),
            Map.entry("sun_stone", 2), Map.entry("thunder_stone", 6), Map.entry("blazing_quartz", 6),
            Map.entry("dimensional_shard", 7), Map.entry("nether_dimensional_shard", 7), Map.entry("armageddon_voiderite", 5));

    /** Block light the counterpart ore emits in this host: 0 for almost every ore, the same on every tier but for unobtainium. */
    public int lightFor(HostStone host) {
        // Mythic Metals' deepslate unobtainium alone gives 1.
        return "unobtainium".equals(name) && host.tier() == OreTier.DEEPSLATE ? 1 : LIGHT.getOrDefault(name, 0);
    }

    private static OreType cobblemon(String plain) {
        return modded(plain, "cobblemon", "cobblemon", plain, COBBLEMON_XP);
    }

    public static final OreType CB_DAWN_STONE = cobblemon("dawn_stone");
    public static final OreType CB_DUSK_STONE = cobblemon("dusk_stone");
    public static final OreType CB_ICE_STONE = cobblemon("ice_stone");
    public static final OreType CB_LEAF_STONE = cobblemon("leaf_stone");
    // Cobblemon ships its own dripstone_moon_stone_ore, so ours would take that host over.
    public static final OreType CB_MOON_STONE = cobblemon("moon_stone").skipping("dripstone");
    public static final OreType CB_SHINY_STONE = cobblemon("shiny_stone");
    public static final OreType CB_SUN_STONE = cobblemon("sun_stone");
    public static final OreType CB_THUNDER_STONE = cobblemon("thunder_stone");
    public static final OreType CB_WATER_STONE = cobblemon("water_stone");
    public static final OreType CB_FIRE_STONE = ore("fire_stone", "fire_stone", null, "cobblemon",
            of("cobblemon", "fire_stone_ore"), of("cobblemon", "deepslate_fire_stone_ore"),
            of("cobblemon", "nether_fire_stone_ore"), COBBLEMON_XP, null, false, Set.of());

    // --- Born in Chaos (mod id born_in_chaos_v1, All Rights Reserved; its author's permission, 20 Oct 2026) ---
    // Infected diamond: a trap that looks exactly like diamond ore (its models draw the game's own diamond
    // textures, so its overlay is ours) and drops nothing; breaking it spawns a Diamond Thermite (OreProcedures).
    // Only the deepslate form is declared: by the geology rule tuff is the one game rock that keeps diamond.
    // Its feature matches deepslate only, so the tuff variant ADDS ore, behind a switch that is off by
    // default (addsOre). Strength 4.5/3.0, read from InfectedDeepslateDiamondOreBlock.
    public static final OreType INFECTED_DIAMOND = ore("infected_diamond", "diamond", null, "born_in_chaos_v1",
            null, of("born_in_chaos_v1", "infected_deepslate_diamond_ore"), null, NONE, null, false, Set.of())
            .withKey("infected_diamond").withStrength(4.5F, 3.0F);

    // --- Create Propulsion: Simulated (mod id createpropulsion, MIT): platinum, iron convention, no XP. NeoForge at 1.21.1 ---
    public static final OreType CP_PLATINUM = ore(
            "createpropulsion_platinum", "createpropulsion_platinum", null, "createpropulsion",
            of("createpropulsion", "platinum_ore"), of("createpropulsion", "deepslate_platinum_ore"), null,
            NONE, null, false, Set.of());

    // --- Hazen 'N Stuff (mod id hazennstuff, PolyForm Shield 1.0.0): strength 3.0, 2 to 4 XP; zenalite generates in the End only; solar core is a Nether ore in netherrack and blackstone (the blackstone form is the mod's own, so no blackstone variant). NeoForge at 1.21.1 ---
    public static final OreType HNS_CHLOROPHYTE = ore(
            "chlorophyte", "chlorophyte", null, "hazennstuff",
            of("hazennstuff", "chlorophyte_ore"), null, null,
            UniformInt.of(2, 4), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);
    public static final OreType HNS_DREADSTONE = ore(
            "dreadstone", "dreadstone", null, "hazennstuff",
            null, of("hazennstuff", "dreadstone_ore"), null,
            UniformInt.of(2, 4), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);
    public static final OreType HNS_SOLAR_CORE = ore(
            "solar_core", "solar_core", null, "hazennstuff",
            null, null, of("hazennstuff", "solar_core_netherrack_ore"),
            UniformInt.of(2, 4), null, false, Set.of("blackstone"))
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);

    // --- Actually Additions (mod id actuallyadditions, MIT): black quartz, stone's properties at 1.5 hardness, 10.0 blast resistance, no XP. NeoForge at 1.21.1 ---
    public static final OreType AA_BLACK_QUARTZ = ore(
            "black_quartz", "black_quartz", null, "actuallyadditions",
            of("actuallyadditions", "black_quartz_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(1.5F, 10.0F, 1.5F, 10.0F);

    // --- Superb Warfare (mod id superbwarfare, GPL-3.0): 3.0 hardness, 5.0 blast resistance (8.0 deep), no XP ---
    public static final OreType SW_GALENA = ore(
            "superbwarfare_galena", "superbwarfare_galena", null, "superbwarfare",
            of("superbwarfare", "galena_ore"), of("superbwarfare", "deepslate_galena_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 8.0F);
    public static final OreType SW_SCHEELITE = ore(
            "superbwarfare_scheelite", "superbwarfare_scheelite", null, "superbwarfare",
            of("superbwarfare", "scheelite_ore"), of("superbwarfare", "deepslate_scheelite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 8.0F);
    public static final OreType SW_SILVER = ore(
            "superbwarfare_silver", "superbwarfare_silver", null, "superbwarfare",
            of("superbwarfare", "silver_ore"), of("superbwarfare", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 8.0F);

    // --- Epic Paladins (mod id epicpaladins, LGPL-3.0): diamond ore's properties at strength 4.0, 3 to 7 XP; jade is End only (no host) ---
    public static final OreType EP_ARCLIGHT = ore(
            "arclight", "arclight", null, "epicpaladins",
            of("epicpaladins", "arclight_ore"), of("epicpaladins", "deepslate_arclight_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 4.0F, 4.0F, 4.0F);
    public static final OreType EP_BLOODSTONE = ore(
            "epicpaladins_bloodstone", "epicpaladins_bloodstone", null, "epicpaladins",
            of("epicpaladins", "bloodstone_ore"), of("epicpaladins", "deepslate_bloodstone_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 4.0F, 4.0F, 4.0F);
    public static final OreType EP_CRYORIUM = ore(
            "cryorium", "cryorium", null, "epicpaladins",
            of("epicpaladins", "cryorium_ore"), of("epicpaladins", "deepslate_cryorium_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 4.0F, 4.0F, 4.0F);
    public static final OreType EP_MOONLIGHT = ore(
            "moonlight", "moonlight", null, "epicpaladins",
            null, null, of("epicpaladins", "moonlight_ore"),
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 4.0F);

    // --- RFTools Base (mod id rftoolsbase, MIT): dimensional shard, 3.0 hardness, 5.0 blast resistance, no XP ---
    public static final OreType RFT_SHARD = ore(
            "dimensional_shard", "dimensional_shard", null, "rftoolsbase",
            of("rftoolsbase", "dimensionalshard_overworld"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 5.0F);
    public static final OreType RFT_NETHER_SHARD = ore(
            "nether_dimensional_shard", "dimensional_shard", null, "rftoolsbase",
            null, null, of("rftoolsbase", "dimensionalshard_nether"),
            NONE, null, false, Set.of())
            .withKey("nether_dimensional_shard")
            .withStrength(3.0F, 5.0F);

    // --- Expanded Delight (mod id expandeddelight, MIT): salt, iron convention, 0 to 2 XP. Fabric at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType ED_SALT = ore(
            "expandeddelight_salt", "expandeddelight_salt", null, "expandeddelight",
            of("expandeddelight", "salt_ore"), of("expandeddelight", "deepslate_salt_ore"), null,
            UniformInt.of(0, 2), null, false, Set.of());

    // --- Theurgy (mod id theurgy; its art is CC BY-SA 4.0): sal ammoniac, iron convention, 2 to 5 XP ---
    public static final OreType TH_SAL_AMMONIAC = ore(
            "sal_ammoniac", "sal_ammoniac", null, "theurgy",
            of("theurgy", "sal_ammoniac_ore"), of("theurgy", "deepslate_sal_ammoniac_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());

    // --- EvilCraft (mod id evilcraft; its images are CC BY 4.0): dark ore glows when touched and drops 1 to 5 XP, as redstone ore does; 3.0 ---
    public static final OreType EC_DARK = ore(
            "dark", "dark", null, "evilcraft",
            of("evilcraft", "dark_ore"), of("evilcraft", "dark_ore_deepslate"), null,
            UniformInt.of(1, 5), null, true, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);

    // --- Electrodynamics (mod id electrodynamics; its art may be redistributed with credit to its author and a link to its page): 17 minerals, placed by its own rule test ---
    public static final OreType EDY_ALUMINUM = ore(
            "electrodynamics_aluminum", "electrodynamics_aluminum", null, "electrodynamics",
            of("electrodynamics", "orealuminum"), of("electrodynamics", "deepslateorealuminum"), null,
            NONE, null, false, Set.of())
            .withStrength(4.0F, 4.4F, 5.5F, 5.9F);
    public static final OreType EDY_CHROMIUM = ore(
            "electrodynamics_chromium", "electrodynamics_chromium", null, "electrodynamics",
            of("electrodynamics", "orechromium"), of("electrodynamics", "deepslateorechromium"), null,
            NONE, null, false, Set.of())
            .withStrength(10.0F, 6.5F, 11.5F, 8.0F);
    public static final OreType EDY_FLUORITE = ore(
            "electrodynamics_fluorite", "electrodynamics_fluorite", null, "electrodynamics",
            of("electrodynamics", "orefluorite"), of("electrodynamics", "deepslateorefluorite"), null,
            NONE, null, false, Set.of())
            .withStrength(2.0F, 2.0F, 3.5F, 3.5F);
    public static final OreType EDY_LEAD = ore(
            "electrodynamics_lead", "electrodynamics_lead", null, "electrodynamics",
            of("electrodynamics", "orelead"), of("electrodynamics", "deepslateorelead"), null,
            NONE, null, false, Set.of())
            .withStrength(4.0F, 8.0F, 5.5F, 9.5F);
    public static final OreType EDY_LITHIUM = ore(
            "electrodynamics_lithium", "electrodynamics_lithium", "electrodynamics_lithium_deepslate", "electrodynamics",
            of("electrodynamics", "orelithium"), of("electrodynamics", "deepslateorelithium"), null,
            NONE, null, false, Set.of())
            .withStrength(4.0F, 8.0F, 5.5F, 9.5F);
    public static final OreType EDY_MOLYBDENUM = ore(
            "electrodynamics_molybdenum", "electrodynamics_molybdenum", null, "electrodynamics",
            of("electrodynamics", "oremolybdenum"), of("electrodynamics", "deepslateoremolybdenum"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 4.5F);
    public static final OreType EDY_MONAZITE = ore(
            "electrodynamics_monazite", "electrodynamics_monazite", null, "electrodynamics",
            of("electrodynamics", "oremonazite"), of("electrodynamics", "deepslateoremonazite"), null,
            NONE, null, false, Set.of())
            .withStrength(6.0F, 4.5F, 7.5F, 6.0F);
    public static final OreType EDY_NITER = ore(
            "electrodynamics_niter", "electrodynamics_niter", null, "electrodynamics",
            of("electrodynamics", "oreniter"), of("electrodynamics", "deepslateoreniter"), null,
            UniformInt.of(1, 2), null, false, Set.of())
            .withStrength(6.0F, 4.5F, 7.5F, 6.0F);
    public static final OreType EDY_SALT = ore(
            "electrodynamics_salt", "electrodynamics_salt", null, "electrodynamics",
            of("electrodynamics", "oresalt"), of("electrodynamics", "deepslateoresalt"), null,
            UniformInt.of(0, 2), null, false, Set.of())
            .withStrength(3.0F, 5.0F, 4.5F, 6.5F);
    public static final OreType EDY_SILVER = ore(
            "electrodynamics_silver", "electrodynamics_silver", null, "electrodynamics",
            of("electrodynamics", "oresilver"), of("electrodynamics", "deepslateoresilver"), null,
            NONE, null, false, Set.of())
            .withStrength(4.0F, 5.5F, 5.5F, 7.0F);
    public static final OreType EDY_SULFUR = ore(
            "electrodynamics_sulfur", "electrodynamics_sulfur", null, "electrodynamics",
            of("electrodynamics", "oresulfur"), of("electrodynamics", "deepslateoresulfur"), null,
            UniformInt.of(1, 2), null, false, Set.of())
            .withStrength(6.0F, 4.5F, 7.5F, 6.0F);
    public static final OreType EDY_SYLVITE = ore(
            "electrodynamics_sylvite", "electrodynamics_sylvite", null, "electrodynamics",
            of("electrodynamics", "oresylvite"), of("electrodynamics", "deepslateoresylvite"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(2.0F, 2.0F, 3.5F, 3.5F);
    public static final OreType EDY_THORIUM = ore(
            "electrodynamics_thorium", "electrodynamics_thorium", null, "electrodynamics",
            of("electrodynamics", "orethorium"), of("electrodynamics", "deepslateorethorium"), null,
            NONE, null, false, Set.of())
            .withStrength(10.0F, 6.5F, 11.5F, 8.0F);
    public static final OreType EDY_TIN = ore(
            "electrodynamics_tin", "electrodynamics_tin", null, "electrodynamics",
            of("electrodynamics", "oretin"), of("electrodynamics", "deepslateoretin"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 4.5F, 6.5F);
    public static final OreType EDY_TITANIUM = ore(
            "electrodynamics_titanium", "electrodynamics_titanium", null, "electrodynamics",
            of("electrodynamics", "oretitanium"), of("electrodynamics", "deepslateoretitanium"), null,
            NONE, null, false, Set.of())
            .withStrength(10.0F, 6.5F, 11.5F, 8.0F);
    public static final OreType EDY_URANIUM = ore(
            "electrodynamics_uranium", "electrodynamics_uranium", null, "electrodynamics",
            of("electrodynamics", "oreuranium"), of("electrodynamics", "deepslateoreuranium"), null,
            NONE, null, false, Set.of())
            .withStrength(10.0F, 6.5F, 11.5F, 8.0F);
    public static final OreType EDY_VANADIUM = ore(
            "electrodynamics_vanadium", "electrodynamics_vanadium", null, "electrodynamics",
            of("electrodynamics", "orevanadium"), of("electrodynamics", "deepslateorevanadium"), null,
            NONE, null, false, Set.of())
            .withStrength(6.0F, 4.5F, 7.5F, 6.0F);

    // --- BetterNether (mod id betternether; MIT): cincinnasite, nether lapis, redstone and ruby, all in netherrack ---
    public static final OreType BN_CINCINNASITE = ore(
            "betternether_cincinnasite", "betternether_cincinnasite", null, "betternether",
            null, null, of("betternether", "cincinnasite_ore"),
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F);
    public static final OreType BN_NETHER_LAPIS = ore(
            "betternether_nether_lapis", "betternether_nether_lapis", null, "betternether",
            null, null, of("betternether", "nether_lapis_ore"),
            UniformInt.of(1, 3), null, false, Set.of())
            .withStrength(3.0F, 5.0F);
    public static final OreType BN_NETHER_REDSTONE = ore(
            "betternether_nether_redstone", "betternether_nether_redstone", null, "betternether",
            null, null, of("betternether", "nether_redstone_ore"),
            UniformInt.of(1, 5), null, true, Set.of())
            .withStrength(3.0F, 5.0F);
    public static final OreType BN_NETHER_RUBY = ore(
            "betternether_nether_ruby", "betternether_nether_ruby", null, "betternether",
            null, null, of("betternether", "nether_ruby_ore"),
            UniformInt.of(1, 5), null, false, Set.of())
            .withStrength(3.0F, 5.0F);

    // --- Dense Ores (mod id denseores; art shipped under AGPL-3.0, its Modrinth licence): the game's ores, denser ---
    public static final OreType DO_COAL = ore(
            "denseores_coal", "denseores_coal", "denseores_coal_deepslate", "denseores",
            of("denseores", "dense_coal_ore"), of("denseores", "dense_deepslate_coal_ore"), null,
            UniformInt.of(2, 4), null, false, Set.of());
    public static final OreType DO_COPPER = ore(
            "denseores_copper", "denseores_copper", null, "denseores",
            of("denseores", "dense_copper_ore"), of("denseores", "dense_deepslate_copper_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType DO_IRON = ore(
            "denseores_iron", "denseores_iron", null, "denseores",
            of("denseores", "dense_iron_ore"), of("denseores", "dense_deepslate_iron_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType DO_GOLD = ore(
            "denseores_gold", "denseores_gold", null, "denseores",
            of("denseores", "dense_gold_ore"), of("denseores", "dense_deepslate_gold_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType DO_LAPIS = ore(
            "denseores_lapis", "denseores_lapis", null, "denseores",
            of("denseores", "dense_lapis_ore"), of("denseores", "dense_deepslate_lapis_ore"), null,
            UniformInt.of(4, 7), null, false, Set.of());
    public static final OreType DO_REDSTONE = ore(
            "denseores_redstone", "denseores_redstone", null, "denseores",
            of("denseores", "dense_redstone_ore"), of("denseores", "dense_deepslate_redstone_ore"), null,
            UniformInt.of(1, 5), null, true, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);
    public static final OreType DO_DIAMOND = ore(
            "denseores_diamond", "denseores_diamond", null, "denseores",
            of("denseores", "dense_diamond_ore"), of("denseores", "dense_deepslate_diamond_ore"), null,
            UniformInt.of(5, 9), null, false, Set.of());
    public static final OreType DO_EMERALD = ore(
            "denseores_emerald", "denseores_emerald", null, "denseores",
            of("denseores", "dense_emerald_ore"), of("denseores", "dense_deepslate_emerald_ore"), null,
            UniformInt.of(5, 9), null, false, Set.of());
    public static final OreType DO_NETHER_GOLD = ore(
            "denseores_nether_gold", "denseores_nether_gold", null, "denseores",
            null, null, of("denseores", "dense_nether_gold_ore"),
            UniformInt.of(2, 3), null, false, Set.of());
    public static final OreType DO_NETHER_QUARTZ = ore(
            "denseores_nether_quartz", "denseores_nether_quartz", null, "denseores",
            null, null, of("denseores", "dense_nether_quartz_ore"),
            UniformInt.of(4, 7), null, false, Set.of());
    public static final OreType DO_ANCIENT_NETHER = ore(
            "denseores_ancient_nether", "denseores_ancient_nether", null, "denseores",
            null, null, of("denseores", "ancient_nether_ore"),
            UniformInt.of(2, 3), null, false, Set.of())
            .withStrength(12.0F, 100.0F);

    /**
     * An End form of an ore: a type of its own, whose one form is the End ore, keyed apart from the ore's
     * other forms and drawn with the overlay named. A stone another mod places in the End takes it, since a
     * placed stone takes the first form an ore has (OreVariant.source).
     */
    private static OreType endForm(String key, String overlay, String modId, String oreId, IntProvider xp) {
        return new OreType(key, key, overlay, null, modId, null, null, null, xp, null, false, Set.of(), null,
                of(modId, oreId));
    }

    // --- End forms (25 Oct 2026): facts in references/tools/ore-mod-adder/add_end_forms.py ---
    public static final OreType SG_E_ALEXANDRITE = endForm("end_alexandrite", "alexandrite", "silentgems", "end_alexandrite_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_AMMOLITE = endForm("end_ammolite", "ammolite", "silentgems", "end_ammolite_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_BLACK_DIAMOND = endForm("end_black_diamond", "black_diamond", "silentgems", "end_black_diamond_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_CARNELIAN = endForm("end_carnelian", "carnelian", "silentgems", "end_carnelian_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_CITRINE = endForm("end_silents_citrine", "silents_citrine", "silentgems", "end_citrine_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_HELIODOR = endForm("end_heliodor", "heliodor", "silentgems", "end_heliodor_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_IOLITE = endForm("end_iolite", "iolite", "silentgems", "end_iolite_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_KYANITE = endForm("end_kyanite", "kyanite", "silentgems", "end_kyanite_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_MOLDAVITE = endForm("end_moldavite", "moldavite", "silentgems", "end_moldavite_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_PERIDOT = endForm("end_silents_peridot", "silents_peridot", "silentgems", "end_peridot_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_ROSE_QUARTZ = endForm("end_rose_quartz", "rose_quartz", "silentgems", "end_rose_quartz_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_RUBY = endForm("end_silents_ruby", "silents_ruby", "silentgems", "end_ruby_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_SAPPHIRE = endForm("end_silents_sapphire", "silents_sapphire", "silentgems", "end_sapphire_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_TOPAZ = endForm("end_silents_topaz", "silents_topaz", "silentgems", "end_topaz_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_TURQUOISE = endForm("end_turquoise", "turquoise", "silentgems", "end_turquoise_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_WHITE_DIAMOND = endForm("end_white_diamond", "white_diamond", "silentgems", "end_white_diamond_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_AQUAMARINE = endForm("end_silents_aquamarine", "silents_aquamarine", "silentgems", "end_aquamarine_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_GARNET = endForm("end_garnet", "garnet", "silentgems", "end_garnet_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_OPAL = endForm("end_opal", "opal", "silentgems", "end_opal_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_PEARL = endForm("end_pearl", "pearl", "silentgems", "end_pearl_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType SG_E_TANZANITE = endForm("end_tanzanite", "tanzanite", "silentgems", "end_tanzanite_ore", UniformInt.of(1, 5))
            .withStrength(6.0F, 3.0F);
    public static final OreType TR_PERIDOT = endForm("techreborn_peridot", "techreborn_peridot", "techreborn", "peridot_ore", UniformInt.of(2, 6));
    public static final OreType TR_SHELDONITE = endForm("sheldonite", "sheldonite", "techreborn", "sheldonite_ore", NONE);
    public static final OreType TR_SODALITE = endForm("sodalite", "sodalite", "techreborn", "sodalite_ore", NONE);
    public static final OreType TR_TUNGSTEN = endForm("techreborn_tungsten", "techreborn_tungsten", "techreborn", "tungsten_ore", NONE);
    public static final OreType AZURE_SILVER = endForm("azure_silver", "azure_silver", "silentgear", "azure_silver_ore", UniformInt.of(3, 7))
            .withStrength(4.0F, 10.0F);
    public static final OreType ANGLESITE = endForm("anglesite", "anglesite", "bigreactors", "anglesite_ore", NONE);
    public static final OreType EP_JADE = endForm("epicpaladins_jade", "epicpaladins_jade", "epicpaladins", "jade_ore", UniformInt.of(3, 7))
            .withStrength(4.0F, 4.0F);
    public static final OreType MU_JADE = endForm("jade", "jade", "mythicupgrades", "jade_ore", UniformInt.of(6, 14))
            .withStrength(3.0F, 9.0F);
    public static final OreType MM_END_STARRITE = endForm("end_starrite", "starrite", "mythicmetals", "end_stone_starrite_ore", UniformInt.of(3, 6))
            .withStrength(5.0F, 6.0F);
    public static final OreType HNS_ZENALITE = endForm("zenalite", "zenalite", "hazennstuff", "zenalite_end_stone_ore", UniformInt.of(2, 4))
            .withStrength(3.0F, 3.0F);

    // --- Basic Nether Ores (mod id bno, MIT, cScotPlay): Nether ores in netherrack, 3.0 hardness and resistance (BNOBlocks); emerald and diamond 3 to 7 experience, lapis 2 to 5, coal 0 to 2, the rest none. The game's ores take our own overlays (owner). Fabric only at 1.21.1 (its NeoForge and Forge builds ask for 1.21 only); it ships its own basalt forms there, so no basalt variant ---
    public static final OreType BNO_COAL = ore(
            "bno_coal", "coal", null, "bno",
            null, null, of("bno", "nether_coal_ore"),
            UniformInt.of(0, 2), null, false, Set.of("basalt"))
            .withKey("bno_coal")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_COPPER = ore(
            "bno_copper", "copper", null, "bno",
            null, null, of("bno", "nether_copper_ore"),
            NONE, null, false, Set.of("basalt"))
            .withKey("bno_copper")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_DIAMOND = ore(
            "bno_diamond", "diamond", null, "bno",
            null, null, of("bno", "nether_diamond_ore"),
            UniformInt.of(3, 7), null, false, Set.of("basalt"))
            .withKey("bno_diamond")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_EMERALD = ore(
            "bno_emerald", "emerald", null, "bno",
            null, null, of("bno", "nether_emerald_ore"),
            UniformInt.of(3, 7), null, false, Set.of("basalt"))
            .withKey("bno_emerald")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_IRON = ore(
            "bno_iron", "iron", null, "bno",
            null, null, of("bno", "nether_iron_ore"),
            NONE, null, false, Set.of("basalt"))
            .withKey("bno_iron")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_LAPIS = ore(
            "bno_lapis", "lapis", null, "bno",
            null, null, of("bno", "nether_lapis_ore"),
            UniformInt.of(2, 5), null, false, Set.of("basalt"))
            .withKey("bno_lapis")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_REDSTONE = ore(
            "bno_redstone", "redstone", null, "bno",
            null, null, of("bno", "nether_redstone_ore"),
            NONE, null, true, Set.of("basalt"))
            .withKey("bno_redstone")
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_ALUMINUM = ore(
            "bno_aluminum", "bno_aluminum", null, "bno",
            null, null, of("bno", "nether_aluminum_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_LEAD = ore(
            "bno_lead", "bno_lead", null, "bno",
            null, null, of("bno", "nether_lead_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_NICKEL = ore(
            "bno_nickel", "bno_nickel", null, "bno",
            null, null, of("bno", "nether_nickel_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_OSMIUM = ore(
            "bno_osmium", "bno_osmium", null, "bno",
            null, null, of("bno", "nether_osmium_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_SILVER = ore(
            "bno_silver", "bno_silver", null, "bno",
            null, null, of("bno", "nether_silver_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_TIN = ore(
            "bno_tin", "bno_tin", null, "bno",
            null, null, of("bno", "nether_tin_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_URANIUM = ore(
            "bno_uranium", "bno_uranium", null, "bno",
            null, null, of("bno", "nether_uranium_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);
    public static final OreType BNO_ZINC = ore(
            "bno_zinc", "bno_zinc", null, "bno",
            null, null, of("bno", "nether_zinc_ore"),
            NONE, null, false, Set.of("basalt"))
            .withStrength(3.0F, 3.0F);

    // --- Werewolves (mod id werewolves, LGPL-3.0): silver, strength 3.0/5.0, 4.5/3.0 in deepslate, no XP. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType WW_SILVER = ore(
            "werewolves_silver", "werewolves_silver", "werewolves_silver_deepslate", "werewolves",
            of("werewolves", "silver_ore"), of("werewolves", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 4.5F, 3.0F);

    // --- Elemental Craft (mod id elementalcraft, LGPL-2.1): inert crystal, iron ore's strength, 0 to 3 XP ---
    public static final OreType EC_INERT_CRYSTAL = ore(
            "elementalcraft_inert_crystal", "elementalcraft_inert_crystal", "elementalcraft_inert_crystal_deepslate", "elementalcraft",
            of("elementalcraft", "inert_crystal_ore"), of("elementalcraft", "deepslate_inert_crystal_ore"), null,
            UniformInt.of(0, 3), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Treasure2 (mod id treasure2, OSL-3.0): strength not read. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType T2_ONYX = ore(
            "treasure2_onyx", "treasure2_onyx", null, "treasure2",
            of("treasure2", "onyx_ore"), of("treasure2", "deepslate_onyx_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 6.0F);
    public static final OreType T2_RUBY = ore(
            "treasure2_ruby", "treasure2_ruby", null, "treasure2",
            of("treasure2", "ruby_ore"), of("treasure2", "deepslate_ruby_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 6.0F);
    public static final OreType T2_SAPPHIRE = ore(
            "treasure2_sapphire", "treasure2_sapphire", null, "treasure2",
            of("treasure2", "sapphire_ore"), of("treasure2", "deepslate_sapphire_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 6.0F);
    public static final OreType T2_TOPAZ = ore(
            "treasure2_topaz", "treasure2_topaz", null, "treasure2",
            of("treasure2", "topaz_ore"), of("treasure2", "deepslate_topaz_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 6.0F);

    // --- Sulfur and Potassium (mod id sulfurpotassiummod, CC0): sulfur lives in deepslate and in netherrack, potassium in stone. Fabric at 1.21.1 ---
    public static final OreType SP_POTASSIUM = ore(
            "sulfurpotassiummod_potassium", "sulfurpotassiummod_potassium", null, "sulfurpotassiummod",
            of("sulfurpotassiummod", "potassium_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType SP_SULFUR = ore(
            "sulfurpotassiummod_sulfur", "sulfurpotassiummod_sulfur", null, "sulfurpotassiummod",
            null, of("sulfurpotassiummod", "sulfur_ore"), null,
            UniformInt.of(2, 4), null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType SP_NETHER_SULFUR = ore(
            "sulfurpotassiummod_nether_sulfur", "sulfurpotassiummod_sulfur", null, "sulfurpotassiummod",
            null, null, of("sulfurpotassiummod", "sulfur_nether_ore"),
            UniformInt.of(2, 5), null, false, Set.of())
            .withKey("sulfurpotassiummod_nether_sulfur")
            .withStrength(3.0F, 3.0F);

    // --- Railcraft Reborn (mod id railcraft, its own licence: art may be used alongside it with attribution and a link): firestone and saltpeter are disks, so no variants. Forge at 1.20.1, NeoForge at 1.21.1 and 26.1 ---
    public static final OreType RC_LEAD = ore(
            "railcraft_lead", "railcraft_lead", null, "railcraft",
            of("railcraft", "lead_ore"), of("railcraft", "deepslate_lead_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType RC_NICKEL = ore(
            "railcraft_nickel", "railcraft_nickel", null, "railcraft",
            of("railcraft", "nickel_ore"), of("railcraft", "deepslate_nickel_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType RC_SILVER = ore(
            "railcraft_silver", "railcraft_silver", null, "railcraft",
            of("railcraft", "silver_ore"), of("railcraft", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 4.5F, 3.0F);
    public static final OreType RC_SULFUR = ore(
            "railcraft_sulfur", "railcraft_sulfur", null, "railcraft",
            of("railcraft", "sulfur_ore"), of("railcraft", "deepslate_sulfur_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType RC_TIN = ore(
            "railcraft_tin", "railcraft_tin", null, "railcraft",
            of("railcraft", "tin_ore"), of("railcraft", "deepslate_tin_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType RC_ZINC = ore(
            "railcraft_zinc", "railcraft_zinc", null, "railcraft",
            of("railcraft", "zinc_ore"), of("railcraft", "deepslate_zinc_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Project Red Exploration (mod id projectred_exploration, MIT): strength 3.0/3.0, 4.5/3.0 in deepslate. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType PR_ELECTROTINE = ore(
            "projectred_exploration_electrotine", "projectred_exploration_electrotine", null, "projectred_exploration",
            of("projectred_exploration", "electrotine_ore"), of("projectred_exploration", "deepslate_electrotine_ore"), null,
            UniformInt.of(1, 5), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType PR_PERIDOT = ore(
            "projectred_exploration_peridot", "projectred_exploration_peridot", null, "projectred_exploration",
            of("projectred_exploration", "peridot_ore"), of("projectred_exploration", "deepslate_peridot_ore"), null,
            UniformInt.of(2, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType PR_RUBY = ore(
            "projectred_exploration_ruby", "projectred_exploration_ruby", null, "projectred_exploration",
            of("projectred_exploration", "ruby_ore"), of("projectred_exploration", "deepslate_ruby_ore"), null,
            UniformInt.of(2, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType PR_SAPPHIRE = ore(
            "projectred_exploration_sapphire", "projectred_exploration_sapphire", null, "projectred_exploration",
            of("projectred_exploration", "sapphire_ore"), of("projectred_exploration", "deepslate_sapphire_ore"), null,
            UniformInt.of(2, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType PR_SILVER = ore(
            "projectred_exploration_silver", "projectred_exploration_silver", null, "projectred_exploration",
            of("projectred_exploration", "silver_ore"), of("projectred_exploration", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType PR_TIN = ore(
            "projectred_exploration_tin", "projectred_exploration_tin", null, "projectred_exploration",
            of("projectred_exploration", "tin_ore"), of("projectred_exploration", "deepslate_tin_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Create: Gunsmithing (mod id cgs, GPL-3.0): lead, and sulfur in netherrack at strength 0.4. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType CGS_LEAD = ore(
            "cgs_lead", "cgs_lead", "cgs_lead_deepslate", "cgs",
            of("cgs", "lead_ore"), of("cgs", "deepslate_lead_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType CGS_SULFUR = ore(
            "cgs_sulfur", "cgs_sulfur", null, "cgs",
            null, null, of("cgs", "sulfur_ore"),
            NONE, null, false, Set.of())
            .withStrength(0.4F, 0.4F);

    // --- Bronze (mod id bronze, GPL-3.0): tin. Fabric at 1.20.1; Fabric and NeoForge at 1.21.1, 1.21.11 and 26.1 ---
    public static final OreType BRZ_TIN = ore(
            "bronze_tin", "bronze_tin", "bronze_tin_deepslate", "bronze",
            of("bronze", "tin_ore_block"), of("bronze", "deepslate_tin_ore_block"), null,
            NONE, null, false, Set.of())
            .withStrength(2.5F, 2.5F, 4.5F, 3.0F);

    // --- Oritech (mod id oritech, CC BY 4.0): nickel, platinum in deepslate and end stone; its uranium is a patch feature, so no variants. Fabric and NeoForge at 1.21.1, NeoForge at 26.1 ---
    public static final OreType OT_NICKEL = ore(
            "oritech_nickel", "oritech_nickel", null, "oritech",
            of("oritech", "nickel_ore"), of("oritech", "deepslate_nickel_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType OT_PLATINUM = ore(
            "oritech_platinum", "oritech_platinum", null, "oritech",
            null, of("oritech", "deepslate_platinum_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType OT_END_PLATINUM = endForm("oritech_end_platinum", "oritech_end_platinum", "oritech", "endstone_platinum_ore", NONE);

    // --- The Silver Age (mod id thesilverage, MIT): silver, a copy of gold ore, no XP; drawn apart in deepslate. Fabric and Forge at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    public static final OreType TSA_SILVER = ore(
            "thesilverage_silver", "thesilverage_silver", "thesilverage_silver_deepslate", "thesilverage",
            of("thesilverage", "silver_ore"), of("thesilverage", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- The Lead Age (mod id theleadage, MIT): lead, a copy of iron ore. Fabric and Forge at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    public static final OreType TLA_LEAD = ore(
            "theleadage_lead", "theleadage_lead", null, "theleadage",
            of("theleadage", "lead_ore"), of("theleadage", "deepslate_lead_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Gems and Crystals (mod id gemsandcrystals, MIT): five gems, 3 to 7 XP. Forge at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    public static final OreType GAC_AMETHYST = ore(
            "gemsandcrystals_amethyst", "gemsandcrystals_amethyst", null, "gemsandcrystals",
            of("gemsandcrystals", "amethyst_ore"), of("gemsandcrystals", "deepslate_amethyst_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType GAC_QUARTZ = ore(
            "gemsandcrystals_quartz", "gemsandcrystals_quartz", null, "gemsandcrystals",
            of("gemsandcrystals", "quartz_ore"), of("gemsandcrystals", "deepslate_quartz_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType GAC_RUBY = ore(
            "gemsandcrystals_ruby", "gemsandcrystals_ruby", null, "gemsandcrystals",
            of("gemsandcrystals", "ruby_ore"), of("gemsandcrystals", "deepslate_ruby_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType GAC_SAPPHIRE = ore(
            "gemsandcrystals_sapphire", "gemsandcrystals_sapphire", null, "gemsandcrystals",
            of("gemsandcrystals", "sapphire_ore"), of("gemsandcrystals", "deepslate_sapphire_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType GAC_TOPAZ = ore(
            "gemsandcrystals_topaz", "gemsandcrystals_topaz", null, "gemsandcrystals",
            of("gemsandcrystals", "topaz_ore"), of("gemsandcrystals", "deepslate_topaz_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Clutter (mod id clutter, MIT): silver, 4 to 8 XP; its sulphur only replaces basalt and blackstone, and its onyx lines geodes: no variants. Fabric at 1.20.1 and 1.21.1 ---
    public static final OreType CLT_SILVER = ore(
            "clutter_silver", "clutter_silver", null, "clutter",
            of("clutter", "silver_ore"), of("clutter", "deepslate_silver_ore"), null,
            UniformInt.of(4, 8), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- SimpleOres (mod id simpleores; SimpleOres2 is LGPL-3.0, its Recontinued line CC0 with the same block ids, so shipped as LGPL-3.0, the stricter): onyx is a Nether ore, its basalt form its own. Forge (SimpleOres2) and Fabric at 1.20.1, Fabric and NeoForge from 1.21.1 ---
    public static final OreType SMO_TIN = ore(
            "simpleores_tin", "simpleores_tin", null, "simpleores",
            of("simpleores", "tin_ore"), of("simpleores", "deepslate_tin_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);
    public static final OreType SMO_MYTHRIL = ore(
            "simpleores_mythril", "simpleores_mythril", null, "simpleores",
            of("simpleores", "mythril_ore"), of("simpleores", "deepslate_mythril_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of())
            .withStrength(4.0F, 3.0F, 4.0F, 3.0F);
    public static final OreType SMO_ADAMANTIUM = ore(
            "simpleores_adamantium", "simpleores_adamantium", null, "simpleores",
            of("simpleores", "adamantium_ore"), of("simpleores", "deepslate_adamantium_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of())
            .withStrength(5.0F, 3.0F, 5.0F, 3.0F);
    public static final OreType SMO_ONYX = ore(
            "simpleores_onyx", "simpleores_onyx", null, "simpleores",
            null, null, of("simpleores", "onyx_ore"),
            UniformInt.of(9, 14), null, false, Set.of("basalt"))
            .withStrength(7.0F, 3.0F);

    // --- Sky's Overworld Netherite (mod id overworld_netherite_ore, CC BY-NC 3.0, its author's yes, 25 Nov 2026): ancient debris ore in stone and in deepslate and tuff, strength 5 (6 in deepslate). Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType SON_ANCIENT_DEBRIS = ore(
            "overworld_netherite_ore_ancient_debris", "overworld_netherite_ore_ancient_debris", null, "overworld_netherite_ore",
            of("overworld_netherite_ore", "ancient_debris_ore"), of("overworld_netherite_ore", "deepslate_ancient_debris_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 100.0F, 6.0F, 100.0F);

    // --- Buddycards (mod id buddycards, All Rights Reserved, used with permission, Dec 2026): luminis, a copy of gold ore with 2 to 5 XP, drawn apart in deepslate. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType BDC_LUMINIS = ore(
            "buddycards_luminis", "buddycards_luminis", "buddycards_luminis_deepslate", "buddycards",
            of("buddycards", "luminis_ore"), of("buddycards", "deepslate_luminis_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Butchery (mod id butchery, All Rights Reserved, used with permission, 20 Nov 2026): sulfur, from a feature of its own on the ore configuration. Forge at 1.20.1, NeoForge at 1.21.1 and 26.1 ---
    public static final OreType BTC_SULFUR = ore(
            "butchery_sulfur", "butchery_sulfur", null, "butchery",
            of("butchery", "sulfur_ore"), of("butchery", "deepslate_sulfur_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(1.0F, 3.0F, 1.0F, 4.5F);

    // --- Create Nuclear (mod id createnuclear, All Rights Reserved, used with permission, 19 Nov 2026): lead, nitrate, thorium and uranium. Fabric and Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType CNU_LEAD = ore(
            "createnuclear_lead", "createnuclear_lead", null, "createnuclear",
            of("createnuclear", "lead_ore"), of("createnuclear", "deepslate_lead_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(1.5F, 6.0F, 3.0F, 3.0F);
    public static final OreType CNU_NITRATE = ore(
            "createnuclear_nitrate", "createnuclear_nitrate", null, "createnuclear",
            of("createnuclear", "nitrate_ore"), of("createnuclear", "deepslate_nitrate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(1.5F, 6.0F, 1.5F, 6.0F);
    public static final OreType CNU_THORIUM = ore(
            "createnuclear_thorium", "createnuclear_thorium", null, "createnuclear",
            of("createnuclear", "thorium_ore"), of("createnuclear", "deepslate_thorium_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(1.5F, 6.0F, 3.0F, 3.0F);
    public static final OreType CNU_URANIUM = ore(
            "createnuclear_uranium", "createnuclear_uranium", null, "createnuclear",
            of("createnuclear", "uranium_ore"), of("createnuclear", "deepslate_uranium_ore"), null,
            UniformInt.of(1, 5), null, false, Set.of())
            .withStrength(1.5F, 6.0F, 3.0F, 3.0F);

    // --- DarkBlades (mod id darkblades, All Rights Reserved, used with permission, 18 Nov 2026): one dark ore block for stone and deepslate, strength 10. Fabric and Forge at 1.20.1, Fabric and NeoForge at 1.21.1, NeoForge on 26.x ---
    public static final OreType DKB_DARK = ore(
            "darkblades_dark", "darkblades_dark", null, "darkblades",
            of("darkblades", "dark_ore"), of("darkblades", "dark_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(10.0F, 50.0F, 10.0F, 50.0F);

    // --- DivineRPG (mod id divinerpg, its licence waived in writing for the ore textures, 18 Nov 2026): the overworld's arlemite, realmite and rupee (drawn apart in deepslate; realmite has its own andesite form) and the Nether's torridite and bloodgem. Its dimensions' ores lie in their own stone: no variants. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType DRP_ARLEMITE = ore(
            "divinerpg_arlemite", "divinerpg_arlemite", "divinerpg_arlemite_deepslate", "divinerpg",
            of("divinerpg", "arlemite_ore"), of("divinerpg", "arlemite_ore_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType DRP_REALMITE = ore(
            "divinerpg_realmite", "divinerpg_realmite", "divinerpg_realmite_deepslate", "divinerpg",
            of("divinerpg", "realmite_ore"), of("divinerpg", "realmite_ore_deepslate"), null,
            NONE, null, false, Set.of("andesite"))
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType DRP_RUPEE = ore(
            "divinerpg_rupee", "divinerpg_rupee", "divinerpg_rupee_deepslate", "divinerpg",
            of("divinerpg", "rupee_ore"), of("divinerpg", "rupee_ore_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType DRP_TORRIDITE = ore(
            "divinerpg_torridite", "divinerpg_torridite", null, "divinerpg",
            null, null, of("divinerpg", "torridite_ore"),
            NONE, null, false, Set.of())
            .withStrength(3.0F, 1200.0F);
    public static final OreType DRP_BLOODGEM = ore(
            "divinerpg_bloodgem", "divinerpg_bloodgem", null, "divinerpg",
            null, null, of("divinerpg", "bloodgem_ore"),
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F);

    // --- Samurai Dynasty (mod id samurai_dynasty, LGPL-3.0, its author's yes, 19 Nov 2026): jade, a copy of diamond ore with 3 to 7 XP, on every line; aquamarine, onyx, ruby and silver on its 1.20.1 line only. Forge at 1.20.1, NeoForge at 1.21.1 and 26.3 ---
    public static final OreType SMD_JADE = ore(
            "samurai_dynasty_jade", "samurai_dynasty_jade", null, "samurai_dynasty",
            of("samurai_dynasty", "jade_ore"), of("samurai_dynasty", "deepslate_jade_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 4.0F, 4.0F, 4.0F);

    // --- Armageddon (mod id armageddon_mod, AFL-3.0, its author's yes, 25 Nov 2026): voiderite in end stone. Its elvenite and blooderite match deepslate alone: no variants. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType ARM_VOIDERITE = new OreType(
            "armageddon_voiderite", "armageddon_voiderite", "armageddon_voiderite", null, "armageddon_mod", null, null, null,
            NONE, null, false, Set.of(), null, of("armageddon_mod", "voiderite_ore"))
            .withStrength(5.0F, 125.0F);

    // --- Just Enough Guns (mod id jeg, GPL-3.0): brimstone in stone and deepslate alike, its basalt and blackstone forms are its own. Forge at 1.20.1, NeoForge at 1.21.1 and 26.3 ---
    public static final OreType JEG_BRIMSTONE = ore(
            "jeg_brimstone", "jeg_brimstone", null, "jeg",
            of("jeg", "brimstone_ore"), null, null,
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(1.5F, 1.5F);
    public static final OreType JEG_SCRAP = ore(
            "jeg_scrap", "jeg_scrap", "jeg_scrap_deepslate", "jeg",
            of("jeg", "scrap_ore"), of("jeg", "deepslate_scrap_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);

    // --- Valoria (mod id valoria, assets CC BY-NC 4.0, its author's yes, 18 Nov 2026): amber, cobalt, ruby and sapphire in stone and deepslate, 0 to 2 XP. Its realm's ores lie in its own stone: no variants. Forge at 1.20.1 ---
    public static final OreType VAL_AMBER = ore(
            "valoria_amber", "valoria_amber", null, "valoria",
            of("valoria", "amber_ore"), of("valoria", "deepslate_amber_ore"), null,
            UniformInt.of(0, 2), null, false, Set.of())
            .withStrength(1.5F, 6.0F, 3.0F, 6.0F);
    public static final OreType VAL_COBALT = ore(
            "valoria_cobalt", "valoria_cobalt", null, "valoria",
            of("valoria", "cobalt_ore"), of("valoria", "deepslate_cobalt_ore"), null,
            UniformInt.of(0, 2), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType VAL_RUBY = ore(
            "valoria_ruby", "valoria_ruby", null, "valoria",
            of("valoria", "ruby_ore"), of("valoria", "deepslate_ruby_ore"), null,
            UniformInt.of(0, 2), null, false, Set.of())
            .withStrength(1.5F, 6.0F, 3.0F, 6.0F);
    public static final OreType VAL_SAPPHIRE = ore(
            "valoria_sapphire", "valoria_sapphire", null, "valoria",
            of("valoria", "sapphire_ore"), of("valoria", "deepslate_sapphire_ore"), null,
            UniformInt.of(0, 2), null, false, Set.of())
            .withStrength(1.5F, 6.0F, 3.0F, 6.0F);

    // --- Basic End Ores (mod id beo, MIT, cScotPlay): End ores only, all 3.0 hardness and 9.0 resistance (BEOBlocks); emerald and diamond 3 to 7 experience, lapis 2 to 5, coal 0 to 2, the rest none; its End gold has no loot table at 1.20.1, so no variant. Its 1.21 build asks for 1.21 exactly, so not on the 1.21.1 band. The game's ores take our own overlays (owner) ---
    public static final OreType BEO_COAL = new OreType(
            "beo_coal", "beo_coal", "coal", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_coal_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_COPPER = new OreType(
            "beo_copper", "beo_copper", "copper", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_copper_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_DIAMOND = new OreType(
            "beo_diamond", "beo_diamond", "diamond", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_diamond_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_EMERALD = new OreType(
            "beo_emerald", "beo_emerald", "emerald", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_emerald_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_IRON = new OreType(
            "beo_iron", "beo_iron", "iron", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_iron_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_LAPIS = new OreType(
            "beo_lapis", "beo_lapis", "lapis", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_lapis_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_REDSTONE = new OreType(
            "beo_redstone", "beo_redstone", "redstone", null, "beo", null, null, null,
            NONE, null, true, Set.of(), null, of("beo", "end_redstone_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_ALUMINUM = new OreType(
            "beo_aluminum", "beo_aluminum", "beo_aluminum", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_aluminum_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_LEAD = new OreType(
            "beo_lead", "beo_lead", "beo_lead", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_lead_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_NICKEL = new OreType(
            "beo_nickel", "beo_nickel", "beo_nickel", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_nickel_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_OSMIUM = new OreType(
            "beo_osmium", "beo_osmium", "beo_osmium", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_osmium_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_SILVER = new OreType(
            "beo_silver", "beo_silver", "beo_silver", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_silver_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_TIN = new OreType(
            "beo_tin", "beo_tin", "beo_tin", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_tin_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_URANIUM = new OreType(
            "beo_uranium", "beo_uranium", "beo_uranium", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_uranium_ore"))
            .withStrength(3.0F, 9.0F);
    public static final OreType BEO_ZINC = new OreType(
            "beo_zinc", "beo_zinc", "beo_zinc", null, "beo", null, null, null,
            NONE, null, false, Set.of(), null, of("beo", "end_zinc_ore"))
            .withStrength(3.0F, 9.0F);

    // --- HBM's Nuclear Tech: Continuum (mod id hbm, GPL-3.0): asked for in issue 10; the game's rock and the largest mods' stones only. Uranium leaks radon and asbestos its dust, clusters and two Nether ores pay their drops from code ---
    public static final OreType HBM_URANIUM = ore(
            "hbm_uranium", "hbm_uranium", null, "hbm",
            of("hbm", "ore_uranium"), of("hbm", "ore_uranium_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 6.0F);
    public static final OreType HBM_THORIUM = ore(
            "hbm_thorium", "hbm_thorium", null, "hbm",
            of("hbm", "ore_thorium"), of("hbm", "ore_thorium_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_TITANIUM = ore(
            "hbm_titanium", "hbm_titanium", null, "hbm",
            of("hbm", "ore_titanium"), of("hbm", "ore_titanium_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_SULFUR = ore(
            "hbm_sulfur", "hbm_sulfur", null, "hbm",
            of("hbm", "ore_sulfur"), of("hbm", "ore_sulfur_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_ALUMINIUM = ore(
            "hbm_aluminium", "hbm_aluminium", null, "hbm",
            of("hbm", "ore_aluminium"), of("hbm", "ore_aluminium_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_FLUORITE = ore(
            "hbm_fluorite", "hbm_fluorite", null, "hbm",
            of("hbm", "ore_fluorite"), of("hbm", "ore_fluorite_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_NITER = ore(
            "hbm_niter", "hbm_niter", null, "hbm",
            of("hbm", "ore_niter"), of("hbm", "ore_niter_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_TUNGSTEN = ore(
            "hbm_tungsten", "hbm_tungsten", null, "hbm",
            of("hbm", "ore_tungsten"), of("hbm", "ore_tungsten_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_LEAD = ore(
            "hbm_lead", "hbm_lead", null, "hbm",
            of("hbm", "ore_lead"), of("hbm", "ore_lead_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_BERYLLIUM = ore(
            "hbm_beryllium", "hbm_beryllium", null, "hbm",
            of("hbm", "ore_beryllium"), of("hbm", "ore_beryllium_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 7.5F, 15.0F);
    public static final OreType HBM_RARE_EARTH = ore(
            "hbm_rare_earth", "hbm_rare_earth", null, "hbm",
            of("hbm", "ore_rare"), of("hbm", "ore_rare_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_LIGNITE = ore(
            "hbm_lignite", "hbm_lignite", null, "hbm",
            of("hbm", "ore_lignite"), of("hbm", "ore_lignite_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 7.5F, 15.0F);
    public static final OreType HBM_ASBESTOS = ore(
            "hbm_asbestos", "hbm_asbestos", null, "hbm",
            of("hbm", "ore_asbestos"), of("hbm", "ore_asbestos_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 7.5F, 15.0F);
    public static final OreType HBM_CINNABAR = ore(
            "hbm_cinnabar", "hbm_cinnabar", null, "hbm",
            of("hbm", "ore_cinnabar"), of("hbm", "ore_cinnabar_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_COBALT = ore(
            "hbm_cobalt", "hbm_cobalt", null, "hbm",
            of("hbm", "ore_cobalt"), of("hbm", "ore_cobalt_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 6.0F, 7.5F, 10.0F);
    public static final OreType HBM_IRON_CLUSTER = ore(
            "hbm_iron_cluster", "hbm_iron_cluster", null, "hbm",
            of("hbm", "cluster_iron"), of("hbm", "cluster_iron"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 5.0F, 9.0F);
    public static final OreType HBM_TITANIUM_CLUSTER = ore(
            "hbm_titanium_cluster", "hbm_titanium_cluster", null, "hbm",
            of("hbm", "cluster_titanium"), of("hbm", "cluster_titanium"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 5.0F, 9.0F);
    public static final OreType HBM_ALUMINIUM_CLUSTER = ore(
            "hbm_aluminium_cluster", "hbm_aluminium_cluster", null, "hbm",
            of("hbm", "cluster_aluminium"), of("hbm", "cluster_aluminium"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 5.0F, 9.0F);
    public static final OreType HBM_COPPER_CLUSTER = ore(
            "hbm_copper_cluster", "hbm_copper_cluster", null, "hbm",
            of("hbm", "cluster_copper"), of("hbm", "cluster_copper"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 9.0F, 5.0F, 9.0F);
    public static final OreType HBM_N_URANIUM = ore(
            "hbm_nether_uranium", "hbm_nether_uranium", null, "hbm",
            null, null, of("hbm", "ore_nether_uranium"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);
    public static final OreType HBM_N_TUNGSTEN = ore(
            "hbm_nether_tungsten", "hbm_nether_tungsten", null, "hbm",
            null, null, of("hbm", "ore_nether_tungsten"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);
    public static final OreType HBM_N_SULFUR = ore(
            "hbm_nether_sulfur", "hbm_nether_sulfur", null, "hbm",
            null, null, of("hbm", "ore_nether_sulfur"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);
    public static final OreType HBM_N_PHOSPHORUS = ore(
            "hbm_nether_phosphorus", "hbm_nether_phosphorus", null, "hbm",
            null, null, of("hbm", "ore_nether_fire"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);
    public static final OreType HBM_N_COAL = ore(
            "hbm_nether_coal", "hbm_nether_coal", null, "hbm",
            null, null, of("hbm", "ore_nether_coal"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);
    public static final OreType HBM_N_COBALT = ore(
            "hbm_nether_cobalt", "hbm_nether_cobalt", null, "hbm",
            null, null, of("hbm", "ore_nether_cobalt"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);
    public static final OreType HBM_N_PLUTONIUM = ore(
            "hbm_nether_plutonium", "hbm_nether_plutonium", null, "hbm",
            null, null, of("hbm", "ore_nether_plutonium"),
            NONE, null, false, Set.of("basalt", "blackstone"))
            .withStrength(0.4F, 6.0F);

    // --- Iron's Spells 'n Spellbooks (mod id irons_spellbooks, All Rights Reserved, used with permission): mithril, rare, below y -38, strength 20, 1200 ---
    public static final OreType ISS_MITHRIL = ore(
            "irons_spellbooks_mithril", "irons_spellbooks_mithril", null, "irons_spellbooks",
            of("irons_spellbooks", "mithril_ore"), of("irons_spellbooks", "deepslate_mithril_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(20.0F, 1200.0F, 20.0F, 1200.0F);

    // --- Stargate Journey (mod id sgjourney, CC BY-NC-SA 4.0, used with permission): naquadah, in the Nether too, and trinium ---
    public static final OreType SGJ_NAQUADAH = ore(
            "sgjourney_naquadah", "sgjourney_naquadah", null, "sgjourney",
            of("sgjourney", "naquadah_ore"), of("sgjourney", "deepslate_naquadah_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType SGJ_N_NAQUADAH = ore(
            "sgjourney_nether_naquadah", "sgjourney_naquadah", null, "sgjourney",
            null, null, of("sgjourney", "nether_naquadah_ore"),
            NONE, null, false, Set.of())
            .withKey("sgjourney_nether_naquadah")
            .withStrength(3.0F, 3.0F);
    public static final OreType SGJ_TRINIUM = ore(
            "sgjourney_trinium", "sgjourney_trinium", null, "sgjourney",
            of("sgjourney", "trinium_ore"), of("sgjourney", "deepslate_trinium_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(4.5F, 3.0F, 4.5F, 3.0F);

    // --- Allomancy (mod id allomancy, GPL-3.0): seven metals ---
    public static final OreType ALL_ALUMINUM = ore(
            "allomancy_aluminum", "allomancy_aluminum", null, "allomancy",
            of("allomancy", "aluminum_ore"), of("allomancy", "deepslate_aluminum_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());
    public static final OreType ALL_CADMIUM = ore(
            "allomancy_cadmium", "allomancy_cadmium", null, "allomancy",
            of("allomancy", "cadmium_ore"), of("allomancy", "deepslate_cadmium_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());
    public static final OreType ALL_CHROMIUM = ore(
            "allomancy_chromium", "allomancy_chromium", null, "allomancy",
            of("allomancy", "chromium_ore"), of("allomancy", "deepslate_chromium_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());
    public static final OreType ALL_LEAD = ore(
            "allomancy_lead", "allomancy_lead", null, "allomancy",
            of("allomancy", "lead_ore"), of("allomancy", "deepslate_lead_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());
    public static final OreType ALL_SILVER = ore(
            "allomancy_silver", "allomancy_silver", null, "allomancy",
            of("allomancy", "silver_ore"), of("allomancy", "deepslate_silver_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());
    public static final OreType ALL_TIN = ore(
            "allomancy_tin", "allomancy_tin", null, "allomancy",
            of("allomancy", "tin_ore"), of("allomancy", "deepslate_tin_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());
    public static final OreType ALL_ZINC = ore(
            "allomancy_zinc", "allomancy_zinc", null, "allomancy",
            of("allomancy", "zinc_ore"), of("allomancy", "deepslate_zinc_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of());

    // --- Growthcraft Community Edition (mod id growthcraft, MPL-2.0, art CC BY-SA 4.0): salt in stone, deepslate, netherrack and end stone ---
    public static final OreType GRC_SALT = ore(
            "growthcraft_salt", "growthcraft_salt", null, "growthcraft",
            of("growthcraft", "salt_ore"), of("growthcraft", "salt_ore_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType GRC_N_SALT = ore(
            "growthcraft_nether_salt", "growthcraft_salt", null, "growthcraft",
            null, null, of("growthcraft", "salt_ore_nether"),
            NONE, null, false, Set.of())
            .withKey("growthcraft_nether_salt")
            .withStrength(3.0F, 3.0F);
    public static final OreType GRC_E_SALT = new OreType(
            "growthcraft_end_salt", "growthcraft_end_salt", "growthcraft_salt", null, "growthcraft", null, null, null,
            NONE, null, false, Set.of(), null, of("growthcraft", "salt_ore_end"))
            .withStrength(3.0F, 3.0F);

    // --- Primal Magick (mod id primalmagick, MIT): rock salt and quartz, one block each for stone and deepslate ---
    public static final OreType PMG_ROCK_SALT = ore(
            "primalmagick_rock_salt", "primalmagick_rock_salt", null, "primalmagick",
            of("primalmagick", "rock_salt_ore"), of("primalmagick", "rock_salt_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);
    public static final OreType PMG_QUARTZ = ore(
            "primalmagick_quartz", "primalmagick_quartz", null, "primalmagick",
            of("primalmagick", "quartz_ore"), of("primalmagick", "quartz_ore"), null,
            UniformInt.of(2, 5), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 3.0F, 3.0F);

    // --- Marium's Soulslike Weaponry (mod id soulsweapons, CC0-1.0): moonstone and verglas ---
    public static final OreType SSW_MOONSTONE = ore(
            "soulsweapons_moonstone", "soulsweapons_moonstone", null, "soulsweapons",
            of("soulsweapons", "moonstone_ore"), of("soulsweapons", "moonstone_ore_deepslate"), null,
            UniformInt.of(4, 8), null, false, Set.of());
    public static final OreType SSW_VERGLAS = ore(
            "soulsweapons_verglas", "soulsweapons_verglas", null, "soulsweapons",
            of("soulsweapons", "verglas_ore"), of("soulsweapons", "verglas_ore_deepslate"), null,
            UniformInt.of(4, 8), null, false, Set.of());

    // --- Legendary Monsters (mod id legendary_monsters, All Rights Reserved, used with permission): enderitium in end stone ---
    public static final OreType LMO_ENDERITIUM = new OreType(
            "legendary_monsters_enderitium", "legendary_monsters_enderitium", "legendary_monsters_enderitium", null, "legendary_monsters", null, null, null,
            NONE, null, false, Set.of(), null, of("legendary_monsters", "enderitium_ore"))
            .withStrength(2.5F, 2.5F);

    // --- Witcher (RPG Series Plus) (mod id witcher_rpg, All Rights Reserved, used with permission): dark iron, in the Nether too, silver and meteorite ---
    public static final OreType WIT_DARK_IRON = ore(
            "witcher_rpg_dark_iron", "witcher_rpg_dark_iron", null, "witcher_rpg",
            of("witcher_rpg", "dark_iron_ore"), of("witcher_rpg", "deepslate_dark_iron_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.0F, 3.0F);
    public static final OreType WIT_N_DARK_IRON = ore(
            "witcher_rpg_nether_dark_iron", "witcher_rpg_nether_dark_iron", null, "witcher_rpg",
            null, null, of("witcher_rpg", "nether_dark_iron_ore"),
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType WIT_SILVER = ore(
            "witcher_rpg_silver", "witcher_rpg_silver", "witcher_rpg_silver_deepslate", "witcher_rpg",
            of("witcher_rpg", "silver_ore"), of("witcher_rpg", "deepslate_silver_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.0F, 3.0F);

    // --- Mana and Artifice (mod id mna, All Rights Reserved, used with permission): vinteum, one block for stone and deepslate, 3.5 ---
    public static final OreType MNA_VINTEUM = ore(
            "mna_vinteum", "mna_vinteum", null, "mna",
            of("mna", "vinteum_ore"), of("mna", "vinteum_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.5F, 3.5F, 3.5F, 3.5F);

    // --- Deep Resonance (mod id deepresonance, MIT): resonating ore in stone, deepslate and netherrack ---
    public static final OreType DRS_RESONATING = ore(
            "deepresonance_resonating", "deepresonance_resonating", null, "deepresonance",
            of("deepresonance", "resonating_ore_stone"), of("deepresonance", "resonating_ore_deepslate"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 3.0F, 5.0F);
    public static final OreType DRS_N_RESONATING = ore(
            "deepresonance_nether_resonating", "deepresonance_nether_resonating", null, "deepresonance",
            null, null, of("deepresonance", "resonating_ore_nether"),
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F);

    // --- Feywild (mod id feywild, MIT): fey gem, strength 4, 10 in both ---
    public static final OreType FEY_GEM = ore(
            "feywild_fey_gem", "feywild_fey_gem", null, "feywild",
            of("feywild", "fey_gem_ore"), of("feywild", "fey_gem_ore_deep_slate"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 10.0F, 3.0F, 10.0F);

    // --- Forestry: Community Edition (mod id forestry, LGPL-3.0): apatite and tin ---
    public static final OreType FOR_APATITE = ore(
            "forestry_apatite", "forestry_apatite", null, "forestry",
            of("forestry", "apatite_ore"), of("forestry", "deepslate_apatite_ore"), null,
            UniformInt.of(0, 4), null, false, Set.of());
    public static final OreType FOR_TIN = ore(
            "forestry_tin", "forestry_tin", null, "forestry",
            of("forestry", "tin_ore"), of("forestry", "deepslate_tin_ore"), null,
            NONE, null, false, Set.of());

    // --- Evolved Mekanism (mod id evolvedmekanism, MIT): Mekanism's metals in netherrack; its noctis rozuli hides as lapis ore and has no variants ---
    public static final OreType EMK_N_FLUORITE = ore(
            "evolvedmekanism_nether_fluorite", "evolvedmekanism_nether_fluorite", null, "evolvedmekanism",
            null, null, of("evolvedmekanism", "netherrack_fluorite_ore"),
            UniformInt.of(1, 4), null, false, Set.of())
            .withStrength(0.4F, 0.4F);
    public static final OreType EMK_N_LEAD = ore(
            "evolvedmekanism_nether_lead", "evolvedmekanism_nether_lead", null, "evolvedmekanism",
            null, null, of("evolvedmekanism", "netherrack_lead_ore"),
            NONE, null, false, Set.of())
            .withStrength(0.4F, 0.4F);
    public static final OreType EMK_N_OSMIUM = ore(
            "evolvedmekanism_nether_osmium", "evolvedmekanism_nether_osmium", null, "evolvedmekanism",
            null, null, of("evolvedmekanism", "netherrack_osmium_ore"),
            NONE, null, false, Set.of())
            .withStrength(0.4F, 0.4F);
    public static final OreType EMK_N_TIN = ore(
            "evolvedmekanism_nether_tin", "evolvedmekanism_nether_tin", null, "evolvedmekanism",
            null, null, of("evolvedmekanism", "netherrack_tin_ore"),
            NONE, null, false, Set.of())
            .withStrength(0.4F, 0.4F);
    public static final OreType EMK_N_URANIUM = ore(
            "evolvedmekanism_nether_uranium", "evolvedmekanism_nether_uranium", null, "evolvedmekanism",
            null, null, of("evolvedmekanism", "netherrack_uranium_ore"),
            NONE, null, false, Set.of())
            .withStrength(0.4F, 0.4F);

    // --- NuclearCraft: Neoteric (mod id nuclearcraft, MIT): eleven metals and minerals ---
    public static final OreType NCN_URANIUM = ore(
            "nuclearcraft_uranium", "nuclearcraft_uranium", "nuclearcraft_uranium_deepslate", "nuclearcraft",
            of("nuclearcraft", "uranium_ore"), of("nuclearcraft", "uranium_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType NCN_THORIUM = ore(
            "nuclearcraft_thorium", "nuclearcraft_thorium", null, "nuclearcraft",
            of("nuclearcraft", "thorium_ore"), of("nuclearcraft", "thorium_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType NCN_BORON = ore(
            "nuclearcraft_boron", "nuclearcraft_boron", null, "nuclearcraft",
            of("nuclearcraft", "boron_ore"), of("nuclearcraft", "boron_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType NCN_SILVER = ore(
            "nuclearcraft_silver", "nuclearcraft_silver", null, "nuclearcraft",
            of("nuclearcraft", "silver_ore"), of("nuclearcraft", "silver_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType NCN_COBALT = ore(
            "nuclearcraft_cobalt", "nuclearcraft_cobalt", null, "nuclearcraft",
            of("nuclearcraft", "cobalt_ore"), of("nuclearcraft", "cobalt_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType NCN_MAGNESIUM = ore(
            "nuclearcraft_magnesium", "nuclearcraft_magnesium", null, "nuclearcraft",
            of("nuclearcraft", "magnesium_ore"), of("nuclearcraft", "magnesium_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType NCN_LEAD = ore(
            "nuclearcraft_lead", "nuclearcraft_lead", null, "nuclearcraft",
            of("nuclearcraft", "lead_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType NCN_TIN = ore(
            "nuclearcraft_tin", "nuclearcraft_tin", null, "nuclearcraft",
            of("nuclearcraft", "tin_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType NCN_ZINC = ore(
            "nuclearcraft_zinc", "nuclearcraft_zinc", null, "nuclearcraft",
            of("nuclearcraft", "zinc_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType NCN_LITHIUM = ore(
            "nuclearcraft_lithium", "nuclearcraft_lithium", null, "nuclearcraft",
            of("nuclearcraft", "lithium_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);
    public static final OreType NCN_PLATINUM = ore(
            "nuclearcraft_platinum", "nuclearcraft_platinum", null, "nuclearcraft",
            null, of("nuclearcraft", "platinum_deepslate_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(4.5F, 3.0F);

    // --- Pixelmon (mod id pixelmon, All Rights Reserved, used with permission): metals, gems and, from 1.21.1, evolution stones in stone and deepslate ---
    public static final OreType PXM_BAUXITE = ore(
            "pixelmon_bauxite", "pixelmon_bauxite", "pixelmon_bauxite_deepslate", "pixelmon",
            of("pixelmon", "bauxite_ore"), of("pixelmon", "deepslate_bauxite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 3.0F, 5.0F, 3.0F);
    public static final OreType PXM_PLATINUM = ore(
            "pixelmon_platinum", "pixelmon_platinum", "pixelmon_platinum_deepslate", "pixelmon",
            of("pixelmon", "platinum_ore"), of("pixelmon", "deepslate_platinum_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 3.0F, 5.0F, 3.0F);
    public static final OreType PXM_RUBY = ore(
            "pixelmon_ruby", "pixelmon_ruby", "pixelmon_ruby_deepslate", "pixelmon",
            of("pixelmon", "ruby_ore"), of("pixelmon", "deepslate_ruby_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 3.0F, 5.0F, 3.0F);
    public static final OreType PXM_SAPPHIRE = ore(
            "pixelmon_sapphire", "pixelmon_sapphire", "pixelmon_sapphire_deepslate", "pixelmon",
            of("pixelmon", "sapphire_ore"), of("pixelmon", "deepslate_sapphire_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 3.0F, 5.0F, 3.0F);
    public static final OreType PXM_SILVER = ore(
            "pixelmon_silver", "pixelmon_silver", "pixelmon_silver_deepslate", "pixelmon",
            of("pixelmon", "silver_ore"), of("pixelmon", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 3.0F, 5.0F, 3.0F);
    public static final OreType PXM_DAWN_STONE = ore(
            "pixelmon_dawn_stone", "pixelmon_dawn_stone", "pixelmon_dawn_stone_deepslate", "pixelmon",
            of("pixelmon", "dawn_stone_ore"), of("pixelmon", "deepslate_dawn_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_DUSK_STONE = ore(
            "pixelmon_dusk_stone", "pixelmon_dusk_stone", "pixelmon_dusk_stone_deepslate", "pixelmon",
            of("pixelmon", "dusk_stone_ore"), of("pixelmon", "deepslate_dusk_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_FIRE_STONE = ore(
            "pixelmon_fire_stone", "pixelmon_fire_stone", "pixelmon_fire_stone_deepslate", "pixelmon",
            of("pixelmon", "fire_stone_ore"), of("pixelmon", "deepslate_fire_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_LEAF_STONE = ore(
            "pixelmon_leaf_stone", "pixelmon_leaf_stone", "pixelmon_leaf_stone_deepslate", "pixelmon",
            of("pixelmon", "leaf_stone_ore"), of("pixelmon", "deepslate_leaf_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_MOON_STONE = ore(
            "pixelmon_moon_stone", "pixelmon_moon_stone", "pixelmon_moon_stone_deepslate", "pixelmon",
            of("pixelmon", "moon_stone_ore"), of("pixelmon", "deepslate_moon_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_SHINY_STONE = ore(
            "pixelmon_shiny_stone", "pixelmon_shiny_stone", "pixelmon_shiny_stone_deepslate", "pixelmon",
            of("pixelmon", "shiny_stone_ore"), of("pixelmon", "deepslate_shiny_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_THUNDER_STONE = ore(
            "pixelmon_thunder_stone", "pixelmon_thunder_stone", "pixelmon_thunder_stone_deepslate", "pixelmon",
            of("pixelmon", "thunder_stone_ore"), of("pixelmon", "deepslate_thunder_stone_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType PXM_WATER_STONE = ore(
            "pixelmon_water_stone", "pixelmon_water_stone", "pixelmon_water_stone_deepslate", "pixelmon",
            of("pixelmon", "water_stone_ore"), of("pixelmon", "deepslate_water_stone_ore"), null,
            NONE, null, false, Set.of());

    // --- Potassium 'n' Sulfur's Gunpowder (mod id psg, All Rights Reserved, used with permission): potassium, and sulphur, in the Nether too ---
    public static final OreType PSG_POTASSIUM = ore(
            "psg_potassium", "psg_potassium", null, "psg",
            of("psg", "potassium_ore"), null, null,
            NONE, null, false, Set.of());
    public static final OreType PSG_SULPHUR = ore(
            "psg_sulphur", "psg_sulphur", null, "psg",
            of("psg", "sulphur_ore"), of("psg", "deepslate_sulphur_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 8.206F, 4.5F, 3.0F);
    public static final OreType PSG_N_SULPHUR = ore(
            "psg_nether_sulphur", "psg_nether_sulphur", null, "psg",
            null, null, of("psg", "nether_sulphur_ore"),
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);

    // --- Crystals Overhauled (mod id crystals_overhauled, All Rights Reserved, used with permission): nine gems: four in stone, three in deepslate, one each in the Nether and the End ---
    public static final OreType COV_AZURITE = ore(
            "crystals_overhauled_azurite", "crystals_overhauled_azurite", null, "crystals_overhauled",
            null, null, of("crystals_overhauled", "azurite_ore"),
            NONE, null, false, Set.of())
            .withStrength(0.65F, 0.65F);
    public static final OreType COV_CELESTITE = ore(
            "crystals_overhauled_celestite", "crystals_overhauled_celestite", null, "crystals_overhauled",
            of("crystals_overhauled", "celestite_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(4.2F, 6.5444393F);
    public static final OreType COV_CITRINE = ore(
            "crystals_overhauled_citrine", "crystals_overhauled_citrine", null, "crystals_overhauled",
            of("crystals_overhauled", "citrine_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.3F, 5.3961515F);
    public static final OreType COV_HELIODOR = ore(
            "crystals_overhauled_heliodor", "crystals_overhauled_heliodor", null, "crystals_overhauled",
            of("crystals_overhauled", "heliodor_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(4.5F, 6.915809F);
    public static final OreType COV_MALACHITE = ore(
            "crystals_overhauled_malachite", "crystals_overhauled_malachite", null, "crystals_overhauled",
            of("crystals_overhauled", "malachite_ore"), null, null,
            NONE, null, false, Set.of())
            .withStrength(3.6F, 5.785155F);
    public static final OreType COV_ONYX = new OreType(
            "crystals_overhauled_onyx", "crystals_overhauled_onyx", "crystals_overhauled_onyx", null, "crystals_overhauled", null, null, null,
            NONE, null, false, Set.of(), null, of("crystals_overhauled", "onyx_ore"))
            .withStrength(5.4F, 8.001806F);
    public static final OreType COV_PERIDOTITE = ore(
            "crystals_overhauled_peridotite", "crystals_overhauled_peridotite", null, "crystals_overhauled",
            null, of("crystals_overhauled", "peridotite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(6.3F, 9.052019F);
    public static final OreType COV_RHODOCHROSITE = ore(
            "crystals_overhauled_rhodochrosite", "crystals_overhauled_rhodochrosite", null, "crystals_overhauled",
            null, of("crystals_overhauled", "rhodochrosite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(6.9F, 9.735366F);
    public static final OreType COV_SAPPHIRE = ore(
            "crystals_overhauled_sapphire", "crystals_overhauled_sapphire", null, "crystals_overhauled",
            null, of("crystals_overhauled", "saphire_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(4.5F, 6.915809F);

    // --- Advent of Ascension (mod id aoa3, All Rights Reserved, used with permission): its Overworld and Nether ores; those of its own dimensions stay in their own stones ---
    public static final OreType AOA_LIMONITE = ore(
            "aoa3_limonite", "aoa3_limonite", null, "aoa3",
            of("aoa3", "limonite_ore"), of("aoa3", "deepslate_limonite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
    public static final OreType AOA_JADE = ore(
            "aoa3_jade", "aoa3_jade", null, "aoa3",
            of("aoa3", "jade_ore"), of("aoa3", "deepslate_jade_ore"), null,
            UniformInt.of(3, 8), null, false, Set.of());
    public static final OreType AOA_RUNIUM = ore(
            "aoa3_runium", "aoa3_runium", null, "aoa3",
            of("aoa3", "runium_ore"), of("aoa3", "deepslate_runium_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType AOA_BONE = ore(
            "aoa3_bone_fragments", "aoa3_bone_fragments", null, "aoa3",
            of("aoa3", "bone_fragments_ore"), of("aoa3", "deepslate_bone_fragments_ore"), null,
            UniformInt.of(4, 8), null, false, Set.of());
    public static final OreType AOA_N_RUNIUM = ore(
            "aoa3_nether_runium", "aoa3_runium", null, "aoa3",
            null, null, of("aoa3", "nether_runium_ore"),
            UniformInt.of(0, 2), null, false, Set.of())
            .withKey("aoa3_nether_runium");
    public static final OreType AOA_EMBERSTONE = ore(
            "aoa3_emberstone", "aoa3_emberstone", null, "aoa3",
            null, null, of("aoa3", "emberstone_ore"),
            NONE, null, false, Set.of())
            .withStrength(3.0F, 3.0F);

    // --- Geolosys (mod id geolosys, GPL-3.0): twenty-one minerals in stone and deepslate, gold and ancient debris in the Nether ---
    public static final OreType GEO_ANTHRACITE_COAL = ore(
            "geolosys_anthracite_coal", "geolosys_anthracite_coal", null, "geolosys",
            of("geolosys", "anthracite_coal_ore"), of("geolosys", "deepslate_anthracite_coal_ore"), null,
            ConstantInt.of(2), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_AUTUNITE = ore(
            "geolosys_autunite", "geolosys_autunite", null, "geolosys",
            of("geolosys", "autunite_ore"), of("geolosys", "deepslate_autunite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_AZURITE = ore(
            "geolosys_azurite", "geolosys_azurite", null, "geolosys",
            of("geolosys", "azurite_ore"), of("geolosys", "deepslate_azurite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_BAUXITE = ore(
            "geolosys_bauxite", "geolosys_bauxite", null, "geolosys",
            of("geolosys", "bauxite_ore"), of("geolosys", "deepslate_bauxite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_BITUMINOUS_COAL = ore(
            "geolosys_bituminous_coal", "geolosys_bituminous_coal", null, "geolosys",
            of("geolosys", "bituminous_coal_ore"), of("geolosys", "deepslate_bituminous_coal_ore"), null,
            ConstantInt.of(2), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_CASSITERITE = ore(
            "geolosys_cassiterite", "geolosys_cassiterite", null, "geolosys",
            of("geolosys", "cassiterite_ore"), of("geolosys", "deepslate_cassiterite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_CINNABAR = ore(
            "geolosys_cinnabar", "geolosys_cinnabar", null, "geolosys",
            of("geolosys", "cinnabar_ore"), of("geolosys", "deepslate_cinnabar_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_COAL = ore(
            "geolosys_coal", "geolosys_coal", null, "geolosys",
            of("geolosys", "coal_ore"), of("geolosys", "deepslate_coal_ore"), null,
            ConstantInt.of(2), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_GALENA = ore(
            "geolosys_galena", "geolosys_galena", null, "geolosys",
            of("geolosys", "galena_ore"), of("geolosys", "deepslate_galena_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_HEMATITE = ore(
            "geolosys_hematite", "geolosys_hematite", null, "geolosys",
            of("geolosys", "hematite_ore"), of("geolosys", "deepslate_hematite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_KIMBERLITE = ore(
            "geolosys_kimberlite", "geolosys_kimberlite", null, "geolosys",
            of("geolosys", "kimberlite_ore"), of("geolosys", "deepslate_kimberlite_ore"), null,
            ConstantInt.of(7), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_LAPIS = ore(
            "geolosys_lapis", "geolosys_lapis", null, "geolosys",
            of("geolosys", "lapis_ore"), of("geolosys", "deepslate_lapis_ore"), null,
            ConstantInt.of(5), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_LIGNITE = ore(
            "geolosys_lignite", "geolosys_lignite", null, "geolosys",
            of("geolosys", "lignite_ore"), of("geolosys", "deepslate_lignite_ore"), null,
            ConstantInt.of(2), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_MALACHITE = ore(
            "geolosys_malachite", "geolosys_malachite", null, "geolosys",
            of("geolosys", "malachite_ore"), of("geolosys", "deepslate_malachite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_QUARTZ = ore(
            "geolosys_quartz", "geolosys_quartz", null, "geolosys",
            of("geolosys", "quartz_ore"), of("geolosys", "deepslate_quartz_ore"), null,
            ConstantInt.of(5), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_SPHALERITE = ore(
            "geolosys_sphalerite", "geolosys_sphalerite", null, "geolosys",
            of("geolosys", "sphalerite_ore"), of("geolosys", "deepslate_sphalerite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_TEALLITE = ore(
            "geolosys_teallite", "geolosys_teallite", null, "geolosys",
            of("geolosys", "teallite_ore"), of("geolosys", "deepslate_teallite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_BERYL = ore(
            "geolosys_beryl", "geolosys_beryl", null, "geolosys",
            of("geolosys", "beryl_ore"), of("geolosys", "deepslate_beryl_ore"), null,
            ConstantInt.of(7), null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_GOLD = ore(
            "geolosys_gold", "geolosys_gold", "geolosys_gold_deepslate", "geolosys",
            of("geolosys", "gold_ore"), of("geolosys", "deepslate_gold_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_LIMONITE = ore(
            "geolosys_limonite", "geolosys_limonite", null, "geolosys",
            of("geolosys", "limonite_ore"), of("geolosys", "deepslate_limonite_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_PLATINUM = ore(
            "geolosys_platinum", "geolosys_platinum", null, "geolosys",
            of("geolosys", "platinum_ore"), of("geolosys", "deepslate_platinum_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(5.0F, 10.0F, 7.5F, 10.0F);
    public static final OreType GEO_N_GOLD = ore(
            "geolosys_nether_gold", "geolosys_nether_gold", null, "geolosys",
            null, null, of("geolosys", "nether_gold_ore"),
            ConstantInt.of(1), null, false, Set.of())
            .withStrength(7.5F, 10.0F);
    public static final OreType GEO_N_DEBRIS = ore(
            "geolosys_ancient_debris", "geolosys_ancient_debris", null, "geolosys",
            null, null, of("geolosys", "ancient_debris_ore"),
            NONE, null, false, Set.of())
            .withStrength(7.5F, 10.0F);

    /** Every ore this mod knows, in table order. */
    private static final List<OreType> TABLE =
            List.of(COAL, IRON, COPPER, GOLD, LAPIS, DIAMOND, EMERALD, REDSTONE, NETHER_GOLD, QUARTZ,
                    ZINC,
                    AQUAMARINE, CITRINE, PERIDOT, TOPAZ, NECOIUM, RUBY, SAPPHIRE, AMETRINE,
                    ADAMANTITE, CARMOT, MORKITE, MYTHRIL, PROMETHEUM, RUNITE, UNOBTAINIUM,
                    AQUARIUM, BANGLUM, KYBER, MANGANESE, OSMIUM, PLATINUM, QUADRILLUM, SILVER,
                    STARRITE, TIN, ORICHALCUM,
                    NETHER_BANGLUM, MIDAS_GOLD, PALLADIUM, STORMYX,
                    SG_ALEXANDRITE, SG_AMMOLITE, SG_BLACK_DIAMOND, SG_CARNELIAN, SG_GARNET,
                    SG_HELIODOR, SG_IOLITE, SG_KYANITE, SG_MOLDAVITE, SG_PEARL, SG_ROSE_QUARTZ,
                    SG_RUBY, SG_SAPPHIRE, SG_TANZANITE, SG_TURQUOISE, SG_WHITE_DIAMOND,
                    SG_AQUAMARINE, SG_CITRINE, SG_PERIDOT, SG_TOPAZ, SG_SILVER, SG_CHAOS,
                    DENSE_FLUORITE, DENSE_LEAD, DENSE_OSMIUM, DENSE_TIN, DENSE_URANIUM,
                    URANINITE, URANINITE_POOR, URANINITE_DENSE,
                    TFMG_LEAD, TFMG_LITHIUM, TFMG_NICKEL,
                    ENERGIZED_TIN, GLEAMING, BORT, THORIUM,
                    SG_N_ALEXANDRITE, SG_N_BLACK_DIAMOND, SG_N_CARNELIAN, SG_N_CITRINE,
                    SG_N_IOLITE, SG_N_MOLDAVITE, SG_N_PEARL, SG_N_TANZANITE,
                    IAF_SAPPHIRE, IAF_SILVER,
                    TR_BAUXITE, TR_GALENA, TR_IRIDIUM, TR_LEAD, TR_RUBY, TR_SAPPHIRE, TR_SILVER, TR_TIN,
                    MI_ANTIMONY, MI_BAUXITE, MI_LEAD, MI_LIGNITE_COAL, MI_MONAZITE, MI_NICKEL, MI_SALT,
                    MI_TIN, MI_TUNGSTEN, MI_URANIUM,
                    OCCULTISM_SILVER, YELLORITE, INFERIUM, PROSPERITY,
                    IE_ALUMINUM, IE_LEAD, IE_NICKEL, IE_SILVER, IE_URANIUM,
                    MEK_FLUORITE, MEK_LEAD, MEK_OSMIUM, MEK_TIN, MEK_URANIUM,
                    OREGANIZED_LEAD, OREGANIZED_SILVER,
                    MALUM_SOULSTONE, MALUM_NATURAL_QUARTZ, MALUM_BRILLIANCE, MALUM_BLAZING_QUARTZ,
                    TR_CINNABAR, TR_PYRITE, TR_SPHALERITE, BENITOITE, SG_OPAL,
                    CB_DAWN_STONE, CB_DUSK_STONE, CB_FIRE_STONE, CB_ICE_STONE, CB_LEAF_STONE, CB_MOON_STONE, CB_SHINY_STONE, CB_SUN_STONE, CB_THUNDER_STONE, CB_WATER_STONE,
                    INFECTED_DIAMOND,
                    CP_PLATINUM,
                    HNS_CHLOROPHYTE, HNS_DREADSTONE, HNS_SOLAR_CORE,
                    AA_BLACK_QUARTZ,
                    SW_GALENA, SW_SCHEELITE, SW_SILVER,
                    EP_ARCLIGHT, EP_BLOODSTONE, EP_CRYORIUM, EP_MOONLIGHT,
                    RFT_SHARD, RFT_NETHER_SHARD,
                    ED_SALT,
                    TH_SAL_AMMONIAC,
                    EC_DARK,
                    EDY_ALUMINUM, EDY_CHROMIUM, EDY_FLUORITE, EDY_LEAD, EDY_LITHIUM, EDY_MOLYBDENUM, EDY_MONAZITE, EDY_NITER, EDY_SALT, EDY_SILVER, EDY_SULFUR, EDY_SYLVITE, EDY_THORIUM, EDY_TIN, EDY_TITANIUM, EDY_URANIUM, EDY_VANADIUM,
                    BN_CINCINNASITE, BN_NETHER_LAPIS, BN_NETHER_REDSTONE, BN_NETHER_RUBY,
                    DO_COAL, DO_COPPER, DO_IRON, DO_GOLD, DO_LAPIS, DO_REDSTONE, DO_DIAMOND, DO_EMERALD, DO_NETHER_GOLD, DO_NETHER_QUARTZ, DO_ANCIENT_NETHER,
                    SG_E_ALEXANDRITE, SG_E_AMMOLITE, SG_E_BLACK_DIAMOND, SG_E_CARNELIAN, SG_E_CITRINE, SG_E_HELIODOR,
                    SG_E_IOLITE, SG_E_KYANITE, SG_E_MOLDAVITE, SG_E_PERIDOT, SG_E_ROSE_QUARTZ, SG_E_RUBY,
                    SG_E_SAPPHIRE, SG_E_TOPAZ, SG_E_TURQUOISE, SG_E_WHITE_DIAMOND, SG_E_AQUAMARINE, SG_E_GARNET,
                    SG_E_OPAL, SG_E_PEARL, SG_E_TANZANITE, TR_PERIDOT, TR_SHELDONITE, TR_SODALITE,
                    TR_TUNGSTEN, AZURE_SILVER, ANGLESITE, EP_JADE, MU_JADE, MM_END_STARRITE,
                    HNS_ZENALITE,
                    BNO_COAL, BNO_COPPER, BNO_DIAMOND, BNO_EMERALD, BNO_IRON, BNO_LAPIS, BNO_REDSTONE, BNO_ALUMINUM, BNO_LEAD, BNO_NICKEL, BNO_OSMIUM, BNO_SILVER, BNO_TIN, BNO_URANIUM, BNO_ZINC,
                    WW_SILVER, EC_INERT_CRYSTAL,
                    T2_ONYX, T2_RUBY, T2_SAPPHIRE, T2_TOPAZ,
                    SP_POTASSIUM, SP_SULFUR, SP_NETHER_SULFUR,
                    RC_LEAD, RC_NICKEL, RC_SILVER, RC_SULFUR, RC_TIN, RC_ZINC,
                    PR_ELECTROTINE, PR_PERIDOT, PR_RUBY, PR_SAPPHIRE, PR_SILVER, PR_TIN,
                    CGS_LEAD, CGS_SULFUR,
                    BRZ_TIN,
                    OT_NICKEL, OT_PLATINUM, OT_END_PLATINUM,
                    TSA_SILVER,
                    TLA_LEAD,
                    GAC_AMETHYST, GAC_QUARTZ, GAC_RUBY, GAC_SAPPHIRE, GAC_TOPAZ,
                    CLT_SILVER,
                    SMO_TIN, SMO_MYTHRIL, SMO_ADAMANTIUM, SMO_ONYX,
                    SON_ANCIENT_DEBRIS,
                    BDC_LUMINIS,
                    BTC_SULFUR,
                    CNU_LEAD, CNU_NITRATE, CNU_THORIUM, CNU_URANIUM,
                    DKB_DARK,
                    DRP_ARLEMITE, DRP_REALMITE, DRP_RUPEE, DRP_TORRIDITE, DRP_BLOODGEM,
                    SMD_JADE,
                    ARM_VOIDERITE,
                    JEG_BRIMSTONE, JEG_SCRAP,
                    VAL_AMBER, VAL_COBALT, VAL_RUBY, VAL_SAPPHIRE,
                    BEO_COAL, BEO_COPPER, BEO_DIAMOND, BEO_EMERALD, BEO_IRON, BEO_LAPIS, BEO_REDSTONE, BEO_ALUMINUM, BEO_LEAD, BEO_NICKEL, BEO_OSMIUM, BEO_SILVER, BEO_TIN, BEO_URANIUM, BEO_ZINC,
                    HBM_URANIUM, HBM_THORIUM, HBM_TITANIUM, HBM_SULFUR, HBM_ALUMINIUM, HBM_FLUORITE, HBM_NITER, HBM_TUNGSTEN, HBM_LEAD, HBM_BERYLLIUM, HBM_RARE_EARTH, HBM_LIGNITE, HBM_ASBESTOS, HBM_CINNABAR, HBM_COBALT, HBM_IRON_CLUSTER, HBM_TITANIUM_CLUSTER, HBM_ALUMINIUM_CLUSTER, HBM_COPPER_CLUSTER, HBM_N_URANIUM, HBM_N_TUNGSTEN, HBM_N_SULFUR, HBM_N_PHOSPHORUS, HBM_N_COAL, HBM_N_COBALT, HBM_N_PLUTONIUM,
                    ISS_MITHRIL,
                    SGJ_NAQUADAH, SGJ_N_NAQUADAH, SGJ_TRINIUM,
                    ALL_ALUMINUM, ALL_CADMIUM, ALL_CHROMIUM, ALL_LEAD, ALL_SILVER, ALL_TIN, ALL_ZINC,
                    GRC_SALT, GRC_N_SALT, GRC_E_SALT,
                    PMG_ROCK_SALT, PMG_QUARTZ,
                    SSW_MOONSTONE, SSW_VERGLAS,
                    LMO_ENDERITIUM,
                    WIT_DARK_IRON, WIT_N_DARK_IRON, WIT_SILVER,
                    MNA_VINTEUM,
                    DRS_RESONATING, DRS_N_RESONATING,
                    FEY_GEM,
                    FOR_APATITE, FOR_TIN,
                    EMK_N_FLUORITE, EMK_N_LEAD, EMK_N_OSMIUM, EMK_N_TIN, EMK_N_URANIUM,
                    NCN_URANIUM, NCN_THORIUM, NCN_BORON, NCN_SILVER, NCN_COBALT, NCN_MAGNESIUM, NCN_LEAD, NCN_TIN, NCN_ZINC, NCN_LITHIUM, NCN_PLATINUM,
                    PXM_BAUXITE, PXM_PLATINUM, PXM_RUBY, PXM_SAPPHIRE, PXM_SILVER, PXM_DAWN_STONE, PXM_DUSK_STONE, PXM_FIRE_STONE, PXM_LEAF_STONE, PXM_MOON_STONE, PXM_SHINY_STONE, PXM_THUNDER_STONE, PXM_WATER_STONE,
                    PSG_POTASSIUM, PSG_SULPHUR, PSG_N_SULPHUR,
                    COV_AZURITE, COV_CELESTITE, COV_CITRINE, COV_HELIODOR, COV_MALACHITE, COV_ONYX, COV_PERIDOTITE, COV_RHODOCHROSITE, COV_SAPPHIRE,
                    AOA_LIMONITE, AOA_JADE, AOA_RUNIUM, AOA_BONE, AOA_N_RUNIUM, AOA_EMBERSTONE,
                    GEO_ANTHRACITE_COAL, GEO_AUTUNITE, GEO_AZURITE, GEO_BAUXITE, GEO_BITUMINOUS_COAL, GEO_CASSITERITE, GEO_CINNABAR, GEO_COAL, GEO_GALENA, GEO_HEMATITE, GEO_KIMBERLITE, GEO_LAPIS, GEO_LIGNITE, GEO_MALACHITE, GEO_QUARTZ, GEO_SPHALERITE, GEO_TEALLITE, GEO_BERYL, GEO_GOLD, GEO_LIMONITE, GEO_PLATINUM, GEO_N_GOLD, GEO_N_DEBRIS);

    /** The ores this build ships, in table order: see {@link VariantIds#ships}. */
    public static final List<OreType> ALL = TABLE.stream().filter(ore -> VariantIds.ships(ore.key())).toList();

    private static final Map<String, OreType> BY_KEY = byKey();

    private static Map<String, OreType> byKey() {
        final Map<String, OreType> byKey = new HashMap<>();
        for (OreType ore : ALL) {
            // The generator refuses a duplicate key; this only guards a hand edit it never saw.
            if (byKey.putIfAbsent(ore.key(), ore) != null) {
                Constants.LOG.error("Two ores share the key {}; the second is left out of the modded stones", ore.key());
            }
        }
        return Map.copyOf(byKey);
    }

    /** The ore with this {@link #key()}, or null. */
    public static OreType byKey(String key) {
        return BY_KEY.get(key);
    }

    /**
     * Ores whose variants in the game's own rock ADD ore: their own feature matches no such rock, so the
     * variant is added wherever a vein reaches it, behind the ore's mod's adds-ore switch, off by default.
     */
    private static final Set<String> ADDS_ORE = Set.of("infected_diamond");

    /** Whether this ore's variants in the game's own rock add ore (see ADDS_ORE). */
    public boolean addsOre() {
        return ADDS_ORE.contains(key);
    }

    /**
     * Just Enough Guns and Just Enough Guns New share the id "jeg", and only the first has ores: this file is the first's.
     */
    private static final String JEG_ORE = "data/jeg/loot_table/blocks/brimstone_ore.json";

    /** Whether this ore exists in this game: always for vanilla's, only with its mod for a modded one. */
    public boolean isLoaded() {
        return requiredModId == null || Services.PLATFORM.isModLoaded(requiredModId)
                && (!"jeg".equals(requiredModId) || Services.PLATFORM.modHasFile("jeg", JEG_ORE));
    }

    /** Every block that IS this ore before a stone swallows it: stone form, deepslate form, Nether form. */
    public List<ResourceLocation> forms() {
        return Stream.of(stoneOre, deepslateOre, netherOre, endOre).filter(Objects::nonNull).toList();
    }

    /**
     * The form of this ore that the game's own rock of the given host's tier receives, which its variant
     * stands in for; <b>null</b> if that rock takes no such ore, which is what decides the pairing there.
     */
    public ResourceLocation formIn(HostStone host) {
        if (skipHosts.contains(host.name())) {
            return null;
        }
        return switch (host.tier()) {
            case STONE -> stoneOre;
            case DEEPSLATE -> deepslateOre;
            case NETHER -> netherOre;
            // The ore a dripstone shell wraps is whatever generated there, stone or deepslate; the
            // variant stands in for the stone one, whose drops and xp the deepslate one shares.
            case DRIPSTONE -> stoneOre;
            // Only the ores that belong in cinnabar (Vanilla Backport's); each stands in for its stone
            // ore, or for its Nether ore where the mod has no other (Tech Reborn's pyrite and sphalerite).
            case CINNABAR -> cinnabarFamily().contains(this) ? (stoneOre != null ? stoneOre : netherOre) : null;
        };
    }

    /**
     * What gets a cinnabar variant: the ores that really form beside cinnabar in hot spring
     * deposits, gold and silver, iron (as pyrite), the zinc and lead sulfides, and redstone, whose
     * red the game already pairs with cinnabar. 26.2 and up's family, plus the silver, lead and
     * antimony (stibnite) of the mods only this band has. Matched by TYPE, not
     * by name: Nether gold is also named "gold". Built lazily because it names constants declared above.
     */
    private static Set<OreType> cinnabarFamily;

    private static final Object CINNABAR_LOCK = new Object();

    private static Set<OreType> cinnabarFamily() {
        synchronized (CINNABAR_LOCK) {
            if (cinnabarFamily == null) {
                cinnabarFamily = Set.of(GOLD, IRON, REDSTONE, ZINC, TR_GALENA, TR_LEAD, TR_SILVER,
                        OCCULTISM_SILVER, SG_SILVER, TR_PYRITE, TR_SPHALERITE,
                        SILVER, IAF_SILVER, IE_LEAD, IE_SILVER, OREGANIZED_LEAD, OREGANIZED_SILVER,
                        MI_LEAD, MI_ANTIMONY, MEK_LEAD, DENSE_LEAD, TFMG_LEAD, SW_GALENA, SW_SILVER);
            }
            return cinnabarFamily;
        }
    }

    /** Experience for this host, honouring a per-tier override. */
    public IntProvider xpFor(HostStone host) {
        return host.tier() == OreTier.DEEPSLATE && deepslateXp != null ? deepslateXp : xp;
    }
}
