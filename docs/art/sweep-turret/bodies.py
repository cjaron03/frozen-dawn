"""The three Sweep Turret bodies, as boxes of whole model units with one texel per unit. Each part belongs to the mount
(still), the ring (turns) or the head (turns and tilts), as the block entity renderer would draw it."""
from dataclasses import dataclass

from texel import Pose, move, turn

P = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in dict(
    black='0b0f12', dark='171c21', steel='283039', steel2='2f373f', mid='414950', light='667077', pale='8c969c',
    lead='3a3d4a', lead2='545869', copper='976344', copper2='c18054', yellow='c9a227', olive='454b3a', olive2='565d49',
    lens='5ad1e0', lens2='a8f0f5').items()}
HEAT = [P['light'], (0x7a, 0x2a, 0x1e), (0xc0, 0x3a, 0x26), (0xff, 0x8a, 0x3a), (0xff, 0xb3, 0x5a), (0xff, 0xf3, 0xd6)]
LAMP = {'off': (0x1c, 0x24, 0x28), 'no_power': (0xf0, 0xa0, 0x30), 'watching': (0x2d, 0xd4, 0xd2),
        'firing': (0xff, 0xf3, 0xd6), 'overheated': (0xe0, 0x32, 0x2b)}


@dataclass
class Look:
    status: str = 'watching'
    yaw: float = 0       # degrees, positive to the turret's left
    pitch: float = 0     # positive looks up
    heat: float = 0      # 0 to 1
    open: float = 1      # the hatch body: 0 shut, 1 up
    beam: int = 0
    sensors: int = 0
    mount: int = 0


def shade(c, k): return tuple(max(0, min(255, round(v * k))) for v in c)


def metal(name, seams=()):
    """A plate: lit top and left edge, dark bottom and right edge, a little fixed grain, optional seam rows."""
    base = P[name]

    def tex(face, w, h):
        rows = []
        for y in range(h):
            row = []
            for x in range(w):
                k = 1 + (((x * 7 + y * 13 + x * y * 3 + len(name) * 5) % 7) - 3) * 0.018
                if min(w, h) > 2:
                    if y == 0 or x == 0: k *= 1.22
                    elif y == h - 1 or x == w - 1: k *= 0.78
                if y in seams and 0 < x < w - 1: k *= 0.62
                row.append(shade(base, k))
            rows.append(row)
        return rows
    return tex


def hazard(face, w, h):
    return [[P['yellow'] if (x + y) % 4 < 2 else P['black'] for x in range(w)] for y in range(h)]


def glow(rgb):
    lit = tuple(rgb) + (1,)
    return lambda face, w, h: [[lit] * w for _ in range(h)]


def lamp(status):
    c = LAMP[status]
    return metal_flat(c) if status == 'off' else glow(c)


def metal_flat(c): return lambda face, w, h: [[c] * w for _ in range(h)]


def hot(heat, lag=0.0):
    """Fins and muzzle in the Lash's heat colours."""
    i = round(max(0, min(1, heat - lag)) * (len(HEAT) - 1))
    return metal('light') if i == 0 else metal_flat(HEAT[i]) if i == 1 else glow(HEAT[i])


def lens(look):
    if look.status in ('off', 'no_power'): return metal_flat(shade(P['lens'], 0.45))
    return glow(HEAT[5] if look.status == 'firing' else P['lens2'] if look.heat > .6 else P['lens'])


def eye(look):
    """The aiming eye's glass, black round a red pupil that is lit whenever the turret can see."""
    on = look.status in ('watching', 'firing')

    def tex(face, w, h):
        rows = [[P['black']] * w for _ in range(h)]
        if face == 'south':
            red = (0xff, 0x3b, 0x2a, 1) if on else (0x4a, 0x18, 0x16)
            for y in range(max(0, (h - 1) // 2), h // 2 + 1):
                for x in range(max(0, (w - 1) // 2), w // 2 + 1):
                    rows[y][x] = red
        return rows
    return tex


class Parts:
    def __init__(self): self.mount, self.ring, self.head = [], [], []


def gun(p, look, z0, length, coils, half=2):
    """The plasma barrel along +z from z0, pivot at the origin: steel tube, copper coils, hot muzzle, lens."""
    h, z1 = half, z0 + length
    p.append(((-h, -h, z0), (h, h, z1 - 2), metal('mid')))
    p.append(((-h, -h, z1 - 2), (h, h, z1), hot(look.heat, .1) if look.heat > .25 else metal('steel')))
    for z in coils:
        p.append(((-h - 1, -h - 1, z), (h + 1, h + 1, z + 1), metal('copper2')))
    p.append(((-h + 1, -h + 1, z1), (h - 1, h - 1, z1 + 1), lens(look)))


def fins(p, look, x0, x1, y, zs, rise=2):
    """Three cooling fins that lift out and glow, as the Lash's do."""
    up = 1 if look.status == 'overheated' else 0
    for i, z in enumerate(zs):
        p.append(((x0, y, z), (x1, y + rise + up, z + 1), hot(look.heat, .08 * i)))


def sentry(look, wall):
    """A: the Lash's big brother in an open yoke. All the works show."""
    p, y = Parts(), 11
    if wall:
        p.mount += [((3, -1, 0), (13, 13, 1), metal('dark')), ((4, 0, 1), (12, 2, 13), metal('steel')),
                    ((6, -2, 1), (10, 0, 8), metal('dark')), ((6, -4, 1), (10, -2, 4), metal('dark'))]
    else:
        p.mount += [((2, 0, 2), (14, 1, 14), metal('dark')), ((3, 1, 3), (13, 2, 13), metal('steel'))]
    p.ring += [((4, 2, 4), (12, 3, 12), metal('copper')), ((2, 3, 6), (14, 5, 10), metal('lead')),
               ((2, 5, 6), (4, 13, 10), metal('lead2')), ((12, 5, 6), (14, 13, 10), metal('lead2')),
               ((1, 10, 7), (2, 12, 9), metal('copper2')), ((14, 10, 7), (15, 12, 9), metal('copper2'))]
    h = p.head
    h += [((-4, -3, -5), (4, 3, 4), metal('steel2', (3,))), ((-3, -2, -7), (3, 2, -5), metal('lead2')),
          ((-3, -3, 4), (3, 3, 5), metal('dark'))]
    gun(h, look, 5, 8, (6, 8, 10))
    fins(h, look, -3, 0, 3, (-4, -2, 0))
    h += [((1, 3, 0), (4, 6, 4), metal('dark')), ((1, 3, 4), (4, 6, 5), eye(look)),
          ((1, 3, -4), (3, 5, -2), lamp(look.status))]
    return p, (8, y, 8), 0


def casemate(look, wall):
    """B: a low armoured drum. Two open rails with the plasma burning between them."""
    p = Parts()
    flip = Pose(((1, 0, 0), (0, 0, -1), (0, 1, 0)), (0, 16, 0)) if wall else None
    skirt = [((1, 0, 3), (15, 2, 13), metal('dark')), ((3, 0, 1), (13, 2, 15), metal('dark')),
             ((2, 2, 2), (14, 3, 14), hazard)]
    p.mount += [(*b, flip) if flip else b for b in skirt]
    shell = [((2, 3, 2), (14, 8, 12), metal('olive', (2,))), ((3, 8, 3), (13, 10, 11), metal('olive2')),
             ((5, 10, 4), (11, 11, 9), metal('olive'))]
    if wall:
        p.ring += [((2, 2, 3), (14, 14, 7), metal('olive', (5,))), ((4, 4, 7), (12, 12, 9), metal('olive2')),
                   ((10, 12, 4), (12, 14, 6), lamp(look.status))]
        pivot = (8, 8, 6)
    else:
        p.ring += shell + [((10, 10, 9), (12, 12, 11), lamp(look.status))]
        pivot = (8, 7, 8)
    h = p.head
    h += [((-3, -3, 3), (3, 3, 6), metal('lead2'))]
    h += [((-2, 1, 6), (2, 3, 15), metal('mid')), ((-2, -3, 6), (2, -1, 15), metal('mid')),
          ((-3, -3, 9), (-2, 3, 11), metal('copper2')), ((2, -3, 9), (3, 3, 11), metal('copper2')),
          ((-1, -1, 6), (1, 1, 14), lens(look)),
          ((-2, 1, 13), (2, 3, 16), hot(look.heat, .1)), ((-2, -3, 13), (2, -1, 16), hot(look.heat, .1))]
    fins(h, look, -2, 2, 3, (7, 9, 11), 1)
    h += [((3, 0, 3), (6, 3, 6), metal('dark')), ((3, 0, 6), (6, 3, 7), eye(look))]
    return p, pivot, 0


def hatch(look, wall):
    """C: an armoured locker. Its lid parts and the gun rises when it is armed; it folds away when it is off."""
    p, t = Parts(), look.open
    slide, lift = min(1, t * 2), min(1, max(0, (t - .45) / .55))
    flip = Pose(((1, 0, 0), (0, 0, -1), (0, 1, 0)), (0, 16, 0)) if wall else None
    s = slide * 5
    box = [((2, 0, 2), (14, 1, 14), metal('black')),
           ((1, 0, 1), (15, 7, 2), metal('steel2', (3,))), ((1, 0, 14), (15, 7, 15), metal('steel2', (3,))),
           ((1, 0, 2), (2, 7, 14), metal('steel2', (3,))), ((14, 0, 2), (15, 7, 14), metal('steel2', (3,))),
           ((1, 0, 15), (4, 7, 16), metal('lead2')), ((12, 0, 15), (15, 7, 16), metal('lead2')),
           ((6, 4, 15), (10, 6, 16), lamp(look.status)),
           ((1 - s, 7, 1), (8 - s, 8, 15), metal('lead2')), ((8 + s, 7, 1), (15 + s, 8, 15), metal('lead2')),
           ((7 - s, 8, 1), (8 - s, 9, 15), hazard), ((8 + s, 8, 1), (9 + s, 9, 15), hazard)]
    p.mount += [(*b, flip) if flip else b for b in box]
    top = 3 + 10 * lift
    if t > .02:
        ram = ((6, 1, 6), (10, max(2, round(top - 2)), 10), metal('copper'))
        p.mount += [(*ram, flip) if flip else ram]
        h, back = p.head, 5 * (1 - lift)
        h += [((-3, -2, -5), (3, 3, 3), metal('steel2', (2,))), ((-2, -1, -6), (2, 2, -5), metal('lead2'))]
        gun(h, look, 3 - back, 7, [z - back for z in (4, 6) if z - back >= 3])
        fins(h, look, -2, 1, 3, (-4, -2, 0), 1)
        h += [((3, 0, -1), (5, 3, 3), metal('dark')), ((3, 0, 3), (5, 3, 4), eye(look)),
              ((-4, 0, -2), (-3, 2, 1), lamp(look.status))]
    # On a wall the gun is longer than the locker is deep, so it lies muzzle down inside and swings out.
    return p, (8, 8, top) if wall else (8, top, 8), -90 * (1 - lift) if wall else 0


BODIES = {'A': sentry, 'B': casemate, 'C': hatch}


def place(scene, body, look, at=(0, 0, 0), wall=False, light=None, facing=0):
    """Put a turret into the scene with its block corner at `at`. facing: degrees about the block's centre.
    Returns the muzzle's pose, for the laser and the beam."""
    parts, pivot, stow = BODIES[body](look, wall)
    world = move(*at).then(turn('y', facing, (8, 0, 8)))
    ring = world.then(turn('y', look.yaw, pivot))
    head = ring.then(move(*pivot)).then(turn('x', -look.pitch - stow))
    for pose, boxes in ((world, parts.mount), (ring, parts.ring), (head, parts.head)):
        for lo, hi, tex, *own in boxes:
            scene.box(lo, hi, tex, pose.then(own[0]) if own else pose, light=light)
    return head
