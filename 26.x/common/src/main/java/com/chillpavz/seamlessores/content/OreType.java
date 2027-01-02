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
 * @param endOre           id of the ore's End form, or null. No host of the game's own takes it (the End
 *                         has only end stone); it pairs with the End stones other mods place, which
 *                         take it as "the first form the ore has"
 */
public record OreType(String name, String key, String overlay, String deepslateOverlay, String requiredModId,
                      Identifier stoneOre, Identifier deepslateOre, Identifier netherOre,
                      IntProvider xp, IntProvider deepslateXp, boolean redstoneLike,
                      Set<String> skipHosts, Strength strength, Identifier endOre) {

    /** Hardness and blast resistance in a stone or Nether host, then in a deepslate-tier one. */
    public record Strength(float hardness, float resistance, float deepHardness, float deepResistance) {}

    private static final IntProvider NONE = ConstantInt.of(0);

    /** An ore keyed by its overlay, at the vanilla ore strength. */
    private static OreType ore(String name, String overlay, String deepslateOverlay, String requiredModId,
                               Identifier stoneOre, Identifier deepslateOre, Identifier netherOre,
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
    // Dripstone emerald exists although dripstone caves never reach the mountains where emerald
    // generates: Create's strata lay dripstone blocks there, over the emerald they swallow.
    public static final OreType EMERALD = ore("emerald", "emerald", null, null,
            mc("emerald_ore"), mc("deepslate_emerald_ore"), null, UniformInt.of(3, 7), null, false,
            Set.of());
    public static final OreType REDSTONE = ore("redstone", "redstone", null, null,
            mc("redstone_ore"), mc("deepslate_redstone_ore"), null, ConstantInt.of(0), null, true, Set.of());

    // Nether. NETHER_GOLD is separate from GOLD despite the same block-name suffix: different
    // overlay textures (gold over stone vs over netherrack), and none of the game's own rock takes
    // both. A stone another mod places can (Create's scoria), so there they go by their keys.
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
    //
    // STRENGTH: Mythic Metals sets one per metal, and most of its deepslate ores are tougher again.
    // Baked at the vanilla convention instead, a variant would mine faster than the block it stands
    // in for, or break in explosions the original survives. The same holds for every withStrength
    // below, each read from that mod's own jar: Silent's Gems' Nether gem ores are 4.0 all round and
    // its chaos ore 5.0, 6.0 in deepslate; Powah's uraninite 3.0, 3.2 and 4.0 with resistance 8.0 in
    // stone while their deepslate forms follow the convention; Silent Gear's bort 4.0 with resistance
    // 10.0 in either rock; Create: New Age's thorium 3.5 all round; Dense Mekanism its own per ore.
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
            .withStrength(5.0F, 6.0F, 6.0F, 7.0F);
    public static final OreType CARMOT = mmBoth("carmot", NONE, null)
            .withStrength(5.5F, 6.5F, 6.5F, 12.0F);
    public static final OreType MORKITE = mmBoth("morkite", UniformInt.of(1, 3), UniformInt.of(1, 4))
            .withStrength(3.0F, 4.0F, 3.5F, 4.5F);
    public static final OreType MYTHRIL = mmBoth("mythril", NONE, null)
            .withStrength(5.0F, 6.0F, 5.5F, 6.5F);
    public static final OreType PROMETHEUM = mmBoth("prometheum", NONE, null)
            .withStrength(5.0F, 6.0F, 5.0F, 6.5F);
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
            .withStrength(5.0F, 6.0F);
    public static final OreType KYBER = mmStone("kyber")
            .withStrength(3.0F, 4.0F);
    public static final OreType MANGANESE = mmStone("manganese")
            .withStrength(3.0F, 4.0F);
    public static final OreType OSMIUM = mmStone("osmium")
            .withStrength(4.0F, 5.0F);
    public static final OreType PLATINUM = mmStone("platinum")
            .withStrength(3.5F, 4.5F);
    public static final OreType QUADRILLUM = mmStone("quadrillum")
            .withStrength(4.0F, 5.0F);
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
    public static final OreType ORICHALCUM = ore("orichalcum", "orichalcum", null, "mythicmetals",
            of("mythicmetals", "orichalcum_ore"), of("mythicmetals", "deepslate_orichalcum_ore"), null,
            NONE, null, false, Set.of("tuff"))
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
            mmNether("stormyx", "stormyx", "stormyx_ore", NONE, Set.of("blackstone"))
            .withStrength(5.5F, 6.5F);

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

    // --- Tech Reborn (Fabric only, 26.1 to 26.3) ---------------------------------------------------
    // XP read from TR's OreDistribution enum, which hands each ore block its range: ruby and sapphire
    // 2-6, every other overworld ore 0, uranium included. Prefixed where the plain name is taken, and
    // bauxite and uranium because Modern Industrialization has both on the branches that carry it.
    // Block ids are a one-way door, so these names match every other branch.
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
    public static final OreType TR_URANIUM = modded("techreborn_uranium", "techreborn", "techreborn", "uranium", NONE);

    /**
     * Occultism puts the tier word LAST ({@code silver_ore_deepslate}), so this cannot use
     * {@link #modded}. Its silver ore is a plain {@code Block}: no experience.
     */
    public static final OreType OCCULTISM_SILVER = ore("occultism_silver", "occultism_silver", null,
            "occultism", of("occultism", "silver_ore"), of("occultism", "silver_ore_deepslate"),
            null, NONE, null, false, Set.of());

    // --- Ice and Fire Community Edition (mod id iceandfire, LGPL-3.0). NeoForge 26.1.2 only, a beta ---
    // CE's only 26.x build is 2.2-beta.4 (owner, 17 Oct 2026: support it while it is a beta). The same
    // PREFIXED ids as the older bands (Silent's Gems has its own sapphire and silver). Sapphire has no
    // deepslate tier (its feature targets stone_ore_replaceables only). Read from IafBlocks 2.2-beta.4,
    // byte-identical to 2.1.4: silver 3.0/3.0 with 2 experience, sapphire 4.0/3.0 with 3 to 7. The
    // deepslate silver ore has specks of its own, so its own overlay.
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

    /** Mystical Agriculture: Cucumber's BaseOreBlock with 2-5 on both tiers (read at 26.1.2). */
    public static final OreType INFERIUM =
            modded("inferium", "mysticalagriculture", "mysticalagriculture", "inferium", NONE);
    public static final OreType PROSPERITY =
            modded("prosperity", "mysticalagriculture", "mysticalagriculture", "prosperity", NONE);

    /**
     * Silent's Gems' opal: a {@code GemOreBlock} like every other gem, so {@link #GEM_XP}. It is
     * TRANSLUCENT, painted at partial opacity over each rock, so every host carries its own
     * precomposited overlay (the generator's {@code host_overlays}). Its nether feature places
     * nothing (size 0, count 0), so there are no basalt or blackstone variants.
     */
    public static final OreType SG_OPAL = silentGem("opal", GEM_XP);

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
            NONE, null, false, Set.of())
            .withStrength(30.0F, 500.0F);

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
    public static final OreType TR_PERIDOT = endForm("techreborn_peridot", "techreborn_peridot", "techreborn", "peridot_ore", UniformInt.of(2, 6));
    public static final OreType TR_SHELDONITE = endForm("sheldonite", "sheldonite", "techreborn", "sheldonite_ore", NONE);
    public static final OreType TR_SODALITE = endForm("sodalite", "sodalite", "techreborn", "sodalite_ore", NONE);
    public static final OreType TR_TUNGSTEN = endForm("techreborn_tungsten", "techreborn_tungsten", "techreborn", "tungsten_ore", NONE);
    public static final OreType MU_JADE = endForm("jade", "jade", "mythicupgrades", "jade_ore", UniformInt.of(6, 14))
            .withStrength(3.0F, 9.0F);
    public static final OreType MM_END_STARRITE = endForm("end_starrite", "starrite", "mythicmetals", "end_stone_starrite_ore", UniformInt.of(3, 6))
            .withStrength(5.0F, 6.0F);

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
            .withStrength(3.0F, 3.0F, 4.5F, 3.0F);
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

    // --- Bronze (mod id bronze, GPL-3.0): tin. Fabric at 1.20.1; Fabric and NeoForge at 1.21.1, 1.21.11 and 26.1 ---
    public static final OreType BRZ_TIN = ore(
            "bronze_tin", "bronze_tin", "bronze_tin_deepslate", "bronze",
            of("bronze", "tin_ore_block"), of("bronze", "deepslate_tin_ore_block"), null,
            NONE, null, false, Set.of())
            .withStrength(2.5F, 0.0F, 4.5F, 3.0F);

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
            .withStrength(3.0F, 3.0F, 4.5F, 4.5F);
    public static final OreType GAC_QUARTZ = ore(
            "gemsandcrystals_quartz", "gemsandcrystals_quartz", null, "gemsandcrystals",
            of("gemsandcrystals", "quartz_ore"), of("gemsandcrystals", "deepslate_quartz_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(3.0F, 3.0F, 4.5F, 4.5F);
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

    // --- Stellaris (mod id stellaris, MIT from its 26.1.2 line; its 1.21.1 line is CC BY-NC-SA with other ores): overworld titanium, a copy of iron ore, drawn apart in deepslate. Its moon ores lie in moon stone: no variants. Fabric and NeoForge at 26.1; its 26.1.2 jar stands in for 26.2 and 26.3 ---
    public static final OreType STL_TITANIUM = ore(
            "stellaris_titanium", "stellaris_titanium", null, "stellaris",
            of("stellaris", "titanium_ore"), of("stellaris", "deepslate_titanium_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(1.5F, 6.0F, 4.5F, 3.0F);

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

    // --- Butchery (mod id butchery, All Rights Reserved, used with permission, 20 Nov 2026): sulfur, from a feature of its own on the ore configuration. Forge at 1.20.1, NeoForge at 1.21.1 and 26.1 ---
    public static final OreType BTC_SULFUR = ore(
            "butchery_sulfur", "butchery_sulfur", null, "butchery",
            of("butchery", "sulfur_ore"), of("butchery", "deepslate_sulfur_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(1.0F, 3.0F, 1.0F, 4.5F);

    // --- DarkBlades (mod id darkblades, All Rights Reserved, used with permission, 18 Nov 2026): one dark ore block for stone and deepslate, strength 10. Fabric and Forge at 1.20.1, Fabric and NeoForge at 1.21.1, NeoForge on 26.x ---
    public static final OreType DKB_DARK = ore(
            "darkblades_dark", "darkblades_dark", null, "darkblades",
            of("darkblades", "dark_ore"), of("darkblades", "dark_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(10.0F, 50.0F, 10.0F, 50.0F);

    // --- Treasure2 (mod id treasure2, OSL-3.0): strength not read. NeoForge 26.1.2 only; its 26.1.2 jar stands in for 26.2 and 26.3 ---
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

    // --- Werewolves (mod id werewolves, LGPL-3.0): silver, strength 3.0/5.0, 4.5/3.0 in deepslate, no XP. Forge at 1.20.1, NeoForge at 1.21.1 ---
    public static final OreType WW_SILVER = ore(
            "werewolves_silver", "werewolves_silver", "werewolves_silver_deepslate", "werewolves",
            of("werewolves", "silver_ore"), of("werewolves", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of())
            .withStrength(3.0F, 5.0F, 4.5F, 3.0F);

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

    // --- Allomancy (mod id allomancy, GPL-3.0): seven metals ---
    public static final OreType ALL_ALUMINUM = ore(
            "allomancy_aluminum", "allomancy_aluminum", null, "allomancy",
            of("allomancy", "aluminum_ore"), of("allomancy", "deepslate_aluminum_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType ALL_CADMIUM = ore(
            "allomancy_cadmium", "allomancy_cadmium", null, "allomancy",
            of("allomancy", "cadmium_ore"), of("allomancy", "deepslate_cadmium_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType ALL_CHROMIUM = ore(
            "allomancy_chromium", "allomancy_chromium", null, "allomancy",
            of("allomancy", "chromium_ore"), of("allomancy", "deepslate_chromium_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType ALL_LEAD = ore(
            "allomancy_lead", "allomancy_lead", null, "allomancy",
            of("allomancy", "lead_ore"), of("allomancy", "deepslate_lead_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType ALL_SILVER = ore(
            "allomancy_silver", "allomancy_silver", null, "allomancy",
            of("allomancy", "silver_ore"), of("allomancy", "deepslate_silver_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType ALL_TIN = ore(
            "allomancy_tin", "allomancy_tin", null, "allomancy",
            of("allomancy", "tin_ore"), of("allomancy", "deepslate_tin_ore"), null,
            NONE, null, false, Set.of());
    public static final OreType ALL_ZINC = ore(
            "allomancy_zinc", "allomancy_zinc", null, "allomancy",
            of("allomancy", "zinc_ore"), of("allomancy", "deepslate_zinc_ore"), null,
            NONE, null, false, Set.of());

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

    // --- Samurai Dynasty (mod id samurai_dynasty, LGPL-3.0, its author's yes, 19 Nov 2026): jade, a copy of diamond ore with 3 to 7 XP, on every line; aquamarine, onyx, ruby and silver on its 1.20.1 line only. Forge at 1.20.1, NeoForge at 1.21.1 and 26.3 ---
    public static final OreType SMD_JADE = ore(
            "samurai_dynasty_jade", "samurai_dynasty_jade", null, "samurai_dynasty",
            of("samurai_dynasty", "jade_ore"), of("samurai_dynasty", "deepslate_jade_ore"), null,
            UniformInt.of(3, 7), null, false, Set.of())
            .withStrength(4.0F, 4.0F, 4.0F, 4.0F);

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
                    TR_BAUXITE, TR_GALENA, TR_IRIDIUM, TR_LEAD, TR_RUBY, TR_SAPPHIRE, TR_SILVER, TR_TIN,
                    TR_URANIUM, OCCULTISM_SILVER, IAF_SAPPHIRE, IAF_SILVER,
                    TR_CINNABAR, TR_PYRITE, TR_SPHALERITE,
                    INFERIUM, PROSPERITY, SG_OPAL,
                    TH_SAL_AMMONIAC,
                    EC_DARK,
                    BN_CINCINNASITE, BN_NETHER_LAPIS, BN_NETHER_REDSTONE, BN_NETHER_RUBY,
                    DO_COAL, DO_COPPER, DO_IRON, DO_GOLD, DO_LAPIS, DO_REDSTONE, DO_DIAMOND, DO_EMERALD, DO_NETHER_GOLD, DO_NETHER_QUARTZ, DO_ANCIENT_NETHER,
                    TR_PERIDOT, TR_SHELDONITE, TR_SODALITE, TR_TUNGSTEN, MU_JADE, MM_END_STARRITE,
                    RC_LEAD, RC_NICKEL, RC_SILVER, RC_SULFUR, RC_TIN, RC_ZINC,
                    BRZ_TIN,
                    OT_NICKEL, OT_PLATINUM, OT_END_PLATINUM,
                    TSA_SILVER,
                    TLA_LEAD,
                    GAC_AMETHYST, GAC_QUARTZ, GAC_RUBY, GAC_SAPPHIRE, GAC_TOPAZ,
                    STL_TITANIUM,
                    SMO_TIN, SMO_MYTHRIL, SMO_ADAMANTIUM, SMO_ONYX,
                    BTC_SULFUR,
                    DKB_DARK,
                    T2_ONYX, T2_RUBY, T2_SAPPHIRE, T2_TOPAZ,
                    JEG_BRIMSTONE, JEG_SCRAP,
                    EDY_ALUMINUM, EDY_CHROMIUM, EDY_FLUORITE, EDY_LEAD, EDY_LITHIUM, EDY_MOLYBDENUM, EDY_MONAZITE, EDY_NITER, EDY_SALT, EDY_SILVER, EDY_SULFUR, EDY_SYLVITE, EDY_THORIUM, EDY_TIN, EDY_TITANIUM, EDY_URANIUM, EDY_VANADIUM,
                    MEK_FLUORITE, MEK_LEAD, MEK_OSMIUM, MEK_TIN, MEK_URANIUM,
                    RFT_SHARD, RFT_NETHER_SHARD,
                    WW_SILVER,
                    HBM_URANIUM, HBM_THORIUM, HBM_TITANIUM, HBM_SULFUR, HBM_ALUMINIUM, HBM_FLUORITE, HBM_NITER, HBM_TUNGSTEN, HBM_LEAD, HBM_BERYLLIUM, HBM_RARE_EARTH, HBM_LIGNITE, HBM_ASBESTOS, HBM_CINNABAR, HBM_COBALT, HBM_IRON_CLUSTER, HBM_TITANIUM_CLUSTER, HBM_ALUMINIUM_CLUSTER, HBM_COPPER_CLUSTER, HBM_N_URANIUM, HBM_N_TUNGSTEN, HBM_N_SULFUR, HBM_N_PHOSPHORUS, HBM_N_COAL, HBM_N_COBALT, HBM_N_PLUTONIUM,
                    ALL_ALUMINUM, ALL_CADMIUM, ALL_CHROMIUM, ALL_LEAD, ALL_SILVER, ALL_TIN, ALL_ZINC,
                    GRC_SALT, GRC_N_SALT, GRC_E_SALT,
                    PMG_ROCK_SALT, PMG_QUARTZ,
                    DRS_RESONATING, DRS_N_RESONATING,
                    NCN_URANIUM, NCN_THORIUM, NCN_BORON, NCN_SILVER, NCN_COBALT, NCN_MAGNESIUM, NCN_LEAD, NCN_TIN, NCN_ZINC, NCN_LITHIUM, NCN_PLATINUM,
                    COV_AZURITE, COV_CELESTITE, COV_CITRINE, COV_HELIODOR, COV_MALACHITE, COV_ONYX, COV_PERIDOTITE, COV_RHODOCHROSITE, COV_SAPPHIRE,
                    SMD_JADE);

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
     * Just Enough Guns and Just Enough Guns New share the id "jeg", and only the first has ores: this file is the first's.
     */
    private static final String JEG_ORE = "data/jeg/loot_table/blocks/brimstone_ore.json";

    /** Whether this ore exists in this game: always for vanilla's, only with its mod for a modded one. */
    public boolean isLoaded() {
        return requiredModId == null || Services.PLATFORM.isModLoaded(requiredModId)
                && (!"jeg".equals(requiredModId) || Services.PLATFORM.modHasFile("jeg", JEG_ORE));
    }

    /** Every block that IS this ore before a stone swallows it: stone form, deepslate form, Nether form. */
    public List<Identifier> forms() {
        return Stream.of(stoneOre, deepslateOre, netherOre, endOre).filter(Objects::nonNull).toList();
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
            // Only the ores that belong in cinnabar; each stands in for its stone ore, or for its
            // Nether ore where the mod has no other (Tech Reborn's pyrite and sphalerite).
            case CINNABAR -> cinnabarFamily().contains(this) ? (stoneOre != null ? stoneOre : netherOre) : null;
        };
    }

    /**
     * What gets a cinnabar variant: the ores that really form beside cinnabar in hot spring
     * deposits, gold and silver, iron (as pyrite), the zinc and lead sulfides, and redstone, whose
     * red the game already pairs with cinnabar. Matched by TYPE, not by name: Nether gold is also
     * named "gold". Built lazily because it names constants declared above it.
     */
    private static Set<OreType> cinnabarFamily;

    private static final Object CINNABAR_LOCK = new Object();

    private static Set<OreType> cinnabarFamily() {
        synchronized (CINNABAR_LOCK) {
            if (cinnabarFamily == null) {
                cinnabarFamily = Set.of(GOLD, IRON, REDSTONE, ZINC, TR_GALENA, TR_LEAD, TR_SILVER,
                        OCCULTISM_SILVER, SG_SILVER, TR_PYRITE, TR_SPHALERITE);
            }
            return cinnabarFamily;
        }
    }

    /** Block light the counterpart ore gives in this host: 0 but for Mythic Metals' deepslate unobtainium. */
    public int lightFor(HostStone host) {
        return switch (key) {
            case "unobtainium" -> host.tier() == OreTier.DEEPSLATE ? 1 : 0;
            case "dimensional_shard", "nether_dimensional_shard" -> 7;     // RFTools Base's own ore blocks
            case "hbm_nether_coal" -> 10;
            case "darkblades_dark" -> 15;
            case "crystals_overhauled_azurite",
                 "crystals_overhauled_celestite",
                 "crystals_overhauled_citrine",
                 "crystals_overhauled_heliodor",
                 "crystals_overhauled_malachite",
                 "crystals_overhauled_onyx",
                 "crystals_overhauled_peridotite",
                 "crystals_overhauled_rhodochrosite",
                 "crystals_overhauled_sapphire" -> 2;
            default -> 0;
        };
    }

    /** Experience for this host, honouring a per-tier override. */
    public IntProvider xpFor(HostStone host) {
        return host.tier() == OreTier.DEEPSLATE && deepslateXp != null ? deepslateXp : xp;
    }
}
