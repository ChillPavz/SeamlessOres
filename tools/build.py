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
import shutil
import subprocess
import sys

MOD = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(os.path.dirname(MOD), 'seamlessores-monolith')
RESOURCES = os.path.join(JAVA, '26.x', 'common', 'src', 'main', 'resources')
GAME = 'mc26.3'
OURS = 'seamlessores:'

# Each stone: its block, the form of an ore whose strength, experience and drops a variant has, and its colour on
# a map.
STONES = {
    'granite': ('minecraft:granite', '%s_ore', 10),
}
# Each ore: its overlay, and the blocks the game has of it.
ORES = {
    'iron': ('iron', ['iron_ore', 'deepslate_iron_ore']),
}


def pairs():
    """Every ore we add: its name, its stone, the ore, and the block it stands in for."""
    for stone, (block, source, _) in STONES.items():
        for ore in ORES:
            yield '%s_%s_ore' % (stone, ore), block, ore, 'minecraft:' + source % ore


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


def language():
    java = load(RESOURCES, 'assets', 'seamlessores', 'lang', 'en_us.json')
    texts = {'itemGroup.seamlessores.ores': 'Seamless Ores'}
    for name, _, _, _ in PAIRS:
        key = 'block.seamlessores.' + name
        texts[key] = java[key]
    write('assets/seamlessores/lang/en_us.json', texts)


def blocks():
    for stone, (block, _, colour) in STONES.items():
        for name, on, _, source in PAIRS:
            if on == block:
                write('data/seamlessores/horizon/block/%s.json' % name,
                      {'template': source, 'properties': {'sounds': block, 'map_color': colour}})
    write('data/seamlessores/horizon/creative_tab/ores.json',
          {'title': 'itemGroup.seamlessores.ores', 'icon': OURS + PAIRS[-1][0], 'items': [OURS + p[0] for p in PAIRS]})


def rules():
    """Loot tables, recipes and tags: the Java edition's, for the ores we have."""
    folder = os.path.join(RESOURCES, GAME, 'data', 'seamlessores')
    for name, _, _, _ in PAIRS:
        write('data/seamlessores/loot_table/blocks/%s.json' % name, load(folder, 'loot_table', 'blocks', name + '.json'))
        for kind in ('smelting', 'blasting'):
            file = '%s_%s.json' % (name, kind)
            write('data/seamlessores/recipe/' + file, load(folder, 'recipe', file))
    for space in ('minecraft', 'c'):
        for kind in ('block', 'item'):
            root = os.path.join(RESOURCES, 'data', space, 'tags', kind)
            for path, _, names in os.walk(root):
                for file in names:
                    values = [v for v in load(path, file)['values'] if isinstance(v, str) and v in IDS]
                    if values:
                        tag = os.path.relpath(os.path.join(path, file), root).replace(os.sep, '/')
                        write('data/%s/tags/%s/%s' % (space, kind, tag), {'values': values})


def worldgen():
    """The feature that gives each ore the look of its stone, last in every chunk of the Overworld."""
    write('data/seamlessores/worldgen/feature/restyle.json', {'type': OURS + 'restyle'})
    write('data/seamlessores/worldgen/placed_feature/restyle.json', {'feature': OURS + 'restyle', 'placement': []})
    write('data/seamlessores/neoforge/biome_modifier/restyle.json', {
        'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld', 'features': OURS + 'restyle',
        'step': 'top_layer_modification'})


def code():
    def listed(ids):
        return ', '.join('"%s"' % i for i in ids)
    out = ['// Generated by tools/build.py. Do not edit.', '', '/// The stones we have ores for.',
           'pub const STONES: &[&str] = &[%s];' % listed(s[0] for s in STONES.values()), '',
           '/// The blocks the game has of each ore.', '#[rustfmt::skip]', 'pub const ORES: &[&[&str]] = &[']
    out += ['    &[%s],' % listed('minecraft:' + form for form in forms) for _, forms in ORES.values()]
    out += ['];', '', '/// Each ore of ours: its id, and where its stone and its ore stand in the lists above.',
            '#[rustfmt::skip]', 'pub const PAIRS: &[(&str, usize, usize)] = &[']
    stones, ores = [s[0] for s in STONES.values()], list(ORES)
    out += ['    ("%s", %d, %d),' % (OURS + name, stones.index(on), ores.index(ore)) for name, on, ore, _ in PAIRS]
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
