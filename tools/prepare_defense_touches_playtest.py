#!/usr/bin/env python3
"""Prepare a fresh Defense Touches Check lab from generator metadata only; never overwrite a save.

Creative, at midnight, with two stations, each a gold block with the view south (+Z):
- **The base.** A two-high Arc Fence with a gate in its north side, around a small house. In the house a CFU-7 reactor, hot
  and following the load, and a Battery Bank pay for everything here; its radiators are on the roof, and a Wall Tracker
  and a Sentinel floodlight are on its front. Zombies, a small and a big mover and an Architect are on buttons. The chest
  beside the gold block holds the tracker, cells, a badge and a Binder.
  Behind the yard stands an AMR-1 Icarus, cold, with its own charged banks, linked into the same grid. Its chest holds
  matter and capsules; starting it is the player's to do.
- **The faults.** Four dead spans, fed from the base by relay: unpaid, wet, iced over, and one wire too long.

Advancements are filtered as in every generated playtest world.
"""
import argparse
import fcntl
import gzip
import io
import json
from pathlib import Path

import prepare_blind_architect_playtest as nbt
from prepare_hearthstone_playtest import RODS, as_long
from prepare_power_network_playtest import prepare, pack_only

TITLE = 'Defense Touches Check'
NS = 'defense_touches_check'
PACK = 'defense-touches-check'
GUARD = 'execute unless score #built deftouch matches 1 run return 0'
Y = 65

# The yard: x -10..10, z 10..30, two high. No span may hold more than 16 wires, counting both rows.
X0, X1, Z0, Z1 = -10, 10, 10, 30
GATE = (0, Y, Z0)
YARD_POSTS = ({(x, Y, Z0) for x in (-10, -3, 3, 10)} | {(x, Y, Z1) for x in (-10, -5, 0, 5, 10)}
              | {(x, Y, z) for x in (X0, X1) for z in (15, 20, 25)})
# The house: x -5..5, z 18..26, its door in the middle of the front, the reactor against the back.
CORE, REACTOR, BANK, MONITOR = (0, Y + 1, 23), (0, Y + 1, 22), (-4, Y, 21), (-4, Y + 1, 20)
PORTS = (-1, Y + 1, 23), (1, Y + 1, 23)
RADIATORS = [(x, Y + 5, z) for x in (-4, -2, 2, 4) for z in (20, 23)]
LAMPS = (-3, Y + 3, 20), (3, Y + 3, 20)
TRACKER, LIGHT = (-3, Y + 1, 17), (3, Y + 1, 17)
# The faults, all in reach of one relay; each is a pair of end posts.
RELAY, FAULT_RELAY = (4, Y + 5, 25), (34, Y, 25)
UNPAID, WET, ICED, LONG = [(24, Y, 14), (29, Y, 14)], [(32, Y, 14), (37, Y, 14)], [(40, Y, 14), (45, Y, 14)], [(25, Y, 19), (43, Y, 19)]
WATER, ICE = (34, Y, 15), (42, Y, 14)
# The Icarus lab, built by its own op command: the core lands 16 blocks south of the source, the Controller facing back.
LAB = (0, Y, 28)
ICARUS, ICARUS_PORT, ICARUS_RELAY, ICARUS_CHEST = (1, Y, 36), (-1, Y, 36), (-3, Y, 34), (5, Y, 34)
ICARUS_BANKS = [(x, y, z) for x in range(-15, -9) for y in range(Y, Y + 4) for z in range(42, 48)]
SOUTH = 60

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


def yard():
    """Posts and wire of the yard, both rows, without the gate."""
    edge = {(x, z) for x in range(X0, X1 + 1) for z in (Z0, Z1)} | {(x, z) for z in range(Z0, Z1 + 1) for x in (X0, X1)}
    cells = {(x, y, z) for x, z in edge for y in (Y, Y + 1)}
    posts = YARD_POSTS | {add(p, (0, 1, 0)) for p in YARD_POSTS}
    return posts, cells - posts - {GATE, add(GATE, (0, 1, 0))}


def line(ends):
    a, b = ends
    return set(ends), {(x, a[1], a[2]) for x in range(a[0] + 1, b[0])}


def fence_blocks(posts, wires, gates=()):
    """setblock lines with explicit connections, so every strand has its full collision from the start."""
    lines, conducts = [], set(wires) | set(gates)
    for p in sorted(posts):
        state = {side: str(add(p, d) in conducts).lower() for side, d in SIDES.items()}
        state['up'] = str(add(p, (0, 1, 0)) in posts).lower()
        state['down'] = str(add(p, (0, -1, 0)) in posts).lower()
        lines.append(f'setblock {pos(p)} frozendawn:arc_fence_post[{",".join(f"{k}={v}" for k, v in state.items())}]')
    for p in sorted(wires):
        state = {side: str(add(p, d) in conducts or add(p, d) in posts).lower() for side, d in SIDES.items()}
        lines.append(f'setblock {pos(p)} frozendawn:arc_fence_wire[{",".join(f"{k}={v}" for k, v in state.items())}]')
    return lines


def yard_blocks():
    upper = add(GATE, (0, 1, 0))
    return fence_blocks(*yard(), gates=(GATE, upper)) + [
        f'setblock {pos(GATE)} frozendawn:arc_fence_gate[facing=south,half=lower]',
        f'setblock {pos(upper)} frozendawn:arc_fence_gate[facing=south,half=upper]']


def fault_blocks():
    lines = []
    for ends in (UNPAID, WET, ICED, LONG):
        lines += fence_blocks(*line(ends))
    return lines + [
        *(f'setblock {pos(add(WATER, d))} minecraft:stone' for d in ((-1, 0, 0), (1, 0, 0), (0, 0, 1))),
        f'setblock {pos(WATER)} minecraft:water',
        f'setblock {pos(ICE)} frozendawn:arc_fence_wire[east=true,west=true,ice=3]']


def bank_items():
    return '[' + ','.join(f'{{Slot:{i}b,id:"frozendawn:power_cell",count:1,components:{{"frozendawn:cell_joules":500000}}}}'
                          for i in range(4)) + ']'


def links():
    # A node takes 16 links: the reactor holds the posts and the bank, the bank the rest.
    return ([(REACTOR, p) for p in sorted(YARD_POSTS)] + [(REACTOR, BANK)]
            + [(BANK, p) for p in (GATE, TRACKER, LIGHT, MONITOR, *LAMPS, RELAY)] + [(RELAY, FAULT_RELAY), (RELAY, ICARUS_RELAY), (ICARUS_RELAY, ICARUS_PORT)]
            + [(FAULT_RELAY, p) for ends in (WET, ICED, LONG) for p in ends]
            + [(PORTS[r[0] > 0], r) for r in RADIATORS])


def core_state(running):
    """The reactor's saved core: hot and following the load, or tripped and cold."""
    return ('Core:{CoreC:%dd,Insertion:%sd,ResidualKw:%dd,Damage:0d,Scram:%db,AutoScram:1b,LoadFollow:1b,ReserveKw:10}'
            % ((260, '0.3', 2, 0) if running else (20, '0', 0, 1)))


def icarus_off():
    """Stops the Icarus where it is, without a blast, and empties its banks."""
    return ([f'data merge block {pos(ICARUS)} {{Icarus:{{State:"COLD",Status:"OK",Left:0,CoreCharge:0L,LoadedCharge:0L,GrossMw:0d,ShieldPct:0d,Restart:0b}}}}']
            + [f'data merge block {pos(p)} {{Items:[]}}' for p in ICARUS_BANKS])


def recharge():
    return f'execute positioned {pos((0, Y + 1, 40))} run frozendawn debug world icaruslab recharge'


def house():
    x, y, z = CORE
    return [f'fill -5 64 18 5 {Y + 4} 26 minecraft:stone_bricks hollow', f'fill -5 64 18 5 64 26 minecraft:polished_deepslate',
            f'fill -5 {Y + 4} 18 5 {Y + 4} 26 minecraft:polished_deepslate',
            *(f'fill {a} {Y} {b} {a} {Y + 3} {b} minecraft:polished_deepslate' for a in (-5, 5) for b in (18, 26)),
            f'fill 0 {Y} 18 0 {Y + 1} 18 minecraft:air',
            *(f'fill {a} {Y + 1} 21 {a} {Y + 2} 24 frozendawn:insulated_glass' for a in (-5, 5)),
            f'fill {x - 1} {y - 1} {z - 1} {x + 1} {y + 1} {z + 1} frozendawn:reactor_casing',
            f'setblock {pos(CORE)} frozendawn:reactor_core', f'setblock {x} {y + 1} {z} frozendawn:control_rod_drive',
            *(f'setblock {pos(p)} frozendawn:coolant_port' for p in PORTS),
            f'setblock {pos(REACTOR)} frozendawn:reactor_controller[facing=north]{RODS[:-1]},{core_state(True)}}}',
            *(f'setblock {pos(p)} frozendawn:reactor_radiator' for p in RADIATORS),
            f'setblock {pos(BANK)} frozendawn:battery_bank{{Items:{bank_items()}}}',
            f'setblock {pos(MONITOR)} frozendawn:power_monitor[facing=east]',
            *(f'setblock {pos(p)} frozendawn:panel_light' for p in LAMPS),
            f'setblock {pos(RELAY)} frozendawn:large_power_relay[facing=up]',
            f'setblock 4 {Y} 19 minecraft:crafting_table', f'setblock 4 {Y} 20 minecraft:barrel[facing=up]{{Items:[{{Slot:0b,id:"frozendawn:fuel_rod",count:4}}]}}',
            f'setblock 4 {Y} 24 minecraft:red_bed[facing=south,part=foot]', f'setblock 4 {Y} 25 minecraft:red_bed[facing=south,part=head]',
            f'setblock {pos(TRACKER)} frozendawn:wall_tracker[face=wall,facing=north]',
            f'setblock {pos(LIGHT)} frozendawn:floodlight[face=wall,facing=north,enabled=true,sentinel=true]']


def button(*lines):
    return '\n'.join([GUARD, *lines, 'return 1'])


def scripts():
    chest = ['frozendawn:proximity_tracker', 'frozendawn:orsa_id_badge', 'frozendawn:conduit_binder']
    items = [f'{{Slot:{i}b,id:"{name}",count:1}}' for i, name in enumerate(chest)] + [
        f'{{Slot:{i}b,id:"frozendawn:power_cell",count:1,components:{{"frozendawn:cell_joules":500000}}}}' for i in range(3, 7)] + [
        '{Slot:9b,id:"frozendawn:arc_fence_post",count:16}', '{Slot:10b,id:"frozendawn:arc_fence_wire",count:64}',
        '{Slot:11b,id:"frozendawn:arc_fence_gate",count:4}', '{Slot:12b,id:"minecraft:iron_pickaxe",count:1}',
        '{Slot:13b,id:"minecraft:bucket",count:1}', '{Slot:14b,id:"minecraft:iron_sword",count:1}']
    setup = ['execute unless score #built deftouch matches -1 run return 0',
             'scoreboard players set #built deftouch -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false',
             'gamerule doWeatherCycle false', 'gamerule keepInventory true', 'gamerule announceAdvancements false',
             'gamerule sendCommandFeedback false', 'gamerule commandBlockOutput false',
             'time set midnight', 'weather clear',
             f'fill -24 64 -24 56 64 {SOUTH} minecraft:smooth_stone',
             *house(), *yard_blocks(), f'setblock {pos(FAULT_RELAY)} frozendawn:large_power_relay[facing=up]',
             *fault_blocks(),
             f'execute positioned {pos(LAB)} rotated 0 0 run frozendawn debug world icaruslab',
             f'setblock {pos(ICARUS_RELAY)} frozendawn:large_power_relay[facing=up]',
             f'item replace block {pos(ICARUS_CHEST)} container.9 with frozendawn:antimatter_capsule 8',
             f'setblock 3 {Y} 2 minecraft:chest[facing=west]{{Items:[{",".join(items)}]}}',
             'setblock 0 64 2 minecraft:gold_block', 'setblock 34 64 8 minecraft:gold_block',
             'clear @s', 'setworldspawn 0 65 2', 'spawnpoint @s 0 65 2', 'tp @s 0.5 65 2.5 0 0',
             'scoreboard players set #built deftouch 1', 'function '+NS+':controls', 'return 1']
    wave = [f'summon minecraft:zombie {x} {Y} -8.5 {{Tags:["deftouch_mob"],PersistenceRequired:1b,CanPickUpLoot:0b}}'
            for x in (-6.5, -3.5, 0.5, 3.5, 6.5)]
    movers = [f'summon minecraft:{kind} {x} {Y} -6.5 {{Tags:["deftouch_mob"],PersistenceRequired:1b}}'
              for kind, x in (('pig', -4.5), ('pig', -2.5), ('iron_golem', 4.5))]
    architect = '{Tags:["deftouch_architect"],PersistenceRequired:1b,Rotation:[0f,0f]}'
    def reactor(running): return f'data merge block {pos(REACTOR)} {{{core_state(running)}}}'
    result = {
        'load': 'scoreboard objectives add deftouch dummy\nexecute unless score #built deftouch matches -2..1 run scoreboard players set #built deftouch 0\nexecute if score #built deftouch matches 1 as @a run function '+NS+':controls',
        'bootstrap': '\n'.join(['execute unless score #built deftouch matches 0 run return 0',
                               f'forceload add -24 -24 56 {SOUTH}', 'scoreboard players set #built deftouch -1', 'return 1']),
        'tick': '\n'.join(['execute if score #built deftouch matches 0 as @a[limit=1] run function '+NS+':bootstrap',
                          f'execute if score #built deftouch matches -1 if loaded -24 65 -24 if loaded 56 65 {SOUTH} as @a[limit=1] run function '+NS+':setup']),
        'setup': '\n'.join(setup),
        'controls': button(
            tell('DEFENSE TOUCHES CHECK: Creative, midnight. Your kit is in the chest beside the gold block.'),
            tell('[Base]', 'yard'), tell('[Reactor room]', 'room'), tell('[Faults]', 'faults'), tell('[Antimatter reactor]', 'icarus'),
            tell('[Zombie wave]', 'wave'), tell('[Two pigs and a golem]', 'movers'), tell('[Clear mobs]', 'clear_mobs'),
            tell('[Architect on the fence]', 'architect_wire'), tell('[Architect outside]', 'architect_outside'),
            tell('[Clear Architects]', 'clear_architects'),
            tell('[Survival]', 'survival'), tell('[Creative]', 'creative'),
            tell('[Both reactors off, bank pays]', 'core_off'), tell('[All power off]', 'dead'), tell('[Power back]', 'power'),
            tell('[Mend the yard]', 'mend'), tell('[Reset the faults]', 'reset_faults')),
        'wave': button('kill @e[tag=deftouch_mob]', *wave, tell('Five zombies north of the yard. They only come for you in Survival.')),
        'movers': button('kill @e[tag=deftouch_mob]', *movers, tell('Two pigs and an iron golem north of the yard.')),
        'clear_mobs': button('kill @e[tag=deftouch_mob]', tell('Mobs gone.')),
        'architect_wire': button('kill @e[tag=deftouch_architect]',
            f'summon frozendawn:architect -6.5 {Y} 10.1175 {architect}', tell('An Architect against the north wire, left of the gate.')),
        'architect_outside': button('kill @e[tag=deftouch_architect]',
            f'summon frozendawn:architect 0.5 {Y} -12.5 {architect}', tell('An Architect north of the yard, left to its own devices.')),
        'clear_architects': button('kill @e[tag=deftouch_architect]', tell('Architects gone.')),
        'survival': button('gamemode survival @s', 'effect give @s minecraft:instant_health 1 4 true', tell('Survival: mobs hunt you and the wire shocks you.')),
        'creative': button('gamemode creative @s', tell('Creative.')),
        'core_off': button(reactor(False), *icarus_off(), f'data merge block {pos(BANK)} {{Items:{bank_items()}}}',
            tell('Both reactors are off and the Icarus banks empty. The house bank is full and carries everything, for two or three minutes.')),
        'dead': button(reactor(False), *icarus_off(), f'data merge block {pos(BANK)} {{Items:[]}}', tell('Both reactors off and every bank emptied.')),
        'power': button(reactor(True), f'data merge block {pos(BANK)} {{Items:{bank_items()}}}', recharge(), tell('The CFU-7 is hot again and every bank full. The Icarus stays cold until you start it.')),
        'mend': button(*yard_blocks(), tell('Fence and gate whole again. A post or gate you broke needs linking again.')),
        'reset_faults': button(*fault_blocks(), tell('The four faults are back.'))}
    views = {
        'room': ((0.5, Y, 19.5), ['The CFU-7 runs hot and follows the load; use its Controller, or the Power Monitor to your right.']),
        'yard': ((0.5, Y, 2.5), ['A small base behind an Arc Fence with a gate. The reactor in the house pays for the fence, the gate, the Wall Tracker and the lights.']),
        'icarus': ((1.5, Y, 32.5), ['An AMR-1 Icarus, cold, linked to the base. To start it: capsules from the chest into the Capsule Dock, cobblestone into the Matter Port, then Start at the Controller.',
                                    'The first start draws 110 MJ from its own banks. If it is lost, even two capsules level the whole base.']),
        'faults': ((34.5, Y, 8.5), ['Four spans that will not go live. Look at the lamps, then use an empty hand on a post.',
                                    'The bucket, the pickaxe, the Binder and a spare post from the chest fix them.']),
    }
    for name, (position, lines) in views.items():
        result[name] = button('tp @s '+pos(position)+' 0 0', *(tell(text) for text in lines), tell('[Lab menu]', 'controls'))
    return result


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
                 'fixtures': 'fenced yard with a gate, Wall Tracker, Sentinel light, a house with a CFU-7 and a bank, and a cold AMR-1 Icarus; four faulty spans; '
                             'zombies, movers, an Architect and power cuts on buttons; the kit in a chest'})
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
