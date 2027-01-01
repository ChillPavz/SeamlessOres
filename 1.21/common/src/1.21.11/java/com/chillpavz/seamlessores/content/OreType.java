package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.Constants;
import com.chillpavz.seamlessores.platform.Services;
import net.minecraft.resources.Identifier;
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
import java.util.Set;

/**
 * An ore we produce host-matched variants of.
 *
 * <p>Ores are declared by <b>Identifier, not Block reference</b>, so third-party ores can be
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
 */
public record OreType(String name, String key, String overlay, String deepslateOverlay, String requiredModId,
                      Identifier stoneOre, Identifier deepslateOre, Identifier netherOre,
                      IntProvider xp, IntProvider deepslateXp, boolean redstoneLike,
                      Set<String> skipHosts, Strength strength) {

    private static final IntProvider NONE = ConstantInt.of(0);

    /** Hardness and blast resistance in a stone or Nether host, then in a deepslate-tier one. */
    public record Strength(float hardness, float resistance, float deepHardness, float deepResistance) {}

    /** An ore keyed by its overlay, at the vanilla ore strength. */
    private static OreType ore(String name, String overlay, String deepslateOverlay, String requiredModId,
                               Identifier stoneOre, Identifier deepslateOre, Identifier netherOre,
                               IntProvider xp, IntProvider deepslateXp, boolean redstoneLike,
                               Set<String> skipHosts) {
        return new OreType(name, overlay, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre,
                netherOre, xp, deepslateXp, redstoneLike, skipHosts, null);
    }

    /** The same ore with the strength its own mod sets, read from that mod's jar. */
    private OreType withStrength(float hardness, float resistance, float deepHardness, float deepResistance) {
        return new OreType(name, key, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre, netherOre,
                xp, deepslateXp, redstoneLike, skipHosts,
                new Strength(hardness, resistance, deepHardness, deepResistance));
    }

    /** An ore with no deepslate form: stone tier only, or Nether only. */
    private OreType withStrength(float hardness, float resistance) {
        return withStrength(hardness, resistance, hardness, resistance);
    }

    /** The same ore under another key. */
    private OreType withKey(String key) {
        return new OreType(name, key, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre, netherOre,
                xp, deepslateXp, redstoneLike, skipHosts, strength);
    }

    /** The same ore, given no variant in the named hosts (see {@code skipHosts}). */
    private OreType skipping(String... hosts) {
        return new OreType(name, key, overlay, deepslateOverlay, requiredModId, stoneOre, deepslateOre, netherOre,
                xp, deepslateXp, redstoneLike, Set.of(hosts), strength);
    }

    private static Identifier mc(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    private static Identifier of(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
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
    // the same host toggles and bastion protection. Ametrine and jade are deliberately absent:
    // end_stone only, and the End has no second stone type to be seamless with.
    private static OreType mythic(String name, IntProvider xp) {
        return ore(name, name, null, "mythicupgrades",
                of("mythicupgrades", name + "_ore"), of("mythicupgrades", "deepslate_" + name + "_ore"),
                null, xp, null, false, Set.of());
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
            .withStrength(5.5F, 6.5F);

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
    public static final OreType SG_N_TANZANITE = silentNether("tanzanite", "tanzanite")
            .withStrength(4.0F, 4.0F);

    /**
     * Silent's Gems' opal: a {@code GemOreBlock} like every other gem, so {@link #GEM_XP}. It is
     * TRANSLUCENT, painted at partial opacity over each rock, so every host carries its own
     * precomposited overlay (the generator's {@code host_overlays}). Its nether feature places
     * nothing (size 0, count 0), so there are no basalt or blackstone variants.
     */
    public static final OreType SG_OPAL = silentGem("opal", GEM_XP);

    // --- EvilCraft (mod id evilcraft; its images are CC BY 4.0): dark ore glows when touched and drops 1 to 5 XP, as redstone ore does; 3.0 ---
    public static final OreType EC_DARK = ore(
            "dark", "dark", null, "evilcraft",
            of("evilcraft", "dark_ore"), of("evilcraft", "dark_ore_deepslate"), null,
            UniformInt.of(1, 5), null, true, Set.of());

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
            UniformInt.of(1, 5), null, true, Set.of());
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

    // --- Bronze (mod id bronze, GPL-3.0): tin. Fabric at 1.20.1; Fabric and NeoForge at 1.21.1, 1.21.11 and 26.1 ---
    public static final OreType BRZ_TIN = ore(
            "bronze_tin", "bronze_tin", "bronze_tin_deepslate", "bronze",
            of("bronze", "tin_ore_block"), of("bronze", "deepslate_tin_ore_block"), null,
            NONE, null, false, Set.of());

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

    // --- Ores Above Diamonds (mod id oresabovediamonds, MIT). Forge at 1.20.1: 3.0 (4.5 deep), 3.0; amethyst 10 to 30 XP, black opal 25 to 75 ---
    private static OreType endForm(String key, String overlay, String modId, String oreId, IntProvider xp) {
        return new OreType(key, key, overlay, null, modId, null, null, null, xp, null, false, Set.of(), null,
                of(modId, oreId));
    }

    public static final OreType OAD_AMETHYST = ore(
            "amethyst", "amethyst", null, "oresabovediamonds",
            of("oresabovediamonds", "amethyst_ore"), of("oresabovediamonds", "deepslate_amethyst_ore"), null,
            UniformInt.of(10, 30), null, false, Set.of());
    public static final OreType OAD_NETHER_AMETHYST = ore(
            "nether_amethyst", "amethyst", null, "oresabovediamonds",
            null, null, of("oresabovediamonds", "nether_amethyst_ore"),
            UniformInt.of(10, 30), null, false, Set.of())
            .withKey("nether_amethyst");
    public static final OreType OAD_BLACK_OPAL = ore(
            "black_opal", "black_opal", null, "oresabovediamonds",
            of("oresabovediamonds", "black_opal_ore"), of("oresabovediamonds", "deepslate_black_opal_ore"), null,
            UniformInt.of(25, 75), null, false, Set.of());
    public static final OreType OAD_NETHER_BLACK_OPAL = ore(
            "nether_black_opal", "nether_black_opal", null, "oresabovediamonds",
            null, null, of("oresabovediamonds", "nether_black_opal_ore"),
            UniformInt.of(25, 75), null, false, Set.of());
    public static final OreType OAD_END_AMETHYST = endForm("end_amethyst", "amethyst", "oresabovediamonds", "end_amethyst_ore", UniformInt.of(10, 30));
    public static final OreType OAD_END_BLACK_OPAL = endForm("end_black_opal", "black_opal", "oresabovediamonds", "end_black_opal_ore", UniformInt.of(25, 75));

    /** Every ore this mod knows, in table order. */
    private static final List<OreType> TABLE =
            List.of(COAL, IRON, COPPER, GOLD, LAPIS, DIAMOND, EMERALD, REDSTONE, NETHER_GOLD, QUARTZ,
                    ZINC,
                    AQUAMARINE, CITRINE, PERIDOT, TOPAZ, NECOIUM, RUBY, SAPPHIRE,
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
                    SG_OPAL,
                    EC_DARK,
                    DO_COAL, DO_COPPER, DO_IRON, DO_GOLD, DO_LAPIS, DO_REDSTONE, DO_DIAMOND, DO_EMERALD, DO_NETHER_GOLD, DO_NETHER_QUARTZ, DO_ANCIENT_NETHER,
                    BRZ_TIN,
                    TSA_SILVER,
                    TLA_LEAD,
                    GAC_AMETHYST, GAC_QUARTZ, GAC_RUBY, GAC_SAPPHIRE, GAC_TOPAZ,
                    SMO_TIN, SMO_MYTHRIL, SMO_ADAMANTIUM, SMO_ONYX,
                    EDY_ALUMINUM, EDY_CHROMIUM, EDY_FLUORITE, EDY_LEAD, EDY_LITHIUM, EDY_MOLYBDENUM, EDY_MONAZITE, EDY_NITER, EDY_SALT, EDY_SILVER, EDY_SULFUR, EDY_SYLVITE, EDY_THORIUM, EDY_TIN, EDY_TITANIUM, EDY_URANIUM, EDY_VANADIUM,
                    OAD_AMETHYST, OAD_NETHER_AMETHYST, OAD_BLACK_OPAL, OAD_NETHER_BLACK_OPAL, OAD_END_AMETHYST, OAD_END_BLACK_OPAL);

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

    /** Whether this ore exists in this game: always for vanilla's, only with its mod for a modded one. */
    public boolean isLoaded() {
        return requiredModId == null || Services.PLATFORM.isModLoaded(requiredModId);
    }

    /** Every block that IS this ore before a stone swallows it: stone form, deepslate form, Nether form. */
    public List<Identifier> forms() {
        return Stream.of(stoneOre, deepslateOre, netherOre).filter(Objects::nonNull).toList();
    }

    /**
     * The form of this ore that the game's own rock of the given host's tier receives, which its variant
     * stands in for; <b>null</b> if that rock takes no such ore, which is what decides the pairing there.
     */
    public Identifier formIn(HostStone host) {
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
            // Cinnabar exists on this band in no game or mod: Vanilla Backport is 1.21.1 and 1.20.1.
            case CINNABAR -> null;
        };
    }

    /** Experience for this host, honouring a per-tier override. */
    public IntProvider xpFor(HostStone host) {
        return host.tier() == OreTier.DEEPSLATE && deepslateXp != null ? deepslateXp : xp;
    }
}
