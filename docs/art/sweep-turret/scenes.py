"""What stands round the turret in the mockups: vanilla zombies, the laser, the plasma bolts and the range arc."""
import importlib.util
import math
import sys
from pathlib import Path

from bodies import place
from texel import Pose, Scene, add, block_tex, move, norm, scale, sub, turn, vanilla

NIGHT = ((0x0c, 0x12, 0x22), (0x2a, 0x36, 0x50))
TINT = (0.86, 0.92, 1.14)
REACH = 16 * 16
PIVOT = (8, 13, 8)                                                          # the raised gun of body C, on a floor


def skin(u, v, w, h, d, tint=None):
    """The vanilla box unwrap of an entity texture, for a box whose front faces +z."""
    im = vanilla('entity/zombie/zombie').load()
    at = {'up': (u + d, v), 'down': (u + d + w, v), 'west': (u, v + d), 'south': (u + d, v + d), 'east': (u + d + w, v + d),
          'north': (u + 2 * d + w, v + d)}

    def tex(face, fw, fh):
        x0, y0 = at[face]
        rows = [[im[x0 + x, y0 + y][:3] for x in range(fw)] for y in range(fh)]
        if tint:
            rows = [[tuple(int(a * (1 - k) + b * k) for a, b, k in zip(c, tint, (tint[3],) * 3)) for c in row] for row in rows]
        return rows
    return tex


def zombie(s, x, z, facing=180, stride=0.0, hurt=False, fall=0.0, burns=(), light=None):
    """A vanilla zombie with its feet at (x, z), arms out. burns: glowing holes in the front, as (x, y)."""
    red = (0xff, 0x20, 0x20, .45) if hurt or fall else None
    body = move(x, 0, z).then(turn('y', facing)).then(turn('z', 90 * fall))
    swing = 28 * math.sin(stride)
    parts = [((-4, 24, -4), (4, 32, 4), (0, 0, 8, 8, 8), Pose()), ((-4, 12, -2), (4, 24, 2), (16, 16, 8, 12, 4), Pose()),
             ((-4, 0, -2), (0, 12, 2), (0, 16, 4, 12, 4), turn('x', swing, (0, 12, 0))),
             ((0, 0, -2), (4, 12, 2), (0, 16, 4, 12, 4), turn('x', -swing, (0, 12, 0))),
             ((-8, 12, -2), (-4, 24, 2), (40, 16, 4, 12, 4), turn('x', -86, (0, 22, 0))),
             ((4, 12, -2), (8, 24, 2), (40, 16, 4, 12, 4), turn('x', -86, (0, 22, 0)))]
    for lo, hi, uv, pose in parts:
        s.box(lo, hi, skin(*uv, tint=red), body.then(pose), light=light)
    for x, y in burns:
        rim = lambda f, w, h: [[(0x3a, 0x12, 0x0e)] * w for _ in range(h)]
        hot = lambda f, w, h: [[(0xff, 0x8a, 0x3a, 1)] * w for _ in range(h)]
        s.box((x - 1, y - 1, 1.9), (x + 2, y + 2, 2.1), rim, body)
        s.box((x, y, 1.9), (x + 1, y + 1, 2.3), hot, body)


def aim_at(point, pivot=PIVOT):
    """The yaw and pitch that put the gun on a point."""
    dx, dy, dz = sub(point, pivot)
    return math.degrees(math.atan2(dx, dz)), math.degrees(math.atan2(dy, math.hypot(dx, dz)))


def ray(head, reach=REACH, muzzle=11, ground=0):
    """From the lens to the reach, or to the ground."""
    a, d = head.at((0, 0, muzzle)), head.dir((0, 0, 1))
    if d[1] < 0:
        reach = min(reach, (ground - a[1]) / d[1])
    return a, add(a, scale(d, reach))


def laser(s, a, b):
    """The aiming line: solid red with a one-texel dot where it rests. Painted over, not added, so it shows on snow."""
    s.ribbon(a, b, .55, (0xff, 0x2a, 0x22), .8, False)
    s.box(sub(b, (.8, .8, .8)), add(b, (.8, .8, .8)), lambda f, w, h: [[(0xff, 0x8a, 0x78, 1)] * w for _ in range(h)])


BOLTS = {'red': ((0xff, 0x24, 0x1c), (0xff, 0x40, 0x30)), 'orange': ((0xff, 0x7a, 0x1e), (0xff, 0x80, 0x2c)),
         'cyan': ((0x1e, 0xb4, 0xd8), (0x3c, 0xc8, 0xf0))}


def bolt(s, tail, d, colour='red', vacuum=False, length=20):
    """One blaster bolt: a solid bar three texels thick, white-hot down the middle, so it shows on sunlit snow too. In air
    it carries a halo."""
    rim, halo = BOLTS[colour]
    yaw, pitch = aim_at(d, (0, 0, 0))
    at = move(*tail).then(turn('y', yaw)).then(turn('x', -pitch))
    mid, k = (0xff, 0xf6, 0xe8, 1), .7

    def tex(face, w, h):
        return [[mid if min(i, w - 1 - i) >= 1 and min(j, h - 1 - j) >= 1 else rim + (1,) for i in range(w)] for j in range(h)]
    # Drawn at 0.7 scale: three texels across, 2.1 units thick.
    small = Pose(tuple(tuple(k * v for v in row) for row in at.m), at.t)
    s.box((-1.5, -1.5, 0), (1.5, 1.5, length / k), tex, small)
    if not vacuum:
        for out in (1, 2.5, 4):                                             # nested, so the halo fades past the ends as well
            s.ribbon(add(tail, scale(d, -out)), add(tail, scale(d, length + out)), 1 + out * .8, halo, .3)


def flash(s, head, colour='red', muzzle=11):
    """The square of light at the muzzle on the tick a bolt leaves."""
    rim, halo = BOLTS[colour]
    lit = lambda c: lambda f, w, h: [[c + (1,)] * w for _ in range(h)]
    s.box((-3, -1, muzzle), (3, 1, muzzle + 2), lit(rim), head)
    s.box((-1, -3, muzzle + .2), (1, 3, muzzle + 1.8), lit(rim), head)
    s.box((-1.5, -1.5, muzzle - .2), (1.5, 1.5, muzzle + 4), lit((0xff, 0xf6, 0xe8)), head)


def embers(s, at, seed, n=9, spread=5):
    for i in range(n):
        k = (i * 71 + seed * 37) % 101
        p = add(at, ((k % 11 - 5) * spread / 5, (k // 11 % 9 - 2) * spread / 5, (k * 7 % 11 - 5) * spread / 5))
        c = ((0xff, 0xf3, 0xd6, 1), (0xff, 0xb3, 0x5a, 1), (0xff, 0x6a, 0x3a, 1))[k % 3]
        s.box(p, add(p, (.8, .8, .8)), lambda f, w, h, c=c: [[c] * w for _ in range(h)])


# ---------------------------------------------------------------- the range arc

LINE, EDGE = (0x12, 0x8f, 0xa6), (0x0a, 0x4a, 0x5a)


class Arc:
    """The ground the turret covers, stepped to whole texels: a rim, the two edges, a tick at every 15 degrees and at
    every 4 blocks, and a light fill. One texture over the whole square; keep picks the ground it lies on."""

    def __init__(self, part, blocks=16, half=45, yaw=0, turret=(8, 8), keep=lambda x, z: True):
        self.part, self.r, self.half, self.yaw, self.c, self.keep = part, blocks * 16, half, yaw, turret, keep
        self.size = (2 * self.r + 32, 2 * self.r + 32)
        self.at = (turret[0] - self.r - 16, turret[1] - self.r - 16)

    def __call__(self, i, j):
        x, z = self.at[0] + i + .5, self.at[1] + j + .5
        if not self.keep(x, z):
            return None
        dx, dz = x - self.c[0], z - self.c[1]
        d = math.hypot(dx, dz)
        if d > self.r + 1 or d < 11:
            return None
        a = (math.degrees(math.atan2(dx, dz)) - self.yaw + 180) % 360 - 180
        off = math.radians(abs(a) - self.half) * d                          # texels past the edge
        if off > 1 and self.half < 180:
            return None
        rim, side = self.r - d, -off if self.half < 180 else 99
        near = min(rim, side)
        line = near < 2
        if not line and rim < 8 and abs(math.radians((a + 7.5) % 15 - 7.5) * d) < 1:
            line = True                                                     # a tick for every 15-degree step
        ring = not line and abs((d + 32) % 64 - 32) < 1 and int(math.radians(a + 180) * d / 6) % 2 == 0
        if self.part == 'line':
            return LINE if line or ring else EDGE if near < 3 else None
        return None if line or ring else LINE


def arc(s, y=0.3, strength=1.0, **k):
    for part, alpha in (('fill', .2), ('line', .95)):
        a = Arc(part, **k)
        s.overlay((a.at[0], y, a.at[1]), (a.size[0], 0, 0), (0, 0, a.size[1]), a, alpha * strength)


# ---------------------------------------------------------------- the base corner

def older(folder, file):
    """An earlier feature's mockup script, for the models it draws."""
    path = Path(__file__).resolve().parents[1] / folder
    kept = sys.modules.pop('make_mockups', None)
    sys.path.insert(0, str(path))
    try:
        spec = importlib.util.spec_from_file_location(f'older_{file}', path / f'{file}.py')
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        return mod
    finally:
        sys.path.remove(str(path))
        sys.modules.pop('make_mockups', None)
        if kept:
            sys.modules['make_mockups'] = kept


DUSK = ((0x1b, 0x22, 0x3c), (0xb0, 0x6a, 0x52))
TURRET = (7, 4, 7)                                                          # on the roof's corner, over the fence
LAMP_AT, LAMP_AIM = (6.5 * 16, 40, 9 * 16), (7 * 16, 0, 12.5 * 16)


def corner_light(x, y, z, sky=6):
    """Dusk, and the floodlight's pool in front of the hut."""
    v = sub((x, y, z), LAMP_AT)
    d = math.sqrt(sum(c * c for c in v)) or 1
    f = norm(sub(LAMP_AIM, LAMP_AT))
    facing = sum(a * b for a, b in zip(v, f)) / d
    return max(sky, 15 - d / 14) if facing > .6 and v[2] > 0 else sky


def base_corner(walkers, look, facing=45, bolts=(), seed=1):
    """An 11 x 11 fence with a gate, round a hut with a Wall Tracker and a floodlight on its front and the turret on its
    roof. Everything here but the turret is drawn by the mockups its own feature was approved from."""
    gate, tracker = older('arc-fence', 'make_mockups_gate'), older('proximity-tracker', 'make_mockups')
    fence = gate.fence
    s = Scene(6, (0.86, 0.9, 1.12))
    snow, plank, log = block_tex('snow'), block_tex('spruce_planks'), block_tex('stripped_spruce_log')
    for x in range(-22, 34):
        for z in range(-22, 30):
            s.quad((x * 16, 0, z * 16), (16, 0, 0), (0, 0, 16), snow, (0, 1, 0), corner_light(x * 16 + 8, 0, z * 16 + 8))
    door = {(6, 0, 7), (6, 1, 7)}
    for x in range(3, 8):
        for z in range(3, 8):
            for y in range(4):
                if (x, y, z) in door or y < 3 and 3 < x < 7 and 3 < z < 7:
                    continue
                t = snow if y == 3 else plank if y < 2 else log
                s.box((x * 16, y * 16, z * 16), (x * 16 + 16, y * 16 + 16, z * 16 + 16),
                      lambda f, w, h, t=t, y=y: t if f == 'up' or y < 3 else plank)
    warm = [[tracker.C['warm'] if (i + j) % 6 else tracker.C['warm2'] for i in range(16)] for j in range(32)]
    s.quad((96, 32, 113), (16, 0, 0), (0, -32, 0), warm, (0, 0, 1), glow=True)
    s.voxels((4 * 16, 16, 128), tracker.wall_tracker('on'), tracker.C, tracker.EMISSIVE)
    s.voxels((6 * 16, 32, 128), tracker.floodlight(True, True, False), tracker.C, tracker.EMISSIVE)

    ring = [(x, z) for x in range(11) for z in range(11) if x in (0, 10) or z in (0, 10)]
    posts = {(x, y, z) for x, z in ring if x % 5 == 0 and z % 5 == 0 for y in (0, 1)}
    shut = {(7, 0, 10), (7, 1, 10)}
    wires = {(x, y, z) for x, z in ring for y in (0, 1)} - posts - shut
    cells = posts | wires | shut
    near = lambda p, among: {k for k, d in fence.DIRS.items() if (p[0] + d[0], p[1], p[2] + d[1]) in among}
    for p in posts | wires:
        x, y, z = p
        model = fence.post(True, near(p, cells - posts), (x, y - 1, z) in posts, (x, y + 1, z) in posts) if p in posts \
            else fence.wire(near(p, cells), 0, near(p, posts))
        s.voxels((x * 16, y * 16, z * 16), model, fence.C, fence.EMISSIVE, corner_light(x * 16 + 8, y * 16 + 8, z * 16 + 8))
    s.voxels((7 * 16, 0, 160), gate.gate(), fence.C, fence.EMISSIVE, corner_light(120, 16, 168))

    head = place(s, 'C', look, tuple(c * 16 for c in TURRET), facing=facing)
    for x, z, opts in walkers:
        zombie(s, x, z, light=corner_light(x, 16, z), **opts)
    for tail, d in bolts:
        bolt(s, tail, d)
    if bolts:
        flash(s, head)
        embers(s, tuple(p + 24 * q for p, q in zip(*bolts[-1])), seed)
    return s
