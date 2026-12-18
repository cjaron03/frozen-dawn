#!/usr/bin/env python3
"""Textures, models and blockstates for defense-set slice 4: the Arc Fence post and wire.

Geometry follows the approved mockups (docs/art/arc-fence/make_mockups.py, 2026-12-17): one model unit a mockup texel.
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
    black='0b0f12', steel='283039', steel2='3a434c', mid='4d565e', light='6f7980',
    hazard='d9a520', hazard2='1d1f22',
    copper='9a5f3c', copper2='b8754a', copper3='70432a',
    glass='5d7880', glass2='3f565d', lit='9be8ff', lit2='e6fbff',
    frost='e4f1f7', ice='a8cfe4', ice2='8db9d3', ice3='cfe6f2').items()}
STRANDS = (2, 7, 12)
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
    save(texture(lambda x, y: 'copper2' if (x + y) % 4 == 1 else 'copper3' if (x + y) % 4 == 3 else 'copper'),
         'block/arc_fence/copper.png')
    save(texture(lambda x, y: 'steel' if y % 5 == 0 else 'steel2'), 'block/arc_fence/stay.png')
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

def insulators(bright):
    tex = 'lit' if bright else 'glass'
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
    for lit in (False, True):
        write_json(f'models/block/arc_fence_post_core{"_lit" if lit else ""}.json',
                   model([shaft] + insulators(lit), POST_TEX))
    write_json('models/block/arc_fence_post_cap.json', model([el((5, 15, 5), (11, 16, 11), 'cap')], POST_TEX))
    write_json('models/block/arc_fence_post_foot.json', model([el((5, 0, 5), (11, 1, 11), 'foot')], POST_TEX))
    # A lead from the north insulators to the block's edge, turned for the other sides.
    write_json('models/block/arc_fence_post_lead.json',
               model([el((7, s, 0), (9, s + 1, 3), 'copper') for s in STRANDS], POST_TEX))
    write_json('models/block/arc_fence_post_inventory.json',
               model([shaft, el((5, 15, 5), (11, 16, 11), 'cap'), el((5, 0, 5), (11, 1, 11), 'foot')] + insulators(False),
                     POST_TEX))
    write_json('models/item/arc_fence_post.json', {'parent': 'frozendawn:block/arc_fence_post_inventory'})
    parts = [{'when': {'lit': 'false'}, 'apply': {'model': 'frozendawn:block/arc_fence_post_core'}},
             {'when': {'lit': 'true'}, 'apply': {'model': 'frozendawn:block/arc_fence_post_core_lit'}},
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


def main():
    textures()
    post_models()
    wire_models()
    print('arc fence textures, models and blockstates written under', ASSETS)


if __name__ == '__main__':
    main()
