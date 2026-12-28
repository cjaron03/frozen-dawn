#!/usr/bin/env python3
"""Textures and models for defense-set slice 5: the ORSA ST-9 Sweep Turret and its modules.

Geometry and pixels come from the approved body C in docs/art/sweep-turret/bodies.py. The locker is a block model; the
lids, lamps, ram and gun move, so client/SweepTurretRenderer.java draws them from one atlas laid out by PARTS below.
Its Part enum holds the same offsets. The atlas has a row for each stage of barrel damage, sound to destroyed, with
glowing cracks alone in the right half.
Output is deterministic. Run from anywhere with a Python that has Pillow: python3 tools/build_sweep_turret_models.py
"""
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/frozendawn'
sys.path.insert(0, str(ROOT / 'docs/art/sweep-turret'))
sys.dont_write_bytecode = True
from bodies import hazard, lamp, metal, shade, worn, P  # noqa: E402

FACE_NAMES = ('up', 'down', 'east', 'south', 'west', 'north')
STAGES, HALF, ROW = 4, 128, 64


def spots(w, h, d):
    """Where each face of a box lies in its unwrapped rectangle: u, v, width, height."""
    return {'up': (d, 0, w, d), 'down': (d + w, 0, w, d),
            'east': (0, d, d, h), 'south': (d, d, w, h), 'west': (d + w, d, d, h), 'north': (2 * d + w, d, w, h)}


def flat(colour):
    return lambda face, w, h: [[colour] * w for _ in range(h)]


def charge(face, w, h):
    """A Beam II coil: a white rim for the renderer to tint in the lens colour, dark between the turns."""
    if min(w, h) == 1:
        return flat((255, 255, 255))(face, w, h)
    return [[shade(P['lens'], .32 if (x + y) % 2 else .4) for x in range(w)] for y in range(h)]


def panel(face, w, h):
    """The Sensors II panel, its receivers unlit."""
    return [[P['light'] if x in (0, w - 1) or y in (0, h - 1) else shade(P['lens'], .35) if x % 2 and y % 2 else P['black']
             for x in range(w)] for y in range(h)]


def gear(face, w, h):
    """The Mount II ring gear, with a dark mark every quarter for the renderer to light."""
    return [[P['black'] if (w, h) == (4, 2) and x in (1, 2) else P['pale'] if x % 2 else P['steel'] for x in range(w)] for _ in range(h)]


# name: (u, v, width, height, depth, texture for a stage of damage)
PARTS = {
    'lid_left': (0, 0, 7, 1, 14, lambda s: worn(metal('lead2'), min(s, 1))),
    'lid_right': (42, 0, 7, 1, 14, lambda s: worn(metal('lead2'), min(s, 1), 4)),
    'strip': (84, 0, 1, 1, 14, lambda s: hazard),
    'ram': (0, 15, 4, 10, 4, lambda s: metal('copper')),
    'body': (16, 15, 6, 5, 8, lambda s: worn(metal('steel2', (2,)), s)),
    'barrel': (44, 15, 4, 4, 5, lambda s: worn(metal('mid'), s, 5)),
    'muzzle': (62, 15, 4, 4, 2, lambda s: worn(metal('steel'), 3 if s == 3 else 0, 7)),
    'coil_back': (74, 15, 6, 6, 1, lambda s: worn(metal('copper2'), s, 0)),
    'coil_front': (88, 15, 6, 6, 1, lambda s: None if s >= 2 else worn(metal('copper2'), s, 1)),
    'sensor': (102, 15, 2, 3, 4, lambda s: worn(metal('dark'), s)),
    'back': (114, 15, 4, 4, 1, lambda s: worn(metal('lead2'), s, 3)),
    'fin': (62, 22, 3, 1, 1, lambda s: metal('light')),
    'eye': (74, 23, 2, 3, 1, lambda s: flat(P['black'])),
    'white': (84, 23, 1, 1, 1, lambda s: flat((255, 255, 255))),
    'barrel_1': (0, 32, 4, 4, 7, lambda s: worn(metal('mid'), s, 5)),
    'barrel_2': (22, 32, 4, 4, 9, lambda s: worn(metal('mid'), s, 5)),
    'deck': (48, 32, 10, 1, 10, lambda s: metal('copper2')),
    'panel': (88, 32, 10, 5, 1, lambda s: panel),
    'sensor_tall': (110, 32, 2, 6, 4, lambda s: metal('dark')),
    'aerial': (122, 32, 1, 6, 1, lambda s: metal('light')),
    'charge': (0, 46, 6, 6, 1, lambda s: worn(charge, s)),
    'flare': (14, 46, 6, 6, 1, lambda s: metal('lead2')),
    'gear_10': (28, 46, 10, 2, 4, lambda s: gear),
    'gear_8': (56, 46, 8, 2, 1, lambda s: gear),
    'gear_6': (74, 46, 6, 2, 1, lambda s: gear),
    'gear_4': (88, 46, 4, 2, 1, lambda s: gear),
    'post': (98, 46, 2, 2, 1, lambda s: metal('light')),
}


def atlas():
    image = Image.new('RGBA', (2 * HALF, STAGES * ROW))
    taken = set()
    for name, (u, v, w, h, d, texture) in PARTS.items():
        for stage in range(STAGES):
            tex = texture(stage)
            if tex is None:
                continue
            for face, (fu, fv, fw, fh) in spots(w, h, d).items():
                for y, row in enumerate(tex(face, fw, fh)):
                    for x, colour in enumerate(row):
                        at = (u + fu + x, stage * ROW + v + fv + y)
                        assert at not in taken and at[0] < HALF and v + fv + y < ROW, (name, face)
                        taken.add(at)
                        image.putpixel(at, tuple(colour[:3]) + (255,))
                        if len(colour) == 4:
                            image.putpixel((at[0] + HALF, at[1]), tuple(colour[:3]) + (255,))
    return image


LOCKER = [((2, 0, 2), (14, 1, 14), metal('black')),
          ((1, 0, 1), (15, 7, 2), metal('steel2', (3,))), ((1, 0, 14), (15, 7, 15), metal('steel2', (3,))),
          ((1, 0, 2), (2, 7, 14), metal('steel2', (3,))), ((14, 0, 2), (15, 7, 14), metal('steel2', (3,))),
          ((1, 0, 15), (4, 7, 16), metal('lead2')), ((12, 0, 15), (15, 7, 16), metal('lead2'))]
SHUT = [((6, 4, 15), (10, 6, 16), lamp('off')),
        ((1, 7, 1), (8, 8, 15), metal('lead2')), ((8, 7, 1), (15, 8, 15), metal('lead2')),
        ((7, 8, 1), (8, 9, 15), hazard), ((8, 8, 1), (9, 9, 15), hazard)]
TURNED = {'up': 'up', 'down': 'down', 'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


class Sheet:
    """Packs faces of a block model, whose drawn front faces south, into one texture, and turns the model to face north."""
    SIZE = 64

    def __init__(self):
        self.image, self.x, self.y, self.high, self.seen = Image.new('RGBA', (self.SIZE,) * 2), 0, 0, 0, {}

    def put(self, rows):
        key = json.dumps(rows)
        if key in self.seen:
            return self.seen[key]
        w, h = len(rows[0]), len(rows)
        if self.x + w > self.SIZE:
            self.x, self.y, self.high = 0, self.y + self.high, 0
        assert self.y + h <= self.SIZE, 'sheet is full'
        for y, row in enumerate(rows):
            for x, colour in enumerate(row):
                self.image.putpixel((self.x + x, self.y + y), tuple(colour[:3]) + (255,))
        self.seen[key] = spot = (self.x, self.y, self.x + w, self.y + h)
        self.x, self.high = self.x + w, max(self.high, h)
        return spot

    def element(self, lo, hi, tex):
        w, h, d = (b - a for a, b in zip(lo, hi))
        faces = {}
        for face, (_, _, fw, fh) in spots(w, h, d).items():
            u0, v0, u1, v1 = (c * 16 / self.SIZE for c in self.put(tex(face, fw, fh)))
            faces[TURNED[face]] = {'uv': [u1, v1, u0, v0] if face in ('up', 'down') else [u0, v0, u1, v1], 'texture': '#all'}
        return {'from': [16 - hi[0], lo[1], 16 - hi[2]], 'to': [16 - lo[0], hi[1], 16 - lo[2]], 'faces': faces}


def module_icons():
    """The modules as items, drawn as in the approved screen (docs/art/sweep-turret/screen.py)."""
    steel, amber, copper, cyan = (0x3c, 0x42, 0x4a), (0xf0, 0x9a, 0x3c), (0x9a, 0x5c, 0x34), (0x6a, 0xd0, 0xe0)
    yellow, grey = (0xe3, 0xc0, 0x3e), (0x7a, 0x80, 0x88)
    beam = [((2, 5, 13, 10), steel), ((2, 7, 13, 8), amber)] + [((x, 3, x + 1, 12), copper) for x in (4, 8, 12)]
    sensor = [((4, 3, 11, 12), steel), ((6, 5, 9, 8), cyan)]
    for name, boxes in (('beam', beam), ('sensor', sensor)):
        image = Image.new('RGBA', (16, 16))
        for (x0, y0, x1, y1), rgb in boxes:
            image.paste(rgb + (255,), (x0, y0, x1 + 1, y1 + 1))
        yield name, image
    mount = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            out = ((x - 7) ** 2 + (y - 7) ** 2) ** .5
            for r, rgb in ((6, yellow), (3, grey)):
                if abs(out - r) < .5:
                    mount.putpixel((x, y), rgb + (255,))
    yield 'mount', mount


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n')


def main():
    sheet = Sheet()
    locker = [sheet.element(*box) for box in LOCKER]
    shut = [sheet.element(*box) for box in SHUT]
    textures = {'all': 'frozendawn:block/sweep_turret', 'particle': 'frozendawn:block/sweep_turret_particle'}
    write(ASSETS / 'models/block/sweep_turret.json', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': locker})
    write(ASSETS / 'models/item/sweep_turret.json', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': locker + shut})
    particle = Image.new('RGBA', (16, 16))
    for y, row in enumerate(metal('steel2', (3, 11))('up', 16, 16)):
        for x, colour in enumerate(row):
            particle.putpixel((x, y), tuple(colour) + (255,))
    for path, image in (('block/sweep_turret', sheet.image), ('block/sweep_turret_particle', particle), ('entity/sweep_turret', atlas())):
        out = ASSETS / f'textures/{path}.png'
        out.parent.mkdir(parents=True, exist_ok=True)
        image.save(out)
    for kind, image in module_icons():
        name = f'turret_{kind}_module'
        image.save(ASSETS / f'textures/item/{name}.png')
        write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'frozendawn:item/{name}'}})


if __name__ == '__main__':
    main()
