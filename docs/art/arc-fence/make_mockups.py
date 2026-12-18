"""Task 0 mockups for defense-set slice 4: the Arc Fence post and wire.

Draft for owner approval, 2026-12-17; nothing here is in the game yet. Drawn at Minecraft scale: one model unit is one
texel and a block is 16, rendered as blocky texel quads with no smoothing. Block textures come from the vanilla 1.21.1
jar. Run from anywhere with a Python that has Pillow: python3 docs/art/arc-fence/make_mockups.py

Sheets:
  mockup-pieces.png  a post alone, a straight span of 4, a corner and a fence two high, each dead and live
  mockup-ice.png     a span at ICE 0 to 3, and a zombie shocked against live wire
  mockup-dusk.png    the fence round a small base at dusk, seen from 10 blocks
"""
import math
import zipfile
from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
JAR = Path.home() / 'Library/Application Support/minecraft/versions/1.21.1/1.21.1.jar'

C = {k: tuple(bytes.fromhex(v)) for k, v in dict(
    black='0b0f12', dark='171c21', steel='283039', steel2='3a434c', mid='4d565e', light='6f7980',
    hazard='d9a520', hazard2='1d1f22',
    copper='9a5f3c', copper2='b8754a', copper3='70432a',
    glass='5d7880', glass2='3f565d', lit='9be8ff', lit2='e6fbff',
    frost='e4f1f7', ice='a8cfe4', ice2='8db9d3', ice3='cfe6f2',
    spark='ffffff', spark2='bfe9ff', spark3='6fc6ff',
    zskin='5f8f45', zskin2='4a7337', zshirt='1f8f97', zshirt2='16757c', zpants='3d3a8f', zpants2='302e75',
    zeye='0b0f12', warm='e8a85a', warm2='c98a45', bg='20252b', text='c6ccd0').items()}
EMISSIVE = {'warm', 'warm2', 'lit', 'lit2', 'spark', 'spark2', 'spark3'}

STRANDS = (2, 7, 12)        # strand heights within a block, in texels
WIDE = (7, 9)               # strands, stays and insulators sit in the middle two texels

# ---------------------------------------------------------------- textures and light

_jar = zipfile.ZipFile(JAR) if JAR.exists() else None
_tex = {}


def tex(name):
    if name not in _tex:
        img = Image.open(BytesIO(_jar.read(f'assets/minecraft/textures/block/{name}.png'))).convert('RGB')
        _tex[name] = img.crop((0, 0, 16, 16))
    return _tex[name]


def brightness(level):
    """Vanilla lightmap at the default gamma (0.5)."""
    f = level / 15
    b = f / (4 - 3 * f)
    bright = 1 - (1 - b) ** 4
    return 0.04 + 0.96 * (b + (bright - b) * 0.5)


def mul(c, k, tint=(1, 1, 1)):
    return tuple(max(0, min(255, int(v * k * t))) for v, t in zip(c[:3], tint))


# ---------------------------------------------------------------- texel renderer

NORMALS = {'x': (1, 0, 0), 'y': (0, 1, 0), 'z': (0, 0, 1)}
SHADE = {'y': 1.0, 'z': 0.8, 'x': 0.6}


class Scene:
    """Texel quads facing +x, +y or +z; seen from the +x +z side, above."""

    def __init__(self, tint=(1, 1, 1)):
        self.quads = []
        self.tint = tint

    def face(self, X, Y, Z, axis, color, light=15, emissive=False):
        if axis == 'y':
            pts = [(X, Y + 1, Z), (X + 1, Y + 1, Z), (X + 1, Y + 1, Z + 1), (X, Y + 1, Z + 1)]
        elif axis == 'x':
            pts = [(X + 1, Y, Z), (X + 1, Y + 1, Z), (X + 1, Y + 1, Z + 1), (X + 1, Y, Z + 1)]
        else:
            pts = [(X, Y, Z + 1), (X + 1, Y, Z + 1), (X + 1, Y + 1, Z + 1), (X, Y + 1, Z + 1)]
        rgb = mul(color, 1.0 if axis == 'y' else 0.9) if emissive else \
            mul(color, SHADE[axis] * brightness(light), self.tint)
        n = NORMALS[axis]
        self.quads.append(((X + .5 + .5 * n[0], Y + .5 + .5 * n[1], Z + .5 + .5 * n[2]), pts, rgb, n))

    def model(self, origin, voxels, light=15):
        ox, oy, oz = origin
        for (x, y, z), name in voxels.items():
            for axis, (dx, dy, dz) in NORMALS.items():
                if (x + dx, y + dy, z + dz) in voxels:
                    continue
                self.face(ox + x, oy + y, oz + z, axis, C[name], light, name in EMISSIVE)

    def block(self, bx, by, bz, texture, solid, light=15, top=None):
        for axis, (dx, dy, dz) in NORMALS.items():
            if solid(bx + dx, by + dy, bz + dz):
                continue
            img = tex(top if (top and axis == 'y') else texture)
            for u in range(16):
                for v in range(16):
                    if axis == 'y':
                        X, Y, Z = bx * 16 + u, by * 16 + 15, bz * 16 + v
                    elif axis == 'x':
                        X, Y, Z = bx * 16 + 15, by * 16 + 15 - v, bz * 16 + u
                    else:
                        X, Y, Z = bx * 16 + u, by * 16 + 15 - v, bz * 16 + 15
                    self.face(X, Y, Z, axis, img.getpixel((u, v)), light)

    def tile(self, bx, by, bz, color, light):
        """A whole block's top face as one quad, for far ground."""
        X, Y, Z = bx * 16, by * 16 + 16, bz * 16
        rgb = mul(color, brightness(light), self.tint)
        self.quads.append(((X + 8, Y, Z + 8), [(X, Y, Z), (X + 16, Y, Z), (X + 16, Y, Z + 16), (X, Y, Z + 16)],
                           rgb, (0, 1, 0)))

    def render(self, w, background=C['bg'], pad=8):
        """Isometric from +x +z above."""
        def proj(p):
            X, Y, Z = p
            return ((X - Z) * w, (X + Z) * w / 2 - Y * w)
        xs, ys = [], []
        for _, pts, _, _ in self.quads:
            for p in pts:
                sx, sy = proj(p)
                xs.append(sx); ys.append(sy)
        x0, y0 = min(xs) - pad, min(ys) - pad
        im = Image.new('RGB', (int(max(xs) - x0) + pad, int(max(ys) - y0) + pad), background)
        d = ImageDraw.Draw(im)
        for _, pts, rgb, _ in sorted(self.quads, key=lambda q: sum(q[0])):
            poly = [(proj(p)[0] - x0, proj(p)[1] - y0) for p in pts]
            d.polygon(poly, fill=rgb, outline=rgb)
        return im

    def render_eye(self, eye, target, size, fov=70, sky=None):
        """Perspective from an eye (texels) at the vanilla 70-degree vertical field of view. Painter's order."""
        W, H = size
        f = [t - e for t, e in zip(target, eye)]
        n = math.sqrt(sum(c * c for c in f)); f = [c / n for c in f]
        r = [-f[2], 0, f[0]]
        n = math.sqrt(sum(c * c for c in r)); r = [c / n for c in r]
        u = [r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0]]
        if u[1] < 0:
            u = [-c for c in u]; r = [-c for c in r]
        F = (H / 2) / math.tan(math.radians(fov / 2))
        im = Image.new('RGB', size, C['bg'])
        if sky:
            top, bottom = sky
            for y in range(H):
                k = y / (H - 1)
                ImageDraw.Draw(im).line([(0, y), (W, y)], fill=tuple(int(a + (b - a) * k) for a, b in zip(top, bottom)))
        d = ImageDraw.Draw(im)
        drawn = []
        for c, pts, rgb, nrm in self.quads:
            to_eye = [e - p for e, p in zip(eye, c)]
            if sum(a * b for a, b in zip(nrm, to_eye)) <= 0:
                continue
            poly, ok = [], True
            for p in pts:
                dv = [a - b for a, b in zip(p, eye)]
                z = sum(a * b for a, b in zip(dv, f))
                if z < 1:
                    ok = False; break
                poly.append((W / 2 + F * sum(a * b for a, b in zip(dv, r)) / z,
                             H / 2 - F * sum(a * b for a, b in zip(dv, u)) / z))
            if ok:
                drawn.append((sum(a * a for a in to_eye), poly, rgb))
        for _, poly, rgb in sorted(drawn, key=lambda q: -q[0]):
            d.polygon(poly, fill=rgb, outline=rgb)
        return im


def box(v, x0, y0, z0, x1, y1, z1, colour):
    for x in range(x0, x1):
        for y in range(y0, y1):
            for z in range(z0, z1):
                v[(x, y, z)] = colour(x, y, z) if callable(colour) else colour


# ---------------------------------------------------------------- the post

def post(live, sides, below=False, above=False):
    """A 4 x 4 steel post, a full block tall, with a glass insulator on all four faces at each strand height.
    sides: the set of 'n', 's', 'e', 'w' with wire beside it, where a copper lead runs from the insulator to the edge.
    below/above: another post stacked there."""
    v = {}
    box(v, 6, 0, 6, 10, 16, 10, lambda x, y, z: 'light' if (x in (6, 9) and z in (6, 9)) else 'mid')
    if not below:
        box(v, 5, 0, 5, 11, 1, 11, 'steel')                       # foot plate
    if not above:
        box(v, 5, 15, 5, 11, 16, 11, 'steel2')                    # cap
    for x in range(6, 10):                                        # hazard band
        for z in range(6, 10):
            if x in (6, 9) or z in (6, 9):
                v[(x, 14, z)] = 'hazard' if (x + z) % 2 else 'hazard2'
    glass = (lambda x, y, z: 'lit2' if y == s + 1 else 'lit') if live else \
        (lambda x, y, z: 'glass' if y == s + 1 else 'glass2')
    for s in STRANDS:
        box(v, 10, s - 1, 7, 13, s + 2, 9, glass)
        box(v, 3, s - 1, 7, 6, s + 2, 9, glass)
        box(v, 7, s - 1, 10, 9, s + 2, 13, glass)
        box(v, 7, s - 1, 3, 9, s + 2, 6, glass)
        for side in sides:
            for t in range(3):
                c = 'copper2' if t == 1 else 'copper'
                p = {'e': (13 + t, s, 7), 'w': (t, s, 7), 's': (7, s, 13 + t), 'n': (7, s, t)}[side]
                box(v, p[0], s, p[2], p[0] + (2 if side in 'ns' else 1), s + 1, p[2] + (2 if side in 'ew' else 1), c)
    return v


# ---------------------------------------------------------------- the wire

def wire(sides, ice=0, post_sides=()):
    """Three copper strands from the middle out to each connected side, and a thin steel stay up the middle.
    post_sides: sides where a post is, so the strands stop at its insulators."""
    v = {}
    box(v, 7, 0, 7, 9, 16, 9, lambda x, y, z: 'steel2' if y % 5 else 'steel')
    reach = {'e': (9, 16), 'w': (0, 7), 's': (9, 16), 'n': (0, 7)}
    for s in STRANDS:
        for side in sides:
            a, b = reach[side]
            for t in range(a, b):
                c = 'copper2' if t % 4 == 1 else 'copper3' if t % 4 == 3 else 'copper'
                if side in 'ew':
                    box(v, t, s, 7, t + 1, s + 1, 9, c)
                else:
                    box(v, 7, s, t, 9, s + 1, t + 1, c)
    if ice:
        frost(v, sides, reach, ice)
    return v


def frost(v, sides, reach, ice):
    """ICE 1: rime on the strands' tops. 2: strands sheathed, short icicles. 3: a sheet between the strands."""
    along = []
    for side in sides:
        a, b = reach[side]
        along += [(side, t) for t in range(a, b)]
    def at(side, t, y, z0=7, z1=9):
        for z in range(z0, z1):
            p = (t, y, z) if side in 'ew' else (z, y, t)
            if p not in v or ice >= 3:
                v[p] = 'ice3' if (t + y + z) % 3 == 0 else ('ice2' if (t * 7 + y) % 5 == 0 else 'ice')
    for side, t in along:
        for s in STRANDS:
            if ice == 1:
                if (t * 5 + s) % 3 != 0:
                    p = (t, s + 1, 7 + t % 2) if side in 'ew' else (7 + t % 2, s + 1, t)
                    v[p] = 'frost'
            else:
                at(side, t, s + 1)
                at(side, t, s, 6, 7); at(side, t, s, 9, 10)
                if ice == 3:
                    at(side, t, s - 1)
        if ice >= 2:
            drop = (t * 7) % 5
            if drop >= 2:
                for y in range(STRANDS[0] - 1 - (drop - 1 if ice == 3 else drop // 2), STRANDS[0] - 1):
                    p = (t, y, 8) if side in 'ew' else (8, y, t)
                    v[p] = 'ice'
        if ice >= 3:
            for y in range(STRANDS[0], STRANDS[-1] + 2):
                p = (t, y, 8) if side in 'ew' else (8, y, t)
                if p not in v or v[p].startswith('copper') is False:
                    v.setdefault(p, 'ice3' if (t + y) % 4 == 0 else 'ice')
    for y in range(0, 16) if ice >= 2 else ():                    # the stay ices too
        for p in ((6, y, 7), (6, y, 8), (9, y, 7), (9, y, 8)):
            if ice == 3 or y in [s + d for s in STRANDS for d in (-1, 0, 1)]:
                v.setdefault(p, 'ice')


# ---------------------------------------------------------------- layouts

def fence_scene(posts, wires, live, ice=0, ground='snow', extra=None, light=15, tint=(1, 1, 1), deep=0):
    """posts, wires: sets of block positions. Ground is one layer of blocks under everything, at y = -1."""
    s = Scene(tint)
    cells = posts | wires
    xs = [p[0] for p in cells]; zs = [p[2] for p in cells]
    floor = {(x, -1, z) for x in range(min(xs), max(xs) + 1) for z in range(min(zs), max(zs) + 1 + deep)}
    for (x, y, z) in floor:
        s.block(x, y, z, ground, lambda *p: p in floor or p in cells and False, light)
    for p in posts:
        x, y, z = p
        sides = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in wires}
        s.model((x * 16, y * 16, z * 16),
                post(live, sides, (x, y - 1, z) in posts, (x, y + 1, z) in posts), light)
    for p in wires:
        x, y, z = p
        sides = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in cells}
        ps = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in posts}
        s.model((x * 16, y * 16, z * 16), wire(sides, ice, ps), light)
    if extra:
        extra(s)
    return s


DIRS = {'e': (1, 0), 'w': (-1, 0), 's': (0, 1), 'n': (0, -1)}


def line(x0, x1, y=0, z=0):
    return {(x, y, z) for x in range(x0, x1)}


PIECES = [
    ('a straight span of 4', {(0, 0, 0), (5, 0, 0)}, line(1, 5)),
    ('a corner', {(0, 0, 0), (3, 0, 3)}, line(1, 4) | {(3, 0, 1), (3, 0, 2)}),
    ('two high', {(0, 0, 0), (0, 1, 0), (5, 0, 0), (5, 1, 0)}, line(1, 5) | line(1, 5, 1)),
]


def label(im, xy, text, fill=C['text']):
    ImageDraw.Draw(im).text(xy, text, fill=fill)


def sheet(panels, cols, title, note=None, cell=None):
    """panels: [(caption, image)]. Laid out in a grid, each image centred in its cell."""
    cw = cell[0] if cell else max(im.width for _, im in panels) + 20
    ch = cell[1] if cell else max(im.height for _, im in panels) + 34
    rows = (len(panels) + cols - 1) // cols
    top = 40 if not note else 56
    out = Image.new('RGB', (cols * cw + 20, rows * ch + top + 10), C['bg'])
    label(out, (12, 10), title)
    if note:
        label(out, (12, 26), note, C['light'])
    for i, (cap, im) in enumerate(panels):
        x, y = 10 + (i % cols) * cw, top + (i // cols) * ch
        label(out, (x + 6, y), cap)
        out.paste(im, (x + (cw - im.width) // 2, y + 16 + (ch - 22 - im.height) // 2))
    return out


def sheet_pieces():
    panels = [('a post alone: draws nothing, never live', fence_scene({(0, 0, 0)}, set(), False).render(4)),
              ('a post alone, insulators lit (for colour only)', fence_scene({(0, 0, 0)}, set(), True).render(4))]
    for name, posts, wires in PIECES:
        for live in (False, True):
            panels.append((f'{name}, {"live" if live else "dead"}',
                           fence_scene(posts, wires, live).render(3)))
    return sheet(panels, 2, 'ARC FENCE: post (500 W) and wire. Daylight. 1 texel = 1 model unit, 16 = 1 block.',
                 'Live shows only on the post insulators (Ruling 8). Copper strands at heights 2, 7 and 12; '
                 'a steel stay up each wire block.')


# ---------------------------------------------------------------- the shock

def zombie(t):
    """A vanilla-proportioned zombie, arms out, facing -z (toward the wire). t: 0 contact, 1 thrown back."""
    v = {}
    box(v, 0, 0, 0, 4, 12, 4, lambda x, y, z: 'zpants2' if x == 0 else 'zpants')
    box(v, 4, 0, 0, 8, 12, 4, lambda x, y, z: 'zpants' if x < 7 else 'zpants2')
    box(v, 0, 12, 0, 8, 24, 4, lambda x, y, z: 'zshirt2' if y < 14 else 'zshirt')
    box(v, 0, 24, -2, 8, 32, 6, lambda x, y, z: 'zskin2' if (x + y + z) % 5 == 0 else 'zskin')
    v[(2, 28, -3)] = v[(5, 28, -3)] = 'zeye'
    for x0 in (-4, 8):  # arms straight out toward the wire
        box(v, x0, 20, -10, x0 + 4, 24, 2, lambda x, y, z: 'zskin' if z < -4 else 'zshirt')
    return v


def sparks(v, at, seed, n=40, reach=12):
    """Deterministic spark texels round a point, with a jagged arc into it."""
    rnd = seed
    x0, y0, z0 = at
    for i in range(n):
        rnd = (rnd * 1103515245 + 12345) & 0x7fffffff
        a = (rnd % 628) / 100
        rnd = (rnd * 1103515245 + 12345) & 0x7fffffff
        r = 2 + rnd % reach
        rnd = (rnd * 1103515245 + 12345) & 0x7fffffff
        dy = (rnd % (2 * reach)) - reach // 2
        p = (x0 + round(r * math.cos(a)), y0 + dy, z0 + round(r * math.sin(a) * 0.6))
        v[p] = ('spark', 'spark2', 'spark3')[i % 3]
    return v


def shock_scene(t):
    posts, wires = {(0, 0, 0), (0, 1, 0), (4, 0, 0), (4, 1, 0)}, line(1, 4) | line(1, 4, 1)

    def extra(s):
        zx, zz = 2 * 16 + 4, 16 + (1 if t == 0 else 9)
        s.model((zx, 0, zz), zombie(t))
        if t == 0:
            fx = {}
            for hand in (zx - 2, zx + 10):          # where each hand meets the strands
                for k in range(5):
                    fx[(hand + (k % 2), 21 + k % 3, 16 + 8 - k)] = 'spark' if k % 2 else 'spark2'
                sparks(fx, (hand, 22, 16 + 9), hand * 31 + 7)
            s.model((0, 0, 0), fx)
        else:
            fx = {}
            for i, (dx, dy) in enumerate(((0, 36), (6, 38), (3, 41), (9, 35))):  # slowness swirls
                fx[(zx + dx, dy, zz + 2)] = 'spark3' if i % 2 else 'ice2'
            s.model((0, 0, 0), fx)
    return fence_scene(posts, wires, True, extra=extra, deep=1)


def sheet_ice():
    panels = []
    posts, wires = {(0, 0, 0), (4, 0, 0)}, line(1, 4)
    for ice in range(4):
        live = ice < 3
        panels.append((f'ICE {ice}{", span shorted: dead" if ice == 3 else ", live"}',
                       fence_scene(posts, wires, live, ice).render(3)))
    ice_sheet = sheet(panels, 2, 'ARC FENCE ICING: one random tick in snowfall adds 1. ICE 3 shorts the span.',
                      'ICE 1 rime on top of the strands; 2 sheathed with short icicles; 3 a sheet across the strands.')
    shock = [('the shock: 4 damage, sparks at each contact, zap', shock_scene(0).render(3)),
             ('10 ticks later: knocked back 0.6, Slowness II', shock_scene(1).render(3))]
    shock_sheet = sheet(shock, 2, 'ARC FENCE SHOCK: a zombie walks into a live span two high.')
    out = Image.new('RGB', (max(ice_sheet.width, shock_sheet.width), ice_sheet.height + shock_sheet.height), C['bg'])
    out.paste(ice_sheet, (0, 0)); out.paste(shock_sheet, (0, ice_sheet.height))
    return out


# ---------------------------------------------------------------- the zap (owner, 2026-12-17: "an actual zap")

def rng(seed):
    while True:
        seed = (seed * 1103515245 + 12345) & 0x7fffffff
        yield seed


def bolt(v, a, b, seed, core='spark', glow='spark2', branches=2, kinks=5, jag=3):
    """A jagged bolt of texels from a to b: a one-texel white core, a pale cyan glow round it, short side forks."""
    r = rng(seed)
    pts = [a]
    for i in range(1, kinks):
        t = i / kinks
        pts.append(tuple(round(a[k] + (b[k] - a[k]) * t + (next(r) % (2 * jag + 1) - jag) * (k != 2 or a[2] == b[2]))
                         for k in range(3)))
    pts.append(b)
    path = []
    for p0, p1 in zip(pts, pts[1:]):
        n = max(abs(p1[k] - p0[k]) for k in range(3)) or 1
        path += [tuple(round(p0[k] + (p1[k] - p0[k]) * i / n) for k in range(3)) for i in range(n)]
    path.append(b)
    for p in path:
        for d in ((1, 0, 0), (-1, 0, 0), (0, 2, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            if glow and q not in v:
                v[q] = glow
    for p in path:
        v[p] = core
        v[(p[0], p[1] + 1, p[2])] = core      # a two-texel core, so the bolt reads from a few blocks off
    for _ in range(branches):
        start = path[next(r) % max(1, len(path) - 2) + 1]
        dx, dy = next(r) % 7 - 3, next(r) % 7 - 3
        for i in range(1, 4 + next(r) % 3):
            v[(start[0] + dx * i // 3, start[1] + dy * i // 3, start[2] + i // 2)] = 'spark3'
    return v


def stand_in(t, skin='zskin', shirt='zshirt', pants='zpants', flash=False, arms=True):
    """The zombie of the shock sheet, or a darker stand-in for an Architect; flash paints it pale for one tick."""
    v = zombie(t) if arms else {}
    if not arms:
        box(v, 0, 0, 0, 4, 12, 4, 'black'); box(v, 4, 0, 0, 8, 12, 4, 'dark')
        box(v, 0, 12, 0, 8, 24, 4, 'steel'); box(v, 0, 24, -2, 8, 32, 6, 'dark')
        box(v, -3, 12, 0, 0, 24, 4, 'steel2'); box(v, 8, 12, 0, 11, 24, 4, 'steel2')
        v[(2, 28, -3)] = v[(5, 28, -3)] = 'lit'
    if flash:
        for k in list(v):
            if (k[0] + k[1] + k[2]) % 2 == 0:
                v[k] = 'lit'
    return v


def zap_scene(style, tick, architect=False, light=15, tint=(1, 1, 1)):
    """A 2-high live span (posts at x 0 and 4) and a body south of it, one game tick into the shock."""
    posts, wires = {(0, 0, 0), (0, 1, 0), (4, 0, 0), (4, 1, 0)}, line(1, 4) | line(1, 4, 1)
    # Contact at tick 0, then the 0.6 knockback carries it about 0.3 of a block a tick; an Architect stands off 0.8.
    zz = (16 + 13 if architect else 16 + 1) + (0 if architect else (0, 5, 9, 12)[tick])

    def extra(s):
        zx = 2 * 16 + 4
        body = stand_in(0, flash=(style == 'B' and tick == 0), arms=not architect)
        s.model((zx, 0, zz), body, light)
        fx = {}
        chest = (zx + 4, 18, zz + 1)
        if tick < 3:
            heights = (23,) if style == 'A' else (12, 18, 23)
            for i, h in enumerate(heights):
                core = 'spark' if tick < 2 else 'spark2'
                glow = 'spark2' if tick == 0 else ('spark3' if tick == 1 else None)
                bolt(fx, (zx + 4 + (i - 1) * 4, h, 8), chest, seed=97 * tick + 13 * i + 5, core=core, glow=glow,
                     branches=(3 if tick == 0 else 1), jag=(3 if tick == 0 else 2))
        else:
            sparks(fx, (zx + 4, 18, 14), 4242, n=14, reach=6)
        s.model((0, 0, 0), fx, light)
    return fence_scene(posts, wires, True, extra=extra, deep=2, light=light, tint=tint)


def side(scene, size=(400, 260)):
    """Eye level, about 4 blocks east of the body and level with the gap, looking back along the wire."""
    return scene.render_eye((6.2 * 16, 1.35 * 16, 1.6 * 16), (2.4 * 16, 1.05 * 16, 0.9 * 16), size,
                            sky=((0x10, 0x14, 0x22), (0x2a, 0x30, 0x44)))


def sheet_zap():
    rows = []
    night = dict(light=4, tint=(0.8, 0.86, 1.15))
    for style, title in (('A', 'A. ONE BOLT: a jagged bolt, 2-texel white core in a pale cyan glow, from the nearest strand to the chest, re-jagged '
                               'each tick, following the body as it is thrown; 3 ticks, then a puff of sparks.'),
                         ('B', 'B. THREE BOLTS AND A FLASH: a bolt from each strand at the body, the body flashing pale '
                               'cyan for 1 tick; same 3 ticks and sparks.')):
        panels = [(f'tick {t}{" (contact)" if t == 0 else ""}', side(zap_scene(style, t, **night))) for t in range(4)]
        rows.append(sheet(panels, 4, title))
    arch = [(f'tick {t}', side(zap_scene('A', t, architect=True, **night))) for t in range(3)]
    arch.append(('tick 1, daylight', zap_scene('A', 1, architect=True).render_eye((6.2 * 16, 1.35 * 16, 1.6 * 16), (2.4 * 16, 1.05 * 16, 0.9 * 16), (400, 260), sky=((0x78, 0xa7, 0xff), (0xc0, 0xd8, 0xff)))))
    rows.append(sheet(arch, 4, 'THE ARC TO AN ARCHITECT 0.8 blocks off (style A): the bolt jumps the gap; it stays put, '
                               'stunned. Last panel: the same tick in daylight.',
                      'Stand-in figure for the Architect. Bolts are emissive texels at 16 per block; '
                      'nothing here casts block light.'))
    out = Image.new('RGB', (max(r.width for r in rows), sum(r.height for r in rows)), C['bg'])
    y = 0
    for r in rows:
        out.paste(r, (0, y)); y += r.height
    return out


# ---------------------------------------------------------------- the base at dusk

def dusk_scene():
    """An 11 x 11 ring, posts every 5 blocks, two high, round a 5 x 5 hut. Snow ground, sky light about 6."""
    s = Scene(tint=(0.86, 0.9, 1.12))
    L = 6
    ring = [(x, z) for x in range(11) for z in range(11) if x in (0, 10) or z in (0, 10)]
    posts = {(x, y, z) for (x, z) in ring if x % 5 == 0 and z % 5 == 0 for y in (0, 1)}
    wires = {(x, y, z) for (x, z) in ring for y in (0, 1)} - posts
    hut = {(x, y, z) for x in range(3, 8) for z in range(3, 8) for y in range(0, 3)
           if x in (3, 7) or z in (3, 7)}
    hut -= {(6, 0, 7), (6, 1, 7)}                                 # doorway, facing the viewer
    roof = {(x, 3, z) for x in range(3, 8) for z in range(3, 8)}
    floor = {(x, -1, z) for x in range(-4, 26) for z in range(-4, 26)}
    solid = lambda *p: p in floor or p in hut or p in roof
    for (x, y, z) in floor:
        s.block(x, y, z, 'snow', solid, L)
    snow = tex('snow').resize((1, 1), Image.BOX).getpixel((0, 0))
    for x in range(-60, 70):
        for z in range(-60, 70):
            if (x, -1, z) not in floor:
                s.tile(x, -1, z, snow, L)
    for p in hut:
        s.block(*p, 'spruce_planks' if p[1] < 2 else 'stripped_spruce_log', solid, L)
    for p in roof:
        s.block(*p, 'spruce_planks', solid, L, top='snow')
    # lamplight inside the doorway
    s.model((6 * 16, 0, 6 * 16 + 15), {(x, y, 0): 'warm' if (x + y) % 6 else 'warm2' for x in range(16) for y in range(32)})
    cells = posts | wires
    for p in posts:
        x, y, z = p
        sides = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in wires}
        s.model((x * 16, y * 16, z * 16), post(True, sides, (x, y - 1, z) in posts, (x, y + 1, z) in posts), L)
    for p in wires:
        x, y, z = p
        sides = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in cells}
        ps = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in posts}
        s.model((x * 16, y * 16, z * 16), wire(sides, 0, ps), L)
    return s


def sheet_dusk():
    s = dusk_scene()
    # The player stands 10 blocks out from the ring's south-east corner, eyes 1.62 blocks up, looking at the hut.
    eye = (14.5 * 16, 1.62 * 16, 21 * 16)
    im = s.render_eye(eye, (5.5 * 16, 1.2 * 16, 5.5 * 16), (960, 540),
                      sky=((0x1b, 0x22, 0x3c), (0xb0, 0x6a, 0x52)))
    out = Image.new('RGB', (980, 590), C['bg'])
    label(out, (10, 8), 'DUSK, standing 10 blocks south of the ring, a little east. 1920 x 1080 view at half size, FOV 70. '
                        'Ring 11 x 11, posts every 5 blocks, two high, live.')
    label(out, (10, 24), 'Sky light about 6. The lit insulators are emissive texels only; they cast no block light.',
          C['light'])
    out.paste(im, (10, 44))
    return out


def main():
    for name, fn in (('pieces', sheet_pieces), ('ice', sheet_ice), ('dusk', sheet_dusk), ('zap', sheet_zap)):
        path = HERE / f'mockup-{name}.png'
        fn().save(path)
        print(path)


if __name__ == '__main__':
    main()
