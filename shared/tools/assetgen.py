"""The generator machinery every band shares: what does not depend on a Minecraft version.

Each band's tools/generate_assets.py keeps its own data (the jars it reads, the ore table, the
profiles) and imports this for the rest:

    sys.path.insert(0, <repo>/shared/tools)
    import assetgen
    from assetgen import write_json, block_model, ...

Nothing here may name a band, a Minecraft version or a jar. What changes between bands is a
parameter (the model's render_type, which the game derives itself from 26.1 on).
"""

import concurrent.futures
import functools
import json
import os
import re
import sys
import time
import zipfile

MOD_ID = "seamlessores"

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

# Every third-party jar lives in the umbrella folder's jar library, never in a project.
JARS = os.path.join(os.path.dirname(os.path.dirname(REPO)), "Assets", "Jars")


_LIBRARY = None


def library():
    """File name -> path for every jar in the library, whatever category folder it is filed in. A
    folder named `env` holds per-environment copies under fixed names, and a folder whose name starts
    with a dot is an index of links to the same files; neither is walked."""
    global _LIBRARY
    if _LIBRARY is None:
        found, twice = {}, set()
        for folder, dirs, files in os.walk(JARS):
            dirs[:] = [d for d in dirs if d != "env" and not d.startswith(".")]
            for name in files:
                if name in found and name.endswith((".jar", ".zip")):
                    twice.add(name)
                found[name] = os.path.join(folder, name)
        if twice:
            sys.exit(f"the jar library holds these names twice: {sorted(twice)}")
        _LIBRARY = found
    return _LIBRARY


_PICKER = None


def pick(mod, mc, loaders, env=None):
    """The library jar for mod id `mod` on Minecraft `mc` (exact, else newest older, else oldest newer), one of
    `loaders` ("fabric" or "neoforge,forge", in order). Scripts pick by mod, version and loader, never by file
    name: the library keeps only current builds. `env` names an environment variable that overrides it."""
    global _PICKER
    override = os.environ.get(env) if env else None
    if override:
        return override
    import jarpick
    _PICKER = _PICKER or jarpick.Library(JARS)
    path = _PICKER.pick(mod, mc, tuple(loaders.split(",")))
    if not path:
        raise SystemExit(f"no {mod} jar for Minecraft {mc} ({loaders}) in the jar library at {JARS}")
    return path


class _OpenJar(zipfile.ZipFile):
    """A jar that stays open: a generator asks the same few jars for thousands of tables, and reading a big jar's
    index is most of that work."""

    def __exit__(self, *exc):
        return None


@functools.cache
def open_jar(path):
    """`with open_jar(path) as jar:`, the same open jar every time. Read only."""
    return _OpenJar(path)


def jar(file_name, env=None):
    """A jar from the library, found by its file name in any of its folders, or the path in the
    environment variable `env` when that is set. A name the library does not hold is returned as a
    path in its root, so the miss is reported under that name."""
    override = os.environ.get(env) if env else None
    if override:
        return override
    name = os.path.basename(file_name.replace("\\", "/"))
    return library().get(name) or os.path.join(JARS, file_name)


def era_file(module_dir, band, rel):
    """The one copy of a source file a band compiles: src/main/<rel>, or src/<era>/<rel> for an era folder
    whose name, split on '+', holds the band (as multiloader-common.gradle picks them). None if absent."""
    src = os.path.join(module_dir, "src")
    folders = ["main"] + sorted(f for f in os.listdir(src) if f != "main" and band in f.split("+"))
    found = [os.path.join(src, f, rel) for f in folders if os.path.exists(os.path.join(src, f, rel))]
    if len(found) > 1:
        sys.exit(f"{rel} exists twice for {band}: {found}")
    return found[0] if found else None


# --- Writing ---------------------------------------------------------------------------------------

# When set, write_json records into this dict instead of writing: a band that runs its data step once
# per Minecraft version captures each run, then decides what goes in the base and what into that
# version's overlay. Set it as assetgen.CAPTURE.
CAPTURE = None


def write_json(path, data):
    if CAPTURE is not None:
        CAPTURE[os.path.normpath(path)] = data
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    write_text(path, json.dumps(data, indent=2) + "\n")


# Files of an earlier run that this one has not written yet. A generator that owns a folder calls clear() on it
# before writing and drop_old() after: what was not written again is gone, and what was is never deleted and made
# anew. Deleting first took most of a run, and now and then failed on a file Windows still held.
_OLD = {}
# What those files held when clear() saw them. Opening them one after another, to see which ones change, took minutes on
# a cold disk; read side by side it takes seconds.
_HELD = {}


def _read(path):
    try:
        with open(path, "rb") as handle:
            return handle.read()
    except OSError:
        return None     # write_text looks for itself


def _name(path):
    return os.path.normcase(os.path.abspath(path))


def clear(tree):
    """Every file under `tree` goes at drop_old(), unless this run writes it."""
    found = {}
    for folder, _dirs, files in os.walk(tree):
        for name in files:
            path = os.path.join(folder, name)
            found[_name(path)] = path
    _OLD.update(found)
    texts = [name for name in found if name.endswith((".json", ".mcmeta"))]
    with concurrent.futures.ThreadPoolExecutor(16) as pool:
        _HELD.update(zip(texts, pool.map(_read, (found[name] for name in texts))))


def clear_tags(resources):
    """The block and item tags under one resources folder go the same way. They were only ever added to: a run with the
    unfinished ores in it (SO_STAND_INS) left their variants in tags the next run did not write (1 Jan 2027)."""
    data = os.path.join(resources, "data")
    for namespace in os.listdir(data) if os.path.isdir(data) else ():
        for kind in ("block", "blocks", "item", "items"):
            clear(os.path.join(data, namespace, "tags", kind))


def drop_old(under=None):
    """Deletes what clear() named and this run did not write (only below `under`, if given), and the folders that
    leaves empty."""
    root = _name(under) + os.sep if under else ""
    for name in [n for n in _OLD if n.startswith(root)]:
        path = _OLD.pop(name)
        for wait in (0.05, 0.2, 1, 3, None):
            try:
                os.remove(path)
                break
            except FileNotFoundError:
                break
            except PermissionError:     # a virus scanner or the indexer is reading it
                if wait is None:
                    raise
                time.sleep(wait)
        folder = os.path.dirname(path)
        while os.path.isdir(folder) and not os.listdir(folder):
            os.rmdir(folder)
            folder = os.path.dirname(folder)


def write_text(path, text):
    """LF on every platform: the jar carries these bytes, and the repository stores LF. A file that already
    holds them is left alone, so generators of several bands may run side by side: what they share
    (OreGeology.java) is only ever read."""
    data = text.encode("utf-8")
    name = _name(path)
    _OLD.pop(name, None)
    # Taken out, so a second write of the same file reads the disk again.
    held = _HELD.pop(name, None)
    if (_read(path) if held is None else held) == data:
        return
    with open(path, "wb") as handle:
        handle.write(data)


# House style: this project does not use U+2014 EM DASH or U+2013 EN DASH in player-facing text.
# Ordinary hyphens are fine.
DASHES = ("—", "–")


def assert_no_dashes(strings, what):
    """Fails the run if any generated string carries an em or en dash.

    Everything the generators write is read by a player: the config screen's labels and tooltips,
    every block name, and the README. Checking by eye does not scale to a few hundred lang entries
    and would have to be redone on every band, so it is asserted instead. Ordinary hyphens are
    fine and untouched; the rule is only about the two long dashes.
    """
    bad = [(key, text) for key, text in strings if any(d in text for d in DASHES)]
    if bad:
        report = "\n".join("    {}\n      {}".format(k, t) for k, t in bad)
        raise SystemExit(
            "  !! {} {} contain an em or en dash, which must not reach players:\n{}\n"
            "     Replace them with a comma, a colon, a full stop, brackets or a plain hyphen."
            .format(len(bad), what, report))


# --- Names -----------------------------------------------------------------------------------------

# Display-name overrides where the id fragment is not the vanilla display word. Vanilla calls the
# block "Lapis Lazuli Ore" (id lapis_ore) - "Granite Lapis Ore" would be the exact naming
# inconsistency users reported on the incumbent. Quartz stays "Quartz" (no "Nether" prefix: that
# prefix distinguishes an overworld quartz that does not exist, and ours is already host-prefixed).
DISPLAY_NAMES = {"lapis": "Lapis Lazuli"}
# A block's name never carries a mod's name (owner, 8 Oct 2026): "Granite Aquamarine Ore" whichever
# mod the aquamarine is from. These prefixes only keep ids apart; tooltips name the mod.
# "end_" first: an End form is keyed end_<its stone key> (end_silents_ruby reads "Ruby").
MOD_PREFIXES = ("end_", "beo_", "bno_", "silents_", "techreborn_", "energized_", "occultism_", "mi_", "ie_", "mek_", "oreganized_", "iceandfire_",
                "biggerreactors_", "createpropulsion_", "tankdefenses_", "embers_", "epicpaladins_",
                "expandeddelight_", "scguns_", "sullysmod_", "superbwarfare_",
                "werewolves_", "treasure2_", "tconstruct_", "sulfurpotassiummod_", "rubinated_nether_", "railcraft_",
                "projectred_exploration_", "jeg_", "cgs_", "bronze_", "oritech_", "miningmaster_",
                "elementalcraft_", "betternether_", "electrodynamics_", "iter_rpg_", "thesilverage_", "theleadage_",
                "gemsandcrystals_", "stellaris_", "clutter_", "simpleores_", "the_deep_void_",
                "buddycards_", "butchery_", "createloveandwar_", "createnuclear_", "darkblades_", "divinerpg_",
                "enlightend_", "fossil_", "samurai_dynasty_", "survival_instinct_", "terramity_", "boh_", "valoria_",
                "armageddon_", "overworld_netherite_ore_", "overworldnetheriteoremodfabric_",
                # the January 2027 batch
                "hbm_", "irons_spellbooks_", "deepresonance_", "soulsweapons_", "feywild_", "allomancy_", "forestry_",
                "evolvedmekanism_", "pixelmon_", "mna_", "sgjourney_", "dungeons_and_combat_", "witcher_rpg_", "psg_",
                "crystals_overhauled_", "aoa3_", "nuclearcraft_", "bluepower_", "spectrum_", "salt_", "geolosys_", "growthcraft_",
                "roundabout_", "primalmagick_", "legendary_monsters_")
# A prefix that becomes words of the name instead of vanishing, first match only: Dense Ores names its ores
# "Dense Copper Ore", but its netherite one "Ancient Nether Ore" (its own lang file).
MOD_RENAMES = (("denseores_ancient_", "ancient_"), ("denseores_", "dense_"))
# A stone whose display name is not its id path, title-cased.
# By block path, or by host name where one block hosts twice (deep blackstone, besides the Nether one).
STONE_NAMES = {"dripstone_block": "Dripstone", "minecraft_blackstone": "Deep Blackstone",
               "marble_raw": "Marble",
               "spirit_stone_base": "Spirit Stone",
               "stone_resource_limestone": "Limestone"}


def write_art_notice(path, ore_defs, mods):
    """THIRD_PARTY_ART.txt, shipped in the jar: every overlay derived from another mod's ore art, under
    that mod's licence. Copyleft and share-alike art (LGPL, GPL, AGPL, CC BY-SA) keeps its own licence
    inside this jar, file by file, so the notice names each file (owner, 22 Oct 2026)."""
    # Only what this band ships: the overlays its block models name (the build copies no others).
    used = set()
    for root, _dirs, files in os.walk(os.path.join(os.path.dirname(path), "assets", MOD_ID, "models", "block")):
        for name in files:
            if name.endswith(".json"):
                used |= set(re.findall(rf'"{MOD_ID}:block/([a-z0-9_/]+)_overlay"', open(os.path.join(root, name), encoding="utf-8").read()))
    by_mod = {}
    # An overlay a game ore also uses is the game's (Born in Chaos' infected diamond wears diamond's).
    vanilla = {k for ore in ore_defs if not ore.get("mod") for k in (ore["overlay"], ore.get("deepslate_overlay")) if k}
    for ore in ore_defs:
        mod = ore.get("mod")
        if not mod or mod not in mods:
            continue
        # A per-host overlay (host_overlays: opal, Cobblemon's stones) is composited from the mod's own art
        # too. A value is a key, a (side, end) pair, or a dict of those by model suffix.
        per_host, todo = [], list((ore.get("host_overlays") or {}).values())
        while todo:
            value = todo.pop()
            if isinstance(value, dict):
                todo += value.values()
            elif isinstance(value, (tuple, list)):
                todo += value
            else:
                per_host.append(value)
        for key in (ore["overlay"], ore.get("deepslate_overlay"), ore.get("end_overlay"),
                    ore.get("deepslate_end_overlay"), *ore.get("alt_overlays", ()), *per_host):
            if key and key not in vanilla and key in used:
                by_mod.setdefault(mod, set()).add(f"assets/{MOD_ID}/textures/block/{key}_overlay.png")
    lines = ["Seamless Ores: third-party art", "",
             "Seamless Ores is All Rights Reserved (see LICENSE). The ore overlay",
             "textures listed below are derived from other mods' own ore textures. Each stays under the",
             "licence of the mod it comes from, shown with it; that notice does not apply to them.",
             "The overlays of the game's own ores are derived from Minecraft's textures and remain Mojang's.",
             ""]
    for mod in sorted(by_mod, key=lambda m: mods[m]["display"].lower()):
        info = mods[mod]
        author = f" by {info['author']}" if info.get("author") and info["author"] != "-" else ""
        # An author who gave permission was promised a credit with a link; no link, no build.
        if "permission" in info["licence"].lower() and not info.get("link"):
            raise SystemExit(f"{info['display']}: used with permission but has no link in MODS")
        lines.append(f"{info['display']}{author}, {info['licence']}:" + (f" {info['link']}" if info.get("link") else ""))
        lines += [f"  {link}" for link in info.get("notice_links", ())]   # a licence that asks for its page
        lines += [f"  {f}" for f in sorted(by_mod[mod])]
        lines.append("")
    assert_no_dashes([("THIRD_PARTY_ART.txt", line) for line in lines], "lines of THIRD_PARTY_ART.txt")
    write_text(path, "\n".join(lines))
    return len(by_mod)


def title(name):
    for old, new in MOD_RENAMES:
        if name.startswith(old):
            name = new + name[len(old):]
            break
    for prefix in MOD_PREFIXES:
        if name.startswith(prefix):
            name = name[len(prefix):]
    return " ".join(DISPLAY_NAMES.get(part, part.capitalize()) for part in name.split("_"))


def stone_name(path):
    return STONE_NAMES.get(path) or title(path)


# --- Models ----------------------------------------------------------------------------------------

FACES = ["down", "up", "north", "south", "west", "east"]


def faces(ref, end_ref=None, mirrored=False, bottom_ref=None):
    """Full-cube faces: ref on the four sides, end_ref (default the same) on up and down, bottom_ref (default
    end_ref) on down alone."""
    def texture(side):
        if side == "down" and bottom_ref:
            return bottom_ref
        return end_ref if end_ref and side in ("up", "down") else ref
    return {side: {"uv": [16, 0, 0, 16] if mirrored else [0, 0, 16, 16], "texture": texture(side), "cullface": side}
            for side in FACES}


def block_model(side, end, overlay, overlay_end, mirrored=False, render_type=None, moss=None, bottom=None):
    """Two coincident full cubes, following vanilla's own grass_block pattern: the stone, then the ore.

    The base is opaque so it lands on the solid layer; the overlay has alpha and must land on cutout,
    or its transparent pixels are drawn opaque. FROM 26.1 there is no render_type field: the chunk
    layer is DERIVED from the texture's own alpha (SpriteContents.computeTransparency feeding
    ChunkSectionLayer.byTransparency). At 1.21.11 and below the layer is declared, and a band passes
    render_type. Only the stone layer is mirrored in a mirrored model: it has to match the host tile
    beside it exactly, while the ore art reads the same either way.

    moss: a third cube on top of the ore, mirrored with the stone (Regions Unexplored's mossy stone: the
    game's stone, the ore, then the moss, so the moss hides part of the ore, owner, 21 Oct 2026).
    bottom: the stone's down face where it differs from its top (a sandstone's cube_bottom_top).
    """
    textures = {"particle": side, "side": side, "end": end, "overlay": f"{MOD_ID}:block/{overlay}_overlay"}
    if overlay_end != overlay:
        textures["overlay_end"] = f"{MOD_ID}:block/{overlay_end}_overlay"
    model = {"parent": "minecraft:block/block"}
    if render_type:
        model["render_type"] = render_type
    model["textures"] = textures
    if bottom:
        textures["bottom"] = bottom
    model["elements"] = [
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces("#side", "#end", mirrored, "#bottom" if bottom else None)},
        {"from": [0, 0, 0], "to": [16, 16, 16],
         "faces": faces("#overlay", "#overlay_end" if "overlay_end" in textures else None)},
    ]
    if moss:
        textures["moss"] = moss
        model["elements"].append({"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces("#moss", None, mirrored)})
    return model


LOOKS = ("single", "column", "bottom_top", "turned", "turned4", "weighted", "mirrored", "mirrored_turned", "textures4", "moss_mirrored",
         "moss_mirrored_turned", "moss_single")


def look_models(name, look, side, end, overlay, overlay_end, render_type=None, overlays=None, moss=None, bottom=None,
                alts=()):
    """look_models_one, then once more per alternative overlay (alts): an ore the source mod draws two ways at
    random (Valoria's amber), so ours picks among them too. Each model gets an "_alt<i>" twin wearing that
    overlay on every face, and every blockstate entry a twin pointing at it."""
    state, models = look_models_one(name, look, side, end, overlay, overlay_end, render_type, overlays, moss, bottom)
    if not alts:
        return state, models
    for i, alt in enumerate(alts, 1):
        for model_name, model in list(models.items()):
            if model_name.endswith(tuple(f"_alt{j}" for j in range(1, i))):
                continue
            twin = json.loads(json.dumps(model))
            for k in ("overlay", "overlay_end"):
                if k in twin["textures"]:
                    twin["textures"][k] = f"{MOD_ID}:block/{alt}_overlay"
            models[f"{model_name}_alt{i}"] = twin
    entries = state["variants"][""]
    entries = entries if isinstance(entries, list) else [entries]
    state = {"variants": {"": entries + [dict(e, model=e["model"] + f"_alt{i}") for i in range(1, len(alts) + 1)
                                         for e in entries]}}
    return state, models


def look_models_one(name, look, side, end, overlay, overlay_end, render_type=None, overlays=None, moss=None, bottom=None):
    """(blockstate, {model file name: model}) for one variant in a host of the given look.

    single / column: one model (a column's end faces are just another texture).
    bottom_top: one model, its top and bottom faces two textures (a sandstone; bottom names the down face).
    turned4: one model, the host turning itself a quarter at random (BetterEnd's sulphuric rock, Unusual End's
    gloopslate); ours turns the same way.
    weighted: the host picks one of several textures by weight (BetterEnd's umbralith); side is the list of
    (texture, weight), and the item points at the first.
    turned: the host picks itself as is or turned 180 (Meadow's limestone on 1.20.1); one model, turned
    in the blockstate, which turns the ore with it.
    mirrored_turned: the host picks among itself mirrored and turned (Wilder Wild's gabbro), so ours
    does the same, or a vein shows as the one tile that never turns.
    mirrored: itself or mirrored, never turned (Regions Unexplored's argillite and mossy stone at 1.21.1).
    moss_mirrored / moss_mirrored_turned: the same, with the moss cube on top (moss, see block_model).
    moss_single: one model with the moss cube on top (Regions Unexplored's mossy stone at 1.20.1).
    textures4: the host picks one of four natural textures per block (Create's strata); ours picks the
    same way. The item points at the plain model, which is the first texture.
    overlays: {model suffix: (overlay, overlay_end)} where each model needs its own (a translucent ore,
    precomposited over the rock that model shows); otherwise every model takes overlay and overlay_end.
    Redstone needs no lit variant: vanilla's own redstone_ore blockstate is a single model too, the lit
    state only changes light emission.
    """
    base = f"{MOD_ID}:block/{name}"

    def model(s, e, mirrored=False, suffix=""):
        o, oe = overlays[suffix] if overlays else (overlay, overlay_end)
        return block_model(s, e, o, oe, mirrored=mirrored, render_type=render_type, moss=moss, bottom=bottom)

    if look in ("single", "column", "bottom_top", "moss_single"):
        return {"variants": {"": {"model": base}}}, {name: model(side, end)}
    if look == "turned":
        return {"variants": {"": [{"model": base}, {"model": base, "y": 180}]}}, {name: model(side, end)}
    if look == "turned4":
        return ({"variants": {"": [{"model": base}] + [{"model": base, "y": y} for y in (90, 180, 270)]}},
                {name: model(side, end)})
    if look == "weighted":
        state = {"variants": {"": [{"model": f"{base}_{i}", "weight": w} for i, (_t, w) in enumerate(side)]}}
        models = {f"{name}_{i}": model(t, t, suffix=f"_{i}") for i, (t, _w) in enumerate(side)}
        models[name] = model(side[0][0], side[0][0])
        return state, models
    if look in ("mirrored", "moss_mirrored"):
        state = {"variants": {"": [{"model": base}, {"model": base + "_mirrored"}]}}
        return state, {name: model(side, end),
                       f"{name}_mirrored": model(side, end, mirrored=True, suffix="_mirrored")}
    if look in ("mirrored_turned", "moss_mirrored_turned"):
        state = {"variants": {"": [{"model": base}, {"model": base + "_mirrored"},
                                   {"model": base, "y": 180}, {"model": base + "_mirrored", "y": 180}]}}
        return state, {name: model(side, end),
                       f"{name}_mirrored": model(side, end, mirrored=True, suffix="_mirrored")}
    if look == "textures4":
        state = {"variants": {"": [{"model": f"{base}_{i}"} for i in range(4)]}}
        models = {f"{name}_{i}": model(f"{side}{i}", f"{end}{i}", suffix=f"_{i}") for i in range(4)}
        models[name] = model(f"{side}0", f"{end}0")
        return state, models
    sys.exit(f"{name}: unknown look {look}")


# --- Texture pool ----------------------------------------------------------------------------------

# Every overlay lives once, here. A band ships the ones its models name (shared/gradle/texture-pool.gradle
# copies them at build time) and keeps its own copy only where its art differs, under the same name.
POOL = os.path.join(REPO, "shared", "textures", "block")


def texture_path(band_textures, file_name):
    """Where a band's texture file is: its own copy (an override) if it has one, else the pool's, else, in a
    stand-in build only, the stand-in's. None if none has it."""
    import approved
    for folder in (band_textures, POOL, *((approved.STAND_INS,) if approved.stand_ins() else ())):
        path = os.path.join(folder, file_name)
        if os.path.exists(path):
            return path
    return None


def write_texture_json(band_textures, file_name, data):
    """Writes a texture's JSON side file (an animation .mcmeta) where the build will find it.

    Into the pool when the pool has none or the same bytes, and any band copy is removed (the build
    refuses a band copy identical to the pool's); into the band as an override when the pool holds a
    different one. CAPTURE does not apply: textures are the same on every Minecraft version of a band.
    """
    text = json.dumps(data, indent=2) + "\n"
    pooled = os.path.join(POOL, file_name)
    own = os.path.join(band_textures, file_name)
    if not os.path.exists(pooled) or open(pooled, encoding="utf-8", newline="").read() == text:
        target = pooled
        if os.path.exists(own):
            os.remove(own)
    else:
        target = own
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)


# --- Reading jars ----------------------------------------------------------------------------------

def jar_tags(jar, kind):
    """tag id -> members of every tag of this kind ("block" or "item") in an open jar, with nested
    references (#tag) resolved inside the jar. Powah's needs_iron_tool is nothing but #c:ores/uraninite
    and Silent's Gems points c:ores/<gem> at #silentgems:ores/<gem>: an unresolved reader sees neither."""
    tags = {}
    for n in jar.namelist():
        m = re.match(rf"^data/([^/]+)/tags/{kind}s?/(.+)\.json$", n)
        if m:
            try:
                values = json.loads(jar.read(n)).get("values", [])
            except ValueError:
                continue
            tags[f"{m.group(1)}:{m.group(2)}"] = [v["id"] if isinstance(v, dict) else v for v in values]

    def resolve(tag, seen):
        members = set()
        for value in tags.get(tag, []):
            if value.startswith("#"):
                if value[1:] not in seen:
                    members |= resolve(value[1:], seen | {value[1:]})
            else:
                members.add(value)
        return members

    return {tag: resolve(tag, {tag}) for tag in tags}


TOOL_TAGS = ["needs_stone_tool", "needs_iron_tool", "needs_diamond_tool"]


def read_mod_tags(mod_jars, ore_defs):
    """What each supported mod's own jar says about its ores, for tag parity.

    Returns (ore_tags, tool_tags, own_tool_tags): block and item id -> every c:ores/<material> tag it is
    in; vanilla tier tag (needs_iron_tool...) -> the blocks the mods put in it; and (namespace, tag) ->
    the blocks of a mod's OWN needs_* tag. Mythic Metals 0.26.0 feeds needs_copper_tools and
    needs_netherite_tool into vanilla's incorrect_for_<tool> lists, a tier requirement by another route,
    so a variant left out of them would mine a tier too cheaply. Read whatever the jar has rather than
    naming them. A missing jar is reported, and its ores fall back to needs_iron_tool.
    """
    ore_tags = {"block": {}, "item": {}}
    tool_tags = {}
    own_tool_tags = {}
    for mod_id, mod_jar in mod_jars.items():
        if not mod_jar or not os.path.exists(mod_jar):
            print(f"  !! {mod_id} jar not found ({mod_jar}) - its tool tags fall back to needs_iron_tool")
            for ore in ore_defs:
                if ore.get("mod") == mod_id:
                    tool_tags.setdefault("needs_iron_tool", set()).update(
                        f"{mod_id}:{tier_ore}" for tier_ore in ore["tiers"].values())
            continue
        with open_jar(mod_jar) as jar:
            for kind in ("block", "item"):
                for tag, members in jar_tags(jar, kind).items():
                    namespace, path = tag.split(":", 1)
                    if namespace == "c" and path.startswith("ores/"):
                        for member in members:
                            ore_tags[kind].setdefault(member, set()).add(path[len("ores/"):])
                    elif kind == "block" and namespace == "minecraft" and path in TOOL_TAGS:
                        tool_tags.setdefault(path, set()).update(members)
                    elif kind == "block" and namespace != "minecraft" and re.fullmatch(r"needs_[^/]+", path):
                        own_tool_tags.setdefault((namespace, path), set()).update(members)
    return ore_tags, tool_tags, own_tool_tags


# --- Loot ------------------------------------------------------------------------------------------

def is_silk_touch_branch(node):
    """Whether a loot entry or pool carries a Silk Touch condition (not an inverted one).

    Three spellings, and 26.3 introduced two of them. Up to 26.2 a "conditions" LIST holding a
    minecraft:match_tool. From 26.3 a single "condition": vanilla, Energized Power and Mythic Upgrades
    name the shared predicate as a string ("minecraft:tool/can_silk_touch"), Tech Reborn writes the
    match_tool object inline. Missing any of them silently makes a silk-touched variant drop the source
    mod's block instead of ours.
    """
    condition = node.get("condition")
    if isinstance(condition, str):
        return condition.endswith("can_silk_touch")
    if isinstance(condition, dict):
        return condition.get("type") == "minecraft:match_tool" and "silk_touch" in json.dumps(condition)
    return any(c.get("condition") == "minecraft:match_tool" and "silk_touch" in json.dumps(c)
               for c in node.get("conditions", []))


def silk_touch_to(table, source, our_id, name, where):
    """Points every drop of the ore's own block that Silk Touch guards at our block instead.

    The guard sits on the entry in vanilla's tables (an alternatives child) and on the whole pool in Tech
    Reborn's. Exactly one such drop is expected. An ore that always drops itself (Tech Reborn 6.0.5's
    bauxite) has none: our variant then drops that mod's own ore, the item every recipe for it expects.
    Geolosys' ores that stand in for the game's hand out the game's ore there; so do our variants of them.
    Anything else is a table shape nobody has checked, and stops the run. `where` names the run in
    that message (the Minecraft version being read).
    """
    if not table.get("pools"):
        return  # the ore drops nothing at all (Born in Chaos' infected diamond): neither does the variant
    swapped = 0
    handed = []

    def visit(entry, guarded):
        nonlocal swapped
        guarded = guarded or is_silk_touch_branch(entry)
        if guarded and entry.get("name"):
            handed.append(entry["name"])
        if guarded and entry.get("name") == source:
            entry["name"] = our_id
            swapped += 1
        for child in entry.get("children", []):
            visit(child, guarded)

    for pool in table.get("pools", []):
        for entry in pool.get("entries", []):
            visit(entry, is_silk_touch_branch(pool))
    # Two sets of drops of which a setting of the mod picks one (HBM's "raw ores"): each pool has its own condition and
    # its own silk touch branch, and both drop our block.
    if swapped > 1 and swapped == len(table["pools"]) and all(pool.get("conditions") or pool.get("condition") for pool in table["pools"]):
        return
    if source.startswith("geolosys:") and len(handed) == 1 and re.fullmatch(r"minecraft:(\w+_ore|ancient_debris)", handed[0]):
        return
    # None at all is fine where the source has no silk touch branch (Treasure2's ores always drop the gem).
    if swapped != 1 and not (swapped == 0 and (f'"name": "{source}"' in json.dumps(table) or "silk_touch" not in json.dumps(table))):
        sys.exit(f"  !! {name} ({where}): expected one silk touch drop of {source}, found {swapped}")


def defer_to_source(table, source, our_id, nested_key):
    """The variant's table, DEFERRING to the source ore's own: Silk Touch drops our block, anything else
    runs the source ore's table (a minecraft:loot_table entry), so a datapack, KubeJS or a mod update
    that changes that ore's drops changes the variant's too. Call AFTER silk_touch_to, on its result.

    Kept as the static copy (returned unchanged) where deferring is not safe:
    - no Silk Touch branch of ours (an ore that always drops itself): the copy already drops what the
      source does, and there is no guard to split on;
    - a block_state_property condition: the source table would test OUR block's state, not its own.
    The guard is the source's own Silk Touch condition, copied in the source's own spelling (a
    "conditions" list up to 26.2, a single "condition" from 26.3). nested_key: "name" up to 1.20.4,
    "value" from 1.20.5. source: the source block id; its table is <namespace>:blocks/<path>.
    """
    text = json.dumps(table)
    if "block_state_property" in text or f'"{our_id}"' not in text:
        return table
    guard = None

    def find(node, inherited):
        nonlocal guard
        own = is_silk_touch_branch(node)
        if guard is None and node.get("name") == our_id and (own or inherited):
            holder = node if own else inherited
            guard = {k: holder[k] for k in ("condition", "conditions") if k in holder}
        for child in node.get("children", []):
            find(child, node if own else inherited)

    for pool in table.get("pools", []):
        for entry in pool.get("entries", []):
            find(entry, pool if is_silk_touch_branch(pool) else None)
    if not guard:
        return table
    if "conditions" in guard:
        guard["conditions"] = [c for c in guard["conditions"]
                               if c.get("condition") == "minecraft:match_tool" and "silk_touch" in json.dumps(c)]
    namespace, path = source.split(":", 1)
    deferred = {
        "type": table.get("type", "minecraft:block"),
        "pools": [{
            "rolls": 1.0,
            "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:alternatives",
                "children": [
                    {"type": "minecraft:item", "name": our_id, **guard},
                    {"type": "minecraft:loot_table", nested_key: f"{namespace}:blocks/{path}"},
                ],
            }],
        }],
    }
    if "random_sequence" in table:
        deferred["random_sequence"] = table["random_sequence"]
    return deferred


# --- The host table --------------------------------------------------------------------------------

def parse_host_table(path):
    """Every host stone declared in a band's HostStone.java, in HostStone.ALL order.

    Each is a dict: const (the Java constant), name (the id prefix of its variants), ns and path (its
    block id), tier (OreTier, lower case), placed_by (the mod that places it; None for the game's own
    rock), swallowed_by (the mod whose feature lays it over ore), backported_by (the mod that adds a later
    game rock to this band, None otherwise), listed (the ore keys written in the table, lower case). The band adds what is its own data: looks, measured pairs, geology.
    """
    text = open(path, encoding="utf-8").read()
    decls = re.findall(r'public static final HostStone (\w+) = (vanilla|placed)\((.*?)\)((?:\s*\.\w+\([^)]*\))*);',
                       text, re.S)
    hosts = []
    for const, kind, args, chain in decls:
        parts = [a.strip() for a in args.split(",")]
        strings = [a.strip('"') for a in parts if a.startswith('"')]
        tier = next(a for a in parts if a.startswith("OreTier.")).split(".", 1)[1].lower()
        listed = [a.lower() for a in parts if re.fullmatch(r"[A-Z_]+", a)]
        if kind == "vanilla":
            name, ns, block, placed_by = strings[0], "minecraft", strings[-1], None
        else:
            ns, block = strings
            name, placed_by = f"{ns}_{block}", ns
        swallowed_by = placed_by
        backported_by = None
        for call, call_args in re.findall(r"\.(\w+)\(([^)]*)\)", chain):
            words = [a.strip() for a in call_args.split(",")]
            if call == "placedBy":
                placed_by = swallowed_by = words[0].strip('"')
            elif call == "swallowing":
                swallowed_by = words[0].strip('"')
                listed = [a.lower() for a in words[1:]]
            elif call == "backportedBy":
                backported_by = words[0].strip('"')
            else:
                sys.exit(f"{const}: unknown call .{call}()")
        hosts.append({"const": const, "name": name, "ns": ns, "path": block, "tier": tier,
                      "placed_by": placed_by, "swallowed_by": swallowed_by, "backported_by": backported_by,
                      "listed": listed})
    declared = len(re.findall(r"public static final HostStone \w+ =", text))
    if len(hosts) != declared:
        sys.exit(f"parsed {len(hosts)} of {declared} hosts in {path}: keep each one the shape"
                 ' vanilla("name"[, "path"], OreTier.X, MapColor.Y) or placed("ns", "path", OreTier.X, MapColor.Y,'
                 ' ORE, ...), optionally .placedBy("mod"), .swallowing("mod", ORE, ...) or .backportedBy("mod")')
    order = re.search(r"List<HostStone> ALL = List\.of\((.*?)\);", text, re.S).group(1)
    if [c.strip() for c in order.split(",")] != [h["const"] for h in hosts]:
        sys.exit("HostStone.ALL must list every host, in declaration order")
    return hosts


def replace_block(text, begin, end, body, where):
    """`text` with what lies between the `begin` and `end` marker lines replaced by `body`."""
    if begin not in text or end not in text:
        sys.exit(f"{where} has no '{begin.strip()}' markers")
    head, rest = text.split(begin, 1)
    _old, tail = rest.split(end, 1)
    return f"{head}{begin}{body}{end}{tail}"


def camel(name):
    """A host name as its config field: blockus_limestone -> blockusLimestone."""
    first, *rest = name.split("_")
    return first + "".join(word.capitalize() for word in rest)


def write_host_switches(config_java, host_names):
    """The push of every host's switch into SeamlessOresConfig.Values.hosts, in the Cloth Config class,
    from the host table, so a host added to HostStone.java cannot lack its switch."""
    text = open(config_java, encoding="utf-8").read()
    push = "".join(f'        values.hosts.put("{h}", {camel(h)});\n' for h in host_names)
    write_text(config_java, replace_block(
        text, "        // BEGIN GENERATED host switches (tools/generate_assets.py, from the host table)\n",
        "        // END GENERATED host switches", push, config_java))
