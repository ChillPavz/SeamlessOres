"""Write the files the mod shares with the Java line, then run the mod tool.

The table below says which ore exists in which stone. From it, and from the Java repo (the `main` branch,
checked out beside this folder), come everything under assets/ and data/, and src/pairs.rs: never
edit those by hand. No picture is written: a model shows the stone, and on it the parts of the game's own
ore texture that our overlays keep, so it follows the player's resource pack.

USAGE (from anywhere)
    py -3 tools/build.py              # write, then build the .hmod and the local library
    py -3 tools/build.py run -- ...   # write, then any other mod tool command
    py -3 tools/build.py --sync       # write only

Writing needs Pillow.
"""
import json
import os
import re
import shutil
import subprocess
import sys

MOD = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(os.path.dirname(MOD), 'seamlessores-monolith')
RESOURCES = os.path.join(JAVA, '26.x', 'common', 'src', 'main', 'resources')
GAME = 'mc26.3'
OURS = 'seamlessores:'

# Each stone: its block, the form of an ore whose strength, experience and drops a variant has, its colour on
# a map, and its ores.
OVERWORLD = ('coal', 'iron', 'copper', 'gold', 'lapis', 'diamond', 'emerald', 'redstone')
NETHER = ('nether_gold', 'nether_quartz')
STONES = {
    'granite': ('minecraft:granite', '%s_ore', 10, OVERWORLD),
    'diorite': ('minecraft:diorite', '%s_ore', 14, OVERWORLD),
    'andesite': ('minecraft:andesite', '%s_ore', 11, OVERWORLD),
    'tuff': ('minecraft:tuff', 'deepslate_%s_ore', 43, OVERWORLD),
    'dripstone': ('minecraft:dripstone_block', '%s_ore', 48, OVERWORLD),
    # The stones below have no ore without the mod.
    'cinnabar': ('minecraft:cinnabar', '%s_ore', 28, ('iron', 'gold', 'redstone')),
    'basalt': ('minecraft:basalt', '%s_ore', 29, NETHER),
    'blackstone': ('minecraft:blackstone', '%s_ore', 29, NETHER),
}
# The stones that take the ore already in them.
RESTYLED = ('granite', 'diorite', 'andesite', 'tuff', 'dripstone')
# Each ore: its overlay, and the blocks the game has of it, the one its look comes from first.
ORES = {ore: (ore, [ore + '_ore', 'deepslate_%s_ore' % ore]) for ore in OVERWORLD}
ORES['nether_gold'] = ('nether_gold', ['nether_gold_ore'])
ORES['nether_quartz'] = ('quartz', ['nether_quartz_ore'])


def pairs():
    """Every ore we add: its name, its stone, the ore, and the block it stands in for."""
    for stone, (_, source, _, ores) in STONES.items():
        for ore in ores:
            yield '%s_%s_ore' % (stone, ore), stone, ore, 'minecraft:' + source % ore


PAIRS = list(pairs())
IDS = {OURS + pair[0] for pair in PAIRS}


def read(*parts):
    with open(os.path.join(*parts), 'rb') as f:
        return f.read()


def load(*parts):
    return json.loads(read(*parts))


written = set()


def write(name, data):
    """Write only a change, so an unchanged file does not trigger a rebuild."""
    if not isinstance(data, bytes):
        data = (json.dumps(data, ensure_ascii=False, indent=2) + '\n').encode()
    written.add(name)
    path = os.path.join(MOD, *name.split('/'))
    if os.path.isfile(path) and read(path) == data:
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(data)
    print('wrote', name)


def rectangles(kept):
    """The pixels as few rectangles (x, y, width, height), the largest first."""
    kept, found = set(kept), []
    while kept:
        best = (0,)
        for x, y in sorted(kept):
            wide, high = 16, 0
            while (x, y + high) in kept:
                run = 0
                while run < wide and (x + run, y + high) in kept:
                    run += 1
                wide, high = run, high + 1
                best = max(best, (wide * high, x, y, wide, high))
        _, x, y, wide, high = best
        found.append((x, y, wide, high))
        kept -= {(x + i, y + j) for i in range(wide) for j in range(high)}
    return found


# How far the specks stand off the stone, in pixels: enough that the two never flicker.
OFF = 0.01


def speck(side, x, y, wide, high):
    """The part of a texture that starts at x, y, where it falls on one side of the block."""
    right, below = x + wide, y + high
    across = {'north': (16 - right, 16 - x), 'east': (16 - right, 16 - x)}.get(side, (x, right))
    up = (y, below) if side == 'up' else (16 - below, 16 - y)
    at = 16 + OFF if side in ('up', 'south', 'east') else -OFF
    order = {'north': (0, 1, None), 'south': (0, 1, None), 'west': (None, 1, 0), 'east': (None, 1, 0)}.get(side, (0, None, 1))
    spans = (across, up)
    corners = [[at if i is None else spans[i][end] for i in order] for end in (0, 1)]
    return {'from': corners[0], 'to': corners[1],
            'faces': {side: {'uv': [x, y, right, below], 'texture': '#ore', 'cullface': side}}}


SIDES = ('down', 'up', 'north', 'south', 'west', 'east')


def looks():
    """Blockstates, item files and models."""
    from PIL import Image
    for ore, (overlay, forms) in ORES.items():
        drawn = Image.open(os.path.join(JAVA, 'shared', 'textures', 'block', overlay + '_overlay.png')).convert('RGBA')
        if drawn.size != (16, 16):
            raise SystemExit('not 16 pixels wide and high: ' + overlay)
        parts = rectangles((x, y) for x in range(16) for y in range(16) if drawn.getpixel((x, y))[3])
        stone = {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {
            side: {'texture': '#end' if side in ('down', 'up') else '#side', 'cullface': side} for side in SIDES}}
        write('assets/seamlessores/models/block/%s_ore_in_stone.json' % ore, {
            'parent': 'minecraft:block/block', 'textures': {'ore': 'minecraft:block/' + forms[0]},
            'elements': [stone] + [speck(side, *part) for side in SIDES for part in parts]})
    folder = os.path.join(RESOURCES, 'assets', 'seamlessores')
    for name, _, ore, _ in PAIRS:
        write('assets/seamlessores/blockstates/%s.json' % name, load(folder, 'blockstates', name + '.json'))
        write('assets/seamlessores/items/%s.json' % name, load(folder, 'items', name + '.json'))
        textures = load(folder, 'models', 'block', name + '.json')['textures']
        del textures['overlay']
        write('assets/seamlessores/models/block/%s.json' % name,
              {'parent': OURS + 'block/%s_ore_in_stone' % ore, 'textures': textures})


# This edition's settings. The Java edition has more, for what this one does not have.
SETTINGS = {
    'granite': ('Granite', 'Ore in granite matches the granite.'),
    'diorite': ('Diorite', 'Ore in diorite matches the diorite.'),
    'andesite': ('Andesite', 'Ore in andesite matches the andesite.'),
    'tuff': ('Tuff', 'Ore in tuff matches the tuff.'),
    'dripstone': ('Dripstone', 'Ore in the walls of dripstone caves matches the dripstone.'),
    'nether_percent': ('Basalt and blackstone ore (adds ore)',
                       'How many of the gold and quartz veins tried in basalt and blackstone form, in percent. The game '
                       'itself has none there. 0 turns them off.'),
    'cinnabar_percent': ('Cinnabar ore (adds ore)',
                         'How much iron, gold and redstone ore forms in the cinnabar of the Sulfur Caves, in percent of the '
                         'usual amount. The game itself has none there. 0 turns it off.'),
    'lush_caves': ('Lush Caves clay and moss (removes ore)',
                   'Ore left bare in a clay floor or a moss carpet becomes clay or moss.'),
    'sulfur_caves': ('Sulfur Caves stay bare (removes ore)',
                     'Ore that touches sulfur or cinnabar becomes sulfur or cinnabar.'),
    'geology': ('Geology (removes ore)',
                'Ore stays out of rock it could never form in, such as coal in granite or diamond in diorite: that ore '
                'becomes plain rock.'),
}


def language():
    java = load(RESOURCES, 'assets', 'seamlessores', 'lang', 'en_us.json')
    texts = {'itemGroup.seamlessores.ores': 'Seamless Ores'}
    for name, _, _, _ in PAIRS:
        key = 'block.seamlessores.' + name
        texts[key] = java[key]
    for key, (label, tip) in SETTINGS.items():
        texts['setting.seamlessores.' + key] = label
        texts['setting.seamlessores.%s.tooltip' % key] = tip + ' Applies to new chunks.'
    write('assets/seamlessores/lang/en_us.json', texts)


def blocks():
    for name, stone, _, source in PAIRS:
        block, _, colour, _ = STONES[stone]
        write('data/seamlessores/horizon/block/%s.json' % name,
              {'template': source, 'properties': {'sounds': block, 'map_color': colour}})
    write('data/seamlessores/horizon/creative_tab/ores.json', {
        'title': 'itemGroup.seamlessores.ores', 'icon': OURS + 'basalt_nether_gold_ore', 'items': [OURS + p[0] for p in PAIRS]})


def rules():
    """Loot tables, recipes and tags: the Java edition's, for the ores we have."""
    folder = os.path.join(RESOURCES, GAME, 'data', 'seamlessores')
    for name, _, _, _ in PAIRS:
        write('data/seamlessores/loot_table/blocks/%s.json' % name, load(folder, 'loot_table', 'blocks', name + '.json'))
        for kind in ('smelting', 'blasting'):
            file = '%s_%s.json' % (name, kind)
            write('data/seamlessores/recipe/' + file, load(folder, 'recipe', file))
    tagged = {}
    for space in ('minecraft', 'c'):
        for kind in ('block', 'item'):
            root = os.path.join(RESOURCES, 'data', space, 'tags', kind)
            for path, _, names in os.walk(root):
                for file in names:
                    # An entry the Java edition has on some game versions only is an object with the id in it.
                    named = [v['id'] if isinstance(v, dict) else v for v in load(path, file)['values']]
                    values = [v for v in named if v in IDS]
                    if values:
                        tag = os.path.relpath(os.path.join(path, file), root).replace(os.sep, '/')
                        tagged.setdefault('%s:%s/%s' % (space, kind, tag[:-5]), set()).update(values)
                        write('data/%s/tags/%s/%s' % (space, kind, tag), {'values': values})
    # Without the first, an ore drops nothing.
    for tag in ('minecraft:block/mineable/pickaxe', 'c:block/ores', 'c:item/ores'):
        missing = IDS - tagged.get(tag, set())
        if missing:
            raise SystemExit('not in %s: %s' % (tag, ', '.join(sorted(missing))))


# The veins we add, each tried in one stone or two: the feature's name, the setting that decides how many
# form, the ore, the vein's size, how much of it hides from open air, how often it is tried in a chunk, and the
# heights. Cinnabar's are three times the usual amount, so that its setting can go up to three.
def level(shape, low, high):
    return {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:' + shape, 'min_inclusive': low, 'max_inclusive': high}}


def at(y):
    return {'absolute': y}


THROUGH = level('uniform', {'above_bottom': 10}, {'below_top': 10})
VEINS = [
    ('nether_gold', 'nether', 'nether_gold', 8, 0, 10, THROUGH),
    ('nether_gold_deltas', 'nether', 'nether_gold', 8, 0, 20, THROUGH),
    ('nether_quartz', 'nether', 'nether_quartz', 11, 0, 16, THROUGH),
    ('nether_quartz_deltas', 'nether', 'nether_quartz', 11, 0, 32, THROUGH),
    ('cinnabar_iron_middle', 'cinnabar', 'iron', 9, 0, 30, level('trapezoid', at(-24), at(56))),
    ('cinnabar_iron_small', 'cinnabar', 'iron', 4, 0, 30, level('uniform', {'above_bottom': 0}, at(72))),
    ('cinnabar_gold', 'cinnabar', 'gold', 9, 0.5, 12, level('trapezoid', at(-64), at(32))),
    ('cinnabar_gold_lower', 'cinnabar', 'gold', 9, 0.5, {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 3},
     level('uniform', at(-64), at(-48))),
    ('cinnabar_redstone', 'cinnabar', 'redstone', 8, 0, 12, level('uniform', {'above_bottom': 0}, at(15))),
    ('cinnabar_redstone_lower', 'cinnabar', 'redstone', 8, 0, 24,
     level('trapezoid', {'above_bottom': -32}, {'above_bottom': 32})),
]
DELTAS = 'minecraft:basalt_deltas'
# Where they are placed: in steps that hold no feature of the game's in those biomes. Beside one, ours would change
# the numbers the game's is placed with, and move it (the soul sand valley's basalt pillars, in
# local_modifications). In the Nether it is before the bastions are built. Only a vein that reaches in from a
# chunk made later can still put an ore in the plain blackstone of their walls.
MODIFIERS = {
    'nether': ({'type': 'neoforge:and', 'values': ['#minecraft:is_nether', {'type': 'neoforge:not', 'value': DELTAS}]},
               'lakes', ['nether_gold', 'nether_quartz']),
    'nether_deltas': (DELTAS, 'lakes', ['nether_gold_deltas', 'nether_quartz_deltas']),
    'cinnabar': ('minecraft:sulfur_caves', 'strongholds', [vein[0] for vein in VEINS if vein[1] == 'cinnabar']),
    'restyle': ('#minecraft:is_overworld', 'top_layer_modification', ['restyle']),
}


def worldgen():
    """The feature that gives each ore the look of its stone, last in every chunk of the Overworld, and the ore
    we add."""
    folder = 'data/seamlessores/worldgen/'
    write(folder + 'feature/restyle.json', {'type': OURS + 'restyle'})
    write(folder + 'placed_feature/restyle.json', {'feature': OURS + 'restyle', 'placement': []})
    for name, setting, ore, size, hidden, count, heights in VEINS:
        targets = [{'state': OURS + pair[0], 'target': {'predicate_type': 'minecraft:block_match', 'block': STONES[pair[1]][0]}}
                   for pair in PAIRS if pair[2] == ore and pair[1] in {'nether': ('basalt', 'blackstone')}.get(setting, (setting,))]
        # A sequence stops at the first feature that places nothing: the share decides before the vein is made.
        write(folder + 'feature/%s.json' % name, {'type': 'minecraft:sequence', 'features': [
            {'feature': {'type': OURS + 'share', 'setting': setting}, 'placement': []},
            {'feature': {'type': 'minecraft:ore', 'size': size, 'discard_chance_on_air_exposure': hidden, 'targets': targets},
             'placement': []}]})
        write(folder + 'placed_feature/%s.json' % name, {'feature': OURS + name, 'placement': [
            {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'}, heights, {'type': 'minecraft:biome'}]})
    for name, (biomes, step, features) in MODIFIERS.items():
        write('data/seamlessores/neoforge/biome_modifier/%s.json' % name, {
            'type': 'neoforge:add_features', 'biomes': biomes, 'features': [OURS + f for f in features], 'step': step})


def refused():
    """The ores the Java edition's geology rule keeps out of each stone."""
    java = read(JAVA, 'shared', 'java', 'com', 'chillpavz', 'seamlessores', 'content', 'OreGeology.java').decode()

    def words(pattern):
        found = re.search(pattern + r'Set\.of\(([^)]*)\)', java)
        return re.findall(r'"([^"]*)"', found.group(1)) if found else None
    kept = words(r'DRIPSTONE_KEEPS = ')
    rock = {ore: words(r'Map\.entry\("%s", ' % ore) or [] for ore in OVERWORLD}
    if not kept or not rock['coal']:
        raise SystemExit('the Java geology rule is written in another way now')
    return {(stone, ore) for stone in RESTYLED for ore in OVERWORLD
            if (ore not in kept if stone == 'dripstone' else stone in rock[ore])}


def code():
    def listed(ids):
        return ', '.join('"%s"' % i for i in ids)
    never = refused()
    out = ['// Generated by tools/build.py. Do not edit.', '', '/// The stones that take the ore already in them.',
           '#[rustfmt::skip]', 'pub const STONES: &[&str] = &[%s];' % listed(STONES[s][0] for s in RESTYLED), '',
           '/// The blocks the game has of each ore.', '#[rustfmt::skip]', 'pub const ORES: &[&[&str]] = &[']
    out += ['    &[%s],' % listed('minecraft:' + form for form in ORES[ore][1]) for ore in OVERWORLD]
    out += ['];', '', '/// Each ore of ours in those stones: its id, where its stone and its ore stand in the lists above, and',
            '/// whether it could really form there.', '#[rustfmt::skip]', 'pub const PAIRS: &[(&str, usize, usize, bool)] = &[']
    out += ['    ("%s", %d, %d, %s),' % (OURS + name, RESTYLED.index(stone), OVERWORLD.index(ore), str((stone, ore) not in never).lower())
            for name, stone, ore, _ in PAIRS if stone in RESTYLED]
    out += ['];', '', '/// Our ores in cinnabar, which have a place of their own.', '#[rustfmt::skip]',
            'pub const CINNABAR: &[&str] = &[%s];' % listed(OURS + p[0] for p in PAIRS if p[1] == 'cinnabar'), '',
            '/// Our redstone ores, which light up when touched.', '#[rustfmt::skip]', 'pub const REDSTONE: &[&str] = &[']
    out += ['    "%s",' % (OURS + p[0]) for p in PAIRS if p[2] == 'redstone']
    write('src/pairs.rs', ('\n'.join(out + ['];']) + '\n').encode())


def clear():
    """Remove what an earlier table wrote and this one does not."""
    for top in ('assets', 'data'):
        for path, _, names in os.walk(os.path.join(MOD, top)):
            for name in names:
                file = os.path.relpath(os.path.join(path, name), MOD).replace(os.sep, '/')
                if file not in written:
                    os.remove(os.path.join(MOD, file))
                    print('removed', file)


def sync():
    looks()
    language()
    blocks()
    rules()
    worldgen()
    code()
    clear()


def mod_tool():
    """`cargo horizon-mod` when installed, else the one built in the Horizon clone."""
    if shutil.which('cargo-horizon-mod'):
        return ['cargo', 'horizon-mod']
    exe = 'cargo-horizon-mod' + ('.exe' if os.name == 'nt' else '')
    built = os.path.join(os.path.dirname(os.path.dirname(MOD)), 'Horizon', 'target', 'release', exe)
    if os.path.isfile(built):
        return [built, 'horizon-mod']
    raise SystemExit('no mod tool: run `cargo build --release --locked -p cargo-horizon-mod` in the Horizon clone')


def tool_env(tool):
    """On Windows the SDK is built with the gnu toolchain, so use the Horizon launcher's own copy:
    it brings the MinGW programs a rustup toolchain lacks."""
    env = dict(os.environ)
    if os.name != 'nt' or env.get('HORIZON_RUSTC'):
        return env
    index = os.path.join(MOD, '.horizon', 'sdk', 'sdk.json')
    if not os.path.isfile(index):
        # Fetch the pinned SDK first: it names its Rust. `check` prepares it on a fresh checkout.
        subprocess.call(tool + ['check'], cwd=MOD, stdout=subprocess.DEVNULL)
    with open(index, encoding='utf-8') as f:
        name = json.load(f)['toolchain']['rust'] + '-x86_64-pc-windows-gnu'
    rust = os.path.join(env['APPDATA'], 'horizon-launcher', 'rust', name)
    if not os.path.isdir(rust):
        raise SystemExit('no Rust %s: run `horizon-launcher rust install` first' % name)
    env['HORIZON_RUSTC'] = os.path.join(rust, 'bin', 'rustc.exe')
    env['CARGO'] = os.path.join(rust, 'bin', 'cargo.exe')
    env['PATH'] = os.path.join(rust, 'mingw64', 'bin') + os.pathsep + env['PATH']
    return env


if __name__ == '__main__':
    args = sys.argv[1:]
    sync()
    if args != ['--sync']:
        tool = mod_tool()
        sys.exit(subprocess.call(tool + (args or ['build']), cwd=MOD, env=tool_env(tool)))
