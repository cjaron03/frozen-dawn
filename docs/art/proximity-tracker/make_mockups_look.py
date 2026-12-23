"""Owner's visual pass, 2026-12-22: the held tracker should look better and more hand held, start with a quick ORSA
boot, and say NO POWER when it is on with no charge.

Draft for owner approval; nothing here is in the game yet. One model unit is one texel; the glass keeps its 6 x 9 texels
at 8 screen pixels each and its size in the hand. Pass the owner's screenshot to draw over the real night scene.
Run: python3 docs/art/proximity-tracker/make_mockups_look.py <screenshot.png>
"""
import hashlib
import math
import sys

from PIL import Image

import make_mockups_in_hand as hand
from make_mockups import C, label, mul, scaled
from make_mockups_in_hand import HERE, ROOT, SH, SW, face_corners

SHOT = Image.open(sys.argv[1]).convert('RGB')
SHEET = Image.open(ROOT / 'src/main/resources/assets/frozendawn/textures/gui/orsa_logo_boot_sheet.png').convert('RGBA')
FILL = (9, 30, 38)
FILL2 = (12, 41, 50)
RING = (28, 88, 100)

LETTERS = {
    'A': '010 101 111 101 101', 'C': '111 100 100 100 111', 'E': '111 100 110 100 111', 'M': '10001 11011 10101 10001 10001',
    'N': '1001 1101 1011 1001 1001', 'O': '111 101 101 101 111', 'P': '111 101 111 100 100', 'R': '110 101 110 101 101',
    'S': '111 100 111 001 111', 'W': '10001 10001 10101 11011 10001', '0': '111 101 101 101 111', '7': '111 001 010 010 010',
    '1': '010 110 010 010 111', '3': '111 001 111 001 111', '-': '000 000 111 000 000',
}


def width(text, k):
    return sum(len(LETTERS[c].split()[0]) + 1 for c in text) * k - k


def word(im, x, y, text, colour, k=1):
    for ch in text:
        rows = LETTERS[ch].split()
        for j in range(5 * k):
            for i in range(len(rows[0]) * k):
                if rows[j // k][i // k] == '1' and 0 <= x + i < SW and 0 <= y + j < SH:
                    im.putpixel((x + i, y + j), colour)
        x += (len(rows[0]) + 1) * k


def middle(im, y, text, colour, k):
    word(im, (SW - width(text, k)) // 2, y, text, colour, k)


# ---------------------------------------------------------------- the glass

def scan(age=9, blips=((-30, 7, 0), (10, 13, 1), (-40, 27, 0)), grow=1.0):
    """The fan filled, its rings bright enough to read at night, a two pixel wave, dots with a glow, the distance large
    at the top left, the cell's charge at the top right and the mode at the foot."""
    im = Image.new('RGB', (SW, SH), C['screen'])
    ax, ay, radius, tall = SW // 2, SH - 4, 25, 2.2
    front = radius * age / 16
    for y in range(SH):
        for x in range(SW):
            dx, dy = x - ax, (ay - y) / tall
            r, t = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))
            if dy < 0 or abs(t) > 60 or r > radius * grow:
                continue
            c = FILL2 if front - 7 < r <= front else FILL
            if abs(t) > 60 - 60 / max(r, 1.5):
                c = C['cyan2']
            if any(abs(r - radius * i / 4) < .33 for i in (1, 2, 3, 4)):
                c = C['cyan2'] if abs(r - radius) < .5 else RING
            if front - 1.1 < r <= front:
                c = C['cyan']
            im.putpixel((x, y), c)
    for x in (-1, 0, 1):
        for y in (-1, 0, 1):
            im.putpixel((ax + x, ay + y), C['cyan'])
    near = None
    for bearing, dist, height in blips:
        since = age - dist / 2
        if since < 0 or grow < 1:
            continue
        near = min(dist, near or 99)
        a, r = math.radians(bearing), dist * radius / 32
        x, y = round(ax + r * math.sin(a)), round(ay - tall * r * math.cos(a))
        for i in range(-2, 3):
            for j in range(-2, 3):
                if abs(i) + abs(j) < 4:
                    im.putpixel((x + i, y + j), C['cyan2'])
        for i in range(-1, 2):
            for j in range(-1, 2):
                im.putpixel((x + i, y + j), C['glint'] if since < 4 else C['cyan'])
        if height:
            for i, j in ((1, 0), (0, 1), (1, 1), (2, 1)):
                im.putpixel((x + 4 + i, y - 1 + j * height), C['amber'])
    if grow == 1:
        text = '--' if near is None else f'{near:02d}'
        word(im, 2, 2, text, C['cyan'] if near else C['cyan2'], 2)
        if near:
            word(im, 17, 7, 'M', C['cyan2'])
        battery(im, SW - 14, 3, 3, C['cyan'])
        word(im, 1, SH - 7, 'SCAN', C['cyan2'])
    return im


def battery(im, x, y, cells, colour, k=1):
    for i in range(12 * k):
        for j in range(6 * k):
            edge = i < k or j < k or 10 * k <= i < 11 * k or j >= 5 * k
            nub = i >= 11 * k and not 2 * k <= j < 4 * k
            bar = 2 * k <= i < (2 + 2 * cells) * k + k * (cells > 0) and i // k % 3 != 1 and 2 * k <= j < 4 * k
            if i >= 11 * k and not nub or i < 11 * k and (edge or bar):
                im.putpixel((x + i, y + j), colour)


def globe(size, phase):
    """The shipped boot spinner, drawn small in the tracker's four cyans."""
    f = int(phase % 1 * 64)
    src = SHEET.crop((f % 32 * 208, f // 32 * 208, f % 32 * 208 + 208, f // 32 * 208 + 208))
    flat = Image.new('RGBA', src.size, (0, 0, 0, 255))
    flat.alpha_composite(src)
    small = flat.convert('L').resize((size, size), Image.BOX)
    out = Image.new('RGB', (size, size), C['screen'])
    for y in range(size):
        for x in range(size):
            v = small.getpixel((x, y))
            c = C['glint'] if v > 175 else C['cyan'] if v > 105 else C['cyan2'] if v > 55 else C['cyan3'] if v > 24 else None
            if c:
                out.putpixel((x, y), c)
    return out


def boot(tick):
    """24 ticks: a point of light, the ORSA globe turning, the name and a bar, then the fan opens."""
    if tick >= 20:
        return scan(age=99, blips=(), grow=(tick - 19) / 5) if tick < 24 else scan(age=0, blips=())
    im = Image.new('RGB', (SW, SH), C['screen'])
    if tick < 3:
        w = (1, 8, 20)[tick]
        for x in range(-w, w + 1):
            im.putpixel((SW // 2 + x, 26), C['glint'])
            if tick:
                im.putpixel((SW // 2 + x, 27), C['cyan'])
        return im
    size = min(44, 16 + (tick - 3) * 8)
    im.paste(globe(size, tick / 22), ((SW - size) // 2, 26 - size // 2))
    if tick >= 7:
        middle(im, 50, 'ORSA'[:min(4, (tick - 5) // 2)].ljust(4, '-') if tick < 13 else 'ORSA', C['glint'], 2)
        done = min(1, (tick - 7) / 11)
        for x in range(36):
            for y in range(2):
                im.putpixel((6 + x, 64 + y), C['cyan'] if x < 36 * done else C['cyan3'])
    return im


def no_power(blink=True):
    im = Image.new('RGB', (SW, SH), (14, 11, 8))
    if blink:
        battery(im, 12, 12, 0, C['amber'], 2)
        for x in range(4):
            for y in range(4):
                im.putpixel((15 + x, 16 + y), C['amber2'])
    middle(im, 34, 'NO', C['amber'], 2)
    middle(im, 48, 'POWER', C['amber'], 2)
    return im


# ---------------------------------------------------------------- bodies: boxes of texels

def noise(*k):
    return hashlib.sha256(repr(k).encode()).digest()[0]


MATERIALS = {'shell': ('light', 'light', 'mid'), 'panel': ('mid', 'mid', 'steel2'), 'rubber': ('dark', 'steel', 'black'),
             'dark': ('black', 'black', 'dark'), 'copper': ('copper', 'copper', 'copper2'), 'cyan': ('cyan',) * 3,
             'amber': ('amber',) * 3, 'hazard': ('amber2', 'amber2', 'amber2'), 'pale': ('pale', 'pale', 'light'),
             'lead': ('lead', 'lead2', 'lead')}


def box(name, lo, hi, material, glow=False, edge=False):
    """One texel quads; edge lights the outer texels of the top, as a worn bevel."""
    out = []
    size = [b - a for a, b in zip(lo, hi)]
    for side in hand.SHADE:
        w, h = {'up': (0, 2), 'down': (0, 2), 'north': (0, 1), 'south': (0, 1)}.get(side, (2, 1))
        nu, nv = max(1, round(size[w])), max(1, round(size[h]))
        for u in range(nu):
            for v in range(nv):
                m = MATERIALS[material]
                n = noise(name, side, u, v)
                c = C[m[0] if n < 150 else m[1] if n < 215 else m[2]]
                if material == 'hazard' and (u + v) % 2:
                    c = C['black']
                if material == 'ribs' and v % 2:
                    c = C['black']
                if edge and side == 'up' and (u in (0, nu - 1) or v in (0, nv - 1)):
                    c = C['pale'] if n < 90 else C['light']
                out.append((face_corners(side, lo, hi, u / nu, v / nv, (u + 1) / nu, (v + 1) / nv), c, side, glow))
    return out


def glass(im, x, y, z):
    """The live glass, 6 x 9 texels."""
    lo, hi = (x, y - .01, z), (x + 6, y, z + 9)
    return [(face_corners('up', lo, hi, u / SW, v / SH, (u + 1) / SW, (v + 1) / SH), im.getpixel((u, v)), 'up', True)
            for u in range(SW) for v in range(SH)]


def frame(z0, y, x0=4, x1=12):
    """A raised rim round the glass, one texel wide: the glass sits half a texel down inside it."""
    return (box('rimw', (x0, y, z0), (x0 + 1, y + .6, z0 + 11), 'panel', edge=True)
            + box('rime', (x1 - 1, y, z0), (x1, y + .6, z0 + 11), 'panel', edge=True)
            + box('rimn', (x0 + 1, y, z0), (x1 - 1, y + .6, z0 + 1), 'panel', edge=True)
            + box('rims', (x0 + 1, y, z0 + 10), (x1 - 1, y + .6, z0 + 11), 'panel', edge=True))


ARM, SKIN = (77, 101, 98), (105, 134, 128)


def field_unit(im, led='cyan'):
    """A: the same pistol grip underneath; a slimmer case with a rim, rubber corners, a short aerial and keys."""
    q = box('case', (4, 5, 2), (12, 8, 13), 'panel') + frame(2, 8) + glass(im, 5, 8.1, 3)
    q += box('foot', (5, 5, 13), (11, 8, 16), 'panel', edge=True)
    q += box('nose', (5, 5.5, 0), (11, 8, 2), 'rubber') + box('band', (6, 8, .5), (10, 8.4, 1.5), 'copper')
    q += box('aerial', (11, 6, -3), (12, 7, 2), 'rubber') + box('tip', (11, 6, -4), (12, 7, -3), 'amber', True)
    for x in (3.5, 11.5):
        for z in (1.6, 11.4):
            q += box('corner', (x, 4.6, z), (x + 1, 8.8, z + 2), 'rubber')
    q += box('key1', (6, 8, 14), (7, 8.5, 15), 'pale') + box('key2', (7.5, 8, 14), (8.5, 8.5, 15), 'pale')
    q += box('led', (9.4, 8, 14), (10.4, 8.4, 15), led, True)
    q += box('grip', (7, 0, 9), (9, 5, 12), 'rubber')
    return q + arm((8, 2, 10.5), -58)


def handset(im, led='cyan'):
    """B: a handle in line with the glass, held in the fist below it, like a torch or a field meter."""
    q = box('case', (4, 5, 0), (12, 8, 11), 'panel') + frame(0, 8) + glass(im, 5, 8.1, 1)
    q += box('neck', (5, 5, 11), (11, 8, 13), 'panel', edge=True) + box('collar', (5.5, 4.8, 13), (10.5, 8.2, 14), 'copper')
    q += box('handle', (6.5, 5.2, 14), (9.5, 7.8, 21), 'rubber')
    q += box('nose', (5, 5.5, -2), (11, 8, 0), 'rubber') + box('band', (6, 8, -1.5), (10, 8.4, -.5), 'copper')
    q += box('aerial', (11, 6, -5), (12, 7, 0), 'rubber') + box('tip', (11, 6, -6), (12, 7, -5), 'amber', True)
    for x in (3.5, 11.5):
        for z in (-.4, 9.4):
            q += box('corner', (x, 4.6, z), (x + 1, 8.8, z + 2), 'rubber')
    q += box('key1', (6, 8, 11.6), (7, 8.5, 12.6), 'pale') + box('key2', (7.5, 8, 11.6), (8.5, 8.5, 12.6), 'pale')
    q += box('led', (9.4, 8, 11.6), (10.4, 8.4, 12.6), led, True)
    return q + arm((8, 6.6, 17.5), -62)


def arm(at, tilt):
    """The holder's arm as the game draws it: a 4 x 4 box, its fist round the grip."""
    out = []
    a = math.radians(tilt)
    for pts, _, side, glow in [f for i in range(12) for f in hand.box_quads((-2, -i - 1, -2), (2, -i, 2), i)]:
        i = _
        c = SKIN if i < 5 else ARM
        moved = [(at[0] + x, at[1] + (y + 2) * math.cos(a) - z * math.sin(a), at[2] + (y + 2) * math.sin(a) + z * math.cos(a))
                 for x, y, z in pts]
        if side == 'down' and i < 11 or side == 'up' and i:
            continue
        out.append((moved, mul(c, .9 if noise('arm', side, i) < 90 else 1), side, glow))
    return out


def draw(im, quads, origin, scale, eye=70):
    """As hand.draw, with a depth for every pixel, so the glass, rim and fist hide each other as they do in game."""
    px = im.load()
    depth = {}

    def proj(p):
        f = eye / (eye - p[2])
        return origin[0] + p[0] * scale * f, origin[1] - p[1] * scale * f, f

    for pts, colour, side, glow, normal in quads:
        centre = [sum(p[i] for p in pts) / 4 for i in range(3)]
        if sum(a * b for a, b in zip(normal, (-centre[0], -centre[1], eye - centre[2]))) <= 0:
            continue
        rgb = tuple(colour if glow else mul(colour, hand.SHADE[side]))
        a, b, c, d = (proj(p) for p in pts)
        for p, q, r in ((a, b, c), (a, c, d)):
            area = (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])
            if abs(area) < 1e-9:
                continue
            for y in range(max(0, math.ceil(min(p[1], q[1], r[1]) - .5)), min(im.height - 1, math.floor(max(p[1], q[1], r[1]) - .5)) + 1):
                for x in range(max(0, math.ceil(min(p[0], q[0], r[0]) - .5)), min(im.width - 1, math.floor(max(p[0], q[0], r[0]) - .5)) + 1):
                    sx, sy = x + .5, y + .5
                    v = ((sx - p[0]) * (r[1] - p[1]) - (sy - p[1]) * (r[0] - p[0])) / area
                    w = ((q[0] - p[0]) * (sy - p[1]) - (q[1] - p[1]) * (sx - p[0])) / area
                    if v < -1e-6 or w < -1e-6 or v + w > 1 + 1e-6:
                        continue
                    near = p[2] + v * (q[2] - p[2]) + w * (r[2] - p[2])
                    if near > depth.get((x, y), 0):
                        depth[x, y] = near
                        px[x, y] = rgb


def in_hand(quads, size=(700, 634), centre=(430, 330), scale=36, z=8):
    """The pose the game uses, over the owner's own screenshot (its fence and floor, clear of the old tracker)."""
    im = SHOT.crop((100, 600, 100 + size[0], 600 + size[1]))
    draw(im, hand.pose(quads, pitch=62, yaw=12, roll=8, centre=(8, 6, z)), centre, scale * .8)
    return im


def sheet():
    out = Image.new('RGB', (2150, 1430), C['bg'])
    label(out, (10, 8), 'THE HELD TRACKER, your screenshot and two new bodies (drawn a little smaller here to fit the aerial; the size in your hand would not change)')
    now = SHOT.crop((1600, 650, 2300, 1284))
    for i, (name, im) in enumerate((('TODAY (your screenshot)', now),
                                    ('A: field unit. Same grip underneath; rim, rubber corners, aerial, keys', in_hand(field_unit(scan()))),
                                    ('B: handset. A handle in line with the screen, gripped in your fist', in_hand(handset(scan()), centre=(400, 355), z=8)))):
        label(out, (10 + i * 712, 28), name)
        out.paste(im, (10 + i * 712, 46))
    label(out, (10, 694), 'ORSA BOOT when switched on: 24 ticks, 1.2 seconds. The same turning globe as the terminals.')
    for i, t in enumerate((1, 4, 8, 12, 18, 21)):
        label(out, (10 + i * 156, 712), f'{t / 20:.2f} s')
        out.paste(scaled(boot(t), 3), (10 + i * 156, 730))
    label(out, (960, 694), 'SCANNING: filled fan, brighter rings, glowing dots, distance, charge, mode')
    out.paste(scaled(scan(), 3), (960, 730))
    out.paste(scaled(scan(age=20), 3), (1116, 730))
    label(out, (1400, 694), 'ON WITH NO CHARGE: the battery blinks')
    out.paste(scaled(no_power(), 3), (1400, 730))
    out.paste(scaled(no_power(False), 3), (1556, 730))
    for i, (im, led) in enumerate(((boot(12), 'cyan'), (no_power(), 'amber'))):
        for j, (fn, centre) in enumerate(((field_unit, (215, 200)), (handset, (215, 215)))):
            view = in_hand(fn(im, led), size=(440, 420), centre=centre, scale=22)
            out.paste(view, (10 + (i * 2 + j) * 452, 980))
            label(out, (10 + (i * 2 + j) * 452, 962), ('ORSA boot, ' if not i else 'No power, ') + 'AB'[j])
    return out


def main():
    path = HERE / 'mockup-look.png'
    sheet().save(path)
    ticks = [boot(t) for t in range(24)] + [scan(age=a) for a in range(0, 40)]
    frames = []
    for im in ticks:
        view = in_hand(handset(im), size=(520, 520), centre=(270, 285), scale=30)
        frames.append(view)
    frames[0].save(HERE / 'mockup-look-boot.gif', save_all=True, append_images=frames[1:], duration=50, loop=0)
    print(path)


if __name__ == '__main__':
    main()
