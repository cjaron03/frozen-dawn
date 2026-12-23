"""Pull-out mockups for the held tracker: it comes up shut, opens, boots, scans, shuts and drops away.

Run: make_mockups_pull_out.py <owner's screenshot>. Writes mockup-pull-out.png, mockup-pull-out-flip.gif and
mockup-pull-out-slide.gif beside itself. One texel is a sixteenth of a block, as the item models are drawn.
"""
import math
import sys
from multiprocessing import Pool

from PIL import Image

import make_mockups_in_hand as hand
import make_mockups_look as look
from make_mockups import C, label, mul
from make_mockups_look import ARM, HERE, SH, SKIN, SW

NAVY = {'shell': C['steel2'], 'edge': C['light'], 'deck': C['steel'], 'rubber': C['dark'], 'key': C['light'],
        'copper': C['copper'], 'rail': C['copper2'], 'cyan': C['cyan'], 'amber': C['amber'], 'dim': C['cyan3'], 'black': C['black']}
FPS = 25


def box(lo, hi, material, glow=False, bevel=False):
    """A clean box, one texel a quad; a bevel lights the outer texels of the faces, with no speckle."""
    out = []
    size = [b - a for a, b in zip(lo, hi)]
    for side in hand.SHADE:
        w, h = {'up': (0, 2), 'down': (0, 2), 'north': (0, 1), 'south': (0, 1)}.get(side, (2, 1))
        nu, nv = max(1, round(size[w] * 2)), max(1, round(size[h] * 2))
        for u in range(nu):
            for v in range(nv):
                c = NAVY[material]
                if bevel and side in ('up', 'down') and (u == 0 or v == 0):
                    c = NAVY['edge']
                elif bevel and side in ('up', 'down') and (u == nu - 1 or v == nv - 1):
                    c = NAVY['black']
                out.append((hand.face_corners(side, lo, hi, u / nu, v / nv, (u + 1) / nu, (v + 1) / nv), c, side, glow))
    return out


def picture(im, side, lo, hi, glow, clear=None):
    w, h = im.size
    return [(hand.face_corners(side, lo, hi, u / w, v / h, (u + 1) / w, (v + 1) / h), im.getpixel((u, v)), side, glow)
            for u in range(w) for v in range(h) if im.getpixel((u, v)) != clear]


def emblem(size=22):
    """The ORSA globe stamped into the case in copper."""
    im = look.globe(size, 0)
    tones = {C['glint']: C['copper2'], C['cyan']: C['copper2'], C['cyan2']: C['copper'], C['cyan3']: C['copper'], C['screen']: (1, 2, 3)}
    im.putdata([tones[im.getpixel((x, y))] for y in range(size) for x in range(size)])
    return im


EMBLEM = emblem()


def shift(quads, dx=0, dy=0, dz=0):
    return [([(x + dx, y + dy, z + dz) for x, y, z in pts], c, side, glow, None) for pts, c, side, glow in quads]


def turn(quads, degrees, y0, z0):
    """About a hinge across the case; keeps each face's true normal for the light."""
    a = math.radians(degrees)

    def r(y, z):
        return y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)

    out = []
    for pts, c, side, glow in quads:
        n = hand.NORMAL[side]
        ny, nz = r(n[1], n[2])
        out.append(([(x, y0 + r(y - y0, z - z0)[0], z0 + r(y - y0, z - z0)[1]) for x, y, z in pts], c, side, glow, (n[0], ny, nz)))
    return out


def lit(quads):
    """Light by the face's own direction, blended as the game blends it."""
    out = []
    for pts, c, side, glow, n in quads:
        n = n or hand.NORMAL[side]
        k = (n[0] ** 2 * .6 + n[1] ** 2 * (1 if n[1] > 0 else .5) + n[2] ** 2 * .8)
        out.append((pts, c if glow else mul(c, k), n))
    return out


def arm(at, tilt):
    a = math.radians(tilt)
    out = []
    for i in range(12):
        for pts, _, side, _ in hand.box_quads((-2, -i - 1, -2), (2, -i, 2), i):
            if side == 'down' and i < 11 or side == 'up' and i:
                continue
            moved = [(at[0] + x, at[1] + (y + 2) * math.cos(a) - z * math.sin(a), at[2] + (y + 2) * math.sin(a) + z * math.cos(a))
                     for x, y, z in pts]
            out.append((moved, SKIN if i < 5 else ARM, side, False))
    return shift(out)


def flip(opened, screen, led):
    """C: a hinged lid. Shut it is a slab with the ORSA emblem; the glass is on the lid's inner face."""
    base = box((4, 4, 8), (12, 6, 13), 'shell', bevel=True) + box((5, 4, 13), (11, 6, 15), 'shell', bevel=True)
    base += box((6.4, 4.2, 15), (9.6, 5.8, 21), 'rubber')
    base += box((5, 6, 9.6), (6.5, 6.35, 11), 'key') + box((7.25, 6, 9.6), (8.75, 6.35, 11), 'key')
    base += box((9.5, 6, 9.6), (11, 6.35, 11), led, True)
    base += box((3.6, 5.3, 7.2), (12.4, 6.9, 8.3), 'copper')
    lid = box((4, 4.6, -3), (12, 6.1, 7.6), 'shell', bevel=True) + picture(screen, 'up', (5, 6, -2.2), (11, 6.13, 6.8), True)
    lid += picture(EMBLEM, 'down', (5.25, 4.58, -.5), (10.75, 4.7, 5), False, (1, 2, 3))
    lid += box((4.6, 4.9, -3.5), (11.4, 5.8, -3), 'rubber') + box((3.7, 4.8, -2), (4, 5.9, 1), 'copper') + box((12, 4.8, -2), (12.3, 5.9, 1), 'copper')
    return shift(base) + turn(lid, 178 - 160 * opened, 6.2, 7.8) + arm((8, 5, 19.5), -62)


def slide(opened, screen, led):
    """D: the glass pulls up out of a sleeve on two copper rails, and the aerial runs out beside it."""
    out = 8.4 * (1 - opened)
    sleeve = box((3.2, 4, 8), (12.8, 7.4, 17), 'shell', bevel=True) + box((5, 4.2, 17), (11, 7, 18.5), 'copper')
    sleeve += box((6.3, 4.4, 18.5), (9.7, 6.8, 24), 'rubber')
    sleeve += picture(EMBLEM, 'up', (5.9, 7, 8.8), (10.1, 7.43, 13), False, (1, 2, 3))
    sleeve += box((4.8, 7.4, 14.2), (6.3, 7.75, 15.6), 'key') + box((7.25, 7.4, 14.2), (8.75, 7.75, 15.6), 'key')
    sleeve += box((9.7, 7.4, 14.2), (11.2, 7.75, 15.6), led, True)
    case = box((4.4, 5, -2.2), (11.6, 6.7, 8.4), 'shell', bevel=True) + picture(screen, 'up', (5, 6, -1.2), (11, 6.73, 7.8), True)
    case += box((4, 5.4, -1.6), (4.4, 6.3, 8.4), 'rail') + box((11.6, 5.4, -1.6), (12, 6.3, 8.4), 'rail')
    case += box((4.8, 4.8, -3), (11.2, 6.9, -2.2), 'rubber')
    aerial = box((12, 5.2, -3.5), (12.7, 5.9, 9), 'rubber') + box((11.9, 5.1, -4.6), (12.8, 6, -3.5), 'amber', True)
    return shift(sleeve) + shift(case, dz=out) + shift(aerial, dz=min(out, 7.9)) + arm((8, 5.6, 22), -62)


def ease(t):
    t = max(0, min(1, t))
    return 1 - (1 - t) ** 3


def snap(t):
    """Past the stop and back, as a sprung catch lands."""
    t = max(0, min(1, t))
    return 1 + 2.2 * (t - 1) ** 3 + 1.2 * (t - 1) ** 2


# seconds: up out of the pocket, open, 1.2 s boot, scan, shut, away
OPEN, BOOT, SCAN, SHUT, AWAY, END = .24, .44, 1.64, 3.5, 3.68, 3.95


def state(t):
    raised = ease(t / .28) if t < SHUT else 1 - ease((t - AWAY) / .25)
    opened = snap((t - OPEN) / .32) if t < SHUT else 1 - ease((t - SHUT) / .18)
    if t < BOOT or t >= SHUT:
        return raised, opened, Image.new('RGB', (SW, SH), C['screen']), 'cyan' if t >= SHUT else 'dim'
    if t < SCAN:
        return raised, opened, look.boot(int((t - BOOT) * 20)), 'cyan'
    return raised, opened, look.scan(age=int((t - SCAN) * 20) % 40), 'cyan'


def frame(body, t, size=(480, 520)):
    raised, opened, screen, led = state(t)
    im = look.SHOT.crop((100, 600, 100 + size[0], 600 + size[1]))
    low = 1 - raised
    quads = lit(body(opened, screen, led))
    posed = hand.pose([(pts, c, 'up', True) for pts, c, _ in quads], 62 - 38 * low, 12 - 30 * low, 8 + 22 * low, centre=(8, 6, 9))
    turned = hand.pose([([n], c, 'up', True) for _, c, n in quads], 62 - 38 * low, 12 - 30 * low, 8 + 22 * low, centre=(0, 0, 0))
    ready = [(p[0], p[1], 'up', True, n[0][0]) for p, n in zip(posed, turned)]
    look.draw(im, ready, (240 + 130 * low, 290 + 420 * low), 22)
    return im


BODIES = {'flip': flip, 'slide': slide}


def job(args):
    return frame(BODIES[args[0]], args[1])


def main():
    times = [i / FPS for i in range(int(END * FPS) + 8)]
    stills = [.12, .28, .34, .6, 1.04, 2.28]
    with Pool() as pool:
        for name in BODIES:
            frames = pool.map(job, [(name, t) for t in times])
            frames[0].save(HERE / f'mockup-pull-out-{name}.gif', save_all=True, append_images=frames[1:], duration=1000 // FPS, loop=0)
        shots = pool.map(job, [(name, t) for name in BODIES for t in stills])
    out = Image.new('RGB', (10 + 490 * len(stills), 1110), C['bg'])
    for r, title in enumerate(('C: flip. Shut it shows the ORSA emblem; the lid snaps open and the glass boots',
                               'D: slide. The glass pulls up out of its sleeve on copper rails and the aerial runs out')):
        label(out, (10, 6 + r * 555), title)
        for i, t in enumerate(stills):
            label(out, (10 + 490 * i, 20 + r * 555), f'{t:.2f} s')
            out.paste(shots[r * len(stills) + i], (10 + 490 * i, 34 + r * 555))
    out.save(HERE / 'mockup-pull-out.png')


if __name__ == '__main__':
    main()
