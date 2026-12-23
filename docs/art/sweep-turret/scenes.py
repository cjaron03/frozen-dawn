"""What stands round the turret in the mockups: vanilla zombies, the laser, the plasma beam and the range arc."""
import math

from bodies import place
from texel import Pose, add, move, norm, scale, sub, turn, vanilla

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


def zombie(s, x, z, facing=180, stride=0.0, hurt=False, fall=0.0, sear=None, light=None):
    """A vanilla zombie with its feet at (x, z), arms out. sear: the height of a glowing cut across the front."""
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
    if sear is not None:
        glow = lambda f, w, h: [[((0xff, 0xb3, 0x5a, 1), (0xff, 0x8a, 0x3a, 1), (0xc0, 0x3a, 0x26, 1))[(i * 5 + j) % 3]
                                 for i in range(w)] for j in range(h)]
        s.box((-4.1, sear, 1.9), (4.1, sear + 1, 2.2), glow, body)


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


def beam(s, a, b, vacuum=False, traces=(), painted=True):
    """The Lash's beam with the game's own widths, colours and blending. The Lash only adds light, which cannot show on
    sunlit snow, so painted lays an orange sheath under it first."""
    if painted:
        s.ribbon(a, b, .5 if vacuum else 1.15, (0xff, 0x5a, 0x24), .85, False)
    if not vacuum:
        for i, (p, q) in enumerate(traces[:3]):
            s.ribbon(p, q, .35, (255, 51, 36), .35 * (1 - i / 3))
        s.ribbon(a, b, 2.72, (199, 56, 143), .42)
        s.ribbon(a, b, 1.28, (255, 115, 41), .85)
    s.ribbon(a, b, .45, (255, 247, 230), 1)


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
