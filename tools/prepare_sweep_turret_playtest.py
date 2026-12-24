#!/usr/bin/env python3
"""Prepare a fresh Sweep Turret Check lab from generator metadata only; never overwrite a save.

Creative, at midnight. Six stations in a row, each a gold block; every fixture has its own supply.
- **The base.** The fenced yard and house of the Defense Touches Check, with an armed turret on a mast inside the fence,
  a Wall Tracker, and a CFU-7 and a bank that pay for it all. A zombie wave, one Architect and three Architects are on
  buttons. The chest beside the gold block holds a badge, a Binder, coil scrap, spare turrets and a Lash.
- **Cooled:** a Coolant Port against the turret with two radiators.
- **Ice wall:** a turret that has to melt ice and snow to reach its target.
- **No tracker:** the laser rests on one line, and whatever crosses it is shot at.
- **Worn barrel:** the cutoff is off and 15% of the barrel is left.
- **Weak supply:** a Geothermal Core that pays for the armed turret but not for a shot.
On the last five a heavy husk paces across the line of fire until it dies. Data merges start and stop it; the turret, its
targets and its hits are the mod's own.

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
from prepare_defense_touches_playtest import BANK, Y, bank_items, pos
from prepare_hearthstone_playtest import as_long
from prepare_power_network_playtest import prepare, pack_only

TITLE = 'Sweep Turret Check'
NS = 'sweep_turret_check'
PACK = 'sweep-turret-check'
OBJ = 'sweeptur'
GUARD = f'execute unless score #built {OBJ} matches 1 run return 0'

MAST = (-2, Y + 3, 12)
LANES = {'cooled': 48, 'ice': 88, 'no_tracker': 128, 'worn': 168, 'weak': 208}
NAMES = {'cooled': 'Cooled turret', 'ice': 'Ice wall', 'no_tracker': 'No tracker', 'worn': 'Worn barrel', 'weak': 'Weak supply'}
WORN = 340  # of 400: 15% left, three seconds past the limit
TURRET_Z, PACE_Z, PACE = 20, 9, 5
X_MIN, X_MAX, Z_MIN, Z_MAX = -24, 232, -24, 44
MOB, ARCHITECT, PACER = 'sweeptur_mob', 'sweeptur_architect', 'sweeptur_pacer'


def tell(text, function=None):
    value = {'text': text, 'color': 'aqua'}
    if function:
        value['clickEvent'] = {'action': 'run_command', 'value': f'/function {NS}:{function}'}
    return 'tellraw @s '+json.dumps(value)


def button(*lines):
    return '\n'.join([GUARD, *lines, 'return 1'])


def at(lane, dx, dy, z):
    return LANES[lane] + dx, Y + dy, z


def turret(lane): return at(lane, 0, 0, TURRET_Z)
def core(lane): return at(lane, 6, 0, 30)
def bank(lane): return at(lane, 3, 0, 25)
def tracker(lane): return at(lane, -3, 0, 25)
def port(lane): return at(lane, 0, 0, TURRET_Z + 1)
def radiators(lane): return [at(lane, dx, 0, TURRET_Z + 3) for dx in (-2, 2)]


def turret_state(lane):
    return '{armed:1b,cutoff:%db,wear:%d,heat:0d,lockout:0}' % (lane != 'worn', WORN if lane == 'worn' else 0)


def ice_wall():
    x = LANES['ice']
    return [f'fill {x - 7} {Y} 14 {x + 7} {Y + 2} 14 minecraft:ice', f'fill {x - 7} {Y} 13 {x + 7} {Y + 1} 13 minecraft:snow_block']


def lane_blocks(lane):
    x = LANES[lane]
    lines = [f'setblock {pos(turret(lane))} frozendawn:sweep_turret[face=floor,facing=north]{turret_state(lane)}',
             f'setblock {pos(core(lane))} frozendawn:geothermal_core{{PowerShare:100,HeatShare:0}}',
             # The strips turn the husk round.
             f'fill {x - PACE - 1} 64 {PACE_Z - 3} {x - PACE} 64 {PACE_Z + 3} minecraft:lime_concrete',
             f'fill {x + PACE} 64 {PACE_Z - 3} {x + PACE + 1} 64 {PACE_Z + 3} minecraft:red_concrete',
             f'setblock {x + 3} 64 28 minecraft:gold_block']
    if lane != 'weak': lines.append(f'setblock {pos(bank(lane))} frozendawn:battery_bank{{Items:{bank_items()}}}')
    if lane != 'no_tracker': lines.append(f'setblock {pos(tracker(lane))} frozendawn:wall_tracker[face=floor,facing=north]')
    if lane == 'cooled':
        lines += [f'setblock {pos(port(lane))} frozendawn:coolant_port', *(f'setblock {pos(p)} frozendawn:reactor_radiator' for p in radiators(lane))]
    if lane == 'ice': lines += ice_wall()
    return lines


def links():
    skip = {base.RELAY, base.FAULT_RELAY, base.ICARUS_RELAY, base.ICARUS_PORT}
    out = [(a, b) for a, b in base.links() if not {a, b} & skip] + [(BANK, MAST)]
    for lane in LANES:
        out.append((core(lane), turret(lane)))
        if lane != 'weak': out.append((core(lane), bank(lane)))
        if lane != 'no_tracker': out.append((core(lane), tracker(lane)))
        if lane == 'cooled': out += [(port(lane), r) for r in radiators(lane)]
    return out


def refill():
    return [f'data merge block {pos(p)} {{Items:{bank_items()}}}' for p in [BANK, *(bank(lane) for lane in LANES if lane != 'weak')]]


def summon_pacer(lane):
    return (f'summon minecraft:husk {LANES[lane] + 0.5} {Y} {PACE_Z + 0.5} {{Tags:["{PACER}","{PACER}_{lane}"],PersistenceRequired:1b,'
            'CanPickUpLoot:0b,attributes:[{id:"minecraft:generic.max_health",base:400d}],Health:400f}')


def pace():
    each = f'execute as @e[type=minecraft:husk,tag={PACER}] at @s'
    return [f'{each} if block ~ 64 ~ minecraft:lime_concrete run tag @s remove sweeptur_left',
            f'{each} if block ~ 64 ~ minecraft:red_concrete run tag @s add sweeptur_left',
            f'{each} if entity @s[tag=sweeptur_left] run data modify entity @s Motion[0] set value -0.12d',
            f'{each} unless entity @s[tag=sweeptur_left] run data modify entity @s Motion[0] set value 0.12d',
            # Its own wandering must not carry it out of the lane.
            f'execute as @e[type=minecraft:husk,tag={PACER}] run data modify entity @s Motion[2] set value 0d']


def scripts():
    kit = [('frozendawn:orsa_id_badge', 1), ('frozendawn:conduit_binder', 1), ('frozendawn:superconducting_coil_scrap', 16),
           ('frozendawn:sweep_turret', 4), ('frozendawn:wall_tracker', 2), ('frozendawn:sever_lash', 1),
           ('frozendawn:coolant_port', 2), ('frozendawn:reactor_radiator', 4), ('minecraft:iron_pickaxe', 1), ('minecraft:iron_sword', 1)]
    items = [f'{{Slot:{i}b,id:"{name}",count:{count}}}' for i, (name, count) in enumerate(kit)] + [
        f'{{Slot:{i}b,id:"frozendawn:power_cell",count:1,components:{{"frozendawn:cell_joules":500000}}}}' for i in range(18, 22)]
    turrets = [MAST, *(turret(lane) for lane in LANES)]
    # The house's relay fed the other lab's stations; nothing here needs it.
    house = [line for line in base.house() if 'large_power_relay' not in line]
    setup = [f'execute unless score #built {OBJ} matches -1 run return 0', f'scoreboard players set #built {OBJ} -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false', 'gamerule keepInventory true',
             'gamerule announceAdvancements false', 'gamerule sendCommandFeedback false', 'gamerule commandBlockOutput false',
             'time set midnight', 'weather clear',
             *(f'fill {x} 64 {Z_MIN} {min(x + 99, X_MAX)} 64 {Z_MAX} minecraft:smooth_stone' for x in range(X_MIN, X_MAX + 1, 100)),
             *house, *base.yard_blocks(),
             f'fill {MAST[0]} {Y} {MAST[2]} {MAST[0]} {MAST[1] - 1} {MAST[2]} minecraft:polished_deepslate',
             f'setblock {pos(MAST)} frozendawn:sweep_turret[face=floor,facing=north]{{armed:1b}}',
             *(line for lane in LANES for line in lane_blocks(lane)),
             # Placed as if by the player, so its kills are theirs.
             *(line for p in turrets for line in (f'data modify block {pos(p)} placer set from entity @s UUID', f'data merge block {pos(p)} {{placer_name:"Dev"}}')),
             f'setblock 3 {Y} 2 minecraft:chest[facing=west]{{Items:[{",".join(items)}]}}', 'setblock 0 64 2 minecraft:gold_block',
             'clear @s', 'setworldspawn 0 65 2', 'spawnpoint @s 0 65 2', 'tp @s 0.5 65 2.5 0 0',
             f'scoreboard players set #built {OBJ} 1', f'function {NS}:controls', 'return 1']
    # An invulnerable villager in the yard, behind the turret, brings the zombies in even in Creative.
    bait = (f'summon minecraft:villager 3.5 {Y} 14.5 {{Tags:["{MOB}"],PersistenceRequired:1b,NoAI:1b,Invulnerable:1b,Silent:1b}}')
    wave = [f'summon minecraft:zombie {x} {Y} -8.5 {{Tags:["{MOB}"],PersistenceRequired:1b,CanPickUpLoot:0b}}' for x in (-6.5, -3.5, 0.5, 3.5, 6.5)]

    def architects(*xs):
        return [f'kill @e[tag={ARCHITECT}]', f'kill @e[tag={MOB}]',
                *(f'summon frozendawn:architect {x} {Y} -12.5 {{Tags:["{ARCHITECT}"],PersistenceRequired:1b,Rotation:[0f,0f]}}' for x in xs)]
    result = {
        'load': '\n'.join([f'scoreboard objectives add {OBJ} dummy',
                           f'execute unless score #built {OBJ} matches -2..1 run scoreboard players set #built {OBJ} 0',
                           f'execute if score #built {OBJ} matches 1 as @a run function {NS}:controls']),
        'bootstrap': '\n'.join([f'execute unless score #built {OBJ} matches 0 run return 0',
                                f'forceload add {X_MIN} {Z_MIN} {X_MAX} {Z_MAX}', f'scoreboard players set #built {OBJ} -1', 'return 1']),
        'tick': '\n'.join([f'execute if score #built {OBJ} matches 0 as @a[limit=1] run function {NS}:bootstrap',
                           f'execute if score #built {OBJ} matches -1 if loaded {X_MIN} 65 {Z_MIN} if loaded {X_MAX} 65 {Z_MAX} as @a[limit=1] run function {NS}:setup',
                           *pace()]),
        'setup': '\n'.join(setup),
        'controls': button(
            tell('SWEEP TURRET CHECK: Creative, midnight. Your kit is in the chest beside the first gold block.'),
            tell('[Base]', 'base'), *(tell(f'[{NAMES[lane]}]', lane) for lane in LANES),
            tell('[Zombie wave]', 'wave'), tell('[One Architect]', 'architect'), tell('[Three Architects]', 'architects'),
            tell('[Clear everything alive]', 'clear_mobs'), tell('[Survival]', 'survival'), tell('[Creative]', 'creative'),
            tell('[Refill every bank]', 'refill')),
        'wave': button(f'kill @e[tag={MOB}]', bait, *wave, tell('Five zombies north of the yard, on their way in.')),
        'architect': button(*architects(0.5), tell('One Architect north of the yard.')),
        'architects': button(*architects(-6.5, 0.5, 6.5), tell('Three Architects north of the yard.')),
        'clear_mobs': button(*(f'kill @e[tag={tag}]' for tag in (MOB, ARCHITECT, PACER)), tell('All gone.')),
        'survival': button('gamemode survival @s', 'effect give @s minecraft:instant_health 1 4 true',
                           tell('Survival: the turrets, the wire and the mobs are after you. The badge is in the chest.')),
        'creative': button('gamemode creative @s', tell('Creative: the turrets leave you alone.')),
        'refill': button(*refill(), tell('Every bank full.')),
        'base': button('tp @s 0.5 65 2.5 0 0', tell('The base: an armed turret on a mast inside the fence, a tracker on the house. An empty hand on the turret opens it; sneak to arm or disarm.'),
                       tell('[Zombie wave]', 'wave'), tell('[One Architect]', 'architect'), tell('[Three Architects]', 'architects'), tell('[Lab menu]', 'controls')),
    }
    views = {
        'cooled': ['Two radiators on a Coolant Port. This one should fire about three times as long before it stops to cool.'],
        'ice': ['The husk is behind snow and ice. [Send the husk], then watch the wall.'],
        'no_tracker': ['No Wall Tracker, so the turret holds one line. Whoever stays on it is shot at, you included.',
                       'The laser rests half a second and the grid takes up to a second more, so the pacing husk is off the line before it fires.'],
        'worn': ['The cutoff is off and 15% of the barrel is left. Past the heat limit it burns away; at nothing it is a wreck for good.',
                 'Coil scrap from the chest restores 25%.'],
        'weak': ['A Geothermal Core and no bank: enough to arm the turret and run the tracker, not enough to fire.'],
    }
    for lane, lines in views.items():
        x = LANES[lane]
        reset = [f'data merge block {pos(turret(lane))} {turret_state(lane)}'] + (ice_wall() if lane == 'ice' else [])
        result[f'{lane}_husk'] = button(f'kill @e[tag={PACER}_{lane}]', summon_pacer(lane), tell('A heavy husk (400 health) paces in front of the turret.'))
        result[f'{lane}_clear'] = button(f'kill @e[tag={PACER}_{lane}]', tell('Husk gone.'))
        result[f'{lane}_reset'] = button(*reset, tell('Turret cold again, as it started.'))
        result[lane] = button(f'tp @s {x + 3}.5 65 28.5 180 0', *(tell(text) for text in lines), tell('[Send the husk]', f'{lane}_husk'),
                              tell('[Remove the husk]', f'{lane}_clear'), tell('[Reset the turret]', f'{lane}_reset'),
                              *([tell('[Stand a husk on the line]', 'no_tracker_stand')] if lane == 'no_tracker' else []), tell('[Lab menu]', 'controls'))
    # Without the pacer's tag the tick function leaves it where it stands.
    result['no_tracker_stand'] = button(f'kill @e[tag={PACER}_no_tracker]',
                                        summon_pacer('no_tracker').replace(f'"{PACER}",', '').replace('CanPickUpLoot:0b', 'NoAI:1b,CanPickUpLoot:0b'),
                                        tell('A heavy husk stands on the line.'))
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
                 'fixtures': 'fenced base with a gate, tracker and armed turret; cooled, ice wall, no tracker, worn barrel and weak supply lanes; '
                             'zombie wave, one and three Architects on buttons; the kit in a chest'})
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
