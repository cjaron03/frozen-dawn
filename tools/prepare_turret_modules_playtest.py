#!/usr/bin/env python3
"""Prepare a fresh Turret Modules Check lab from generator metadata only; never overwrite a save.

Creative, at midnight. A model row, a base, and ten lanes, each lane with its own tracker, husk and Architect button.
- **The row.** Eight turrets side by side, one per module tier with a plain and a fully fitted one, each with its name,
  seen from 10 blocks. The chest beside the gold block holds modules, a badge, a Binder, coil scrap and spare turrets.
- **The base.** The fenced yard and house of the Defense Touches lab, run by its CFU-7, with four more radiators so the
  reactor can give its full power, though a full fit draws more. A fully fitted turret stands on a mast behind the fence,
  cooled, with a Wall Tracker on the house. Husks and one or three Architects are on buttons. This is the station that shows what a turret costs.
- **The lanes** run on two Geothermal Cores and a bank that is refilled every ten seconds, so their power never decides a test.
- **Plain,** to compare the rest with. Its power can be starved, cut and restored.
- **Beam I, Beam II** (its husk is behind packed ice), **Sensors I** (the husk is 18 blocks off), **Sensors II** (cooled, so
  it can fire for the whole of its hold), **Mount I** (the husk paces across the wider arc), **Mount II** (it walks round the
  turret), and **fully fitted**: all three kinds at tier II, 140 kW.
- **Cooled:** two radiators, to leave and reopen the world while it fires.
- **Refused ice:** an Adventure player's Lash may not cut the ice, and the turret still may.
Data merges start, stop and fit the turrets; their targets and hits are the mod's own.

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
from prepare_hearthstone_playtest import as_long
from prepare_power_network_playtest import prepare, pack_only

TITLE = 'Turret Modules Check'
NS = 'turret_modules_check'
PACK = 'turret-modules-check'
OBJ = 'turretmod'
GUARD = f'execute unless score #built {OBJ} matches 1 run return 0'

KINDS = ('beam', 'sensor', 'mount')
# How many of each module a lane's turret holds, in slot order.
LANES = {'plain': (0, 0, 0), 'beam1': (1, 0, 0), 'beam2': (2, 0, 0), 'sensors1': (0, 1, 0), 'sensors2': (0, 2, 0),
         'mount1': (0, 0, 1), 'mount2': (0, 0, 2), 'full': (2, 2, 2), 'cooled': (0, 0, 0), 'refused': (0, 0, 0)}
NAMES = {'plain': 'No modules', 'beam1': 'Beam I', 'beam2': 'Beam II', 'sensors1': 'Sensors I', 'sensors2': 'Sensors II',
         'mount1': 'Mount I', 'mount2': 'Mount II', 'full': 'Fully fitted', 'cooled': 'Radiators', 'refused': 'Refused ice'}
ROW = [lane for lane in LANES if lane not in ('cooled', 'refused')]
COOLED = ('sensors2', 'full', 'cooled')
SPACING, TURRET_Z = 48, 20
# How far to either side a husk paces, and along which line.
PACES = {'sensors1': (5, 1), 'mount1': (12, 17)}
LOOP = 9
X_MIN, X_MAX, Z_MIN, Z_MAX = -84, SPACING * len(LANES) + 24, -24, 44
ARCHITECT, HUSK, PACER = 'turretmod_architect', 'turretmod_husk', 'turretmod_pacer'
# The ground under a husk says which way it goes on: its concrete, and the two parts of its motion.
WAYS = {'east': ('lime', 0.12, 0), 'south': ('light_blue', 0, 0.12), 'west': ('red', -0.12, 0), 'north': ('yellow', 0, -0.12)}


def tell(text, function=None):
    value = {'text': text, 'color': 'aqua'}
    if function:
        value['clickEvent'] = {'action': 'run_command', 'value': f'/function {NS}:{function}'}
    return 'tellraw @s '+json.dumps(value)


def button(*lines):
    return '\n'.join([GUARD, *lines, 'return 1'])


def middle(lane): return SPACING * (1 + list(LANES).index(lane))
def at(lane, dx, dy, z): return middle(lane) + dx, Y + dy, z
def turret(lane): return at(lane, 0, 0, TURRET_Z)
def cores(lane): return [at(lane, dx, 0, 26) for dx in (6, 9)]
def banks(lane): return [at(lane, dx, 0, 25) for dx in ((3, -5) if lane == 'full' else (3,))]
def tracker(lane): return at(lane, -3, 0, 22 if lane == 'sensors1' else 25)
def port(lane): return at(lane, 0, 0, TURRET_Z + 1)
def radiators(lane): return [at(lane, dx, 0, TURRET_Z + 3) for dx in (-2, 2)]


# The model row stands west of the base, which keeps the Defense Touches lab's own coordinates.
ROW_X = -60
ROW_CORE, ROW_TRACKER = (ROW_X, Y, 26), (ROW_X - 3, Y, 25)
ROW_BANKS = [(ROW_X + dx, Y, 25) for dx in (3, 6)]
def row_turret(i): return ROW_X - 14 + 4 * i, Y + 1, TURRET_Z

MAST = (-2, Y + 3, 12)
MAST_PORT, MAST_RADIATORS = (-2, Y + 3, 13), [(-5, Y, 13), (-7, Y, 13)]
# With the house's eight, enough for all four rods.
MORE_RADIATORS = [(x, Y + 5, 26) for x in (-4, -2, 2, 4)]


def modules(lane):
    items = ','.join(f'{{Slot:{slot}b,id:"frozendawn:turret_{kind}_module",count:{count}}}'
                     for slot, (kind, count) in enumerate(zip(KINDS, LANES[lane])) if count)
    return f'modules:{{Items:[{items}]}}'


def turret_state(lane, armed=1):
    return f'{{armed:{armed}b,cutoff:1b,wear:0,heat:0d,lockout:0,{modules(lane)}}}'


def place_turret(p, lane, armed=1):
    # Placed as if by the player, so its kills are theirs.
    return [f'setblock {pos(p)} frozendawn:sweep_turret[face=floor,facing=north]{turret_state(lane, armed)}',
            f'data modify block {pos(p)} placer set from entity @s UUID', f'data merge block {pos(p)} {{placer_name:"Dev"}}']


def wall(lane):
    kind = {'beam2': 'packed_ice', 'refused': 'ice'}.get(lane)
    x = middle(lane)
    return [f'fill {x - 7} {Y} 14 {x + 7} {Y + 2} 14 minecraft:{kind}'] if kind else []


def pads(lane):
    """The strips or corners that turn the husk."""
    x = middle(lane)
    if lane == 'mount2':
        corners = {'east': (-LOOP, -LOOP), 'south': (LOOP, -LOOP), 'west': (LOOP, LOOP), 'north': (-LOOP, LOOP)}
        return [f'fill {x + dx - 2} 64 {TURRET_Z + dz - 2} {x + dx + 2} 64 {TURRET_Z + dz + 2} minecraft:{WAYS[way][0]}_concrete'
                for way, (dx, dz) in corners.items()]
    reach, z = PACES.get(lane, (5, 9))
    return [f'fill {x - reach - 1} 64 {z - 2} {x - reach} 64 {z + 2} minecraft:lime_concrete',
            f'fill {x + reach} 64 {z - 2} {x + reach + 1} 64 {z + 2} minecraft:red_concrete']


def lane_blocks(lane):
    lines = [*place_turret(turret(lane), lane, armed=int(lane != 'refused')),
             *(f'setblock {pos(p)} frozendawn:geothermal_core{{PowerShare:100,HeatShare:0}}' for p in cores(lane)),
             f'setblock {pos(tracker(lane))} frozendawn:wall_tracker[face=floor,facing=north]',
             *(f'setblock {pos(p)} frozendawn:battery_bank{{Items:{bank_items()}}}' for p in banks(lane)),
             *pads(lane), *wall(lane), f'setblock {middle(lane) + 3} 64 28 minecraft:gold_block']
    if lane in COOLED:
        lines += [f'setblock {pos(port(lane))} frozendawn:coolant_port', *(f'setblock {pos(p)} frozendawn:reactor_radiator' for p in radiators(lane))]
    return lines


def row_blocks():
    lines = [f'setblock {pos(ROW_CORE)} frozendawn:geothermal_core{{PowerShare:100,HeatShare:0}}',
             *(f'setblock {pos(p)} frozendawn:battery_bank{{Items:{bank_items()}}}' for p in ROW_BANKS),
             f'setblock {pos(ROW_TRACKER)} frozendawn:wall_tracker[face=floor,facing=north]']
    for i, lane in enumerate(ROW):
        x, y, z = row_turret(i)
        text = ','.join("'"+json.dumps({'text': line})+"'" for line in ('', NAMES[lane], '', ''))
        lines += [f'setblock {x} {y - 1} {z} minecraft:polished_deepslate', *place_turret((x, y, z), lane),
                  f'setblock {x} {y - 1} {z - 1} minecraft:oak_wall_sign[facing=north]{{front_text:{{has_glowing_text:1b,color:"white",messages:[{text}]}}}}']
    return lines


def base_blocks():
    x, y, z = MAST
    return [*(line for line in base.house() if 'large_power_relay' not in line), *base.yard_blocks(),
            *(f'setblock {pos(p)} frozendawn:reactor_radiator' for p in (*MORE_RADIATORS, *MAST_RADIATORS)),
            f'fill {x} {Y} {z} {x} {y - 1} {z} minecraft:polished_deepslate', *place_turret(MAST, 'full'),
            f'setblock {pos(MAST_PORT)} frozendawn:coolant_port', 'setblock 0 64 2 minecraft:gold_block']


def base_links():
    skip = {base.RELAY, base.FAULT_RELAY, base.ICARUS_RELAY, base.ICARUS_PORT}
    return ([(a, b) for a, b in base.links() if not {a, b} & skip] + [(base.BANK, MAST)]
            + [(base.PORTS[r[0] > 0], r) for r in MORE_RADIATORS] + [(MAST_PORT, r) for r in MAST_RADIATORS])


def links():
    out = base_links() + [(ROW_CORE, p) for p in (*ROW_BANKS, ROW_TRACKER, *(row_turret(i) for i in range(len(ROW))))]
    for lane in LANES:
        first, second = cores(lane)
        out += [(first, p) for p in (second, turret(lane), tracker(lane), *banks(lane))]
        if lane in COOLED: out += [(port(lane), r) for r in radiators(lane)]
    return out


def fill_bank(p, items=None):
    return f'data merge block {pos(p)} {{Items:{items or bank_items()}}}'


def kill_husk(lane): return f'kill @e[tag={HUSK}_{lane}]'


def summon_husk(lane):
    dx, z = (0, TURRET_Z - LOOP) if lane == 'mount2' else (0, PACES.get(lane, (5, 9))[1])
    return [kill_husk(lane),
            f'summon minecraft:husk {middle(lane) + dx + 0.5} {Y} {z + 0.5} {{Tags:["{HUSK}","{PACER}","{HUSK}_{lane}"],PersistenceRequired:1b,'
            'CanPickUpLoot:0b,attributes:[{id:"minecraft:generic.max_health",base:400d},{id:"minecraft:generic.movement_speed",base:0d},'
            '{id:"minecraft:generic.knockback_resistance",base:1d}],Health:400f}',
            f'tag @e[tag={HUSK}_{lane}] add turretmod_east']


def pace():
    husks = f'@e[type=minecraft:husk,tag={PACER}]'
    lines = []
    for way, (colour, _, _) in WAYS.items():
        lines += [f'execute as {husks} at @s if block ~ 64 ~ minecraft:{colour}_concrete run tag @s add turretmod_{way}',
                  *(f'execute as {husks} at @s if block ~ 64 ~ minecraft:{colour}_concrete run tag @s remove turretmod_{other}' for other in WAYS if other != way)]
    for way, (_, x, z) in WAYS.items():
        # Both parts. With no walk of its own and no knockback, this is all that moves it, so it keeps to its line.
        for i, speed in ((0, x), (2, z)):
            lines.append(f'execute as @e[type=minecraft:husk,tag={PACER},tag=turretmod_{way}] run data modify entity @s Motion[{i}] set value {speed}d')
    return lines


BASE_MOB = 'turretmod_base'
# An invulnerable villager in the yard brings the husks in even in Creative.
BAIT = f'summon minecraft:villager 3.5 {Y} 14.5 {{Tags:["{BASE_MOB}"],PersistenceRequired:1b,NoAI:1b,Invulnerable:1b,Silent:1b}}'
WAVE = [f'summon minecraft:husk {x} {Y} {z} {{Tags:["{BASE_MOB}"],PersistenceRequired:1b,CanPickUpLoot:0b}}'
        for z in (-8.5, -11.5) for x in (-6.5, -2.5, 2.5, 6.5)]
BASE_BUTTONS = [tell(text, name) for text, name in (('[Wave of husks]', 'base_wave'), ('[One Architect]', 'base_one'), ('[Three Architects]', 'base_three'),
                                                    ('[Survival, with a badge]', 'survival'), ('[Creative]', 'creative'), ('[Reset the base]', 'base_reset'), ('[Lab menu]', 'controls'))]


def architects_at(*spots):
    return [f'kill @e[tag={ARCHITECT}]',
            *(f'summon frozendawn:architect {x + 0.5} {Y} {z} {{Tags:["{ARCHITECT}"],PersistenceRequired:1b,Rotation:[0f,0f]}}' for x, z in spots)]


def base_architects(*xs): return architects_at(*((x, -12.5) for x in xs))


ROW_VIEW = f'tp @s {ROW_X}.5 65 10.5 0 0'


def scripts():
    kit = [('frozendawn:turret_beam_module', 4), ('frozendawn:turret_sensor_module', 4), ('frozendawn:turret_mount_module', 4),
           ('frozendawn:sweep_turret', 4), ('frozendawn:orsa_id_badge', 1), ('frozendawn:conduit_binder', 1),
           ('frozendawn:superconducting_coil_scrap', 16), ('frozendawn:wall_tracker', 2), ('frozendawn:sever_lash', 1),
           ('frozendawn:coolant_port', 2), ('frozendawn:reactor_radiator', 4), ('minecraft:iron_pickaxe', 1), ('minecraft:iron_sword', 1)]
    items = [f'{{Slot:{i}b,id:"{name}",count:{count}}}' for i, (name, count) in enumerate(kit)] + [
        f'{{Slot:{i}b,id:"frozendawn:power_cell",count:1,components:{{"frozendawn:cell_joules":500000}}}}' for i in range(18, 22)]
    loaded = ' '.join(f'if loaded {x} 65 {z}' for x in range(X_MIN, X_MAX + 1, SPACING) for z in (Z_MIN, Z_MAX))
    setup = [f'execute unless score #built {OBJ} matches -1 run return 0', f'scoreboard players set #built {OBJ} -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false', 'gamerule keepInventory true',
             'gamerule announceAdvancements false', 'gamerule sendCommandFeedback false', 'gamerule commandBlockOutput false',
             'time set midnight', 'weather clear',
             *(f'fill {x} 64 {Z_MIN} {min(x + 99, X_MAX)} 64 {Z_MAX} minecraft:smooth_stone' for x in range(X_MIN, X_MAX + 1, 100)),
             *row_blocks(), *base_blocks(), *(line for lane in LANES for line in lane_blocks(lane)),
             f'setblock {ROW_X + 3} {Y} 8 minecraft:chest[facing=west]{{Items:[{",".join(items)}]}}', f'setblock {ROW_X} 64 10 minecraft:gold_block',
             'clear @s', f'setworldspawn {ROW_X} 65 10', f'spawnpoint @s {ROW_X} 65 10', ROW_VIEW,
             f'scoreboard players set #built {OBJ} 1', f'function {NS}:controls', 'return 1']
    result = {
        'load': '\n'.join([f'scoreboard objectives add {OBJ} dummy',
                           f'execute unless score #built {OBJ} matches -2..1 run scoreboard players set #built {OBJ} 0',
                           f'scoreboard players set #opened {OBJ} 100', f'scoreboard players set #refill {OBJ} 0',
                           f'execute if score #built {OBJ} matches 1 as @a run function {NS}:controls']),
        'bootstrap': '\n'.join([f'execute unless score #built {OBJ} matches 0 run return 0',
                                f'forceload add {X_MIN} {Z_MIN} {X_MAX} {Z_MAX}', f'scoreboard players set #built {OBJ} -1', 'return 1']),
        'tick': '\n'.join([f'execute if score #built {OBJ} matches 0 as @a[limit=1] run function {NS}:bootstrap',
                           f'execute if score #built {OBJ} matches -1 {loaded} as @a[limit=1] run function {NS}:setup',
                           *pace(),
                           # A reopened world has nobody for the cooled turret to fire at, so its radiators must be cold.
                           f'execute if score #opened {OBJ} matches 1.. run {kill_husk("cooled")}',
                           f'execute if score #opened {OBJ} matches 1.. run scoreboard players remove #opened {OBJ} 1',
                           # Turrets drain their banks faster than the cores fill them. The plain lane has power buttons, so its bank is left alone.
                           f'scoreboard players add #refill {OBJ} 1',
                           *(f'execute if score #built {OBJ} matches 1 if score #refill {OBJ} matches 200.. run {fill_bank(p)}'
                             for p in (*ROW_BANKS, *(p for lane in LANES if lane != 'plain' for p in banks(lane)))),
                           f'execute if score #refill {OBJ} matches 200.. run scoreboard players set #refill {OBJ} 0']),
        'setup': '\n'.join(setup),
        'controls': button(
            tell('TURRET MODULES CHECK: Creative, midnight. Modules and the rest are in the chest beside the first gold block.'),
            tell('[The row, from 10 blocks]', 'row'), tell('[The base]', 'base'), *(tell(f'[{NAMES[lane]}]', lane) for lane in LANES),
            tell('[Clear everything alive]', 'clear_mobs'), tell('[Survival, with a badge]', 'survival'), tell('[Creative]', 'creative'),
            tell('[Refill every bank]', 'refill')),
        'row': button(ROW_VIEW, tell('One turret per module tier, 10 blocks off. An empty hand on a turret opens its screen.'), tell('[Lab menu]', 'controls')),
        'clear_mobs': button(*(f'kill @e[tag={tag}]' for tag in (ARCHITECT, HUSK, BASE_MOB)), tell('All gone.')),
        'survival': button('gamemode survival @s', 'effect give @s minecraft:instant_health 1 4 true', 'give @s frozendawn:orsa_id_badge',
                           tell('Survival. The turrets spare whoever carries the badge; their bolts do not. The Architects are after you.')),
        'creative': button('gamemode creative @s', 'effect clear @s minecraft:resistance', tell('Creative: the turrets leave you alone.')),
        'base': button('tp @s 0.5 65 2.5 0 0',
                       tell('The base: a fully fitted turret on the mast, 25 kW armed and 140 kW firing, on a CFU-7 that gives about 120 kW at most, so a long fight drains the bank. The Power Monitor is in the house. The gate opens to the badge.'),
                       *BASE_BUTTONS),
        'base_wave': button(f'kill @e[tag={BASE_MOB}]', BAIT, *WAVE, tell('Eight husks north of the yard, on their way in.')),
        'base_one': button(*base_architects(0), tell('One Architect north of the yard. It wants a player in Survival.')),
        'base_three': button(*base_architects(-6, 0, 6), tell('Three Architects north of the yard. They want a player in Survival.')),
        'base_reset': button(f'kill @e[tag={BASE_MOB}]', f'kill @e[tag={ARCHITECT}]', *base.yard_blocks(),
                             f'data merge block {pos(MAST)} {turret_state("full")}', fill_bank(base.BANK),
                             f'data merge block {pos(base.REACTOR)} {{{base.core_state(True)}}}',
                             tell('Fence whole, turret cold, bank full, reactor hot.')),
        'refill': button(*(fill_bank(p) for p in [base.BANK, *ROW_BANKS, *(p for lane in LANES for p in banks(lane))]), tell('Every bank full.')),
    }
    views = {
        'plain': ['No modules: 16 blocks, 45 degrees to either side, 80 kW while firing. Compare the others with this one.',
                  'Its power: starved, it keeps its aim and cannot fire. When power comes back, the laser must rest half a second before the first bolt.'],
        'beam1': ['Beam I: bolts hit harder, at the same rate. 90 kW while firing.'],
        'beam2': ['Beam II: harder still, a burn as deep as the Lash, and it fires through packed ice. 100 kW while firing.'],
        'sensors1': ['Sensors I: reaches 20 blocks. The husk paces 18 blocks off, where a turret without them does nothing.'],
        'sensors2': ['Sensors II: a target that stops stays a target for 10 seconds. Send the husk, let the turret fire, then freeze it. The plain turret drops a frozen husk at once.'],
        'mount1': ['Mount I: covers 90 degrees to either side.'],
        'mount2': ['Mount II: covers the whole circle. The husk walks round it.'],
        'full': ['Beam II, Sensors II and Mount II, 140 kW while firing, with two radiators and two banks. Does it still lose to a determined attack?'],
        'cooled': ['Two radiators. Send the husk, and once the radiators glow, Save and Quit while the turret is firing. Reopen the world: the husk is gone and the radiators must be cold.'],
        'refused': ['The ice is closed to a player in Adventure mode and open to the turret. The start button makes you one, with a Lash and a badge.',
                    'Hold the Lash on the ice straight in front of the turret, standing to one side. After 8 seconds the turret arms: it must still melt the ice in its line, though yours stays.'],
    }
    extra = {
        'plain': [('Starve it', 'plain_starve'), ('Cut all power', 'plain_cut'), ('Power back', 'plain_power')],
        'full': [('Three Architects', 'full_three')],
        'refused': [('Start', 'refused_start')],
    }

    def architects(lane, *offsets):
        return architects_at(*((middle(lane) + dx, -11.5) for dx in offsets))

    for lane, lines in views.items():
        x, husk = middle(lane), f'@e[tag={HUSK}_{lane}]'
        result[f'{lane}_husk'] = button(*summon_husk(lane), tell('A heavy husk (400 health) is walking.'))
        result[f'{lane}_freeze'] = button(f'tag {husk} remove {PACER}', f'execute as {husk} run data merge entity @s {{NoAI:1b,Motion:[0d,0d,0d]}}', tell('The husk stands still.'))
        result[f'{lane}_walk'] = button(f'execute as {husk} run data merge entity @s {{NoAI:0b}}', f'tag {husk} add {PACER}', tell('The husk walks again.'))
        result[f'{lane}_clear'] = button(kill_husk(lane), tell('Husk gone.'))
        result[f'{lane}_architect'] = button(*architects(lane, 0), tell('One Architect, 32 blocks in front of the turret. It wants a player in Survival.'))
        result[f'{lane}_reset'] = button(f'data merge block {pos(turret(lane))} {turret_state(lane, int(lane != "refused"))}', *wall(lane), *(fill_bank(p) for p in banks(lane)),
                                         tell('Turret cold, bank full, modules as they were.'))
        result[lane] = button(f'tp @s {x + 3}.5 65 28.5 180 0', *(tell(text) for text in lines),
                              *(tell(f'[{text}]', name) for text, name in extra.get(lane, [])),
                              tell('[Send the husk]', f'{lane}_husk'), tell('[Freeze the husk]', f'{lane}_freeze'), tell('[Let it walk]', f'{lane}_walk'),
                              tell('[Remove the husk]', f'{lane}_clear'), tell('[One Architect]', f'{lane}_architect'),
                              tell('[Reset the turret]', f'{lane}_reset'), tell('[Lab menu]', 'controls'))
    plain_bank = banks('plain')[0]

    def plain_cores(share):
        return [f'data merge block {pos(p)} {{PowerShare:{share}}}' for p in cores('plain')]

    result.update({
        'plain_starve': button(fill_bank(plain_bank, '[]'), *plain_cores(100), tell('Bank empty: enough to aim, not to fire.')),
        'plain_cut': button(fill_bank(plain_bank, '[]'), *plain_cores(0), tell('No power at all.')),
        'plain_power': button(fill_bank(plain_bank), *plain_cores(100), tell('Power back.')),
        'full_three': button(*architects('full', -6, 0, 6), tell('Three Architects, 32 blocks in front of the turret. They want a player in Survival.')),
        'refused_start': button(f'data merge block {pos(turret("refused"))} {turret_state("refused", 0)}', *wall('refused'), *summon_husk('refused'),
                                'gamemode adventure @s', 'effect give @s minecraft:resistance infinite 4 true', 'clear @s frozendawn:sever_lash', 'clear @s frozendawn:orsa_id_badge',
                                'give @s frozendawn:sever_lash', 'give @s frozendawn:orsa_id_badge',
                                f'tp @s {middle("refused") + 3}.5 65 20.5 165 0', f'schedule function {NS}:refused_arm 8s replace',
                                tell('Adventure. Hold the Lash on the ice now. [Creative] in the lab menu ends it.'), tell('[Creative]', 'creative')),
        'refused_arm': button(f'data merge block {pos(turret("refused"))} {{armed:1b}}'),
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
                 'SpawnX': (3, ROW_X), 'SpawnY': (3, 65), 'SpawnZ': (3, 10)})
    version = data['DataVersion']
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    entries = [{'a': (4, as_long(*a)), 'b': (4, as_long(*b))} for a, b in links()]
    network = {'data': (10, {'version': (3, 1), 'links': (9, (10, entries))}), 'DataVersion': version}
    (destination/'data/frozendawn_power_network.dat').write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, network)))
    report = destination/'preparation.json'; info = json.loads(report.read_text())
    info.update({'mode': 'Creative, midnight', 'prelinked': len(entries),
                 'fixtures': 'a row of eight turrets, one per module tier; the Defense Touches base on its CFU-7 with a fully fitted turret on a mast; a lane each for no modules, every tier and a full fit, with a husk and an '
                             'Architect on buttons; cooled and refused-ice lanes; modules in a chest'})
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
