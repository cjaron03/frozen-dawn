"""A small z-buffered texel renderer for the Sweep Turret mockups: boxes with one texel per model unit, 16 units to a
block, nearest-neighbour sampling, vanilla face shading and lightmap. Unlike the fence's painter's-order renderer it can
turn and tilt parts, as the game's block entity renderers do."""
import math
import zipfile
from io import BytesIO
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
JAR = Path.home() / 'Library/Application Support/minecraft/versions/1.21.1/1.21.1.jar'
_jar = zipfile.ZipFile(JAR)
_tex = {}


def vanilla(path):
    """An image from the vanilla 1.21.1 jar, by its path under assets/minecraft/textures."""
    if path not in _tex:
        _tex[path] = Image.open(BytesIO(_jar.read(f'assets/minecraft/textures/{path}.png'))).convert('RGBA')
    return _tex[path]


def block_tex(name):
    im = vanilla('block/' + name)
    px = im.load()
    return [[px[x, y][:3] for x in range(16)] for y in range(16)]


def brightness(level):
    """Vanilla lightmap at the default gamma (0.5)."""
    f = level / 15
    b = f / (4 - 3 * f)
    bright = 1 - (1 - b) ** 4
    return 0.04 + 0.96 * (b + (bright - b) * 0.5)


# ---------------------------------------------------------------- vectors and turns

def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def add(a, b): return (a[0] + b[0], a[1] + b[1], a[2] + b[2])
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def scale(a, k): return (a[0] * k, a[1] * k, a[2] * k)
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def norm(a):
    n = math.sqrt(dot(a, a)) or 1
    return scale(a, 1 / n)


class Pose:
    """p -> M p + T."""

    def __init__(self, m=((1, 0, 0), (0, 1, 0), (0, 0, 1)), t=(0, 0, 0)):
        self.m, self.t = m, t

    def dir(self, v): return tuple(dot(r, v) for r in self.m)
    def at(self, p): return add(self.dir(p), self.t)

    def then(self, inner):
        """This pose applied after inner."""
        cols = [self.dir(tuple(inner.m[r][c] for r in range(3))) for c in range(3)]
        return Pose(tuple(tuple(cols[c][r] for c in range(3)) for r in range(3)), self.at(inner.t))


def move(x, y, z): return Pose(t=(x, y, z))


def turn(axis, degrees, pivot=(0, 0, 0)):
    """Right-handed turn about an axis through a pivot. For yaw, positive swings +z toward +x."""
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    m = {'x': ((1, 0, 0), (0, c, -s), (0, s, c)), 'y': ((c, 0, s), (0, 1, 0), (-s, 0, c)),
         'z': ((c, -s, 0), (s, c, 0), (0, 0, 1))}[axis]
    return Pose(m, sub(pivot, Pose(m).dir(pivot)))


# ---------------------------------------------------------------- the scene

FACES = {  # name: (normal, origin corner, u direction, v direction) for a unit box, v running down the texture
    'up': ((0, 1, 0), (0, 1, 0), (1, 0, 0), (0, 0, 1)), 'down': ((0, -1, 0), (0, 0, 1), (1, 0, 0), (0, 0, -1)),
    'south': ((0, 0, 1), (0, 1, 1), (1, 0, 0), (0, -1, 0)), 'north': ((0, 0, -1), (1, 1, 0), (-1, 0, 0), (0, -1, 0)),
    'east': ((1, 0, 0), (1, 1, 1), (0, 0, -1), (0, -1, 0)), 'west': ((-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, -1, 0))}


def face_shade(n):
    """Vanilla's fixed face shading, blended by the normal for turned parts."""
    y = 1.0 if n[1] > 0 else 0.5
    return n[0] ** 2 * 0.6 + n[1] ** 2 * y + n[2] ** 2 * 0.8


class Scene:
    def __init__(self, light=15, tint=(1, 1, 1)):
        self.quads, self.glows, self.overlays = [], [], []
        self.light, self.tint = light, tint

    def quad(self, o, u, v, tex, normal=None, light=None, glow=False, both=False):
        """A rectangle from corner o along edges u and v. tex: rows of rgb (None is a hole), or a function (a, b) of
        the texel indices with .size (w, h)."""
        k = 1.0
        n = normal or norm(cross(v, u))
        if not glow:
            k = face_shade(n) * brightness(self.light if light is None else light)
        self.quads.append((o, u, v, tex, n, k, None if glow else self.tint, both))

    def box(self, lo, hi, tex, pose=Pose(), glow=False, light=None, skip=()):
        """tex: (face name, w, h) -> rows of rgb."""
        size = sub(hi, lo)
        for name, (n, c, u, v) in FACES.items():
            if name in skip:
                continue
            o = add(lo, (c[0] * size[0], c[1] * size[1], c[2] * size[2]))
            uu = tuple(a * s for a, s in zip(u, size)); vv = tuple(a * s for a, s in zip(v, size))
            w, h = (max(1, round(sum(abs(a) for a in e))) for e in (uu, vv))
            self.quad(pose.at(o), pose.dir(uu), pose.dir(vv), tex(name, w, h), pose.dir(n), light, glow)

    def voxels(self, origin, voxels, colours, emissive, light=None, pose=Pose()):
        """The older mockups' {(x, y, z): colour name} models."""
        for (x, y, z), name in voxels.items():
            for n, c, u, v in FACES.values():
                if (x + n[0], y + n[1], z + n[2]) in voxels:
                    continue
                o = pose.at((x + c[0], y + c[1], z + c[2]))
                self.quad(add(origin, o), pose.dir(u), pose.dir(v), [[colours[name]]], pose.dir(n), light,
                          name in emissive)

    def ribbon(self, a, b, half, rgb, alpha, add_light=True):
        """A flat strip that turns to face the eye, as the Lash's beam is drawn: bright down the middle, fading to
        nothing at its edges, added to what is behind it. Without add_light it is a flat strip painted over."""
        self.glows.append((a, b, half, rgb, alpha, add_light))

    def overlay(self, o, u, v, tex, alpha, normal=(0, 1, 0)):
        """A see-through rectangle painted over the scene, for the range arc."""
        self.overlays.append((o, u, v, tex, normal, 1.0, None, True, alpha, False))

    def render(self, eye, target, size, fov=70, full=None, sky=((0x78, 0xa7, 0xff), (0xc0, 0xd8, 0xff)), centre=None):
        """The game's view: vertical field of view fov over a window `full` pixels high. size smaller than that crops
        it. centre moves the crop, in pixels from the middle of the view."""
        W, H = size
        F = (full or H) / 2 / math.tan(math.radians(fov / 2))
        cx, cy = centre or (0, 0)
        f = norm(sub(target, eye))
        r = norm(cross(f, (0, 1, 0)))
        up = cross(r, f)
        top, bottom = sky
        rows = [[tuple(int(a + (b - a) * y / max(1, H - 1)) for a, b in zip(top, bottom))] * W for y in range(H)]
        depth = [[1e18] * W for _ in range(H)]

        def draw(o, u, v, tex, n, k, tint, both, alpha=None, additive=False):
            rel = sub(o, eye)
            facing = dot(rel, n)
            if facing >= 0 and not both or facing == 0:
                return
            cs = [rel, add(rel, u), add(add(rel, u), v), add(rel, v)]
            zs = [dot(c, f) for c in cs]
            if max(zs) <= 0.05:
                return
            if min(zs) > 0.05:
                px = [(W / 2 - cx + F * dot(c, r) / z, H / 2 - cy - F * dot(c, up) / z) for c, z in zip(cs, zs)]
                x0, x1 = max(0, math.floor(min(p[0] for p in px))), min(W, math.ceil(max(p[0] for p in px)) + 1)
                y0, y1 = max(0, math.floor(min(p[1] for p in px))), min(H, math.ceil(max(p[1] for p in px)) + 1)
            else:
                px, x0, x1, y0, y1 = None, 0, W, 0, H
            if x0 >= x1 or y0 >= y1:
                return
            nf, nr, nu = dot(n, f), dot(n, r) / F, dot(n, up) / F
            uu, vv = dot(u, u), dot(v, v)
            uf, ur, uup, uo = dot(u, f) / uu, dot(u, r) / F / uu, dot(u, up) / F / uu, dot(rel, u) / uu
            vf, vr, vup, vo = dot(v, f) / vv, dot(v, r) / F / vv, dot(v, up) / F / vv, dot(rel, v) / vv
            call = callable(tex)
            tw, th = tex.size if call else (len(tex[0]), len(tex))
            cache = {}
            for y in range(y0, y1):
                sy = H / 2 - cy - y - .5
                a0, a1 = x0, x1
                if px:                                              # this row's span of the rectangle
                    hits = []
                    yy = y + .5
                    for (ax, ay), (bx, by) in zip(px, px[1:] + px[:1]):
                        if (ay <= yy) != (by <= yy):
                            hits.append(ax + (yy - ay) * (bx - ax) / (by - ay))
                    if not hits:
                        continue
                    a0, a1 = max(x0, math.floor(min(hits)) - 1), min(x1, math.ceil(max(hits)) + 1)
                row, zrow = rows[y], depth[y]
                nb, ub, vb = nf + sy * nu, uf + sy * uup, vf + sy * vup
                for x in range(a0, a1):
                    sx = x + .5 - W / 2 + cx
                    den = nb + sx * nr
                    if den == 0:
                        continue
                    t = facing / den
                    if t <= 0.05 or t >= zrow[x]:
                        continue
                    a = t * (ub + sx * ur) - uo
                    if a < 0 or a >= 1:
                        continue
                    b = t * (vb + sx * vr) - vo
                    if b < 0 or b >= 1:
                        continue
                    i, j = int(a * tw), int(b * th)
                    c = cache.get((i, j), 0)
                    if c == 0:
                        c = tex(i, j) if call else tex[j][i]
                        if c is not None:
                            glow = len(c) > 3
                            q = 1.0 if glow else k
                            tt = (1, 1, 1) if tint is None or glow else tint
                            c = tuple(max(0, min(255, int(s * q * m))) for s, m in zip(c, tt))
                        cache[(i, j)] = c
                    if c is None:
                        continue
                    if alpha is None:
                        row[x] = c
                        zrow[x] = t
                    else:
                        old = row[x]
                        row[x] = tuple(min(255, int(p * (1 if additive else 1 - alpha) + s * alpha)) for p, s in zip(old, c))

        for q in self.quads:
            draw(*q)
        for q in self.overlays:
            draw(*q)
        for a, b, half, rgb, alpha, additive in sorted(self.glows, key=lambda g: g[5]):
            side = norm(cross(sub(b, a), sub(scale(add(a, b), .5), eye)))
            w = scale(side, 2 * half)
            o = sub(a, scale(side, half))
            n = 16 if additive else 1
            fade = [1 - abs((i + .5) / n * 2 - 1) if additive else 1 for i in range(n)]
            draw(o, sub(b, a), w, [[tuple(c * k for c in rgb)] for k in fade], norm(cross(w, sub(b, a))), 1, None, True, alpha, additive)
        im = Image.new('RGB', size)
        im.putdata([p for row in rows for p in row])
        return im
