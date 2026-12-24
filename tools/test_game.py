"""Check the ores in a running game against the game's own.

Start the game first, with a control socket and cheats, then:
    py -3 tools/test_game.py <horizon-ctl> <socket> [part ...]

`drops` mines every ore with a plain pickaxe, with Silk Touch and with a stick, and counts items and
experience. `looks` compares pictures of every ore with the game's ore and the bare stone (needs Pillow
and a 1280x720 window). All when none is named. Parts can run at the same time in clients of their own;
`drops:1/3` is the first third of the ores, `drops:cinnabar` those with that in their name.
`redstone` steps on, clicks and hits the redstone ores and compares their light with the game's. Only when named.
`settings:off` turns every setting off on the mod's page, `settings:most` moves the sliders and geology up, for
chunks made after that (compare them with compare_worlds.py). Only when named, on a fresh game.
"""
import json
import os
import re
import subprocess
import sys
import tempfile
import time

CTL, SOCKET = sys.argv[1:3]
PARTS = {part.split(':')[0]: part.partition(':')[2] or '1/1' for part in sys.argv[3:] or ['drops', 'looks']}
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build import ORES, OURS, PAIRS, STONES  # noqa: E402

# What an ore gives: the item, how many at most without Fortune, the least and most experience of one, and
# whether a stick is enough.
GIVES = {
    'coal': ('coal', 1, 0, 2), 'iron': ('raw_iron', 1, 0, 0), 'copper': ('raw_copper', 5, 0, 0),
    'gold': ('raw_gold', 1, 0, 0), 'lapis': ('lapis_lazuli', 9, 2, 5), 'diamond': ('diamond', 1, 3, 7),
    'emerald': ('emerald', 1, 3, 7), 'redstone': ('redstone', 5, 1, 5), 'nether_gold': ('gold_nugget', 6, 0, 1),
    'nether_quartz': ('quartz', 1, 2, 5),
}
ROUNDS = 5
failed = []


def share(part):
    """The ores this run tests: all, one share of them, or those a word names."""
    if '/' not in PARTS[part]:
        return [pair for pair in PAIRS if PARTS[part] in pair[0]]
    number, of = map(int, PARTS[part].split('/'))
    return PAIRS[number - 1::of]


def ctl(*words):
    done = subprocess.run([CTL, '--socket', SOCKET, *map(str, words)], capture_output=True, timeout=60)
    reply = json.loads(done.stdout or done.stderr)
    if 'error' in reply:
        raise SystemExit('%s: %s' % (' '.join(map(str, words)), reply['error']))
    return reply


def run(*lines):
    for line in lines:
        ctl('command', line)


def check(name, good, seen=''):
    if not good:
        failed.append(name)
        print('FAIL %s %s' % (name, seen), flush=True)


def room():
    """A stone floor in the air, with the player on it."""
    run('gamerule send_command_feedback false', 'gamerule spawn_mobs false', 'gamerule advance_time false', 'time set noon',
        'difficulty peaceful', 'forceload add -16 -16 15 15', 'gamemode creative', 'tp @s 0.5 201 0.5')
    ctl('wait', 40)
    run('fill -8 200 -8 8 200 8 stone', 'fill -8 201 -8 8 207 8 air', 'tp @s 0.5 201 0.5 0 0', 'clear @s')
    ctl('wait', 5)


def mine(block, tool):
    """The items and the experience one block gives."""
    run('clear @s', 'kill @e[type=experience_orb,distance=..16]', 'kill @e[type=item,distance=..16]', 'experience set @s 0 points', 'experience set @s 0 levels',
        'item replace entity @s weapon.mainhand with ' + tool, 'setblock 0 202 2 ' + block)
    ctl('wait', 2)
    dug = ctl('break', 0, 202, 2)
    if dug.get('block') not in (None, 'minecraft:air'):
        return None, dug
    run('tp @e[type=item,distance=..16] @s', 'tp @e[type=experience_orb,distance=..16] @s')
    ctl('wait', 6)  # 30 ticks: the game runs at five times its speed here.
    items = {name: count for name, count in ctl('inventory')['counts'].items() if name != 'minecraft:' + tool.split('[')[0]}
    return items, ctl('state')['player']['xp']


def points(xp):
    """Experience as points, from the level and the part of the next one."""
    level = xp['level']
    return sum(7 + 2 * i for i in range(level)) + round(xp['progress'] * (7 + 2 * level))


if 'drops' in PARTS:
    room()
    run('gamemode survival', 'effect give @s haste infinite 255 true', 'effect give @s resistance infinite 4 true', 'tick rate 100')
    for name, _, ore, _ in share('drops'):
        ours, (item, most, low, high) = OURS + name, GIVES[ore]
        counts, gained = [], []
        for _ in range(ROUNDS if high else 2):
            items, xp = mine(ours, 'netherite_pickaxe')
            check(name + ': plain gives the usual item', items and list(items) == ['minecraft:' + item], (items, xp))
            counts.append(sum((items or {}).values()))
            gained.append(points(xp))
        check(name + ': as many as usual', 1 <= min(counts) and max(counts) <= most, counts)
        check(name + ': experience', low * len(gained) <= sum(gained) <= high * len(gained), gained)
        items, xp = mine(ours, "netherite_pickaxe[enchantments={'minecraft:silk_touch':1}]")
        check(name + ': Silk Touch gives the block', items == {ours: 1} and points(xp) == 0, (items, xp))
        items, xp = mine(ours, 'stick')
        check(name + ': a stick gives nothing', items == {} and points(xp) == 0, (items, xp))
        print('     %s: %s, experience %s' % (name, counts, gained), flush=True)
    run('effect clear @s', 'gamemode creative', 'tick rate 20')


# Where the camera stands to see one side of the block at 0, 202, 3 filling the middle of the picture.
VIEWS = {'north': (0.5, 202.5, 1.6, 0, 0), 'south': (0.5, 202.5, 5.4, 180, 0), 'west': (-1.4, 202.5, 3.5, -90, 0),
         'east': (2.4, 202.5, 3.5, 90, 0), 'up': (0.5, 204.4, 3.5, 0, 90), 'down': (0.5, 200.6, 3.5, 0, -90)}


def picture(block, view):
    """The colours of the 16 by 16 pixels of one side, from the middle of each."""
    from PIL import Image
    run('setblock 0 202 3 ' + block)
    ctl('camera', 'pose', *VIEWS[view], '--fov', 50)
    path = os.path.join(tempfile.gettempdir(), 'so-test-%d.png' % os.getpid())
    # The side is one block, 1.4 blocks away.
    half = 360 * .5 / (1.4 * 0.46630766)
    before = None
    for _ in range(12):
        ctl('wait', 3)
        ctl('screenshot', path)
        with Image.open(path) as image:
            image = image.convert('RGB')
        now = [[image.getpixel((round(640 + half * ((x + .5) / 8 - 1)), round(360 + half * ((y + .5) / 8 - 1))))
                for x in range(16)] for y in range(16)]
        # A changed block takes a moment to show: wait for two pictures alike.
        if now == before:
            break
        before = now
    os.remove(path)
    return now


def near(a, b):
    return all(abs(p - q) <= 6 for p, q in zip(a, b))


if 'looks' in PARTS:
    room()
    run('fill -8 200 -8 8 200 8 air', 'setblock 0 200 0 barrier', 'item replace entity @s weapon.mainhand with air')
    ctl('options-set', 'tutorialStep', 'none')
    ctl('options-set', 'chatVisibility', 2)  # Messages would lie over the picture.
    ctl('wait', 40)  # The light of a redstone ore from an earlier part may still be fading.
    seen = {}
    for name, stone, ore, _ in share('looks'):
        for view in VIEWS:
            for block in ('minecraft:' + ORES[ore][1][0], STONES[stone][0]):
                if (block, view) not in seen:
                    seen[block, view] = picture(block, view)
            mine_, usual, bare = picture(OURS + name, view), seen['minecraft:' + ORES[ore][1][0], view], seen[STONES[stone][0], view]
            specks = sum(near(mine_[y][x], usual[y][x]) and not near(mine_[y][x], bare[y][x]) for y in range(16) for x in range(16))
            rock = sum(near(mine_[y][x], bare[y][x]) for y in range(16) for x in range(16))
            print('     %s %s: %d specks, %d stone' % (name, view, specks, rock), flush=True)
            check('%s %s: ore on its stone' % (name, view), specks + rock == 256 and specks >= 30, (specks, rock))
    ctl('camera', 'off')

if 'redstone' in PARTS:
    room()
    run('gamerule random_tick_speed 0', 'item replace entity @s weapon.mainhand with air')

    def lit(at):
        return 'lit=true' in ctl('block', *at)['state']

    def light(at):
        """The block light over it."""
        above = at[0], at[1] + 1, at[2]
        return int(ctl('light', *above, *above)['block'], 16)

    seen = {}
    for block in ['minecraft:redstone_ore'] + [OURS + name for name, _, ore, _ in PAIRS if ore == 'redstone']:
        floor, wall, was = (0, 200, 1), (0, 202, 2), []
        for touch in ('nothing', 'step', 'click', 'hit'):
            run('tp @s 0.5 201 -1.5 0 0', 'setblock %d %d %d air' % wall, 'setblock %d %d %d %s' % (*floor, 'stone' if touch in ('click', 'hit') else block))
            at = floor
            if touch in ('click', 'hit'):
                at = wall
                run('setblock %d %d %d %s' % (*wall, block))
            ctl('wait', 4)
            if touch == 'step':
                run('tp @s 0.5 201 1.2 0 0')
                ctl('move', 'forward', 0.1)
            elif touch == 'click':
                ctl('interact', *at)
            elif touch == 'hit':
                run('gamemode survival')
                ctl('look-at', 'block', *at)
                ctl('attack')
            ctl('wait', 4)
            was.append((touch, lit(at), light(at)))
            run('gamemode creative')
        run('gamerule random_tick_speed 1000')
        ctl('wait', 20)
        was.append(('later', lit(at), light(at)))
        run('gamerule random_tick_speed 0')
        seen[block] = was
        print('     %s: %s' % (block, was), flush=True)
        check(block + ': lights as the game\'s', was == seen['minecraft:redstone_ore'], was)
    check('redstone: lit by each touch, then out', [w[1] for w in was] == [False, True, True, True, False], was)

# The settings' labels on the page start with these. All switches but the last start on.
SWITCHES = ('Granite', 'Diorite', 'Andesite', 'Tuff', 'Dripstone', 'Lush Caves', 'Sulfur Caves', 'Geology')
SLIDERS = ('Basalt and blackstone', 'Cinnabar')


def widgets():
    time.sleep(0.25)  # `wait` counts ticks, and there are none while the options are open.
    return {w['id']: w for w in ctl('ui')['widgets'] if w['kind'] in ('slider', 'button') and w.get('label')}


if 'settings' in PARTS:
    most = PARTS['settings'] == 'most'
    wanted = {**{name: None for name in (SWITCHES[-1:] if most else SWITCHES[:-1])}, **{name: int(most) for name in SLIDERS}}
    for step in (('options', 'mods'), ('click', 'seamless-ores'), ('click', 'config')):
        ctl(*step)
        time.sleep(0.25)
    labels = {}
    for _ in range(20):
        page = widgets()
        labels.update({name: w['label'] for name, w in page.items() if ': ' in w['label']})
        for name, w in page.items():
            for want in [want for want in wanted if w['label'].startswith(want) and w['bounds'][1] < 190]:
                value = wanted.pop(want)
                ctl('click', name) if value is None else ctl('set', name, value)
                labels[name] = widgets()[name]['label']
        ctl('scroll-at', 200, 120, -3)
        if widgets().keys() == page.keys():
            break
    ctl('click', 'done')
    for _ in range(5):
        if ctl('ui')['screen'] == 'playing':
            break
        ctl('key', 'esc', 'tap')
        time.sleep(0.25)
    print('     ' + '; '.join(labels.values()))
    check('settings: ten, each with a text', len(labels) == 10 and not wanted and 'seamlessores' not in ''.join(labels.values()), wanted)

print('FAILED: %d' % len(failed) if failed else 'every part passed')
sys.exit(bool(failed))
