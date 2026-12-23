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
    amber='e5a064', amber2='8a5a2e', glass='1c2a33', glass2='2b3d48',
    lensoff='9a9c94', lensoff2='7d7f78', warm='fff3d6', hot='ffffff', warm2='ffe0a6').items()}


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


# ---------------------------------------------------------------- the handheld: nose north, handle south
# The slide body (owner, 2026-12-22, make_mockups_pull_out.py): a sleeve on an in-line handle, and in it a case on
# copper rails that carries the glass, with an aerial beside it. ProximityTrackerScreen slides the case and the aerial.

TRACKER = 'item/proximity_tracker/'
TRACKER_SOLIDS = {'shell': 'steel2', 'copper': 'copper', 'rail': 'copper2', 'rubber': 'dark', 'key': 'light', 'glass': 'screen',
                  'led_off': 'cyan3', 'led_on': 'cyan', 'led_dead': 'amber', 'tip_off': 'amber2', 'tip_on': 'amber'}


def bevel(w, h):
    """A plate drawn two pixels to the model unit, lit along its north and west edges and dark along the others."""
    im = Image.new('RGBA', (32, 32), P['steel2'] + (255,))
    rect(im, w - 1, 0, w - 1, h - 1, 'black')
    rect(im, 0, h - 1, w - 1, h - 1, 'black')
    rect(im, 0, 0, w - 1, 0, 'light')
    rect(im, 0, 0, 0, h - 1, 'light')
    return im


def globe(size, phase, tones, sheet=[]):
    """The terminals' boot globe drawn small, in four tones from brightest to dimmest."""
    if not sheet:
        sheet.append(Image.open(ASSETS / 'textures/gui/orsa_logo_boot_sheet.png').convert('RGBA'))
    f = int(phase % 1 * 64)
    x, y = f % 32 * 208, f // 32 * 208
    flat = Image.new('RGBA', (208, 208), (0, 0, 0, 255))
    flat.alpha_composite(sheet[0].crop((x, y, x + 208, y + 208)))
    small = flat.convert('L').resize((size, size), Image.BOX)
    out = Image.new('RGBA', (size, size))
    for y in range(size):
        for x in range(size):
            v = small.getpixel((x, y))
            tone = 0 if v > 175 else 1 if v > 105 else 2 if v > 55 else 3 if v > 24 else None
            if tone is not None:
                out.putpixel((x, y), P[tones[tone]] + (255,))
    return out


GLYPHS = {'O': '111 101 101 101 111', 'R': '110 101 110 101 101', 'S': '111 100 111 001 111', 'A': '010 101 111 101 101',
          'N': '1001 1101 1011 1001 1001', 'P': '111 101 111 100 100', 'W': '10001 10001 10101 11011 10001',
          'E': '111 100 110 100 111', '-': '000 000 111 000 000'}


def big_word(im, y, text, c):
    """Across the middle of the glass, two pixels to the bit."""
    x = (48 - sum(len(GLYPHS[ch].split()[0]) * 2 + 2 for ch in text) + 2) // 2
    for ch in text:
        for j, row in enumerate(GLYPHS[ch].split()):
            for i, bit in enumerate(row):
                if bit == '1':
                    rect(im, x + 2 * i, y + 2 * j, x + 2 * i + 1, y + 2 * j + 1, c)
        x += len(row) * 2 + 2


def boot_frame(tick):
    """A point of light, the ORSA globe turning, then the name and a bar."""
    im = Image.new('RGBA', (48, 72), P['screen'] + (255,))
    if tick < 3:
        w = (1, 8, 20)[tick]
        rect(im, 24 - w, 26, 24 + w, 26, 'glint')
        if tick:
            rect(im, 24 - w, 27, 24 + w, 27, 'cyan')
        return im
    size = min(44, 16 + (tick - 3) * 8)
    im.alpha_composite(globe(size, tick / 22, ('glint', 'cyan', 'cyan2', 'cyan3')), ((48 - size) // 2, 26 - size // 2))
    if tick >= 7:
        big_word(im, 50, 'ORSA'[:(tick - 5) // 2].ljust(4, '-'), 'glint')
        done = min(36, round(36 * (tick - 7) / 11))
        rect(im, 6, 64, 41, 65, 'cyan3')
        rect(im, 6, 64, 5 + done, 65, 'cyan')
    return im


def no_power_frame(battery):
    im = Image.new('RGBA', (48, 72), (14, 11, 8, 255))
    if battery:
        rect(im, 12, 12, 33, 23, 'amber')
        rect(im, 34, 16, 35, 19, 'amber')
        inner = Image.new('RGBA', (18, 8), (14, 11, 8, 255))
        im.paste(inner, (14, 14))
        rect(im, 15, 16, 18, 19, 'amber2')
    big_word(im, 34, 'NO', 'amber')
    big_word(im, 48, 'POWER', 'amber')
    return im


def tracker_textures():
    for name, c in TRACKER_SOLIDS.items():
        save(solid(c), TRACKER + name + '.png')
    save(bevel(19, 18), TRACKER + 'sleeve.png')
    save(bevel(14, 21), TRACKER + 'case.png')
    emblem = Image.new('RGBA', (32, 32))
    emblem.alpha_composite(globe(22, 0, ('copper2', 'copper2', 'copper', 'copper')))
    save(emblem, TRACKER + 'emblem.png')
    # Twenty boot frames, then NO POWER with its battery shown and blinked out: see ProximityTrackerScreen.
    sheet = Image.new('RGBA', (48 * 22, 72))
    for i, frame in enumerate([boot_frame(t) for t in range(20)] + [no_power_frame(True), no_power_frame(False)]):
        sheet.paste(frame, (48 * i, 0))
    save(sheet, 'gui/proximity_tracker_boot.png')


def tracker_part(name, elements, **state):
    used = sorted({f['texture'][1:] for e in elements for f in e['faces'].values()})
    textures = {k: 'frozendawn:' + TRACKER + state.get(k, k) for k in used}
    write_json(f'models/item/proximity_tracker_{name}.json', {'textures': {'particle': 'frozendawn:' + TRACKER + 'shell', **textures},
                                                              'elements': elements})


def tracker_models():
    for state in ('off', 'on', 'dead'):
        emblem = element('emblem', (5.9, 7.42, 8.8), (10.1, 7.43, 13), {'up': 'emblem'})
        emblem['faces']['up']['uv'] = [0, 0, 11, 11]
        tracker_part('sleeve_' + state, [
            element('sleeve', (3.25, 4, 8), (12.75, 7.4, 17), {'*': 'shell', 'up': 'sleeve', 'down': 'sleeve'}), emblem,
            element('collar', (5, 4.2, 17), (11, 7, 18.5), 'copper'),
            element('handle', (6.3, 4.4, 18.5), (9.7, 6.8, 23.5), 'rubber'),
            element('key_scan', (4.8, 7.4, 14.2), (6.3, 7.75, 15.6), 'key'),
            element('key_mode', (7.25, 7.4, 14.2), (8.75, 7.75, 15.6), 'key'),
            element('led', (9.7, 7.4, 14.2), (11.2, 7.75, 15.6), 'led', bright=state != 'off')], led='led_' + state)
    glass = element('glass', (5, 6.71, -1.2), (11, 6.72, 7.8), {'up': 'glass'}, bright=True)
    tracker_part('case', [
        element('case', (4.5, 5, -2.2), (11.5, 6.7, 8.3), {'*': 'shell', 'up': 'case', 'down': 'case'}), glass,
        element('rail_west', (4, 5.4, -1.6), (4.5, 6.3, 8.3), 'rail'), element('rail_east', (11.5, 5.4, -1.6), (12, 6.3, 8.3), 'rail'),
        element('bumper', (4.8, 4.8, -3), (11.2, 6.9, -2.2), 'rubber')])
    for state in ('off', 'on'):
        tracker_part('aerial_' + state, [
            element('aerial', (12, 5.2, -3.5), (12.7, 5.9, 9), 'rubber'),
            element('tip', (11.9, 5.1, -4.6), (12.8, 6, -3.5), 'tip', bright=state == 'on')], tip='tip_' + state)
    # A custom renderer draws the parts, so the item's own model carries only how it is held.
    write_json('models/item/proximity_tracker.json', {'parent': 'builtin/entity',
                                                      'textures': {'particle': 'frozendawn:' + TRACKER + 'shell'}, 'display': TRACKER_DISPLAY})


# Raised lower right, the screen tipped toward the eye. Owner, 2026-12-22: the hand that holds it must be plain to see,
# so the handle and the fist round it stand clear of the bottom edge. Scale 0.4 is the owner's from pass 2.
FIRST_PERSON = {'rotation': [55, -12.7, 6.9], 'translation': [-1, 7, -1.5], 'scale': [0.4, 0.4, 0.4]}
# The handle runs through the fist where a sword's grip does, the sleeve just ahead of it, level and face up.
THIRD_PERSON = {'rotation': [72, 0, 0], 'translation': [0, 5.6, 0.8], 'scale': [0.5, 0.5, 0.5]}

TRACKER_DISPLAY = {
    'thirdperson_righthand': THIRD_PERSON,
    'thirdperson_lefthand': THIRD_PERSON,
    'firstperson_righthand': FIRST_PERSON,
    'firstperson_lefthand': FIRST_PERSON,
    # Corner to corner, as a sword lies, the face toward the viewer.
    'gui': {'rotation': [48.5, -36.8, -27.9], 'translation': [1, 1, 0], 'scale': [0.64, 0.64, 0.64]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    # In an item frame the screen faces out, nose up, clear of the wall.
    'fixed': {'rotation': [90, 0, 0], 'translation': [0, 0.8, 2], 'scale': [0.5, 0.5, 0.5]},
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


# ---------------------------------------------------------------- the floodlight: models face north, beam north


def floodlight_textures():
    base = 'block/floodlight/'
    body = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            body.putpixel((x, y), P['mid' if (x + y) % 4 else 'light'] + (255,))
    save(body, base + 'body.png')
    save(tile('fl-plate', 'steel', 'steel2'), base + 'plate.png')
    save(tile('fl-arm', 'steel2', 'steel'), base + 'arm.png')
    save(tile('fl-copper', 'copper', 'copper2'), base + 'copper.png')
    off = Image.new('RGBA', (16, 16))
    on = Image.new('RGBA', (16, 16))
    for v in range(16):
        for u in range(16):
            off.putpixel((u, v), P['lensoff2' if (u + v) % 3 == 0 else 'lensoff'] + (255,))
            on.putpixel((u, v), P['hot' if 2 <= u <= 5 and 2 <= v <= 5 else 'warm2' if u in (0, 7) or v in (0, 7) else 'warm'] + (255,))
    save(off, base + 'lens_off.png')
    save(on, base + 'lens_on.png')
    save(solid('steel'), base + 'lamp_off.png')
    save(solid('amber'), base + 'lamp_sentinel.png')


def floodlight_model(floor, lit, sentinel):
    t = 'frozendawn:block/floodlight/'
    textures = {'particle': t + 'body', 'body': t + 'body', 'plate': t + 'plate', 'arm': t + 'arm',
                'copper': t + 'copper', 'lens': t + ('lens_on' if lit else 'lens_off'),
                'lamp': t + ('lamp_sentinel' if sentinel else 'lamp_off')}
    if floor:
        y0, z0 = 5, 7  # the stand lifts the housing; its lens is at z 6
        elements = [element('base', (3, 0, 3), (13, 1, 13), 'body'), element('post', (7, 1, 8), (9, 3, 10), 'plate'),
                    element('crossbar', (2, 3, 8), (14, 4, 10), 'plate'),
                    element('yoke_west', (2, 4, 8), (3, 9, 10), 'plate'), element('yoke_east', (13, 4, 8), (14, 9, 10), 'plate')]
    else:
        y0, z0 = 3, 5
        elements = [element('plate', (5, 3, 15), (11, 13, 16), 'plate'), element('arm', (7, 7, 12), (9, 9, 15), 'arm')]
    elements += [element('housing', (3, y0, z0), (13, y0 + 10, z0 + 7), 'body'),
                 element('rim', (3, y0, z0 - 1), (13, y0 + 10, z0), 'copper'),
                 element('lens', (4, y0 + 1, z0 - 1.2), (12, y0 + 9, z0 - 1), {'north': 'lens'}, bright=lit)]
    for x in (4, 6, 8, 10, 12):
        elements.append(element(f'fin_{x}', (x, y0 + 10, z0 + 1), (x + 1, y0 + 11, z0 + 6), 'arm'))
    elements.append(element('sentinel_lamp', (11, y0 + 10, z0 + 6), (12, y0 + 11, z0 + 7), 'lamp', bright=sentinel))
    name = floodlight_name(floor, lit, sentinel)
    write_json(f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements})


def floodlight_name(floor, lit, sentinel):
    return f'floodlight_{"floor" if floor else "wall"}_{"on" if lit else "off"}{"_sentinel" if sentinel else ""}'


def floodlight_blockstate():
    variants = {}
    for face in ('floor', 'wall'):
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for alert in ('false', 'true'):
                for enabled in ('false', 'true'):
                    for lit in ('false', 'true'):
                        for sentinel in ('false', 'true'):
                            model = 'frozendawn:block/' + floodlight_name(face == 'floor', lit == 'true', sentinel == 'true')
                            key = f'alert={alert},enabled={enabled},face={face},facing={facing},lit={lit},sentinel={sentinel}'
                            variants[key] = {'model': model, 'y': y} if y else {'model': model}
    write_json('blockstates/floodlight.json', {'variants': variants})
    write_json('models/item/floodlight.json', {'parent': 'frozendawn:block/floodlight_floor_off'})


def main():
    tracker_textures()
    tracker_models()
    wall_tracker_textures()
    for state in LENS:
        for floor in (False, True):
            wall_tracker_model(state, floor)
    wall_tracker_blockstate()
    floodlight_textures()
    for floor in (False, True):
        for lit in (False, True):
            for sentinel in (False, True):
                floodlight_model(floor, lit, sentinel)
    floodlight_blockstate()


if __name__ == '__main__':
    main()
