#!/usr/bin/env python3
"""Prepare a fresh Tracker Check lab from generator metadata only; never overwrite a save.

Creative, at midnight. Three stations, each a gold block with the view south (+Z): a pen of walking animals behind a
stone wall with a still armor stand in plain sight; a dark cave with a wall tracker and two Sentinel floodlights on one
prelinked, powered network, watched through a glass wall; and a snowfield. Advancements are filtered as in every
generated playtest world, except this slice's two, which the owner checks: this world's pack carries copies of them.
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

TITLE = 'Tracker Check'
NS = 'tracker_check'
PACK = 'tracker-check'
GUARD = 'execute unless score #built tracker matches 1 run return 0'
FULL_CELL = 500_000
CORE = (40, 65, 4)
TRACKER = (40, 65, 10)
FLOOD_WEST = (33, 67, 14)
FLOOD_EAST = (47, 67, 18)


def tell(text, function=None):
    value = {'text': text, 'color': 'aqua'}
    if function:
        value['clickEvent'] = {'action': 'run_command', 'value': '/function '+NS+':'+function}
    return 'tellraw @s '+json.dumps(value)


def links():
    return [(CORE, TRACKER), (CORE, FLOOD_WEST), (CORE, FLOOD_EAST)]


def pen_animals():
    """Ten walkers, so a ping that catches them all is more than eight blips."""
    kinds = ['pig', 'sheep', 'cow', 'pig', 'sheep', 'cow', 'pig', 'chicken', 'sheep', 'cow']
    return ['kill @e[tag=tracker_pen]'] + [
        f'summon minecraft:{kind} {-4.5 + 2 * (i % 5)} 65 {10.5 + 3 * (i // 5)} {{Tags:["tracker_pen"],PersistenceRequired:1b}}'
        for i, kind in enumerate(kinds)]


def cave_pigs():
    return ['kill @e[tag=tracker_cave]'] + [
        f'summon minecraft:pig {x} 65 23.5 {{Tags:["tracker_cave"],PersistenceRequired:1b}}' for x in (37.5, 40.5, 43.5)]


def pos(p):
    return ' '.join(map(str, p))


def scripts():
    cell = f'frozendawn:power_cell[frozendawn:cell_joules={FULL_CELL}]'
    setup = ['execute unless score #built tracker matches -1 run return 0',
             'scoreboard players set #built tracker -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false',
             'gamerule doWeatherCycle false', 'gamerule keepInventory true', 'gamerule announceAdvancements false',
             'gamerule sendCommandFeedback false', 'gamerule commandBlockOutput false',
             'time set midnight', 'weather clear',
             'fill -16 64 -24 96 64 32 minecraft:smooth_stone',
             # Pen: a stone wall six blocks south, a fenced pen behind it, and an armor stand in plain sight.
             'fill -7 65 6 7 69 6 minecraft:stone',
             'fill -7 65 8 7 65 18 minecraft:oak_fence hollow', 'fill -6 65 9 6 65 17 minecraft:air',
             'kill @e[tag=tracker_stand]',
             'summon minecraft:armor_stand 2.5 65 3.5 {Tags:["tracker_stand"],Rotation:[180f,0f],ShowArms:1b}',
             *pen_animals(),
             # Cave: dark stone, its north wall glass to watch through, a geothermal core at 10% (2 kW) feeding a
             # wall tracker on the floor and two Sentinel floodlights on the side walls.
             'fill 32 64 2 48 72 26 minecraft:stone hollow',
             'fill 33 65 2 47 71 2 minecraft:glass',
             f'setblock {pos(CORE)} frozendawn:geothermal_core{{HeatShare:0,PowerShare:10,HeatBalance:0d}}',
             f'setblock {pos(TRACKER)} frozendawn:wall_tracker[face=floor,facing=south]',
             f'setblock {pos(FLOOD_WEST)} frozendawn:floodlight[face=wall,facing=east,enabled=true,sentinel=true]',
             f'setblock {pos(FLOOD_EAST)} frozendawn:floodlight[face=wall,facing=west,enabled=true,sentinel=true]',
             # Snowfield: snowy plains to the east, snowing only when asked.
             'fillbiome 72 56 -24 96 88 32 minecraft:snowy_plains',
             *(f'setblock {x} 64 0 minecraft:gold_block' for x in (0, 80)), 'setblock 40 64 -16 minecraft:gold_block',
             'clear @s', 'item replace entity @s hotbar.0 with frozendawn:proximity_tracker',
             f'item replace entity @s hotbar.1 with {cell}', f'item replace entity @s inventory.0 with {cell}',
             'item replace entity @s hotbar.2 with frozendawn:wall_tracker 4', 'item replace entity @s hotbar.3 with frozendawn:floodlight 4',
             'item replace entity @s hotbar.4 with frozendawn:conduit_binder',
             'setworldspawn 0 65 0', 'spawnpoint @s 0 65 0', 'tp @s 0.5 65 0.5 0 0',
             'scoreboard players set #built tracker 1', 'function '+NS+':controls', 'return 1']
    result = {
        'load': 'scoreboard objectives add tracker dummy\nexecute unless score #built tracker matches -2..1 run scoreboard players set #built tracker 0\nexecute if score #built tracker matches 1 as @a run function '+NS+':controls',
        'bootstrap': '\n'.join(['execute unless score #built tracker matches 0 run return 0',
                               'forceload add -16 -24 96 32', 'scoreboard players set #built tracker -1', 'return 1']),
        'tick': '\n'.join(['execute if score #built tracker matches 0 as @a[limit=1] run function '+NS+':bootstrap',
                          'execute if score #built tracker matches -1 if loaded -16 65 -24 if loaded 96 65 32 as @a[limit=1] run function '+NS+':setup']),
        'setup': '\n'.join(setup),
        'controls': '\n'.join([GUARD,
            tell('TRACKER CHECK: Creative, midnight. Use the tracker in hand to switch it on; a charged cell is in your pack.'),
            tell('[Pen: through the wall]', 'pen'), tell('[Cave: Sentinel floodlights]', 'cave'), tell('[Snow: noise]', 'snow'),
            tell('[Release cave pigs]', 'release'), tell('[Clear cave pigs]', 'clear_cave'), tell('[Respawn pen]', 'respawn'),
            tell('[Snow on]', 'snow_on'), tell('[Snow off]', 'snow_off'), tell('[Fresh tracker and cells]', 'kit'), 'return 1']),
        'release': '\n'.join([GUARD, *cave_pigs(), tell('Three pigs loose at the far end of the cave.'), 'return 1']),
        'clear_cave': '\n'.join([GUARD, 'kill @e[tag=tracker_cave]', tell('Cave pigs gone.'), 'return 1']),
        'respawn': '\n'.join([GUARD, *pen_animals(), tell('Pen respawned: ten animals.'), 'return 1']),
        'snow_on': '\n'.join([GUARD, 'weather rain', tell('It snows on the snowfield (and rains elsewhere).'), 'return 1']),
        'snow_off': '\n'.join([GUARD, 'weather clear', tell('Clear.'), 'return 1']),
        'kit': '\n'.join([GUARD, 'give @s frozendawn:proximity_tracker', f'give @s {cell} 2', 'return 1'])}
    views = {
        'pen': ((0.5, 65, 0.5), ['Ten animals walk in a pen behind the stone wall ahead; an armor stand stands in plain sight to the right.',
                                 'Hold the tracker and switch it on: low left, the fan shows a dot for each animal that moved since the last ping, every two seconds, with a ping and, when there is a blip, a return beep that rises as the nearest closes.',
                                 'The armor stand never shows. Neither does an animal standing still. The number is the nearest blip in metres; ABOVE or BELOW marks one off your level.',
                                 'Turn your back: the pen leaves the fan (120 degrees, 32 blocks).',
                                 'Stand against the wall with an animal walking just behind it for Signal\'s Moving; catch more than eight at once for Game Over, Man. Watch for the toasts.']),
        'cave': ((40.5, 65, -15.5), ['The cave is dark. Its wall tracker (floor, middle) and two Sentinel floodlights (side walls) share a 2 kW core; you stand 25 blocks from the tracker, out of its reach.',
                                    'Click [Release cave pigs]: within a few seconds of a pig moving, the tracker lens flashes and both floodlights snap on, throwing beams across the cave.',
                                    'Click [Clear cave pigs]: the lights go out on the next ping. Walk in yourself and you are a mover too.',
                                    'Empty hand on a floodlight switches it; sneak and use toggles Sentinel (amber lamp on top). The power monitor and binder work as on any grid light.']),
        'snow': ((80.5, 65, 0.5), ['A snowy plain with nothing alive within the tracker\'s reach.',
                                  'Click [Snow on] and hold the tracker on: now and then a ping shows one or two blips that are not there. They never earn an advancement.']),
    }
    for name, (position, lines) in views.items():
        result[name] = '\n'.join([GUARD, 'tp @s '+pos(position)+' 0 0',
                                  *(tell(line) for line in lines), tell('[Lab menu]', 'controls'), 'return 1'])
    return result


ROOT = Path(__file__).resolve().parent.parent
ADVANCEMENTS = ROOT/'src/main/resources/data/frozendawn/advancement'


def tracker_advancements(pack):
    """Signal's Moving and Game Over, Man, as the mod defines them, but Signal's Moving a root: the filter drops theirs."""
    out = pack/'data/frozendawn/advancement'
    out.mkdir(parents=True, exist_ok=True)
    for name in ('signals_moving', 'game_over_man'):
        advancement = json.loads((ADVANCEMENTS/f'{name}.json').read_text())
        if name == 'signals_moving':
            del advancement['parent']
            advancement['display']['background'] = 'minecraft:textures/block/smooth_stone.png'
        else:
            advancement['parent'] = 'frozendawn:signals_moving'
        (out/f'{name}.json').write_text(json.dumps(advancement, indent=2)+'\n')


def prepare_world(source, destination, title=TITLE):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source,destination,title=title,namespace=NS,pack=PACK,build_scripts=scripts,surface=64,structures=False)
    tracker_advancements(destination/'datapacks'/PACK)
    # Lock the difficulty the shared lab chose, and give the save the empty dragon fight the client logs as missing.
    level=destination/'level.dat';stream=io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1)==b'\x0a';nbt.string(stream);root=nbt.read(stream,10)
    data=root['Data'][1]
    data.update({'DifficultyLocked':(1,1),'DragonFight':(10,{}),'SpawnX':(3,0),'SpawnY':(3,65),'SpawnZ':(3,0)})
    version=data['DataVersion']
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10,root)))
    entries=[{'a':(4,as_long(*a)),'b':(4,as_long(*b))} for a,b in links()]
    network={'data':(10,{'version':(3,1),'links':(9,(10,entries))}),'DataVersion':version}
    (destination/'data/frozendawn_power_network.dat').write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10,network)))
    report=destination/'preparation.json';info=json.loads(report.read_text())
    info.update({'mode':'Creative, midnight','prelinked':len(entries),
                 'fixtures':'pen of ten walking animals behind a stone wall with a still armor stand in plain sight; dark '
                             'glass-fronted cave with a wall tracker and two Sentinel floodlights on a prelinked 2 kW core, '
                             'cave pigs on a button; snowy-plains snowfield with snow on a button'})
    report.write_text(json.dumps(info,indent=2)+'\n')
    print(destination.resolve())


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source',type=Path);parser.add_argument('--destination',type=Path);parser.add_argument('--pack-only',type=Path);parser.add_argument('--title',default=TITLE)
    args=parser.parse_args()
    if args.pack_only: pack_only(args.pack_only,title=TITLE,namespace=NS,build_scripts=scripts)
    elif args.source and args.destination: prepare_world(args.source,args.destination,args.title)
    else: parser.error('Use --source/--destination or --pack-only')
