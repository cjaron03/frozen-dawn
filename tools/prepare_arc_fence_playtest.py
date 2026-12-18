#!/usr/bin/env python3
"""Prepare a fresh Arc Fence Check lab from generator metadata only; never overwrite a save.

Creative, at midnight, with three stations, each a gold block with the view south (+Z):
- **The ring.** A base ringed by a two-high fence with posts every 5 blocks, on one prelinked core. Zombies are released
  inside it, and an Architect is spawned outside it.
- **The wet span.** A live span with a basin of water beside it, next to a dry twin.
- **The snow span.** A span in a snowy plain, with a Resistive Heater 3 blocks off that starts switched off.

Advancements are filtered as in every generated playtest world.
"""
import argparse
import fcntl
import gzip
import io
import json
from pathlib import Path

import prepare_blind_architect_playtest as nbt
from prepare_hearthstone_playtest import as_long
from prepare_power_network_playtest import prepare, pack_only

TITLE = 'Arc Fence Check'
NS = 'arc_fence_check'
PACK = 'arc-fence-check'
GUARD = 'execute unless score #built arcfence matches 1 run return 0'
Y = 65

# The ring: x -10..10, z 10..30, posts every 5 blocks, two high.
X0, X1, Z0, Z1, STEP = -10, 10, 10, 30, 5
RING_CORE = (0, Y, 20)
# The wet span (posts 28 and 33) and its dry twin (36 and 41), on z 20.
WET_CORE = (34, Y, 26)
WET_POSTS = [(28, Y, 20), (33, Y, 20), (36, Y, 20), (41, Y, 20)]
WATER = (30, Y, 21)
# The snow span, posts 58 and 63 on z 20, its heater 3 blocks south.
SNOW_CORE = (60, Y, 28)
SNOW_POSTS = [(58, Y, 20), (63, Y, 20)]
HEATER = (60, Y, 23)

SIDES = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0)}


def add(p, d):
    return tuple(a + b for a, b in zip(p, d))


def pos(p):
    return ' '.join(map(str, p))


def tell(text, function=None):
    value = {'text': text, 'color': 'aqua'}
    if function:
        value['clickEvent'] = {'action': 'run_command', 'value': '/function '+NS+':'+function}
    return 'tellraw @s '+json.dumps(value)


def ring():
    """Posts and wire of the ring, both rows."""
    edge = {(x, z) for x in range(X0, X1 + 1) for z in (Z0, Z1)} | {(x, z) for z in range(Z0, Z1 + 1) for x in (X0, X1)}
    posts, wires = set(), set()
    for y in (Y, Y + 1):
        for x, z in edge:
            corner = (x - X0) % STEP == 0 and (z - Z0) % STEP == 0
            (posts if corner else wires).add((x, y, z))
    return posts, wires


def line(posts_at):
    """A one-high straight span along x between each pair of posts."""
    posts, wires = set(posts_at), set()
    for a, b in zip(posts_at[::2], posts_at[1::2]):
        wires.update((x, a[1], a[2]) for x in range(a[0] + 1, b[0]))
    return posts, wires


def fence_blocks(posts, wires):
    """setblock lines with explicit connections, so every strand has its full collision from the start."""
    lines = []
    for p in sorted(posts):
        state = {side: str(add(p, d) in wires).lower() for side, d in SIDES.items()}
        state['up'] = str(add(p, (0, 1, 0)) in posts).lower()
        state['down'] = str(add(p, (0, -1, 0)) in posts).lower()
        lines.append(f'setblock {pos(p)} frozendawn:arc_fence_post[{",".join(f"{k}={v}" for k, v in state.items())}]')
    for p in sorted(wires):
        state = {side: str(add(p, d) in wires or add(p, d) in posts).lower() for side, d in SIDES.items()}
        lines.append(f'setblock {pos(p)} frozendawn:arc_fence_wire[{",".join(f"{k}={v}" for k, v in state.items())}]')
    return lines


def lower_posts():
    return sorted(p for p in ring()[0] if p[1] == Y)


def links():
    return ([(RING_CORE, p) for p in lower_posts()] + [(WET_CORE, p) for p in WET_POSTS]
            + [(SNOW_CORE, p) for p in SNOW_POSTS] + [(SNOW_CORE, HEATER)])


def zombies():
    spots = [(-5.5, 15.5), (5.5, 15.5), (-5.5, 25.5), (5.5, 25.5)]
    return ['kill @e[tag=arc_zombie]'] + [
        f'summon minecraft:zombie {x} {Y} {z} {{Tags:["arc_zombie"],PersistenceRequired:1b,CanPickUpLoot:0b}}' for x, z in spots]


def scripts():
    ring_posts, ring_wires = ring()
    wet_posts, wet_wires = line(WET_POSTS)
    snow_posts, snow_wires = line(SNOW_POSTS)
    setup = ['execute unless score #built arcfence matches -1 run return 0',
             'scoreboard players set #built arcfence -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false',
             'gamerule doWeatherCycle false', 'gamerule keepInventory true', 'gamerule announceAdvancements false',
             'gamerule sendCommandFeedback false', 'gamerule commandBlockOutput false',
             'time set midnight', 'weather clear',
             'fill -24 64 -8 72 64 40 minecraft:smooth_stone',
             # The ring, its core in the middle at 60% (12 kW) for sixteen 500 W posts and the shocks.
             f'setblock {pos(RING_CORE)} frozendawn:geothermal_core{{HeatShare:0,PowerShare:60,HeatBalance:0d}}',
             *fence_blocks(ring_posts, ring_wires),
             # The wet span and its dry twin on one core at 20% (4 kW); water in a stone basin against the wet one.
             f'setblock {pos(WET_CORE)} frozendawn:geothermal_core{{HeatShare:0,PowerShare:20,HeatBalance:0d}}',
             *fence_blocks(wet_posts, wet_wires),
             f'setblock {pos(add(WATER, (-1, 0, 0)))} minecraft:stone', f'setblock {pos(add(WATER, (1, 0, 0)))} minecraft:stone',
             f'setblock {pos(add(WATER, (0, 0, 1)))} minecraft:stone', f'setblock {pos(WATER)} minecraft:water',
             # The snow span in a snowy plain, its heater switched off (limit 0) on the same core.
             'fillbiome 50 56 -8 72 88 40 minecraft:snowy_plains',
             f'setblock {pos(SNOW_CORE)} frozendawn:geothermal_core{{HeatShare:0,PowerShare:20,HeatBalance:0d}}',
             *fence_blocks(snow_posts, snow_wires),
             f'setblock {pos(HEATER)} frozendawn:resistive_heater[facing=north]{{PowerLimitWatts:0}}',
             *(f'setblock {x} 64 {z} minecraft:gold_block' for x, z in ((0, 2), (34, 14), (60, 14))),
             'clear @s', 'function '+NS+':kit',
             'setworldspawn 0 65 2', 'spawnpoint @s 0 65 2', 'tp @s 0.5 65 2.5 0 0',
             'scoreboard players set #built arcfence 1', 'function '+NS+':controls', 'return 1']
    result = {
        'load': 'scoreboard objectives add arcfence dummy\nexecute unless score #built arcfence matches -2..1 run scoreboard players set #built arcfence 0\nexecute if score #built arcfence matches 1 as @a run function '+NS+':controls',
        'bootstrap': '\n'.join(['execute unless score #built arcfence matches 0 run return 0',
                               'forceload add -24 -8 72 40', 'scoreboard players set #built arcfence -1', 'return 1']),
        'tick': '\n'.join(['execute if score #built arcfence matches 0 as @a[limit=1] run function '+NS+':bootstrap',
                          'execute if score #built arcfence matches -1 if loaded -24 65 -8 if loaded 72 65 40 as @a[limit=1] run function '+NS+':setup']),
        'setup': '\n'.join(setup),
        'controls': '\n'.join([GUARD,
            tell('ARC FENCE CHECK: Creative, midnight. Creative players are never shocked: switch to Survival to touch the wire.'),
            tell('[Ring]', 'ring'), tell('[Wet span]', 'wet'), tell('[Snow span]', 'snow'),
            tell('[Release zombies]', 'release'), tell('[Clear zombies]', 'clear_zombies'),
            tell('[Architect at the wire]', 'architect_wire'), tell('[Architect outside]', 'architect_outside'),
            tell('[Clear Architects]', 'clear_architects'),
            tell('[Survival]', 'survival'), tell('[Creative]', 'creative'),
            tell('[Flood]', 'flood'), tell('[Drain]', 'drain'),
            tell('[Snow on]', 'snow_on'), tell('[Snow off]', 'snow_off'), tell('[Fast ice]', 'fast_ice'), tell('[Normal ice]', 'normal_ice'),
            tell('[Heater on]', 'heater_on'), tell('[Heater off]', 'heater_off'), tell('[Kit]', 'kit'), 'return 1']),
        'release': '\n'.join([GUARD, *zombies(), tell('Four zombies inside the ring.'), 'return 1']),
        'clear_zombies': '\n'.join([GUARD, 'kill @e[tag=arc_zombie]', tell('Zombies gone.'), 'return 1']),
        # Touching the north side's live wire between the posts at x 0 and 5: shocked and stunned at once.
        'architect_wire': '\n'.join([GUARD, 'kill @e[tag=arc_architect]',
            f'summon frozendawn:architect 2.5 {Y} 10.1175 {{Tags:["arc_architect"],PersistenceRequired:1b,Rotation:[0f,0f]}}',
            tell('An Architect against the north wire: it should freeze for 2 seconds, then move.'), 'return 1']),
        'architect_outside': '\n'.join([GUARD, 'kill @e[tag=arc_architect]',
            f'summon frozendawn:architect 0.5 {Y} -4.5 {{Tags:["arc_architect"],PersistenceRequired:1b,Rotation:[0f,0f]}}',
            tell('An Architect north of the ring, behind you, left to its own devices.'), 'return 1']),
        'clear_architects': '\n'.join([GUARD, 'kill @e[tag=arc_architect]', tell('Architects gone.'), 'return 1']),
        'survival': '\n'.join([GUARD, 'gamemode survival @s', 'effect give @s minecraft:instant_health 1 4 true',
                               tell('Survival: the wire shocks you now.'), 'return 1']),
        'creative': '\n'.join([GUARD, 'gamemode creative @s', tell('Creative.'), 'return 1']),
        'flood': '\n'.join([GUARD, f'setblock {pos(WATER)} minecraft:water', tell('Water beside the wet span: it shorts and goes dead.'), 'return 1']),
        'drain': '\n'.join([GUARD, f'setblock {pos(WATER)} minecraft:air', tell('Drained: the wet span comes back live at the next second.'), 'return 1']),
        'snow_on': '\n'.join([GUARD, 'weather rain', tell('It snows on the snow span (and rains elsewhere).'), 'return 1']),
        'snow_off': '\n'.join([GUARD, 'weather clear', tell('Clear.'), 'return 1']),
        'fast_ice': '\n'.join([GUARD, 'gamerule randomTickSpeed 300', tell('Random ticks x100: ice builds in seconds.'), 'return 1']),
        'normal_ice': '\n'.join([GUARD, 'gamerule randomTickSpeed 3', tell('Random ticks normal: about 3 to 4 minutes to a full sheet.'), 'return 1']),
        'heater_on': '\n'.join([GUARD, f'data merge block {pos(HEATER)} {{PowerLimitWatts:5000}}',
                                tell('Heater on: it draws 1 kW to de-ice and clears the wire a step at a time.'), 'return 1']),
        'heater_off': '\n'.join([GUARD, f'data merge block {pos(HEATER)} {{PowerLimitWatts:0}}', tell('Heater off.'), 'return 1']),
        'kit': '\n'.join([GUARD, 'give @s frozendawn:arc_fence_post 16', 'give @s frozendawn:arc_fence_wire 64',
                          'give @s frozendawn:conduit_binder', 'give @s minecraft:iron_pickaxe', 'give @s minecraft:water_bucket',
                          'give @s frozendawn:power_monitor', 'return 1'])}
    views = {
        'ring': ((0.5, Y, 2.5), ['A base ringed by a two-high Arc Fence, posts every 5 blocks, one core in the middle at 12 kW.',
                                 'Live: the post insulators glow pale cyan, and the wire hums within 8 blocks and crackles now and then.',
                                 'Click [Release zombies], then [Survival] and stand by the fence: they press against it and are zapped back, slowed.',
                                 'Walk into the wire yourself in Survival: 4 damage, a shove back, Slowness II for 3 seconds.',
                                 '[Architect at the wire] spawns one touching the north wire: it freezes 2 seconds. [Architect outside] lets one find the fence itself.']),
        'wet': ((34.5, Y, 14.5), ['Two spans on one core: the left one has water in the basin behind it and is dead (no glow, no hum); the right one is dry and live.',
                                  'Click [Drain]: the left span comes live. [Flood]: it dies again.']),
        'snow': ((60.5, Y, 14.5), ['A live span in a snowy plain; the Resistive Heater behind it is switched off.',
                                   'Click [Snow on] and [Fast ice]: the wire gains rime, then a sheath with icicles, then a full sheet, which shorts it dead.',
                                   'A pickaxe or shovel knocks the ice off (shocking you in Survival if the wire is live).',
                                   'Click [Heater on]: it lights, draws 1 kW, and clears the ice a step at a time, then keeps the wire clear in the snow.',
                                   'Click [Normal ice] and [Snow off] when done.']),
    }
    for name, (position, lines) in views.items():
        result[name] = '\n'.join([GUARD, 'tp @s '+pos(position)+' 0 0',
                                  *(tell(text) for text in lines), tell('[Lab menu]', 'controls'), 'return 1'])
    return result


def prepare_world(source, destination, title=TITLE):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source, destination, title=title, namespace=NS, pack=PACK, build_scripts=scripts, surface=64, structures=False)
    # Lock the difficulty the shared lab chose, and give the save the empty dragon fight the client logs as missing.
    level = destination/'level.dat'; stream = io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1) == b'\x0a'; nbt.string(stream); root = nbt.read(stream, 10)
    data = root['Data'][1]
    data.update({'DifficultyLocked': (1, 1), 'DragonFight': (10, {}), 'SpawnX': (3, 0), 'SpawnY': (3, 65), 'SpawnZ': (3, 2)})
    version = data['DataVersion']
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    entries = [{'a': (4, as_long(*a)), 'b': (4, as_long(*b))} for a, b in links()]
    network = {'data': (10, {'version': (3, 1), 'links': (9, (10, entries))}), 'DataVersion': version}
    (destination/'data/frozendawn_power_network.dat').write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, network)))
    report = destination/'preparation.json'; info = json.loads(report.read_text())
    info.update({'mode': 'Creative, midnight', 'prelinked': len(entries),
                 'fixtures': 'two-high fence ring with posts every 5 blocks on a 12 kW core, zombies and Architects on buttons; '
                             'a wet span with a water basin and its dry twin; a snowy-plains span with a switched-off heater, '
                             'snow and fast random ticks on buttons'})
    report.write_text(json.dumps(info, indent=2)+'\n')
    print(destination.resolve())


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path); parser.add_argument('--destination', type=Path)
    parser.add_argument('--pack-only', type=Path); parser.add_argument('--title', default=TITLE)
    args = parser.parse_args()
    if args.pack_only: pack_only(args.pack_only, title=TITLE, namespace=NS, build_scripts=scripts)
    elif args.source and args.destination: prepare_world(args.source, args.destination, args.title)
    else: parser.error('Use --source/--destination or --pack-only')
