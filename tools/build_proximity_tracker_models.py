#!/usr/bin/env python3
"""Textures and models for defense-set slice 3: the Proximity Tracker, the Wall Tracker and the ORSA Floodlight.

Geometry follows the approved mockups (docs/art/proximity-tracker/make_mockups.py, 2026-12-15): one model unit a
mockup texel. Original pixel art authored in code; the palette is the ORSA machine set. Output is deterministic.
Run from anywhere: python3 tools/build_proximity_tracker_models.py
"""
import hashlib
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/frozendawn'
FULLBRIGHT = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
P = {k: tuple(bytes.fromhex(v)) for k, v in dict(
    black='0b0f12', dark='171c21', steel='283039', steel2='2f373f', mid='414950', light='667077', pale='8c969c',
    lead='3a3d4a', lead2='545869', copper='976344', copper2='c18054',
    screen='07141c', screen2='153843', cyan='2dd4d2', cyan2='1c7584', cyan3='0f3f48', glint='e8fffd',
    amber='e5a064', amber2='8a5a2e', glass='1c2a33', glass2='2b3d48').items()}


def noise(x, y, salt):
    return hashlib.sha256(f'{salt}:{x}:{y}'.encode()).digest()[0]


def tile(salt, base, alt, accent=None):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = noise(x, y, salt)
            im.putpixel((x, y), P[base] + (255,) if n < 170 else P[alt] + (255,) if n < 240 or not accent
                        else P[accent] + (255,))
    return im


def solid(c):
    return Image.new('RGBA', (16, 16), P[c] + (255,))


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), P[c] + (255,))


def save(im, rel):
    path = ASSETS / 'textures' / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def write_json(rel, data):
    path = ASSETS / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n')


def element(name, frm, to, textures, bright=False):
    """textures: one key for every face, or a dict of face -> key. UVs are the face's own extent, from 0."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    extent = {'north': (x1 - x0, y1 - y0), 'south': (x1 - x0, y1 - y0), 'east': (z1 - z0, y1 - y0),
              'west': (z1 - z0, y1 - y0), 'up': (x1 - x0, z1 - z0), 'down': (x1 - x0, z1 - z0)}
    faces = {}
    for face, (w, h) in extent.items():
        key = textures.get(face, textures.get('*')) if isinstance(textures, dict) else textures
        if key:
            faces[face] = {'texture': '#' + key, 'uv': [0, 0, w, h]}
    e = {'name': name, 'from': list(frm), 'to': list(to), 'faces': faces}
    if bright:
        e['shade'] = False
        e['neoforge_data'] = dict(FULLBRIGHT)
    return e


# ---------------------------------------------------------------- the handheld: nose north (z 0), back south

def tracker_textures():
    base = 'item/proximity_tracker/'
    body = tile('mt2-body', 'mid', 'steel2')
    for x in range(16):
        if x % 5 == 4:
            for y in range(16):
                body.putpixel((x, y), P['light'] + (255,))
    save(body, base + 'body.png')
    save(tile('mt2-under', 'dark', 'steel'), base + 'underside.png')
    head = tile('mt2-head', 'steel', 'steel2')
    save(head, base + 'head.png')
    grille = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            grille.putpixel((x, y), P['black' if y % 2 else 'light'] + (255,))
    save(grille, base + 'grille.png')
    save(tile('mt2-lead', 'lead', 'lead2'), base + 'lead.png')
    port = tile('mt2-port', 'lead2', 'lead')
    rect(port, 1, 1, 2, 1, 'copper2')
    save(port, base + 'port.png')
    for state in ('off', 'on'):
        # The screen fills the body's top: 8 across, 11 front to back, the fan's apex at the back (v 10).
        im = Image.new('RGBA', (16, 16), P['black'] + (255,))
        rect(im, 1, 1, 6, 9, 'screen')
        if state == 'on':
            for x, y in ((2, 1), (3, 1), (4, 1), (5, 1), (1, 2), (6, 2), (1, 3), (6, 3), (2, 4), (5, 4), (2, 5), (5, 5),
                         (2, 6), (5, 6), (3, 7), (4, 7), (3, 8), (4, 8)):
                im.putpixel((x, y), P['cyan2'] + (255,))
            im.putpixel((3, 3), P['glint'] + (255,))
            im.putpixel((4, 5), P['cyan'] + (255,))
        save(im, base + f'screen_{state}.png')
    for name, c in (('led_off', 'steel'), ('led_on', 'cyan'), ('led_dead', 'amber'),
                    ('emitter_off', 'amber2'), ('emitter_on', 'amber')):
        save(solid(c), base + name + '.png')


def tracker_model(state):
    lit = state == 'on'
    t = 'frozendawn:item/proximity_tracker/'
    textures = {'particle': t + 'body', 'body': t + 'body', 'under': t + 'underside', 'head': t + 'head',
                'grille': t + 'grille', 'lead': t + 'lead', 'port': t + 'port',
                'screen': t + ('screen_on' if lit else 'screen_off'),
                'led': t + {'off': 'led_off', 'on': 'led_on', 'dead': 'led_dead'}[state],
                'emitter': t + ('emitter_on' if lit else 'emitter_off')}
    elements = [
        element('body', (4, 4, 4), (12, 9, 15), {'*': 'body', 'down': 'under', 'up': None}),
        element('screen', (4, 8.99, 4), (12, 9, 15), {'up': 'screen'}, bright=lit),
        element('port', (6, 5, 15), (10, 8, 16), 'port'),
        element('head', (3, 3, 1), (13, 10, 4), {'*': 'head', 'north': 'grille'}),
        element('grip', (7, 0, 9), (9, 4, 12), 'lead'),
        element('guard', (7, 1, 12), (9, 4, 13), 'lead'),
        element('led', (6, 9, 5), (7, 10, 6), 'led', bright=state != 'off'),
        element('emitter', (7, 6, 0), (9, 7, 1), 'emitter', bright=lit),
    ]
    model = {'textures': textures, 'elements': elements, 'display': TRACKER_DISPLAY}
    if state == 'off':
        model['overrides'] = [
            {'predicate': {'frozendawn:tracker': 0.5}, 'model': 'frozendawn:item/proximity_tracker_dead'},
            {'predicate': {'frozendawn:tracker': 1}, 'model': 'frozendawn:item/proximity_tracker_on'},
        ]
    name = 'proximity_tracker' if state == 'off' else f'proximity_tracker_{state}'
    write_json(f'models/item/{name}.json', model)


# Display transforms start from the Sever Lash's, solved for a one-block model held by a grip under its middle.
TRACKER_DISPLAY = {
    'thirdperson_righthand': {'rotation': [72, 0, 0], 'translation': [0, 2.4, 2.6], 'scale': [0.6, 0.6, 0.6]},
    'thirdperson_lefthand': {'rotation': [72, 0, 0], 'translation': [0, 2.4, 2.6], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_righthand': {'rotation': [10, 0, 0], 'translation': [-1, 3, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [10, 0, 0], 'translation': [-1, 3, 0], 'scale': [0.6, 0.6, 0.6]},
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0.5, 0], 'scale': [0.75, 0.75, 0.75]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, -90, 0], 'translation': [0, 0, 0], 'scale': [0.75, 0.75, 0.75]},
}


# ---------------------------------------------------------------- the wall tracker: models face north on a wall

LENS = {'off': 'glass', 'on': 'cyan', 'blink': 'glint'}


def wall_tracker_textures():
    base = 'block/wall_tracker/'
    plate = tile('wt-plate', 'steel', 'steel2')
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        plate.putpixel((x, y), P['black'] + (255,))
    for x in range(3, 13, 2):
        plate.putpixel((x, 13), P['black'] + (255,))
    save(plate, base + 'plate.png')
    save(tile('wt-body', 'mid', 'steel2'), base + 'body.png')
    save(tile('wt-copper', 'copper', 'copper2'), base + 'copper.png')
    for state, c in LENS.items():
        lens = solid(c)
        if state != 'off':
            rect(lens, 0, 0, 3, 0, 'cyan2' if state == 'on' else 'cyan')
            rect(lens, 0, 3, 3, 3, 'cyan2' if state == 'on' else 'cyan')
            lens.putpixel((1, 1), P['glint'] + (255,))
        else:
            lens.putpixel((1, 1), P['glass2'] + (255,))
        save(lens, base + f'lens_{state}.png')
    for state, c in (('off', 'steel2'), ('on', 'cyan2'), ('blink', 'amber')):
        save(solid(c), base + f'led_{state}.png')


def wall_tracker_model(state, floor):
    t = 'frozendawn:block/wall_tracker/'
    textures = {'particle': t + 'plate', 'plate': t + 'plate', 'body': t + 'body', 'copper': t + 'copper',
                'lens': t + f'lens_{state}', 'led': t + f'led_{state}'}
    lit = state != 'off'
    if floor:
        elements = [element('plate', (2, 0, 2), (14, 2, 14), 'plate'), element('body', (4, 2, 4), (12, 4, 12), 'body'),
                    element('ring', (5, 4, 5), (11, 5, 11), 'copper'), element('lens', (6, 4, 6), (10, 6, 10), 'lens', bright=lit),
                    element('led', (12, 2, 3), (13, 3, 4), 'led', bright=lit)]
    else:
        elements = [element('plate', (2, 2, 14), (14, 14, 16), 'plate'), element('body', (4, 4, 12), (12, 12, 14), 'body'),
                    element('ring', (5, 5, 11), (11, 11, 12), 'copper'), element('lens', (6, 6, 10), (10, 10, 12), 'lens', bright=lit),
                    element('led', (12, 12, 13), (13, 13, 14), 'led', bright=lit)]
    name = f'wall_tracker_floor_{state}' if floor else f'wall_tracker_{state}'
    write_json(f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements})


def wall_tracker_blockstate():
    variants = {}
    for face in ('floor', 'wall'):
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for powered in ('false', 'true'):
                for active in ('false', 'true'):
                    for blink in ('false', 'true'):
                        state = 'off' if powered == 'false' else 'blink' if blink == 'true' else 'on'
                        model = f'frozendawn:block/wall_tracker_{"floor_" if face == "floor" else ""}{state}'
                        key = f'active={active},blink={blink},face={face},facing={facing},powered={powered}'
                        variants[key] = {'model': model, 'y': y} if y else {'model': model}
    write_json('blockstates/wall_tracker.json', {'variants': variants})
    write_json('models/item/wall_tracker.json', {'parent': 'frozendawn:block/wall_tracker_off'})


def main():
    tracker_textures()
    for state in ('off', 'on', 'dead'):
        tracker_model(state)
    wall_tracker_textures()
    for state in LENS:
        for floor in (False, True):
            wall_tracker_model(state, floor)
    wall_tracker_blockstate()


if __name__ == '__main__':
    main()
