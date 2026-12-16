"""Task 0 mockups for defense-set slice 3: the ORSA MT-2 Proximity Tracker, the Wall Tracker and the ORSA Floodlight.

Draft for owner approval, 2026-12-15; nothing here is in the game yet. Drawn at Minecraft scale: one model unit is one
texel and a block is 16, rendered as blocky isometric texel quads with no smoothing. Light follows vanilla block light
(one level lost a block, brightness curve at the default gamma). Block textures come from the vanilla 1.21.1 jar.
Run from anywhere: python3 docs/art/proximity-tracker/make_mockups.py
"""
import math
import zipfile
from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
JAR = Path.home() / 'Library/Application Support/minecraft/versions/1.21.1/1.21.1.jar'

C = {k: tuple(bytes.fromhex(v)) for k, v in dict(
    black='0b0f12', dark='171c21', steel='283039', steel2='2f373f', mid='414950', light='667077', pale='8c969c',
    lead='3a3d4a', lead2='545869', copper='976344', copper2='c18054',
    screen='07141c', screen2='153843', cyan='2dd4d2', cyan2='1c7584', cyan3='0f3f48', glint='e8fffd',
    amber='e5a064', amber2='8a5a2e', glass='1c2a33', glass2='2b3d48',
    lensoff='9a9c94', lensoff2='7d7f78', warm='fff3d6', hot='ffffff', warm2='ffe0a6',
    skin='c99a76', sleeve='3f5a6e', trouser='2c3440', hair='3b2a1e', bg='20252b', panel='2a3037', text='c6ccd0').items()}
EMISSIVE = {'cyan', 'glint', 'amber', 'warm', 'hot', 'warm2'}

# ---------------------------------------------------------------- textures and light

_jar = zipfile.ZipFile(JAR) if JAR.exists() else None
_tex = {}


def tex(name):
    if name not in _tex:
        img = Image.open(BytesIO(_jar.read(f'assets/minecraft/textures/block/{name}.png'))).convert('RGB')
        _tex[name] = img.crop((0, 0, 16, 16))
    return _tex[name]


def brightness(level):
    """Vanilla lightmap for block light at the default gamma (0.5), no sky."""
    f = level / 15
    b = f / (4 - 3 * f)
    bright = 1 - (1 - b) ** 4
    return 0.04 + 0.96 * (b + (bright - b) * 0.5)


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3])


# ---------------------------------------------------------------- iso renderer (texel units)

NORMALS = {'x': (1, 0, 0), 'y': (0, 1, 0), 'z': (0, 0, 1)}
SHADE = {'y': 1.0, 'z': 0.8, 'x': 0.6}


class Scene:
    """Texel quads seen from +x +z above: +x runs down-right, +z down-left, +y up."""

    def __init__(self):
        self.quads = []

    def face(self, X, Y, Z, axis, color, light=15, emissive=False):
        """One texel face on the +axis side of the texel cube at (X, Y, Z)."""
        if axis == 'y':
            pts = [(X, Y + 1, Z), (X + 1, Y + 1, Z), (X + 1, Y + 1, Z + 1), (X, Y + 1, Z + 1)]
        elif axis == 'x':
            pts = [(X + 1, Y, Z), (X + 1, Y + 1, Z), (X + 1, Y + 1, Z + 1), (X + 1, Y, Z + 1)]
        else:
            pts = [(X, Y, Z + 1), (X + 1, Y, Z + 1), (X + 1, Y + 1, Z + 1), (X, Y + 1, Z + 1)]
        if emissive:
            rgb = mul(color, 1.0 if axis == 'y' else 0.92)
        else:
            rgb = mul(color, SHADE[axis] * brightness(light))
        n = NORMALS[axis]
        self.quads.append(((X + .5 + .5 * n[0], Y + .5 + .5 * n[1], Z + .5 + .5 * n[2]), pts, rgb))

    def model(self, origin, voxels, light=15, light_at=None):
        """Voxel model: {(x, y, z): colour name} in model units, placed with its corner at origin (texels)."""
        ox, oy, oz = origin
        for (x, y, z), name in voxels.items():
            for axis, (dx, dy, dz) in NORMALS.items():
                if (x + dx, y + dy, z + dz) in voxels:
                    continue
                lv = light_at((ox + x + dx) // 16, (oy + y + dy) // 16, (oz + z + dz) // 16) if light_at else light
                self.face(ox + x, oy + y, oz + z, axis, C[name], lv, name in EMISSIVE)

    def block(self, bx, by, bz, texture, solid, light_at):
        """A full block's visible faces, each texel lit by the cell it faces."""
        img = tex(texture)
        for axis, (dx, dy, dz) in NORMALS.items():
            if solid(bx + dx, by + dy, bz + dz):
                continue
            lv = light_at(bx + dx, by + dy, bz + dz)
            for u in range(16):
                for v in range(16):
                    if axis == 'y':
                        X, Y, Z = bx * 16 + u, by * 16 + 15, bz * 16 + v
                    elif axis == 'x':
                        X, Y, Z = bx * 16 + 15, by * 16 + 15 - v, bz * 16 + u
                    else:
                        X, Y, Z = bx * 16 + u, by * 16 + 15 - v, bz * 16 + 15
                    self.face(X, Y, Z, axis, img.getpixel((u, v)), lv)

    def render(self, w, background=C['bg'], pad=6, cabinet=False):
        """Isometric from +x +z above, or cabinet: the +z faces square-on, depth receding up and to the right."""
        def proj(p):
            X, Y, Z = p
            if cabinet:
                return (X * w - Z * w / 2, -Y * w + Z * w / 2)
            return ((X - Z) * w, (X + Z) * w / 2 - Y * w)

        view = (1, 1, 2) if cabinet else (1, 1, 1)

        xs, ys = [], []
        for _, pts, _ in self.quads:
            for p in pts:
                sx, sy = proj(p)
                xs.append(sx); ys.append(sy)
        x0, y0 = min(xs) - pad, min(ys) - pad
        im = Image.new('RGB', (int(max(xs) - x0) + pad, int(max(ys) - y0) + pad), background)
        d = ImageDraw.Draw(im)
        for _, pts, rgb in sorted(self.quads, key=lambda q: sum(a * b for a, b in zip(q[0], view))):
            poly = [(proj(p)[0] - x0, proj(p)[1] - y0) for p in pts]
            d.polygon(poly, fill=rgb, outline=rgb)
        return im


def box(v, x0, y0, z0, x1, y1, z1, colour):
    """Fill model units x0..x1-1 etc. Colour may be a function (x, y, z) -> name."""
    for x in range(x0, x1):
        for y in range(y0, y1):
            for z in range(z0, z1):
                v[(x, y, z)] = colour(x, y, z) if callable(colour) else colour


def turn(v, fn):
    return {fn(*k): c for k, c in v.items()}


# ---------------------------------------------------------------- the handheld (model x back 0 to nose 16)

def handheld(state):
    """state: off, on (scanning, powered) or dead (switched on, no cell charge)."""
    v = {}
    box(v, 1, 4, 4, 12, 9, 12, lambda x, y, z: 'dark' if y == 4 else 'mid' if (x + z) % 5 else 'light')
    box(v, 0, 5, 6, 1, 8, 10, lambda x, y, z: 'copper2' if y == 6 and z in (7, 8) else 'lead2')  # cell port
    box(v, 12, 3, 3, 15, 10, 13, lambda x, y, z: 'steel' if x < 14 else ('black' if y % 2 else 'light'))  # sensor head
    box(v, 4, 0, 7, 7, 4, 9, 'lead')  # grip
    box(v, 3, 1, 7, 4, 4, 9, 'lead2')  # trigger guard
    # The screen: top face of the body, x 2..9, z 5..10, a bezel round a dark glass.
    box(v, 2, 8, 5, 10, 9, 11, 'black')
    box(v, 3, 8, 6, 9, 9, 10, 'screen')
    if state == 'on':
        # A tiny 120-degree fan opening toward the nose, apex at the back.
        for x, z in ((4, 7), (4, 8), (5, 6), (5, 9), (6, 6), (6, 9), (7, 6), (7, 9), (8, 6), (8, 7), (8, 8), (8, 9)):
            v[(x, 8, z)] = 'cyan2'
        v[(6, 8, 7)] = 'glint'; v[(7, 8, 8)] = 'cyan'
    v[(10, 9, 6)] = {'off': 'steel', 'on': 'cyan', 'dead': 'amber'}[state]  # status LED
    v[(15, 6, 7)] = v[(15, 6, 8)] = 'amber2' if state != 'on' else 'amber'  # emitter
    return v


# ---------------------------------------------------------------- the wall tracker (z out of the mounting face)

def wall_tracker(state):
    v = {}
    box(v, 2, 2, 0, 14, 14, 2, lambda x, y, z: 'black' if (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)) else 'steel')
    box(v, 4, 4, 2, 12, 12, 4, lambda x, y, z: 'mid' if (x + y) % 3 else 'steel2')
    box(v, 5, 5, 4, 11, 11, 5, 'copper')
    lens = {'off': 'glass', 'on': 'cyan', 'blink': 'glint'}[state]
    box(v, 6, 6, 4, 10, 10, 6, lens)
    if state != 'off':
        v[(7, 8, 5)] = 'glint' if state == 'on' else 'hot'
        if state == 'on':
            box(v, 6, 6, 5, 10, 10, 6, lambda x, y, z: 'cyan2' if x in (6, 9) or y in (6, 9) else 'cyan')
            v[(7, 8, 5)] = 'glint'
    v[(12, 12, 2)] = {'off': 'steel2', 'on': 'cyan2', 'blink': 'amber'}[state]  # ping LED
    for x in range(5, 11, 2):  # vent slots on the plate's foot
        v[(x, 2, 2)] = 'black'
    return v


# ---------------------------------------------------------------- the floodlight (z forward, along its beam)

def floodlight(lit, sentinel, stand):
    v = {}
    lift = 3 if stand else 0
    if stand:
        box(v, 3, 0, 3, 13, 1, 13, 'mid')            # base plate
        box(v, 7, 1, 6, 9, 3, 8, 'steel')            # post
        box(v, 2, 3, 6, 3, 9, 8, 'steel'); box(v, 13, 3, 6, 14, 9, 8, 'steel')  # yoke arms
        box(v, 2, 3, 6, 14, 4, 8, 'steel')
    else:
        box(v, 5, 3, 0, 11, 13, 1, 'steel')          # wall plate
        box(v, 7, 7, 1, 9, 9, 4, 'steel2')           # arm
    y0 = 2 + lift if stand else 3
    box(v, 3, y0, 4 if not stand else 2, 13, y0 + 10, 11 if not stand else 9,
        lambda x, y, z: 'mid' if (x + y + z) % 4 else 'light')
    zf = 11 if not stand else 9
    box(v, 3, y0, zf, 13, y0 + 10, zf + 1, 'copper')
    lens = lambda x, y, z: (('hot' if 6 <= x <= 9 and y0 + 3 <= y <= y0 + 6 else 'warm') if lit else
                            'lensoff2' if (x + y) % 3 == 0 else 'lensoff')
    box(v, 4, y0 + 1, zf, 12, y0 + 9, zf + 1, lens)
    for x in (4, 6, 8, 10, 12):  # cooling fins
        box(v, x, y0 + 10, (5 if not stand else 3), x + 1, y0 + 11, zf - 1, 'steel2')
    v[(11, y0 + 10, (4 if not stand else 2))] = 'amber' if sentinel else 'steel'  # Sentinel lamp
    return v


def place_facing_x(v):
    """Turn a +z-facing model to face +x (for the floor stand, so the lens faces the viewer's right)."""
    return turn(v, lambda x, y, z: (z, y, 15 - x))


def on_floor(v):
    """Turn a wall-mounted (+z out) model to lie on a floor (+y out)."""
    return turn(v, lambda x, y, z: (x, z, 15 - y))


# ---------------------------------------------------------------- little scenes

def light_map(sources, air, bounds):
    """Flood vanilla block light from {(x, y, z): level} through cells where air(x, y, z)."""
    lv = dict(sources)
    frontier = list(sources.items())
    while frontier:
        nxt = []
        for (x, y, z), l in frontier:
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                p = (x + dx, y + dy, z + dz)
                if not all(lo <= c <= hi for c, (lo, hi) in zip(p, bounds)) or not air(*p):
                    continue
                if lv.get(p, 0) < l - 1:
                    lv[p] = l - 1
                    nxt.append((p, l - 1))
        frontier = nxt
    return lambda x, y, z: lv.get((x, y, z), 0)


def mount_scene(model, floor, texture, ambient, glow=0):
    """3 x 3 blocks of wall (z = 0) or floor (y = 0) with the model in the middle cell."""
    s = Scene()
    solid = (lambda x, y, z: y == 0 and 0 <= x <= 2 and 0 <= z <= 2) if floor else \
        (lambda x, y, z: z == 0 and 0 <= x <= 2 and 0 <= y <= 2)
    cell = (1, 1, 1) if floor else (1, 1, 1)
    sources = {cell: glow} if glow else {}
    lm = light_map(sources, lambda *p: not solid(*p), ((-1, 3), (-1, 3), (-1, 3)))
    light = lambda x, y, z: max(ambient, lm(x, y, z))
    for a in range(3):
        for b in range(3):
            if floor:
                s.block(a, 0, b, texture, solid, light)
            else:
                s.block(a, b, 0, texture, solid, light)
    s.model((16, 16, 16), model, light_at=light)
    return s


def label(im, xy, text, fill=C['text']):
    ImageDraw.Draw(im).text(xy, text, fill=fill)


def scaled(im, k):
    return im.resize((im.width * k, im.height * k), Image.NEAREST)


# ---------------------------------------------------------------- the HUD panel (GUI pixels)

FONT = {  # 3 x 5
    '0': '111101101101111', '1': '010110010010111', '2': '111001111100111', '3': '111001111001111',
    '4': '101101111001001', '5': '111100111001111', '6': '111100111101111', '7': '111001010010010',
    '8': '111101111101111', '9': '111101111001111', 'A': '010101111101101', 'B': '110101110101110',
    'O': '111101101101111', 'V': '101101101101010', 'E': '111100110100111', 'L': '100100100100111',
    'W': '101101101111101', '-': '000000111000000',
}


def glyphs(im, x, y, text, colour):
    for ch in text:
        bits = FONT[ch]
        for i, b in enumerate(bits):
            if b == '1':
                im.putpixel((x + i % 3, y + i // 3), colour)
        x += 4


PANEL_W, PANEL_H, APEX, RADIUS = 80, 54, (40, 50), 40
BLIPS = [(-30, 7, 'LEVEL'), (10, 19, 'ABOVE'), (-40, 27, 'LEVEL')]  # bearing (deg, + right), blocks, height


def hud(age, blips=BLIPS, jitter=0):
    """age: ticks since the ping, 0 to 39. Returns an RGBA panel in GUI pixels."""
    im = Image.new('RGBA', (PANEL_W, PANEL_H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, PANEL_W - 1, PANEL_H - 1), fill=C['black'] + (230,))
    d.rectangle((1, 1, PANEL_W - 2, PANEL_H - 2), outline=C['steel2'])
    d.rectangle((2, 2, PANEL_W - 3, PANEL_H - 3), fill=C['screen'] + (235,))
    ax, ay = APEX
    ax += jitter
    for r in (10, 20, 30, 40):  # range rings at 8, 16, 24 and 32 blocks
        for t in range(-60, 61, 2):
            a = math.radians(t)
            im.putpixel((round(ax + r * math.sin(a)), round(ay - r * math.cos(a))), C['screen2'] + (255,))
    for t in (-60, 60):  # fan edges
        a = math.radians(t)
        for r in range(0, RADIUS + 1):
            im.putpixel((round(ax + r * math.sin(a)), round(ay - r * math.cos(a))), C['cyan3'] + (255,))
    im.putpixel((ax, ay), C['cyan'] + (255,))
    fade = 1 - age / 40
    dot = C['glint'] if age < 4 else C['cyan'] if age < 20 else C['cyan2']
    alpha = int(255 * (0.35 + 0.65 * fade))
    for bearing, dist, height in blips:
        a = math.radians(bearing)
        r = dist * RADIUS / 32
        x, y = round(ax + r * math.sin(a)), round(ay - r * math.cos(a))
        d.rectangle((x, y, x + 1, y + 1), fill=dot + (alpha,))
        if height != 'LEVEL':
            glyphs(im, x + 3, y - 2, height, C['amber'] + (alpha,))
    nearest = min(b[1] for b in blips) if blips else None
    d.rectangle((4, 4, 14, 10), fill=C['black'] + (255,))
    glyphs(im, 5, 5, f'{nearest:02d}' if nearest is not None else '--', C['cyan'] + (255,))
    return im


# ---------------------------------------------------------------- figures

def figure(item):
    """Third person, side view: a 32-pixel-tall player facing right, the item at about 0.6 scale (10 pixels long, as
    a handheld model's third-person transform draws it), gripped in the fist, nose forward."""
    im = Image.new('RGBA', (40, 36), (58, 66, 74, 255))
    d = ImageDraw.Draw(im)
    x, y = 12, 2
    d.rectangle((x + 2, y + 20, x + 5, y + 31), fill=C['trouser'])
    d.rectangle((x + 2, y + 8, x + 5, y + 19), fill=C['sleeve'])
    d.rectangle((x, y, x + 7, y + 7), fill=C['skin'])
    d.rectangle((x, y, x + 7, y + 1), fill=C['hair']); d.rectangle((x, y, x + 1, y + 5), fill=C['hair'])
    d.polygon([(x + 2, y + 8), (x + 5, y + 8), (x + 9, y + 18), (x + 6, y + 18)], fill=mul(C['sleeve'], 1.15))
    small = item.resize((10, 10), Image.NEAREST)
    im.paste(small, (x + 4, y + 11), small)
    d.rectangle((x + 6, y + 17, x + 8, y + 19), fill=C['skin'])
    return im


def side_view(v, w=16, h=16):
    """Orthographic from +z, nearest voxel wins."""
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    for (x, y, z), c in sorted(v.items(), key=lambda kv: kv[0][2]):
        if 0 <= x < w and 0 <= y < h:
            im.putpixel((x, h - 1 - y), C[c] + (255,))
    return im


def first_person(age):
    """A 427 x 240 GUI-pixel game view (GUI scale 2 on 854 x 480): dark cave, held tracker low right, HUD low left."""
    W, H = 427, 240
    im = Image.new('RGB', (W, H))
    rock = tex('deepslate')
    for y in range(H):
        for x in range(W):
            # A tunnel receding to a darker centre, at about light 2 near the player.
            k = 0.10 + 0.10 * min(1, (abs(x - W / 2) / (W / 2)) ** 1.5 + (abs(y - H / 2) / (H / 2)) ** 1.5)
            im.putpixel((x, y), mul(rock.getpixel(((x // 3) % 16, (y // 3) % 16)), k))
    # The held tracker: seen from behind and above, nose toward the crosshair (iso from -x, low right).
    s = Scene()
    s.model((0, 0, 0), turn(handheld('on'), lambda x, y, z: (15 - x, y, 15 - z)), light=8)
    held = s.render(5, background=(0, 0, 0)).convert('RGBA')
    px = held.load()
    for yy in range(held.height):
        for xx in range(held.width):
            if px[xx, yy][:3] == (0, 0, 0):
                px[xx, yy] = (0, 0, 0, 0)
    held = held.rotate(-12, resample=Image.NEAREST, expand=True)
    im.paste(held, (W - held.width + 10, H - held.height + 34), held)
    d = ImageDraw.Draw(im)
    d.rectangle((W // 2, H // 2 - 4, W // 2, H // 2 + 4), fill=(220, 220, 220))
    d.rectangle((W // 2 - 4, H // 2, W // 2 + 4, H // 2), fill=(220, 220, 220))
    hx, hy = W // 2 - 91, H - 22
    d.rectangle((hx, hy, hx + 181, hy + 21), fill=(40, 40, 40), outline=(90, 90, 90))
    for i in range(9):
        d.rectangle((hx + 1 + i * 20, hy + 1, hx + 20 + i * 20, hy + 20), outline=(70, 70, 70))
    d.rectangle((hx, hy, hx + 21, hy + 21), outline=(230, 230, 230))
    icon = side_view(handheld('on'))
    im.paste(icon, (hx + 3, hy + 3), icon)
    panel = hud(age)
    im.paste(panel, (6, H - PANEL_H - 30), panel)
    return im


# ---------------------------------------------------------------- the cave beam

def cave(lit):
    """A 32-block tunnel along +x, cut away in front and above; the floodlight on the west end wall aims along +x.
    Returns the picture and the light level at the beam's height every 4 blocks."""
    L, Wd, Hh = 34, 5, 5
    lamp, pillar = (1, 3, 2), {(18, 1, 3), (18, 2, 3)}
    air = lambda x, y, z: 1 <= x <= L - 2 and 1 <= y <= Hh - 1 and 1 <= z <= Wd - 1 and (x, y, z) not in pillar
    rock = lambda x, y, z: (0 <= x <= L - 1 and 0 <= y <= Hh - 1 and 0 <= z <= Wd - 1 and not air(x, y, z))
    sources = {}
    if lit:
        for dist in range(4, 25, 2):  # HeadlampBeam's sampling, its fall-off scaled to range 24
            sources[(lamp[0] + dist, lamp[1], lamp[2])] = 15 - int((dist - 4) / 2 * 16 / 24)
    lm = light_map(sources, lambda *p: air(*p) and p != lamp, ((0, L), (0, Hh), (0, Wd)))
    s = Scene()
    textures = ['deepslate', 'tuff', 'cobbled_deepslate', 'deepslate', 'andesite', 'deepslate']
    for x in range(L):
        for y in range(Hh):
            for z in range(Wd):
                if rock(x, y, z) and (y == 0 or z == 0 or x in (0, L - 1) or (x, y, z) in pillar):
                    s.block(x, y, z, textures[(x * 7 + y * 3 + z * 5) % 6], rock, lm)
    s.model((lamp[0] * 16, lamp[1] * 16, lamp[2] * 16), place_facing_x(floodlight(lit, True, False)), light_at=lm)
    s.model((10 * 16, 2 * 16, 1 * 16), wall_tracker('blink' if lit else 'on'), light_at=lm)
    levels = [(d, lm(lamp[0] + d, lamp[1], lamp[2])) for d in range(4, 33, 4)]
    return s.render(2, background=C['black'], cabinet=True), levels


# ---------------------------------------------------------------- sheets

def sheet_handheld():
    out = Image.new('RGB', (1500, 1000), C['bg'])
    label(out, (10, 8), 'ORSA MT-2 PROXIMITY TRACKER (handheld): model, 1 texel = 1 model unit, 16 = 1 block')
    x = 10
    for state, name in (('off', 'switched off'), ('on', 'on, scanning'), ('dead', 'on, no cell charge')):
        s = Scene(); s.model((0, 0, 0), handheld(state))
        im = s.render(8)
        label(out, (x, 30), name)
        out.paste(im, (x, 48))
        x += im.width + 30
    side = scaled(side_view(handheld('on')), 12)
    label(out, (x, 30), 'side, nose right')
    out.paste(side, (x, 48), side)
    fp = scaled(first_person(2), 2)
    label(out, (10, 300), 'first person, GUI scale 2, just after a ping: HUD panel low left, tracker low right')
    out.paste(fp, (10, 318))
    tp = figure(side_view(handheld('on')))
    label(out, (880, 300), 'third person, held in either hand, nose forward (shown at 0.6 scale)')
    out.paste(scaled(tp, 9).convert('RGB'), (880, 318))
    return out


def sheet_hud():
    out = Image.new('RGB', (1500, 660), C['bg'])
    label(out, (10, 8), 'HUD PANEL, GUI pixels x5. Three blips: 07 is the nearest (whole metres); one marked ABOVE. '
                        'Forward is up; rings at 8, 16, 24 and 32 blocks.')
    x = 10
    for age, name in ((0, 'tick 0: the ping'), (20, 'tick 20: fading'), (38, 'tick 38: before the next ping')):
        p = scaled(hud(age), 5)
        label(out, (x, 30), name)
        bg = Image.new('RGB', p.size, mul(C['bg'], 0.6)); bg.paste(p, (0, 0), p)
        out.paste(bg, (x, 48))
        x += p.width + 40
    p = scaled(hud(2, blips=[(-30, 7, 'LEVEL'), (-40, 27, 'LEVEL')], jitter=2), 5)
    label(out, (10, 340), 'near a Stillpoint or Aggregate: half the blips drop, the panel jitters for that ping')
    bg = Image.new('RGB', p.size, mul(C['bg'], 0.6)); bg.paste(p, (0, 0), p)
    out.paste(bg, (10, 358))
    p = scaled(hud(2, blips=[]), 5)
    label(out, (520, 340), 'no blip: no return beep, readout --')
    bg = Image.new('RGB', p.size, mul(C['bg'], 0.6)); bg.paste(p, (0, 0), p)
    out.paste(bg, (520, 358))
    return out


def sheet_wall_tracker():
    out = Image.new('RGB', (1500, 900), C['bg'])
    label(out, (10, 8), 'WALL TRACKER, 360 degrees, 24 blocks, 1 kW. Dim room, light 5. '
                        'No screen: the lens lights when powered and flashes on a ping with a blip.')
    y = 30
    for floor, where in ((False, 'on a wall'), (True, 'on a floor')):
        x = 10
        for state, name in (('off', 'unpowered'), ('on', 'powered'), ('blink', 'blinking (a ping found a blip)')):
            m = wall_tracker(state)
            if floor:
                m = on_floor(m)
            glow = {'off': 0, 'on': 7, 'blink': 9}[state]
            im = mount_scene(m, floor, 'stone_bricks' if not floor else 'polished_andesite', 5, glow).render(4)
            label(out, (x, y), f'{where}, {name}')
            out.paste(im, (x, y + 18))
            x += im.width + 20
        y += 430
    return out


def sheet_floodlight():
    out = Image.new('RGB', (1500, 1700), C['bg'])
    label(out, (10, 8), 'ORSA FLOODLIGHT, 400 W while lit. Amber lamp on top = Sentinel mode. '
                        'Use toggles it on and off; sneak-use toggles Sentinel.')
    x = 10
    for stand, where in ((False, 'on a wall'), (True, 'on a floor (stand, aims level)')):
        for lit in (False, True):
            m = floodlight(lit, lit, stand)
            if stand:
                m = place_facing_x(m)
            im = mount_scene(m, stand, 'stone_bricks' if not stand else 'polished_andesite', 3,
                             12 if lit else 0).render(4)
            label(out, (x, 30), f'{where}, {"lit, Sentinel" if lit else "off"}')
            out.paste(im, (x, 48))
            x += im.width + 16
    (off, _), (on, levels) = cave(False), cave(True)
    y = 470
    label(out, (10, y), 'Dark cave, 32 blocks, floodlight on the west wall in Sentinel mode, off. Light 0 everywhere.')
    out.paste(off, (10, y + 18))
    y += off.height + 28
    label(out, (10, y), 'Lit by the wall tracker 9 blocks in, which is blinking. Light at beam height, by distance: '
          + ', '.join(f'{d} m: {l}' for d, l in levels))
    out.paste(on, (10, y + 18))
    return out.crop((0, 0, 1500, y + 18 + on.height + 10))


def main():
    for name, fn in (('handheld', sheet_handheld), ('hud', sheet_hud), ('wall-tracker', sheet_wall_tracker),
                     ('floodlight', sheet_floodlight)):
        path = HERE / f'mockup-{name}.png'
        fn().save(path)
        print(path)


if __name__ == '__main__':
    main()
