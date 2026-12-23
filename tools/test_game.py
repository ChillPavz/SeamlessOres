"""Check the ores in a running game against the game's own.

Start the game first, with a control socket and cheats, then:
    py -3 tools/test_game.py <horizon-ctl> <socket> [part ...]

`drops` mines every ore with a plain pickaxe, with Silk Touch and with a stick, and counts items and
experience. `looks` compares pictures of every ore with the game's ore and the bare stone (needs Pillow
and a 1280x720 window). All when none is named. Parts can run at the same time in clients of their own.
"""
import json
import os
import re
import subprocess
import sys
import tempfile

CTL, SOCKET = sys.argv[1:3]
PARTS = sys.argv[3:] or ['drops', 'looks']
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
    ctl('wait', 25)
    items = {name: count for name, count in ctl('inventory')['counts'].items() if name != 'minecraft:' + tool.split('[')[0]}
    return items, ctl('state')['player']['xp']


def points(xp):
    """Experience as points, from the level and the part of the next one."""
    level = xp['level']
    return sum(7 + 2 * i for i in range(level)) + round(xp['progress'] * (7 + 2 * level))


if 'drops' in PARTS:
    room()
    run('gamemode survival', 'effect give @s haste infinite 255 true', 'effect give @s resistance infinite 4 true')
    for name, _, ore, _ in PAIRS:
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
    run('effect clear @s', 'gamemode creative')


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
    for name, stone, ore, _ in PAIRS:
        for view in VIEWS:
            mine_, usual, bare = (picture(b, view) for b in (OURS + name, 'minecraft:' + ORES[ore][1][0], STONES[stone][0]))
            specks = sum(near(mine_[y][x], usual[y][x]) and not near(mine_[y][x], bare[y][x]) for y in range(16) for x in range(16))
            rock = sum(near(mine_[y][x], bare[y][x]) for y in range(16) for x in range(16))
            print('     %s %s: %d specks, %d stone' % (name, view, specks, rock), flush=True)
            check('%s %s: ore on its stone' % (name, view), specks + rock == 256 and specks >= 30, (specks, rock))
    ctl('camera', 'off')

print('FAILED: %d' % len(failed) if failed else 'every part passed')
sys.exit(bool(failed))
