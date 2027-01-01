"""Which ores a build may ship: the ones whose art is finished, and how far a smaller mod is supported.

THE LIST is overlays/_approved.json in the texture library (Assets/Textures), beside the overlays it is about:

    {"mods": {"<mod id>": {"<ore>": ["<block>", "deepslate_<block>", ...]}}}

An ore is one unit: every form it has is listed under it, and it ships only when all of them are. The list is
kept by hand, ore by ore; an exported overlay does not put an ore on it.

Every band's generator passes its ore table through shipping(), which drops the ores that are not on the list
and says which. What is left is written into seamlessores/ids.json ("ores"), and OreType.ALL is that same set,
so a held ore has no block, no target and no refusal: the game treats it as if this mod did not know it.

SO_STAND_INS=1 keeps the held ores, drawn with stand-in art from outside this repository (STAND_INS), to build
and test a mod before its art is done. Such a build is never a release: its jar fails the check below, and
without -PstandIns=<folder> Gradle does not find the textures either.

    py -3.14 shared/tools/approved.py <jar or zip>...     checks built files against the list; exit 1 on any miss
"""
import json
import os
import re
import sys
import zipfile

MOD_ID = "seamlessores"
REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LIBRARY = os.environ.get("SO_TEXTURES") or os.path.join(os.path.dirname(os.path.dirname(REPO)), "Assets", "Textures")
LIST = os.path.join(LIBRARY, "overlays", "_approved.json")
STATUS = os.path.join(LIBRARY, "_ores.json")
STAND_INS = os.environ.get("SO_STAND_IN_ART") or os.path.join(os.path.dirname(REPO), "references", "stand-ins")

# The ore keys shipping() dropped in this run, and the overlays only they use.
HELD = set()
HELD_OVERLAYS = set()

# --- How far a mod is supported ----------------------------------------------------------------------
# A mod under a million downloads (both stores together), supported because somebody asked, gets the game's own
# rock and ores, and pairs with the mods over a hundred million only. Moving a mod out of SMALL once it passes a
# million adds the missing pairs; no id changes. A pair left out is left alone: the plain ore stays in that
# stone. It is not a refusal of the geology rule, which would turn the ore into the stone.
SMALL = {"hbm", "subterrous", "gemsandcrystals"}
# Over a hundred million, 1 Jan 2027. Ice and Fire is not here: only its 1.20.1 build has the downloads, and no
# small mod meets it there.
LARGE = {"quark", "create", "immersiveengineering", "tconstruct", "mekanism", "mysticalagriculture", "deeperdarker",
         "terralith", "bigreactors", "actuallyadditions",
         "minecraft"}      # the deep blackstone host: Terralith lays it


def in_scope(stone_mod, ore_mod):
    """Whether the pair of a stone (None: the game's own) and an ore (None: the game's own) is supported."""
    if stone_mod == ore_mod or not {stone_mod, ore_mod} & SMALL:
        return True
    return all(mod is None or mod in SMALL or mod in LARGE for mod in (stone_mod, ore_mod)) \
        and not {stone_mod, ore_mod} <= SMALL


# --- The list ----------------------------------------------------------------------------------------

def blocks():
    """{block id: (mod, ore)} of every finished ore. A missing or broken list stops the build: nothing may ship
    because the list could not be read."""
    try:
        with open(LIST, encoding="utf-8") as handle:
            mods = json.load(handle)["mods"]
    except (OSError, ValueError, KeyError) as e:
        sys.exit(f"cannot read the list of finished ores, {LIST}: {e!r}")
    return {f"{mod}:{block}": (mod, ore) for mod, ores in mods.items() for ore, forms in ores.items() for block in forms}


def pack_only():
    """Mod ids whose art is for the glowing ores pack alone ("only": "sgo" in the library's status file)."""
    try:
        with open(STATUS, encoding="utf-8") as handle:
            mods = json.load(handle)["mods"]
    except (OSError, ValueError, KeyError) as e:
        sys.exit(f"cannot read the status of each mod's art, {STATUS}: {e!r}")
    found = set()
    for spec in mods.values():
        if spec.get("only") == "sgo":
            for ref in spec["ores"].values():
                ref = ref["id"] if isinstance(ref, dict) else ref
                found.add(ref.split(":", 1)[0])
    return found


def stand_ins():
    """Whether this run keeps the ores that are not finished, on stand-in art."""
    return os.environ.get("SO_STAND_INS") == "1"


def forms(ore):
    return [f"{ore.get('mod') or 'minecraft'}:{ore['tiers'][t]}" for t in ("stone", "deepslate", "nether", "end")
            if t in ore["tiers"]]


def shipping(ore_defs):
    """The ore table without the ores that are not finished; says what it dropped. See the module's text."""
    done, sgo = blocks(), pack_only()
    wrong = sorted({ore["mod"] for ore in ore_defs if ore.get("mod") in sgo})
    if wrong:
        sys.exit(f"{wrong}: this mod's art is for the glowing ores pack only and may not be used here")
    held = [ore for ore in ore_defs if any(form not in done for form in forms(ore))]
    by_mod = {}
    for ore in held:
        by_mod.setdefault(ore.get("mod") or "minecraft", []).append(ore.get("key", ore["overlay"]))
    if stand_ins():
        if held:
            print(f"STAND-IN BUILD, NOT FOR RELEASE: {len(held)} ores without finished art are in it")
        return ore_defs
    HELD.update(ore.get("key", ore["overlay"]) for ore in held)
    if held:
        print(f"Held back, art not finished: {len(held)} ores of {len(by_mod)} mods")
        for mod, keys in sorted(by_mod.items()):
            print(f"  {mod}: {', '.join(sorted(keys))}")
    kept = [ore for ore in ore_defs if ore not in held]
    HELD_OVERLAYS.update({ore["overlay"] for ore in held} - {ore["overlay"] for ore in kept})
    return kept


# --- The check on what was built ---------------------------------------------------------------------

def check_mod(jar):
    """What is wrong with one Seamless Ores jar: an ore in it that is not finished, or may not be in it."""
    listed = json.loads(jar.read(f"{MOD_ID}/ids.json"))
    ores = listed.get("ores")
    if not ores:
        return ["its ids.json names no ores: built before the list existed, so it cannot be checked"]
    done, sgo = blocks(), pack_only()
    problems = []
    for key, its_forms in ores.items():
        missing = [form for form in its_forms if form not in done]
        if missing:
            problems.append(f"{key}: not finished ({', '.join(missing)})")
        if {form.split(":", 1)[0] for form in its_forms} & sgo:
            problems.append(f"{key}: its art is for the glowing ores pack only")
    used = {pair.split("|")[1] for pair in listed["ids"]}
    problems += [f"{key}: has blocks, and no entry among the ores" for key in sorted(used - set(ores))]
    return problems


def ores_of_variants(trees):
    """{seamlessores block id: its ore's own blocks}, from the ids.json of each given resources folder or file."""
    found = {}
    for path in trees:
        with open(path, encoding="utf-8") as handle:
            listed = json.load(handle)
        ores = listed.get("ores", {})
        for pair, block in listed["ids"].items():
            found[f"{MOD_ID}:{block}"] = ores.get(pair.split("|")[1], [])
    return found


def pack_blocks(pack):
    """Every block a built glowing ores zip touches: its model modifiers' targets and its blockstate files."""
    found = set()
    for name in pack.namelist():
        if re.search(r"/fusion/model_modifiers/.*\.json$", name):
            for target in json.loads(pack.read(name)).get("targets", []):
                found.add(target["block"] if isinstance(target, dict) else target)
        state = re.search(r"assets/([^/]+)/blockstates/(.+)\.json$", name)
        if state:
            found.add(f"{state[1]}:{state[2]}")
    return found


def check_pack(pack):
    """What is wrong with one Seamless Glowing Ores zip: a block that glows and whose ore is not finished."""
    import glob
    done = blocks()
    variants = ores_of_variants(glob.glob(os.path.join(REPO, "*", "common", "src", "*", "resources", MOD_ID, "ids.json")))
    problems = []
    for block in sorted(pack_blocks(pack)):
        mod = block.split(":", 1)[0]
        if mod == "seamlessglowingores":
            continue            # the inert modifier's own target, which no game has
        if mod == MOD_ID:
            its_forms = variants.get(block)
            if its_forms is None:
                problems.append(f"{block}: no band of the mod builds it")
            elif not its_forms or any(form not in done for form in its_forms):
                problems.append(f"{block}: a variant of an ore that is not finished")
        elif block not in done:
            problems.append(f"{block}: not finished")
    return problems


def check(path):
    with zipfile.ZipFile(path) as built:
        names = set(built.namelist())
        if f"{MOD_ID}/ids.json" in names:
            return check_mod(built)
        if any("/fusion/model_modifiers/" in name for name in names):
            return check_pack(built)
    return ["neither a Seamless Ores jar nor a Seamless Glowing Ores zip"]


def main():
    if not sys.argv[1:]:
        sys.exit(__doc__)
    bad = 0
    for path in sys.argv[1:]:
        problems = check(path)
        bad += bool(problems)
        print(f"{os.path.basename(path)}: " + ("PASS, every ore in it is finished" if not problems else f"FAIL, {len(problems)}"))
        for line in problems[:12]:
            print(f"  {line}")
        if len(problems) > 12:
            print(f"  and {len(problems) - 12} more")
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
