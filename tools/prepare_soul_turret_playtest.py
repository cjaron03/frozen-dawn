#!/usr/bin/env python3
"""Prepare a fresh Soul Turret Check lab from generator metadata only; never overwrite a save.

Creative, at midnight: a small base and five lanes. A soul turret is a Sweep Turret with Sensors II and an Architect Soul,
whose gun leaves its box to fire over or around what stands between it and a monster.
- **The base.** The fenced yard and house of the Defense Touches lab, with a second CFU-7 in the yard, so the grid can pay
  the 170 kW a full fit and a soul draw while firing. The turret stands on the ground behind a 2-high wall, cooled.
  Husks and one or three Architects are on buttons. This is the station for whether a determined attack still beats it.
- **The lanes** run on two Geothermal Cores and two banks refilled every ten seconds, so power decides nothing unless the lane says so.
- **Wall:** a floor turret behind a 2-high wall. The grid can be starved, half of the wall can be raised with a second husk
  behind it, and a block can be put in the gun's way.
- **Pillar:** a wall turret beside a pillar, which slides out sideways from its wall.
- **Ceiling:** the wall lane again with a low ceiling over the turret, which a button takes away.
- **Asleep:** the wall lane again with Sensors I, so the soul sleeps and the gun stays in.
- **Pen:** animals and villagers, with a husk among them on a button.
The husks have 400 health and stand still. Data merges fit and reset the turrets; what the gun does is the mod's own.

Advancements are filtered as in every generated playtest world.
"""
import argparse
import fcntl
import gzip
import io
import json
from pathlib import Path

import prepare_blind_architect_playtest as nbt
import prepare_defense_touches_playtest as base
from prepare_defense_touches_playtest import Y, bank_items, pos
from prepare_hearthstone_playtest import RODS, as_long
from prepare_power_network_playtest import prepare, pack_only

TITLE = 'Soul Turret Check'
NS = 'soul_turret_check'
PACK = 'soul-turret-check'
OBJ = 'soulturret'
GUARD = f'execute unless score #built {OBJ} matches 1 run return 0'

NAMES = {'wall': 'Behind a wall', 'pillar': 'Beside a pillar', 'ceiling': 'Under a ceiling', 'asleep': 'A sleeping soul', 'pen': 'The pen'}
LANES = list(NAMES)
KINDS = ('beam', 'sensor', 'mount')
FULL = (2, 2, 2)
# What each lane's turret holds beside the soul. The pillar lane's hangs on a wall.
FITS = {lane: (0, 1 if lane == 'asleep' else 2, 0) for lane in LANES}
SPACING, TURRET_Z, COVER_Z, HUSK_Z = 48, 20, 17, 12
X_MIN, X_MAX, Z_MIN, Z_MAX = -24, SPACING * len(LANES) + 24, -24, 44
ARCHITECT, HUSK, BASE_MOB, HERD = 'soulturret_architect', 'soulturret_husk', 'soulturret_base', 'soulturret_herd'


def tell(text, function=None):
    value = {'text': text, 'color': 'aqua'}
    if function:
        value['clickEvent'] = {'action': 'run_command', 'value': f'/function {NS}:{function}'}
    return 'tellraw @s '+json.dumps(value)


def button(*lines):
    return '\n'.join([GUARD, *lines, 'return 1'])


def middle(lane): return SPACING * (1 + LANES.index(lane))
def at(lane, dx, dy, z): return middle(lane) + dx, Y + dy, z
def turret(lane): return at(lane, 0, 2 if lane == 'pillar' else 0, TURRET_Z)
def cores(lane): return [at(lane, dx, 0, 26) for dx in (6, 9)]
def banks(lane): return [at(lane, dx, 0, 25) for dx in (6, 9)]


def turret_state(fit):
    items = [f'{{Slot:{slot}b,id:"frozendawn:turret_{kind}_module",count:{count}}}' for slot, (kind, count) in enumerate(zip(KINDS, fit)) if count]
    items.append('{Slot:3b,id:"frozendawn:architect_soul",count:1}')
    return f'{{armed:1b,cutoff:1b,wear:0,heat:0d,lockout:0,modules:{{Items:[{",".join(items)}]}}}}'


def place_turret(p, fit, face='floor'):
    # Placed as if by the player, so its kills are theirs.
    return [f'setblock {pos(p)} frozendawn:sweep_turret[face={face},facing=north]{turret_state(fit)}',
            f'data modify block {pos(p)} placer set from entity @s UUID', f'data merge block {pos(p)} {{placer_name:"Dev"}}']


def cover(lane):
    """What stands between the turret and its husk, as it was at the start."""
    x, stone = middle(lane), 'minecraft:stone_bricks'
    if lane in ('wall', 'ceiling', 'asleep'):
        low = [f'fill {x - 5} {Y} {COVER_Z} {x + 5} {Y + 1} {COVER_Z} {stone}', f'fill {x - 5} {Y + 2} {COVER_Z} {x + 5} {Y + 4} {COVER_Z} minecraft:air',
               f'fill {x} {Y + 1} {TURRET_Z} {x} {Y + 6} {TURRET_Z} minecraft:air']
        roof = [f'fill {x - 2} {Y + 2} {TURRET_Z - 1} {x + 2} {Y + 2} {TURRET_Z + 2} {stone}', *(f'fill {x + dx} {Y} {TURRET_Z + 2} {x + dx} {Y + 1} {TURRET_Z + 2} {stone}' for dx in (-2, 2))]
        return low + (roof if lane == 'ceiling' else [])
    if lane == 'pillar':
        return [f'fill {x - 3} {Y} {TURRET_Z + 1} {x + 3} {Y + 4} {TURRET_Z + 1} {stone}', f'fill {x + 2} {Y} {COVER_Z} {x + 2} {Y + 4} {TURRET_Z} {stone}']
    return [f'fill {x - 6} {Y} 5 {x + 6} {Y} 14 minecraft:oak_fence', f'fill {x - 5} {Y} 6 {x + 5} {Y} 13 minecraft:air']


# Where the owner stands for each lane, and the way they look.
VIEWS = {lane: (3, 28, 180) for lane in LANES} | {'pillar': (-9, 14, -55)}


def lane_blocks(lane):
    dx, z, _ = VIEWS[lane]
    return [*cover(lane), *place_turret(turret(lane), FITS[lane], 'wall' if lane == 'pillar' else 'floor'),
            *(f'setblock {pos(p)} frozendawn:geothermal_core{{PowerShare:100,HeatShare:0}}' for p in cores(lane)),
            *(f'setblock {pos(p)} frozendawn:battery_bank{{Items:{bank_items()}}}' for p in banks(lane)),
            f'setblock {middle(lane) + dx} 64 {z} minecraft:gold_block']


# The base's turret stands on the ground, with a wall between it and the fence.
GUN, GUN_PORT, GUN_RADIATORS = (-5, Y, 14), (-5, Y, 15), [(-8, Y, 15), (-8, Y, 17)]
# With the house's eight, enough for all four rods.
MORE_RADIATORS = [(x, Y + 5, 26) for x in (-4, -2, 2, 4)]
CORE2, REACTOR2, PORTS2 = (8, Y + 1, 23), (8, Y + 1, 22), ((7, Y + 1, 23), (9, Y + 1, 23))
RADIATORS2 = [(x, Y, z) for x in (7, 9) for z in (12, 14, 16, 18, 26, 28)]


def base_cover():
    x, _, z = GUN
    return f'fill {x - 3} {Y} {z - 2} {x + 3} {Y + 1} {z - 2} minecraft:stone_bricks'


def base_blocks():
    x, y, z = CORE2
    return [*(line for line in base.house() if 'large_power_relay' not in line), *base.yard_blocks(),
            f'fill {x - 1} {y - 1} {z - 1} {x + 1} {y + 1} {z + 1} frozendawn:reactor_casing',
            f'setblock {pos(CORE2)} frozendawn:reactor_core', f'setblock {x} {y + 1} {z} frozendawn:control_rod_drive',
            *(f'setblock {pos(p)} frozendawn:coolant_port' for p in PORTS2),
            f'setblock {pos(REACTOR2)} frozendawn:reactor_controller[facing=north]{RODS[:-1]},{base.core_state(True)}}}',
            *(f'setblock {pos(p)} frozendawn:reactor_radiator' for p in (*MORE_RADIATORS, *RADIATORS2, *GUN_RADIATORS)),
            base_cover(), *place_turret(GUN, FULL), f'setblock {pos(GUN_PORT)} frozendawn:coolant_port', 'setblock 0 64 2 minecraft:gold_block']


def base_links():
    skip = {base.RELAY, base.FAULT_RELAY, base.ICARUS_RELAY, base.ICARUS_PORT}
    return ([(a, b) for a, b in base.links() if not {a, b} & skip] + [(base.BANK, GUN), (base.BANK, REACTOR2)]
            + [(base.PORTS[r[0] > 0], r) for r in MORE_RADIATORS] + [(PORTS2[r[0] > 8], r) for r in RADIATORS2]
            + [(GUN_PORT, r) for r in GUN_RADIATORS])


def links():
    out = base_links()
    for lane in LANES:
        first, second = cores(lane)
        out += [(first, p) for p in (second, turret(lane), *banks(lane))]
    return out


def fill_bank(p, items=None):
    return f'data merge block {pos(p)} {{Items:{items or bank_items()}}}'


def kill_husk(lane): return f'kill @e[tag={HUSK}_{lane}]'


def husk(lane, dx=None):
    dx = dx if dx is not None else 5 if lane == 'pillar' else 0
    return (f'summon minecraft:husk {middle(lane) + dx + 0.5} {Y} {(10 if lane == "pen" else HUSK_Z) + 0.5} {{Tags:["{HUSK}","{HUSK}_{lane}"],NoAI:1b,PersistenceRequired:1b,'
            'CanPickUpLoot:0b,attributes:[{id:"minecraft:generic.max_health",base:400d}],Health:400f}')


def herd():
    x = middle('pen')
    return [f'kill @e[tag={HERD}]',
            *(f'summon minecraft:{kind} {x + dx + 0.5} {Y} {z + 0.5} {{Tags:["{HERD}"],PersistenceRequired:1b}}'
              for kind, dx, z in (('cow', -4, 7), ('sheep', -2, 12), ('pig', 3, 7), ('chicken', 4, 12), ('villager', -3, 9), ('villager', 3, 10)))]


# An invulnerable villager in the yard brings the husks in even in Creative.
BAIT = f'summon minecraft:villager 3.5 {Y} 14.5 {{Tags:["{BASE_MOB}"],PersistenceRequired:1b,NoAI:1b,Invulnerable:1b,Silent:1b}}'
WAVE = [f'summon minecraft:husk {x} {Y} {z} {{Tags:["{BASE_MOB}"],PersistenceRequired:1b,CanPickUpLoot:0b}}'
        for z in (-8.5, -11.5) for x in (-6.5, -2.5, 2.5, 6.5)]
BASE_BUTTONS = [tell(text, name) for text, name in (('[Wave of husks]', 'base_wave'), ('[One Architect]', 'base_one'), ('[Three Architects]', 'base_three'),
                                                    ('[Survival, with a badge]', 'survival'), ('[Creative]', 'creative'), ('[Reset the base]', 'base_reset'), ('[Lab menu]', 'controls'))]


def architects_at(*spots):
    return [f'kill @e[tag={ARCHITECT}]',
            *(f'summon frozendawn:architect {x + 0.5} {Y} {z} {{Tags:["{ARCHITECT}"],PersistenceRequired:1b,Rotation:[0f,0f]}}' for x, z in spots)]


def scripts():
    kit = [('frozendawn:sweep_turret', 4), ('frozendawn:architect_soul', 4), ('frozendawn:turret_beam_module', 4), ('frozendawn:turret_sensor_module', 4),
           ('frozendawn:turret_mount_module', 4), ('frozendawn:orsa_id_badge', 1), ('frozendawn:conduit_binder', 1), ('minecraft:stone_bricks', 64),
           ('minecraft:iron_pickaxe', 1), ('minecraft:iron_sword', 1)]
    items = [f'{{Slot:{i}b,id:"{name}",count:{count}}}' for i, (name, count) in enumerate(kit)] + [
        f'{{Slot:{i}b,id:"frozendawn:power_cell",count:1,components:{{"frozendawn:cell_joules":500000}}}}' for i in range(18, 22)]
    loaded = ' '.join(f'if loaded {x} 65 {z}' for x in range(X_MIN, X_MAX + 1, SPACING) for z in (Z_MIN, Z_MAX))
    setup = [f'execute unless score #built {OBJ} matches -1 run return 0', f'scoreboard players set #built {OBJ} -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false', 'gamerule keepInventory true',
             'gamerule announceAdvancements false', 'gamerule sendCommandFeedback false', 'gamerule commandBlockOutput false',
             'time set midnight', 'weather clear',
             *(f'fill {x} 64 {Z_MIN} {min(x + 99, X_MAX)} 64 {Z_MAX} minecraft:smooth_stone' for x in range(X_MIN, X_MAX + 1, 100)),
             *base_blocks(), *(line for lane in LANES for line in lane_blocks(lane)), *herd(),
             f'setblock 3 {Y} 2 minecraft:chest[facing=west]{{Items:[{",".join(items)}]}}',
             'clear @s', 'setworldspawn 0 65 2', 'spawnpoint @s 0 65 2', 'tp @s 0.5 65 2.5 0 0',
             f'scoreboard players set #built {OBJ} 1', f'function {NS}:controls', 'return 1']
    result = {
        'load': '\n'.join([f'scoreboard objectives add {OBJ} dummy',
                           f'execute unless score #built {OBJ} matches -2..1 run scoreboard players set #built {OBJ} 0',
                           f'scoreboard players set #refill {OBJ} 0',
                           f'execute if score #built {OBJ} matches 1 as @a run function {NS}:controls']),
        'bootstrap': '\n'.join([f'execute unless score #built {OBJ} matches 0 run return 0',
                                f'forceload add {X_MIN} {Z_MIN} {X_MAX} {Z_MAX}', f'scoreboard players set #built {OBJ} -1', 'return 1']),
        'tick': '\n'.join([f'execute if score #built {OBJ} matches 0 as @a[limit=1] run function {NS}:bootstrap',
                           f'execute if score #built {OBJ} matches -1 {loaded} as @a[limit=1] run function {NS}:setup',
                           # Turrets drain their banks faster than the cores fill them. The wall lane's stay empty while it is starved.
                           f'scoreboard players add #refill {OBJ} 1',
                           *(f'execute if score #built {OBJ} matches 1 if score #refill {OBJ} matches 200.. '
                             + (f'unless score #starved {OBJ} matches 1 ' if lane == 'wall' else '') + f'run {fill_bank(p)}'
                             for lane in LANES for p in banks(lane)),
                           f'execute if score #refill {OBJ} matches 200.. run scoreboard players set #refill {OBJ} 0']),
        'setup': '\n'.join(setup),
        'controls': button(
            tell('SOUL TURRET CHECK: Creative, midnight. Turrets, modules and souls are in the chest at the base.'),
            *(tell(f'[{NAMES[lane]}]', lane) for lane in LANES), tell('[The base]', 'base'),
            tell('[Clear every monster]', 'clear_mobs'), tell('[Survival, with a badge]', 'survival'), tell('[Creative]', 'creative')),
        'clear_mobs': button(*(f'kill @e[tag={tag}]' for tag in (ARCHITECT, HUSK, BASE_MOB)), tell('No monsters left.')),
        'survival': button('gamemode survival @s', 'effect give @s minecraft:instant_health 1 4 true', 'give @s frozendawn:orsa_id_badge',
                           tell('Survival. The turrets spare whoever carries the badge; their bolts do not. The Architects are after you.')),
        'creative': button('gamemode creative @s', tell('Creative: the turrets leave you alone.')),
        'base': button('tp @s 0.5 65 2.5 0 0',
                       tell('The base: a full fit with a soul behind the low wall, 25 kW armed and 170 kW firing, on two CFU-7 reactors and a bank. The Power Monitor is in the house. The gate opens to the badge.'),
                       *BASE_BUTTONS),
        'base_wave': button(f'kill @e[tag={BASE_MOB}]', BAIT, *WAVE, tell('Eight husks north of the yard, on their way in.')),
        'base_one': button(*architects_at((0, -12.5)), tell('One Architect north of the yard. It wants a player in Survival.')),
        'base_three': button(*architects_at((-6, -12.5), (0, -12.5), (6, -12.5)), tell('Three Architects north of the yard. They want a player in Survival.')),
        'base_reset': button(f'kill @e[tag={BASE_MOB}]', f'kill @e[tag={ARCHITECT}]', *base.yard_blocks(), base_cover(), *place_turret(GUN, FULL), fill_bank(base.BANK),
                             *(f'data merge block {pos(p)} {{{base.core_state(True)}}}' for p in (base.REACTOR, REACTOR2)),
                             tell('Fence whole, turret cold, bank full, reactors hot.')),
    }
    notes = {
        'wall': 'A turret behind a 2-high wall, with a soul in it. Send the husk and watch the gun.',
        'pillar': 'A turret on a wall with a pillar beside it. The husk stands behind the pillar, out of its line.',
        'ceiling': 'A turret behind the same wall, with a low ceiling over it. Send the husk, then take the ceiling away.',
        'asleep': 'The first lane again, but with Sensors I in place of Sensors II.',
        'pen': 'Animals and villagers in a pen, and a turret on watch. Walk about, then send the husk in.',
    }
    extra = {
        'wall': [('A second husk behind a higher half of the wall', 'wall_second'), ('A block above the gun', 'wall_block'), ('Starve the grid', 'wall_starve'), ('Power back', 'wall_power')],
        'ceiling': [('Take the ceiling away', 'ceiling_off')],
        'pen': [('Bring the animals and villagers back', 'pen_herd')],
    }
    for lane, note in notes.items():
        dx, z, yaw = VIEWS[lane]
        result[lane] = button(f'tp @s {middle(lane) + dx}.5 65 {z}.5 {yaw} 0', tell(note), tell('[Send the husk]', f'{lane}_husk'), tell('[Remove the husk]', f'{lane}_clear'),
                              *(tell(f'[{text}]', name) for text, name in extra.get(lane, [])),
                              tell('[Reset this place]', f'{lane}_reset'), tell('[Lab menu]', 'controls'))
        result[f'{lane}_husk'] = button(kill_husk(lane), husk(lane), tell('A heavy husk (400 health), standing still.'))
        result[f'{lane}_clear'] = button(kill_husk(lane), tell('Husk gone.'))
        result[f'{lane}_reset'] = button(kill_husk(lane), *([f'scoreboard players set #starved {OBJ} 0'] if lane == 'wall' else []), *cover(lane),
                                         f'data merge block {pos(turret(lane))} {turret_state(FITS[lane])}', *(fill_bank(p) for p in banks(lane)), tell('As it was at the start.'))
    x = middle('wall')
    result.update({
        'wall_second': button(f'fill {x + 1} {Y + 2} {COVER_Z} {x + 5} {Y + 2} {COVER_Z} minecraft:stone_bricks', kill_husk('wall'), husk('wall', -3), husk('wall', 3),
                              tell('Two husks, one behind each half. The right half is one block higher.')),
        'wall_block': button(f'setblock {x} {Y + 2} {TURRET_Z} minecraft:glass', tell('A block of glass two above the turret. Reset takes it away.')),
        'wall_starve': button(f'scoreboard players set #starved {OBJ} 1', *(fill_bank(p, '[]') for p in banks('wall')), tell('Banks empty: enough power to aim, not to fire.')),
        'wall_power': button(f'scoreboard players set #starved {OBJ} 0', *(fill_bank(p) for p in banks('wall')), tell('Power back.')),
        'ceiling_off': button(f'fill {middle("ceiling") - 2} {Y + 2} {TURRET_Z - 1} {middle("ceiling") + 2} {Y + 2} {TURRET_Z + 2} minecraft:air', tell('Ceiling gone. Reset puts it back.')),
        'pen_herd': button(*herd(), tell('Six bystanders in the pen.')),
    })
    return result


def check():
    """Every link in reach and within a node's 16, and every function a button names present."""
    counts = {}
    for a, b in links():
        assert sum((p - q) ** 2 for p, q in zip(a, b)) <= 16 ** 2, (a, b)
        for node in (a, b): counts[node] = counts.get(node, 0) + 1
    assert max(counts.values()) <= 16, counts
    made = scripts()
    for body in made.values():
        for name in body.split(f'/function {NS}:')[1:]: assert name.split('"')[0] in made, name


def prepare_world(source, destination, title=TITLE):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source, destination, title=title, namespace=NS, pack=PACK, build_scripts=scripts, surface=128, structures=False)
    # Lock the difficulty the shared lab chose, give the save the empty dragon fight the client logs as missing, and
    # mark the experimental-settings warning as seen, so the client opens the world without a click.
    level = destination/'level.dat'; stream = io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1) == b'\x0a'; nbt.string(stream); root = nbt.read(stream, 10)
    data = root['Data'][1]
    data.update({'DifficultyLocked': (1, 1), 'DragonFight': (10, {}), 'confirmedExperimentalSettings': (1, 1),
                 'SpawnX': (3, 0), 'SpawnY': (3, 65), 'SpawnZ': (3, 2)})
    version = data['DataVersion']
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    entries = [{'a': (4, as_long(*a)), 'b': (4, as_long(*b))} for a, b in links()]
    network = {'data': (10, {'version': (3, 1), 'links': (9, (10, entries))}), 'DataVersion': version}
    (destination/'data/frozendawn_power_network.dat').write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, network)))
    report = destination/'preparation.json'; info = json.loads(report.read_text())
    info.update({'mode': 'Creative, midnight', 'prelinked': len(entries),
                 'fixtures': 'the Defense Touches base on two CFU-7 reactors, with a fully fitted soul turret behind a low wall; five lanes: a wall, a pillar, '
                             'a ceiling, a sleeping soul and a pen of animals and villagers, each with a husk on a button; turrets, modules and souls in a chest'})
    report.write_text(json.dumps(info, indent=2)+'\n')
    print(destination.resolve())


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path); parser.add_argument('--destination', type=Path)
    parser.add_argument('--pack-only', type=Path); parser.add_argument('--title', default=TITLE)
    args = parser.parse_args()
    check()
    if args.pack_only: pack_only(args.pack_only, title=TITLE, namespace=NS, build_scripts=scripts)
    elif args.source and args.destination: prepare_world(args.source, args.destination, args.title)
    else: parser.error('Use --source/--destination or --pack-only')
