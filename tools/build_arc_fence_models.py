#!/usr/bin/env python3
"""Textures, models and blockstates for defense-set slice 4: the Arc Fence post, wire and gate.

Geometry follows the approved mockups (docs/art/arc-fence/make_mockups.py, 2026-12-17, and make_mockups_gate.py,
2026-12-22): one model unit a mockup texel.
Original pixel art authored in code. Faces take their UVs from their position, so patterns line up across elements.
Output is deterministic. Run from anywhere with a Python that has Pillow: python3 tools/build_arc_fence_models.py
"""
import hashlib
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/frozendawn'
FULLBRIGHT = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
P = {k: tuple(bytes.fromhex(v)) for k, v in dict(
    black='0b0f12', dark='171c21', steel='283039', steel2='3a434c', mid='4d565e', light='6f7980',
    hazard='d9a520', hazard2='1d1f22',
    copper='9a5f3c', copper2='b8754a', copper3='70432a',
    glass='5d7880', glass2='3f565d', lit='9be8ff', lit2='e6fbff',
    no_power='f0a030', no_power2='ffd98a', wet='2f6bff', wet2='8fb4ff', iced='eef2f4', iced2='ffffff',
    too_long='e0322b', too_long2='ff8a78', open='55d67a',
    frost='e4f1f7', ice='a8cfe4', ice2='8db9d3', ice3='cfe6f2').items()}
STRANDS = (2, 7, 12)
FAULTS = ('no_power', 'wet', 'iced', 'too_long')  # ArcFenceFault, less none
SIDES = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def noise(x, y, salt):
    return hashlib.sha256(f'{salt}:{x}:{y}'.encode()).digest()[0]


def texture(fn):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c:
                im.putpixel((x, y), P[c] + (255,))
    return im


def save(im, rel):
    path = ASSETS / 'textures' / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def write_json(rel, data):
    path = ASSETS / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n')


def el(frm, to, tex, bright=False, faces=None):
    """An element textured on every face (or the given faces) by position."""
    names = faces or ('north', 'south', 'east', 'west', 'up', 'down')
    e = {'from': list(frm), 'to': list(to), 'faces': {f: {'texture': '#' + tex} for f in names}}
    if bright:
        e['shade'] = False
        e['neoforge_data'] = dict(FULLBRIGHT)
    return e


def model(elements, textures, parent='block/block'):
    return {'parent': parent, 'render_type': 'minecraft:cutout', 'textures': textures, 'elements': elements}


# ---------------------------------------------------------------- textures

def textures():
    # The post: steel with light corner edges and the hazard band at model height 14 (texture row 1).
    save(texture(lambda x, y: ('hazard' if (x // 1) % 2 else 'hazard2') if y == 1 else
                 'light' if x in (6, 9) else 'mid' if noise(x, y, 'post') < 200 else 'steel2'), 'block/arc_fence/post.png')
    save(texture(lambda x, y: 'steel2' if noise(x, y, 'cap') < 190 else 'steel'), 'block/arc_fence/cap.png')
    save(texture(lambda x, y: 'steel' if noise(x, y, 'foot') < 200 else 'black'), 'block/arc_fence/foot.png')
    save(texture(lambda x, y: 'glass' if noise(x, y, 'glass') < 150 else 'glass2'), 'block/arc_fence/insulator.png')
    save(texture(lambda x, y: 'lit2' if noise(x, y, 'lit') < 110 else 'lit'), 'block/arc_fence/insulator_lit.png')
    for fault in FAULTS:
        save(texture(lambda x, y: fault + '2' if noise(x, y, 'lit') < 110 else fault), f'block/arc_fence/insulator_{fault}.png')
    save(texture(lambda x, y: 'copper2' if (x + y) % 4 == 1 else 'copper3' if (x + y) % 4 == 3 else 'copper'),
         'block/arc_fence/copper.png')
    save(texture(lambda x, y: 'steel' if y % 5 == 0 else 'steel2'), 'block/arc_fence/stay.png')
    # The gate. Its leaves turn, so each of these is one colour, or varies only with height.
    for name in ('steel2', 'mid', 'light', 'lit', 'open'):
        save(texture(lambda x, y: name), f'block/arc_fence/gate_{name}.png')
    save(texture(lambda x, y: 'hazard' if (15 - y) // 2 % 2 else 'hazard2'), 'block/arc_fence/gate_hazard.png')
    save(texture(lambda x, y: 'copper2' if 15 - y in STRANDS else 'steel2'), 'block/arc_fence/gate_hinge.png')
    # The badge reader's face, 4 by 6: a dark rim, its lamp unlit, its slot.
    save(texture(lambda x, y: 'dark' if x in (0, 3) or y in (0, 5) or x > 3 or y > 5 else 'black' if y in (1, 4) else 'steel'),
         'block/arc_fence/gate_reader.png')
    # Rime: speckled, with holes, so the copper shows through.
    save(texture(lambda x, y: 'frost' if noise(x, y, 'rime') < 150 else None), 'block/arc_fence/rime.png')
    save(texture(lambda x, y: 'ice3' if noise(x, y, 'ice') < 50 else 'ice2' if noise(x, y, 'ice') > 220 else 'ice'),
         'block/arc_fence/ice.png')
    # Icicles hang from the top of the texture: each column its own length.
    save(texture(lambda x, y: ('ice3' if y == 0 else 'ice') if y < (noise(x, 0, 'icicle') % 5) else None),
         'block/arc_fence/icicles.png')
    # The wire's item: three strands and a stay, as in the inventory.
    save(texture(lambda x, y: 'steel2' if x in (7, 8) else 'copper2' if y in (3, 8, 13) and x % 4 == 1 else
                 'copper' if y in (3, 8, 13) else None), 'item/arc_fence_wire.png')


# ---------------------------------------------------------------- the post

def insulators(tex):
    bright = tex != 'glass'
    out = []
    for s in STRANDS:
        out += [el((10, s - 1, 7), (13, s + 2, 9), tex, bright), el((3, s - 1, 7), (6, s + 2, 9), tex, bright),
                el((7, s - 1, 10), (9, s + 2, 13), tex, bright), el((7, s - 1, 3), (9, s + 2, 6), tex, bright)]
    return out


POST_TEX = {'post': 'frozendawn:block/arc_fence/post', 'cap': 'frozendawn:block/arc_fence/cap',
            'foot': 'frozendawn:block/arc_fence/foot', 'glass': 'frozendawn:block/arc_fence/insulator',
            'lit': 'frozendawn:block/arc_fence/insulator_lit', 'copper': 'frozendawn:block/arc_fence/copper',
            'particle': 'frozendawn:block/arc_fence/post'}


def post_models():
    shaft = el((6, 0, 6), (10, 16, 10), 'post')
    write_json('models/block/arc_fence_post_core.json', model([shaft] + insulators('glass'), POST_TEX))
    for lit in ('lit', *FAULTS):
        write_json(f'models/block/arc_fence_post_core_{lit}.json',
                   model([shaft] + insulators('lit'), {**POST_TEX, 'lit': f'frozendawn:block/arc_fence/insulator_{lit}'}))
    write_json('models/block/arc_fence_post_cap.json', model([el((5, 15, 5), (11, 16, 11), 'cap')], POST_TEX))
    write_json('models/block/arc_fence_post_foot.json', model([el((5, 0, 5), (11, 1, 11), 'foot')], POST_TEX))
    # A lead from the north insulators to the block's edge, turned for the other sides.
    write_json('models/block/arc_fence_post_lead.json',
               model([el((7, s, 0), (9, s + 1, 3), 'copper') for s in STRANDS], POST_TEX))
    write_json('models/block/arc_fence_post_inventory.json',
               model([shaft, el((5, 15, 5), (11, 16, 11), 'cap'), el((5, 0, 5), (11, 1, 11), 'foot')] + insulators('glass'),
                     POST_TEX))
    write_json('models/item/arc_fence_post.json', {'parent': 'frozendawn:block/arc_fence_post_inventory'})
    # A post between a live span and a faulty one shows the fault, as its words do.
    parts = [{'when': {'fault': 'none', 'lit': 'false'}, 'apply': {'model': 'frozendawn:block/arc_fence_post_core'}},
             {'when': {'fault': 'none', 'lit': 'true'}, 'apply': {'model': 'frozendawn:block/arc_fence_post_core_lit'}},
             *({'when': {'fault': f}, 'apply': {'model': f'frozendawn:block/arc_fence_post_core_{f}'}} for f in FAULTS),
             {'when': {'up': 'false'}, 'apply': {'model': 'frozendawn:block/arc_fence_post_cap'}},
             {'when': {'down': 'false'}, 'apply': {'model': 'frozendawn:block/arc_fence_post_foot'}}]
    for side, y in SIDES.items():
        apply = {'model': 'frozendawn:block/arc_fence_post_lead'}
        if y:
            apply['y'] = y
        parts.append({'when': {side: 'true'}, 'apply': apply})
    write_json('blockstates/arc_fence_post.json', {'multipart': parts})


# ---------------------------------------------------------------- the wire

WIRE_TEX = {'copper': 'frozendawn:block/arc_fence/copper', 'stay': 'frozendawn:block/arc_fence/stay',
            'rime': 'frozendawn:block/arc_fence/rime', 'ice': 'frozendawn:block/arc_fence/ice',
            'icicles': 'frozendawn:block/arc_fence/icicles', 'particle': 'frozendawn:block/arc_fence/copper'}


def icicles(x0, x1, z0, z1):
    """Two crossed planes of icicles hanging below the lowest strand."""
    top = STRANDS[0]
    return [el((x0, top - 5, (z0 + z1) / 2), (x1, top, (z0 + z1) / 2), 'icicles', faces=('north', 'south')),
            el(((x0 + x1) / 2, top - 5, z0), ((x0 + x1) / 2, top, z1), 'icicles', faces=('east', 'west'))]


def wire_models():
    write_json('models/block/arc_fence_wire_stay.json', model([el((7, 0, 7), (9, 16, 9), 'stay')], WIRE_TEX))
    write_json('models/block/arc_fence_wire_side.json',
               model([el((7, s, 0), (9, s + 1, 7), 'copper') for s in STRANDS], WIRE_TEX))
    # Ice on one side (north), level by level, and on the stay.
    side = {1: [el((7, s + 1, 0), (9, s + 2, 7), 'rime', faces=('up', 'north', 'south', 'east', 'west')) for s in STRANDS],
            2: [e for s in STRANDS for e in (el((6, s, 0), (10, s + 2, 7), 'ice'),)] + icicles(7, 9, 0, 7)[:1],
            3: [el((7, STRANDS[0] - 1, 0), (9, STRANDS[-1] + 2, 7), 'ice')] + icicles(7, 9, 0, 7)[:1]}
    stay = {2: [el((6, s, 6), (10, s + 2, 10), 'ice') for s in STRANDS] + icicles(6, 10, 6, 10),
            3: [el((6, 0, 6), (10, 16, 10), 'ice')] + icicles(6, 10, 6, 10)}
    for level, elements in side.items():
        write_json(f'models/block/arc_fence_wire_ice{level}_side.json', model(elements, WIRE_TEX))
    for level, elements in stay.items():
        write_json(f'models/block/arc_fence_wire_ice{level}_stay.json', model(elements, WIRE_TEX))
    write_json('models/item/arc_fence_wire.json',
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'frozendawn:item/arc_fence_wire'}})
    parts = [{'apply': {'model': 'frozendawn:block/arc_fence_wire_stay'}}]
    for level in (2, 3):
        parts.append({'when': {'ice': str(level)}, 'apply': {'model': f'frozendawn:block/arc_fence_wire_ice{level}_stay'}})
    for name, y in SIDES.items():
        rot = {'y': y} if y else {}
        parts.append({'when': {name: 'true'}, 'apply': {'model': 'frozendawn:block/arc_fence_wire_side', **rot}})
        for level in (1, 2, 3):
            parts.append({'when': {name: 'true', 'ice': str(level)},
                          'apply': {'model': f'frozendawn:block/arc_fence_wire_ice{level}_side', **rot}})
    write_json('blockstates/arc_fence_wire.json', {'multipart': parts})


# ---------------------------------------------------------------- the gate

GATE_TEX = {**{t: f'frozendawn:block/arc_fence/gate_{t}' for t in ('steel2', 'mid', 'light', 'hazard', 'hinge', 'reader')},
            'copper': 'frozendawn:block/arc_fence/copper', 'glass': 'frozendawn:block/arc_fence/insulator',
            'particle': 'frozendawn:block/arc_fence/gate_steel2'}


def leaf(upper):
    """Half the height of the left leaf, shut, as (x0, y0, x1, y1, z0, z1, texture). It runs from its hinge to x = 8."""
    y0, y1 = (0, 15) if upper else (1, 16)
    rails = ((13, 'steel2'), (14, 'mid')) if upper else ((1, 'steel2'), (2, 'mid'))
    out = [(0, y0, 1, y1, 7, 9, 'light'), (1, y0, 2, y1, 7, 9, 'mid'), (7, y0, 8, y1, 7, 9, 'hazard')]
    out += [(2, y, 7, y + 1, 7, 9, tex) for y, tex in rails]
    out += [(2, s, 7, s + 1, 7, 9, 'copper') for s in STRANDS if upper or s > 2]
    return out + [(1, s - 1, 3, s + 2, 6, 10, 'glass') for s in STRANDS]


def gate_elements(upper, opened, live):
    out = []

    def add(piece, left, **kw):
        x0, y0, x1, y1, z0, z1, tex = piece
        if opened:  # swung back to +z, clear of the hinge post
            x0, x1, z0, z1 = z0 - 6, z1 - 6, x0 + 8, x1 + 8
        if not left:
            x0, x1 = 16 - x1, 16 - x0
        out.append(el((x0, y0, z0), (x1, y1, z1), tex, **kw))
        return out[-1]

    for left in (True, False):
        for piece in leaf(upper):
            if piece[6] == 'light' and not opened:
                continue  # the hinge post stands there
            add(piece, left, bright=live and piece[6] == 'glass')
    # The badge reader, on the right leaf: across both halves, a face on each side.
    y0, y1, uv = (0, 4, [0, 0, 4, 4]) if upper else (14, 16, [0, 4, 4, 6])
    reader = add((3, y0, 7, y1, 6, 10, 'reader'), False)
    for name, face in reader['faces'].items():
        face['uv'] = uv if name in (('east', 'west') if opened else ('north', 'south')) else [0, 0, 1, 1]
    return out + [el((x, 0, 7), (x + 1, 16, 9), 'hinge') for x in (0, 15)]


def gate_lamp(opened):
    """The reader's lamp, a hair proud of both its faces."""
    return el((11.98, 2, 12), (16.02, 3, 14), 'lamp', True) if opened else el((10, 2, 5.98), (12, 3, 10.02), 'lamp', True)


def lifted(element, by):
    """The element moved up, with the texture it had where it stood."""
    (x0, y0, z0), (x1, y1, z1) = element['from'], element['to']
    side = (16 - y1, 16 - y0)
    uvs = {'down': [x0, 16 - z1, x1, 16 - z0], 'up': [x0, z0, x1, z1], 'north': [16 - x1, side[0], 16 - x0, side[1]],
           'south': [x0, side[0], x1, side[1]], 'west': [z0, side[0], z1, side[1]],
           'east': [16 - z1, side[0], 16 - z0, side[1]]}
    faces = {f: {'uv': uvs[f], **face} for f, face in element['faces'].items()}
    return {**element, 'from': [x0, y0 + by, z0], 'to': [x1, y1 + by, z1], 'faces': faces}


def gate_models():
    parts = []
    for opened in (False, True):
        name = 'open' if opened else 'shut'
        for upper in (False, True):
            half = 'upper' if upper else 'lower'
            for live in (False, True):
                if live and opened:
                    continue
                tex = {**GATE_TEX, 'glass': 'frozendawn:block/arc_fence/insulator_lit'} if live else GATE_TEX
                which = f'arc_fence_gate_{name}_{half}{"_live" if live else ""}'
                write_json(f'models/block/{which}.json', model(gate_elements(upper, opened, live), tex))
                when = {'half': half, 'open': str(opened).lower()}
                if not opened:
                    when['live'] = str(live).lower()
                parts.append((when, which))
        write_json(f'models/block/arc_fence_gate_lamp_{name}.json', model([gate_lamp(opened)], {
            'lamp': f'frozendawn:block/arc_fence/gate_{"open" if opened else "lit"}',
            'particle': 'frozendawn:block/arc_fence/gate_steel2'}))
        parts.append(({'half': 'upper', 'open': str(opened).lower(), 'powered': 'true'}, f'arc_fence_gate_lamp_{name}'))
    write_json('blockstates/arc_fence_gate.json', {'multipart': [
        {'when': {'facing': side, **when}, 'apply': {'model': f'frozendawn:block/{which}', **({'y': y} if y else {})}}
        for side, y in SIDES.items() for when, which in parts]})
    # In the hand and the inventory: both halves, dark, scaled to fit.
    item = model(gate_elements(False, False, False) + [lifted(e, 16) for e in gate_elements(True, False, False)], GATE_TEX)
    item['display'] = {
        'gui': {'rotation': [30, 225, 0], 'translation': [0, -3.25, 0], 'scale': [.47, .47, .47]},
        'ground': {'translation': [0, 1, 0], 'scale': [.2, .2, .2]},
        'fixed': {'translation': [0, -4, 0], 'scale': [.5, .5, .5]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1, -1], 'scale': [.3, .3, .3]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1, 0], 'scale': [.3, .3, .3]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.3, .3, .3]}}
    write_json('models/item/arc_fence_gate.json', item)


def main():
    textures()
    post_models()
    wire_models()
    gate_models()
    print('arc fence textures, models and blockstates written under', ASSETS)


if __name__ == '__main__':
    main()
