#!/usr/bin/env python3
"""Fresh descent labs: Descent Pieces Check (slice 1), Descent Chambers Check (slice 2), Descent Worldgen Check
(slice 3) and Founder Echo Check (slice 4).

Descent Pieces Check: the descent's slice 1 pieces laid out as the descent runs.

A flat Creative lab. Ten bays run east, each two blocks lower than the last: the 1816 house, the eight cold
periods from the Maunder Minimum down to the Last Glacial Maximum, then chamber zero. Each era's bay holds its
motif on the back wall, its mark set into the wall and its instrument on the floor; the house also hangs the
portrait, and chamber zero holds only the scratches. Chat buttons move between bays and play each clip through
/fd descent play. Difficulty is locked and advancement popups are off. Never overwrites a save.

Descent Chambers Check: ordinary Overworld terrain from a fixed seed, Creative. Chat buttons place the whole
descent at the player's feet (/fd descent place) and go to each piece. The world's own pack hides every
advancement except To You, 200,000 Years Ago, and turns chat announcements on, so the owner sees its toast and
can check that nothing reaches chat. Difficulty is locked.

Descent Worldgen Check: a fresh world from the same fixed seed, in Survival. Nothing is placed: the world plans its
descent and builds it when the owner reaches fresh ground at the candidate. Chat buttons ask /fd descent where, whose
answer carries a button to the candidate or, once built, to the hatch. The same advancement pack and locked
difficulty as the Chambers save; the phase is paused.

Founder Echo Check: the Heart lab as Heart Memory Check builds it (a flat lab in Phase 2, paused, with an INTACT
Major Hearth and a LIVE Heart), in Creative so the Hearth leaves the player be, with nodes 1 to 4 already broken, so the next Echo is the last node's. Chat
buttons open the Heart's pit, set Cognitive Load to 60 so an Echo comes, break node 5, reset the nodes, and break
nodes 1 and 2 for a node 3 Echo to compare. The 1816 portrait hangs on a wall behind the spawn, on the pit's south
rim. Difficulty is locked and advancement popups are off.

Usage (lab client, run-lab/ directory); each save that does not exist yet is prepared, an existing one is left:
  python3 tools/prepare_the_descent_playtest.py --source <any closed level.dat> [--save pieces|chambers|both|worldgen|echo]
"""
import argparse
import fcntl
import gzip
import io
import json
from pathlib import Path

import prepare_blind_architect_playtest as nbt
import prepare_heart_memory_node_playtest as heart
from prepare_power_network_playtest import prepare, pack_only

TITLE = 'Descent Pieces Check'
NS = 'descent_pieces_check'
PACK = 'descent-pieces-check'
OBJECTIVE = 'descentpieces'
GUARD = f'execute unless score #built {OBJECTIVE} matches 1 run return 0'
DESTINATION = Path(__file__).resolve().parents[1]/'run-lab'/'saves'/TITLE

# era, clip, instrument, mark, standing (the count is for the owner's check: only the lab's chat buttons show it)
BAYS = [
    ('house_1816', 'music_box', 'music_box', 'ink_mark', 2),
    ('maunder', 'maunder', 'church_bell', 'panel_mark', 3),
    ('famine', 'famine', 'monastery_bell', 'glass_mark', 4),
    ('late_antique', 'late_antique', 'lyre', 'mosaic_mark', 5),
    ('bronze_age', 'bronze_age', 'bronze_lur', 'bronze_mark', 6),
    ('four_kiloyear', 'four_kiloyear', 'bull_lyre', 'clay_mark', 7),
    ('eight_kiloyear', 'eight_kiloyear', 'drum_and_whistle', 'plaster_mark', 8),
    ('younger_dryas', 'younger_dryas', 'stone_whistle', 'carved_mark', 9),
    ('glacial_maximum', 'glacial_maximum', 'bone_flute', 'ochre_mark', 10),
]
WIDTH = 12          # each bay is 12 blocks wide along x
WALL_Z = -6         # the back wall; bays open to the south
TOP = 64            # the first bay's floor; each bay sits two lower
LAST = len(BAYS)    # chamber zero's bay index


def floor(i):
    return TOP - 2*i


def tell(text, command=None, color='aqua'):
    value = {'text': text, 'color': color}
    if command:
        value['clickEvent'] = {'action': 'run_command', 'value': command}
    return 'tellraw @s '+json.dumps(value)


def painting(x, y, variant):
    """A painting on the back wall facing south (2D value 0), anchored at x, y."""
    return (f'summon minecraft:painting {x} {y} {WALL_Z+1} '
            f'{{facing:0b,variant:"frozendawn:descent/{variant}",block_pos:[I;{x},{y},{WALL_Z+1}]}}')


def bay(i):
    x0, f = i*WIDTH, floor(i)
    out = [f'fill {x0} {f+1} {WALL_Z} {x0+WIDTH-1} 74 {WALL_Z+12} minecraft:air',
           f'fill {x0} {f} {WALL_Z} {x0+WIDTH-1} {f} {WALL_Z+12} minecraft:stone_bricks',
           f'fill {x0} {f+1} {WALL_Z} {x0+WIDTH-1} {f+8} {WALL_Z} minecraft:smooth_stone']
    if i > 0:  # one step up to the bay above, in the middle
        out.append(f'fill {x0} {f+1} {WALL_Z+5} {x0} {f+1} {WALL_Z+7} minecraft:stone_brick_stairs[facing=west]')
    if i == LAST:
        out.append(painting(x0+6, f+3, 'chamber_zero_scratches'))
        return out
    era, _, instrument, mark, _ = BAYS[i]
    out += [painting(x0+6, f+4, era),
            f'setblock {x0+1} {f+2} {WALL_Z} frozendawn:descent_{mark}[facing=south]',
            f'setblock {x0+6} {f+1} {WALL_Z+3} frozendawn:descent_{instrument}[facing=south]']
    if era == 'house_1816':
        out.append(painting(x0+10, f+3, 'portrait_1816'))
    return out


def scripts():
    setup = [f'execute unless score #built {OBJECTIVE} matches -1 run return 0',
             f'scoreboard players set #built {OBJECTIVE} -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false',
             'gamerule doFireTick false', 'gamerule keepInventory true', 'gamerule commandBlockOutput false',
             'gamerule announceAdvancements false', 'gamerule sendCommandFeedback false',
             'time set 6000', 'weather clear', 'fd world pause', 'kill @e[type=minecraft:painting]']
    for i in range(LAST+1):
        setup += bay(i)
    setup += [f'setworldspawn 6 {TOP+1} 0', f'spawnpoint @s 6 {TOP+1} 0', f'tp @s 6.5 {TOP+1} 0.5 180 10',
              f'scoreboard players set #built {OBJECTIVE} 1', 'function '+NS+':controls', 'return 1']
    controls = [GUARD, tell('DESCENT PIECES CHECK: bays run east and down, the house first, chamber zero last. '
                            'Use each instrument, then use it again while it plays: it must not restart.')]
    result = {}
    for i in range(LAST+1):
        x0, f = i*WIDTH, floor(i)
        name = 'chamber_zero' if i == LAST else BAYS[i][0]
        label = name if i == LAST else f'{name} ({BAYS[i][4]} standing)'
        controls.append(tell(f'[{label}]', f'/function {NS}:bay_{name}', 'yellow'))
        clip = 'icicle' if i == LAST else BAYS[i][1]
        result[f'bay_{name}'] = '\n'.join([GUARD, f'tp @s {x0+6.5} {f+1} {WALL_Z+8.5} 180 10',
                                           tell(f'[Play the {clip} clip here]', f'/fd descent play {clip}', 'gold'),
                                           tell('[Bays]', f'/function {NS}:controls', 'gray'), 'return 1'])
    controls.append('return 1')
    result.update({
        'load': f'scoreboard objectives add {OBJECTIVE} dummy\nexecute unless score #built {OBJECTIVE} matches -2..1 run scoreboard players set #built {OBJECTIVE} 0\nexecute if score #built {OBJECTIVE} matches -2..-1 run scoreboard players set #built {OBJECTIVE} 0',
        'bootstrap': '\n'.join([f'execute unless score #built {OBJECTIVE} matches 0 run return 0',
                               f'forceload add -16 -16 {WIDTH*(LAST+1)+16} 16', f'scoreboard players set #built {OBJECTIVE} -1', 'return 1']),
        'tick': '\n'.join([f'execute if score #built {OBJECTIVE} matches 0 as @a[limit=1] run function '+NS+':bootstrap',
                          f'execute if score #built {OBJECTIVE} matches -1 if loaded -16 64 -16 if loaded {WIDTH*(LAST+1)+16} 64 16 as @a[limit=1] run function '+NS+':setup',
                          f'execute if score #built {OBJECTIVE} matches 1 run forceload remove -16 -16 {WIDTH*(LAST+1)+16} 16']),
        'setup': '\n'.join(setup),
        'controls': '\n'.join(controls)})
    return result


CHAMBERS_TITLE = 'Descent Chambers Check'
CHAMBERS_NS = 'descent_chambers_check'
CHAMBERS_PACK = 'descent-chambers-check'
CHAMBERS_OBJECTIVE = 'descentchambers'
CHAMBERS_DESTINATION = DESTINATION.parent/CHAMBERS_TITLE
ROOT = Path(__file__).resolve().parents[1]
ADVANCEMENT = ROOT/'src/main/resources/data/frozendawn/advancement/to_you_200000_years_ago.json'
# Top to bottom, as DescentLayout lists them.
PIECES = ['site', 'house_1816', 'maunder', 'famine', 'late_antique', 'bronze_age', 'four_kiloyear',
          'eight_kiloyear', 'younger_dryas', 'glacial_maximum', 'crawl', 'chamber_zero']


def chamber_scripts():
    guard = f'execute unless score #built {CHAMBERS_OBJECTIVE} matches 1 run return 0'
    setup = [f'execute unless score #built {CHAMBERS_OBJECTIVE} matches 0 run return 0',
             f'scoreboard players set #built {CHAMBERS_OBJECTIVE} 1', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false',
             'gamerule doFireTick false', 'gamerule keepInventory true', 'gamerule commandBlockOutput false',
             # Only To You, 200,000 Years Ago is defined here, and it never announces: chat stays empty.
             'gamerule announceAdvancements true', 'gamerule sendCommandFeedback true',
             'time set 6000', 'weather clear', 'fd world pause', f'function {CHAMBERS_NS}:greet', 'return 1']
    controls = [guard,
                tell('DESCENT CHAMBERS CHECK: stand where the site should be and place the descent; '
                     'it goes about 96 blocks down. Walk it from the site to chamber zero.'),
                tell('[Place the descent here]', '/fd descent place', 'gold'),
                tell('[Night vision on]', '/effect give @s minecraft:night_vision infinite 0 true', 'gray'),
                tell('[Night vision off]', '/effect clear @s minecraft:night_vision', 'gray')]
    for piece in PIECES:
        controls.append(tell(f'[Go to {piece}]', f'/fd descent goto {piece}', 'yellow'))
    controls.append('return 1')
    return {
        'load': f'scoreboard objectives add {CHAMBERS_OBJECTIVE} dummy\n'
                f'scoreboard players set #greet {CHAMBERS_OBJECTIVE} 1\n'
                f'execute unless score #built {CHAMBERS_OBJECTIVE} matches 0..1 run scoreboard players set #built {CHAMBERS_OBJECTIVE} 0',
        # Each launch (and /reload) shows the buttons again, not only the world's first.
        'tick': f'execute if score #built {CHAMBERS_OBJECTIVE} matches 0 as @a[limit=1] run function {CHAMBERS_NS}:setup\n'
                f'execute if score #greet {CHAMBERS_OBJECTIVE} matches 1 as @a[limit=1] run function {CHAMBERS_NS}:greet',
        'greet': f'scoreboard players set #greet {CHAMBERS_OBJECTIVE} 0\nfunction {CHAMBERS_NS}:controls',
        'setup': '\n'.join(setup),
        'controls': '\n'.join(controls)}


def keep_the_descent_advancement(pack):
    """The world's filter hides every mod advancement; this world's own pack re-adds the descent's, as a root."""
    data = json.loads(ADVANCEMENT.read_text())
    data.pop('parent', None)
    data['display']['background'] = 'minecraft:textures/block/blue_ice.png'  # a root's tab needs one, as the mod's root has
    target = pack/'data/frozendawn/advancement/to_you_200000_years_ago.json'
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, indent=2)+'\n')


def prepare_chambers_world(source, destination):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source, destination, title=CHAMBERS_TITLE, namespace=CHAMBERS_NS, pack=CHAMBERS_PACK,
                build_scripts=chamber_scripts, terrain=True)
    keep_the_descent_advancement(destination/'datapacks'/CHAMBERS_PACK)
    level = destination/'level.dat'
    stream = io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1) == b'\x0a'
    nbt.string(stream)
    root = nbt.read(stream, 10)
    root['Data'][1].update({'DifficultyLocked': (1, 1), 'GameType': (3, 1), 'LevelName': (8, destination.name)})
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    report = destination/'preparation.json'
    info = json.loads(report.read_text())
    info.update({'mode': 'Creative', 'phase': 'paused', 'terrain': 'ordinary Overworld, fixed seed',
                 'advancements': 'only to_you_200000_years_ago, from this world\'s own pack; announcements on',
                 'fixtures': 'none placed: chat buttons place the descent and go to each piece'})
    report.write_text(json.dumps(info, indent=2)+'\n')
    print(destination.resolve())


WORLDGEN_TITLE = 'Descent Worldgen Check'
WORLDGEN_NS = 'descent_worldgen_check'
WORLDGEN_PACK = 'descent-worldgen-check'
WORLDGEN_OBJECTIVE = 'descentworldgen'
WORLDGEN_DESTINATION = DESTINATION.parent/WORLDGEN_TITLE


def worldgen_scripts():
    guard = f'execute unless score #built {WORLDGEN_OBJECTIVE} matches 1 run return 0'
    setup = [f'execute unless score #built {WORLDGEN_OBJECTIVE} matches 0 run return 0',
             f'scoreboard players set #built {WORLDGEN_OBJECTIVE} 1', 'gamemode survival @s',
             'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false', 'gamerule doFireTick false',
             'gamerule keepInventory true', 'gamerule commandBlockOutput false',
             'gamerule announceAdvancements true', 'gamerule sendCommandFeedback true',
             'time set 6000', 'weather clear', 'fd world pause',
             'give @s minecraft:iron_pickaxe', 'give @s minecraft:torch 32', 'give @s minecraft:bread 16',
             f'function {WORLDGEN_NS}:greet', 'return 1']
    controls = [guard,
                tell('DESCENT WORLDGEN CHECK: the world builds its descent when you reach fresh ground at the '
                     'candidate. Ask where it is, go there, then go to the hatch, break it with the pickaxe and climb '
                     'down. Walk it to chamber zero, crawl included.'),
                tell('[Where is the descent]', '/fd descent where', 'gold'),
                tell('[Night vision on]', '/effect give @s minecraft:night_vision infinite 0 true', 'gray'),
                tell('[Night vision off]', '/effect clear @s minecraft:night_vision', 'gray'),
                'return 1']
    return {
        'load': f'scoreboard objectives add {WORLDGEN_OBJECTIVE} dummy\n'
                f'scoreboard players set #greet {WORLDGEN_OBJECTIVE} 1\n'
                f'execute unless score #built {WORLDGEN_OBJECTIVE} matches 0..1 run scoreboard players set #built {WORLDGEN_OBJECTIVE} 0',
        'tick': f'execute if score #built {WORLDGEN_OBJECTIVE} matches 0 as @a[limit=1] run function {WORLDGEN_NS}:setup\n'
                f'execute if score #greet {WORLDGEN_OBJECTIVE} matches 1 as @a[limit=1] run function {WORLDGEN_NS}:greet',
        'greet': f'scoreboard players set #greet {WORLDGEN_OBJECTIVE} 0\nfunction {WORLDGEN_NS}:controls',
        'setup': '\n'.join(setup),
        'controls': '\n'.join(controls)}


def prepare_worldgen_world(source, destination):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source, destination, title=WORLDGEN_TITLE, namespace=WORLDGEN_NS, pack=WORLDGEN_PACK,
                build_scripts=worldgen_scripts, terrain=True)
    keep_the_descent_advancement(destination/'datapacks'/WORLDGEN_PACK)
    level = destination/'level.dat'
    stream = io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1) == b'\x0a'
    nbt.string(stream)
    root = nbt.read(stream, 10)
    root['Data'][1].update({'DifficultyLocked': (1, 1), 'GameType': (3, 0), 'LevelName': (8, destination.name)})
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    report = destination/'preparation.json'
    info = json.loads(report.read_text())
    info.update({'mode': 'Survival', 'phase': 'paused', 'terrain': 'ordinary Overworld, fixed seed',
                 'advancements': 'only to_you_200000_years_ago, from this world\'s own pack; announcements on',
                 'fixtures': 'none placed: the world builds its descent on fresh ground; chat buttons find it'})
    report.write_text(json.dumps(info, indent=2)+'\n')
    print(destination.resolve())


ECHO_TITLE = 'Founder Echo Check'
ECHO_NS = 'founder_echo_check'
ECHO_PACK = 'founder-echo-check'
ECHO_OBJECTIVE = 'founderecho'
ECHO_DESTINATION = DESTINATION.parent/ECHO_TITLE


def echo_scripts():
    cx, cz = heart.major_center()
    sx, sz, y = cx, cz + heart.SPAWN_OFFSET, heart.SURFACE_Y
    guard = f'execute unless score #built {ECHO_OBJECTIVE} matches 1 run return 0'
    setup = [f'execute unless score #built {ECHO_OBJECTIVE} matches -1 run return 0',
             # Creative: the Hearth's residents and the scavenger waves leave the player be, and Cognitive Load and the
             # Echo work as in Survival (only Spectator is exempt).
             f'scoreboard players set #built {ECHO_OBJECTIVE} -2', 'gamemode creative @s',
             'gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false',
             'gamerule doFireTick false', 'gamerule keepInventory true', 'gamerule doImmediateRespawn false',
             'gamerule commandBlockOutput false', 'gamerule announceAdvancements false',
             # A Hearth builds only on caught-up chunks, and chunk catch-up starts in Phase 2.
             'time set 6000', 'weather clear', 'fd world set phase 2', 'fd world pause',
             'tp @s 0.5 65 0.5 180 0',
             'execute at @s run fd hearth force-select',
             f'fd hearth advance ticks {heart.INTACT_TICKS}',
             'fd heart set-stage live',
             f'function {ECHO_NS}:first_four',
             f'setworldspawn {sx} {y} {sz}', f'spawnpoint @s {sx} {y} {sz}',
             f'scoreboard players set #portrait {ECHO_OBJECTIVE} 0',
             f'tp @s {sx + 0.5} {y} {sz + 0.5} 180 0',
             f'scoreboard players set #built {ECHO_OBJECTIVE} 1', f'function {ECHO_NS}:controls', 'return 1']
    controls = [guard,
                tell('FOUNDER ECHO CHECK: nodes 1 to 4 are broken, so the next Echo is the last node\'s. Open the '
                     'Heart, then raise the load; an Echo comes when it reaches 50.'),
                tell('[Go to the Heart]', f'/function {ECHO_NS}:heart', 'aqua'),
                tell('[Cognitive Load 60]', '/fd heart load set 60', 'aqua'),
                tell('[Break node 5]', '/fd heart nodes destroy 5', 'light_purple'),
                tell('[Reset nodes]', '/fd heart nodes reset confirm', 'gray'),
                tell('[Break nodes 1-4: the last node next]', f'/function {ECHO_NS}:first_four', 'light_purple'),
                tell('[Break nodes 1-2: a node 3 Echo]', f'/function {ECHO_NS}:first_two', 'light_purple'),
                tell('[Sword]', '/give @s minecraft:netherite_sword', 'gold'),
                tell('[Calm the Hearth]', '/fd hearth relationship set neutral', 'green'),
                tell('[Heart status]', '/fd heart nodes', 'gray'),
                tell('[Controls]', f'/function {ECHO_NS}:controls', 'gray'), 'return 1']
    return {
        'load': f'scoreboard objectives add {ECHO_OBJECTIVE} dummy\n'
                f'execute unless score #built {ECHO_OBJECTIVE} matches -2..1 run scoreboard players set #built {ECHO_OBJECTIVE} 0\n'
                f'execute if score #built {ECHO_OBJECTIVE} matches -2..-1 run scoreboard players set #built {ECHO_OBJECTIVE} 0',
        'bootstrap': '\n'.join([f'execute unless score #built {ECHO_OBJECTIVE} matches 0 run return 0',
                                'forceload add -16 -16 16 16', f'scoreboard players set #built {ECHO_OBJECTIVE} -1',
                                'return 1']),
        'tick': '\n'.join([f'execute if score #built {ECHO_OBJECTIVE} matches 0 as @a[limit=1] run function {ECHO_NS}:bootstrap',
                           f'execute if score #built {ECHO_OBJECTIVE} matches -1 if loaded -16 65 -16 if loaded 16 65 16 '
                           f'as @a[limit=1] run function {ECHO_NS}:setup',
                           f'execute if score #built {ECHO_OBJECTIVE} matches 1 run forceload remove -16 -16 16 16',
                           f'execute if score #portrait {ECHO_OBJECTIVE} matches 0 if loaded {sx} {y} {sz + 3} '
                           f'run function {ECHO_NS}:portrait']),
        # The portrait on a wall behind the spawn, facing north over the pit, once its chunk has loaded.
        'portrait': '\n'.join([f'scoreboard players set #portrait {ECHO_OBJECTIVE} 1',
                               f'fill {sx - 1} {y} {sz + 3} {sx + 1} {y + 3} {sz + 3} minecraft:smooth_stone',
                               f'summon minecraft:painting {sx} {y + 1} {sz + 2} '
                               f'{{facing:2b,variant:"frozendawn:descent/portrait_1816",'
                               f'block_pos:[I;{sx},{y + 1},{sz + 2}]}}']),
        'setup': '\n'.join(setup),
        'controls': '\n'.join(controls),
        # The Heart's pit, open to the sky, as Heart Memory Check opens it, and the player on its south rim.
        'heart': '\n'.join([guard] + [
            f'fill {cx - 24} {py} {cz - 24} {cx + 24} {min(py + 13, y - 1)} {cz + 20} minecraft:air'
            for py in range(heart.HEART_Y - 6, y, 14)] + [
            f'tp @s {cx + 0.5} {y} {cz + 22.5} 180 35',
            'effect give @s minecraft:night_vision infinite 0 true', 'return 1']),
        'first_four': '\n'.join([f'fd heart nodes destroy {n}' for n in (1, 2, 3, 4)] + ['return 1']),
        'first_two': '\n'.join(['fd heart nodes reset confirm', 'fd heart nodes destroy 1', 'fd heart nodes destroy 2',
                                'return 1'])}


def prepare_echo_world(source, destination):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source, destination, title=ECHO_TITLE, namespace=ECHO_NS, pack=ECHO_PACK, build_scripts=echo_scripts,
                surface=128, structures=False)
    level = destination/'level.dat'
    stream = io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1) == b'\x0a'
    nbt.string(stream)
    root = nbt.read(stream, 10)
    assert root['Data'][1]['WorldGenSettings'][1]['seed'] == (4, heart.SEED), 'The Hearth center assumes the lab seed'
    root['Data'][1].update({'DifficultyLocked': (1, 1), 'GameType': (3, 1), 'LevelName': (8, destination.name)})
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    cx, cz = heart.major_center()
    report = destination/'preparation.json'
    info = json.loads(report.read_text())
    info.update({'mode': 'Creative', 'phase': '2, paused', 'majorHearthCenter': [cx, cz],
                 'spawn': [cx, heart.SURFACE_Y, cz + heart.SPAWN_OFFSET],
                 'fixtures': 'force-selected INTACT Major Hearth with a LIVE Heart, nodes 1 to 4 broken; the 1816 '
                             'portrait behind the spawn; buttons for the pit, load 60, node 5, resets and a node 3 Echo'})
    report.write_text(json.dumps(info, indent=2)+'\n')
    print(destination.resolve(), 'Major Hearth center', (cx, cz))


def prepare_world(source, destination):
    with (source.parent/'session.lock').open('rb') as lock:
        fcntl.lockf(lock, fcntl.LOCK_SH | fcntl.LOCK_NB)
        prepare(source, destination, title=TITLE, namespace=NS, pack=PACK, build_scripts=scripts, surface=64, structures=False)
    level = destination/'level.dat'
    stream = io.BytesIO(gzip.decompress(level.read_bytes()))
    assert stream.read(1) == b'\x0a'
    nbt.string(stream)
    root = nbt.read(stream, 10)
    root['Data'][1].update({'DifficultyLocked': (1, 1), 'GameType': (3, 1), 'LevelName': (8, destination.name),
                            'SpawnX': (3, 6), 'SpawnY': (3, TOP+1), 'SpawnZ': (3, 0)})
    level.write_bytes(gzip.compress(b'\x0a'+nbt.utf('')+nbt.write(10, root)))
    report = destination/'preparation.json'
    info = json.loads(report.read_text())
    info.update({'mode': 'Creative', 'phase': 'paused',
                 'fixtures': 'ten descending bays: each era\'s motif, mark and instrument; the portrait; chamber zero\'s scratches; clip buttons'})
    report.write_text(json.dumps(info, indent=2)+'\n')
    print(destination.resolve())


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path)
    parser.add_argument('--destination', type=Path, default=DESTINATION, help='the Pieces save')
    parser.add_argument('--chambers-destination', type=Path, default=CHAMBERS_DESTINATION, help='the Chambers save')
    parser.add_argument('--worldgen-destination', type=Path, default=WORLDGEN_DESTINATION, help='the Worldgen save')
    parser.add_argument('--echo-destination', type=Path, default=ECHO_DESTINATION, help='the Founder Echo save')
    parser.add_argument('--save', choices=('pieces', 'chambers', 'both', 'worldgen', 'echo'), default='both')
    parser.add_argument('--pack-only', type=Path)
    args = parser.parse_args()
    if args.pack_only:
        if args.save == 'echo':
            pack_only(args.pack_only, title=ECHO_TITLE, namespace=ECHO_NS, build_scripts=echo_scripts)
        elif args.save == 'worldgen':
            pack_only(args.pack_only, title=WORLDGEN_TITLE, namespace=WORLDGEN_NS, build_scripts=worldgen_scripts)
        elif args.save == 'chambers':
            pack_only(args.pack_only, title=CHAMBERS_TITLE, namespace=CHAMBERS_NS, build_scripts=chamber_scripts)
        else:
            pack_only(args.pack_only, title=TITLE, namespace=NS, build_scripts=scripts)
    elif args.source:
        for name, make, destination in (('pieces', prepare_world, args.destination),
                                        ('chambers', prepare_chambers_world, args.chambers_destination),
                                        ('worldgen', prepare_worldgen_world, args.worldgen_destination),
                                        ('echo', prepare_echo_world, args.echo_destination)):
            if args.save != name and not (args.save == 'both' and name in ('pieces', 'chambers')):
                continue
            if destination.exists():
                print(f'Leaving the existing save: {destination}')
                continue
            make(args.source, destination)
    else:
        parser.error('Use --source <closed level.dat> [--destination], or --pack-only')
