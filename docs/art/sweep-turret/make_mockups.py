"""Draws the Sweep Turret mockups at Minecraft scale: 16 texels per block, blocky, nothing smoothed, through the game's
own 70 degree view. Run with a Python that has Pillow; name topics to draw only those (body, lamps, motion, chosen, modules,
damage).
"""
import sys
from multiprocessing import Pool
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from bodies import Look, place
from texel import Scene, block_tex

HERE = Path(__file__).resolve().parent
BG, INK, MUTED = (0x20, 0x25, 0x2b), (0xe0, 0xe6, 0xe8), (0x9b, 0xaa, 0xb1)
FONT = ImageFont.load_default(15)


def ground(s, x0, z0, x1, z1, name='snow', y=0):
    """Whole blocks of floor, one quad per top face."""
    t = block_tex(name)
    for x in range(x0, x1):
        for z in range(z0, z1):
            s.quad((x * 16, y, z * 16), (16, 0, 0), (0, 0, 16), t, (0, 1, 0))


def wall(s, x0, y0, x1, y1, z=0, name='stone_bricks'):
    """A wall's south face."""
    t = block_tex(name)
    for x in range(x0, x1):
        for y in range(y0, y1):
            s.quad((x * 16, y * 16 + 16, z), (16, 0, 0), (0, -16, 0), t, (0, 0, 1))


def sheet(rows, title, notes=(), gap=10):
    """rows: [(row label, [(label, image)])]."""
    w = max(sum(im.width + gap for _, im in r) for _, r in rows) + gap
    h = 38 + sum(max(im.height for _, im in r) + 48 for _, r in rows) + 20 * len(notes) + 6
    out = Image.new('RGB', (w, h), BG)
    d = ImageDraw.Draw(out)
    d.text((gap, 10), title, INK, FONT)
    y = 38
    for name, r in rows:
        d.text((gap, y), name, INK, FONT)
        x = gap
        for label, im in r:
            d.text((x, y + 20), label, MUTED, FONT)
            out.paste(im, (x, y + 40))
            x += im.width + gap
        y += max(im.height for _, im in r) + 48
    for n in notes:
        d.text((gap, y), n, MUTED, FONT)
        y += 20
    return out


def view(body, look, eye, target=(8, 9, 8), size=(330, 330), on_wall=False, full=1080):
    s = Scene()
    if on_wall:
        wall(s, -3, -2, 4, 4)
    else:
        ground(s, -5, -7, 6, 4)
    place(s, body, look, wall=on_wall)
    return s.render(eye, target, size, full=full)


NAMES = {'A': 'A: open yoke', 'B': 'B: armoured drum, plasma between open rails',
         'C': 'C: armoured locker, the gun rises out when armed'}


CORNER = (44, 26, 54)


def body():
    rows = []
    for b, name in NAMES.items():
        at = dict(size=(300, 280), full=860)
        rows.append((name, [
            ('off', view(b, Look('off', open=0), CORNER, (8, 7, 11), **at)),
            ('on, front', view(b, Look(), (8, 26, 62), (8, 7, 8), **at)),
            ('on, side', view(b, Look(), (62, 26, 11), (8, 7, 11), **at)),
            ('turned, tilted, firing', view(b, Look('firing', 35, 25, .7), CORNER, (10, 9, 11), **at)),
            ('wall, front', view(b, Look(), (8, 12, 66), (8, 9, 0), on_wall=True, **at)),
            ('wall, side', view(b, Look(), (50, 20, 40), (8, 8, 9), on_wall=True, **at))]))
    sheet(rows, 'ORSA ST-9 Sweep Turret: three bodies, seen from standing height about three blocks away').save(HERE / 'mockup-body.png')


def lamps():
    states = [('off', 'off', 0), ('no power', 'no_power', 0), ('watching', 'watching', 0), ('firing', 'firing', .7),
              ('overheated', 'overheated', 1)]
    rows = [(NAMES[b], [(label, view(b, Look(st, heat=h, open=0 if st == 'off' else 1), CORNER, (8, 7, 11),
                                     (260, 240), full=740)) for label, st, h in states]) for b in NAMES]
    sheet(rows, 'The lamp in each state').save(HERE / 'mockup-lamp.png')


def motion_look(t):
    """One loop of 6 s: off, wakes, sweeps, finds something, fires, overheats, folds."""
    def ramp(a, b): return max(0.0, min(1.0, (t - a) / (b - a)))
    opened = ramp(.5, 1.4) * (1 - ramp(5.3, 5.9))
    if t < .5 or t > 5.3: return Look('off', open=opened)
    if t < 1.6: return Look('watching', open=opened)
    if t < 2.6: return Look('watching', -40 * ramp(1.6, 2.5))
    if t < 3.1: return Look('watching', -40 + 65 * ramp(2.6, 3.0), 14 * ramp(2.6, 3.0))
    if t < 4.3:
        k = (t - 3.1) / .25
        tri = abs(k % 2 - 1) * 2 - 1
        return Look('firing', 25 + 13 * tri, 14, .15 + .85 * ramp(3.1, 4.2))
    return Look('overheated', 25 * (1 - ramp(4.7, 5.2)), 14 * (1 - ramp(4.7, 5.2)), 1 - .75 * ramp(4.5, 5.3))


def motion():
    frames, step = [], .1
    for i in range(60):
        row = Image.new('RGB', (3 * 310 + 10, 340), BG)
        d = ImageDraw.Draw(row)
        for k, b in enumerate(NAMES):
            row.paste(view(b, motion_look(i * step), CORNER, (8, 7, 11), (300, 300), full=860), (10 + k * 310, 32))
            d.text((10 + k * 310, 8), NAMES[b].split(',')[0], INK, FONT)
        frames.append(row.quantize(128, dither=Image.Dither.NONE))
    frames[0].save(HERE / 'mockup-body-motion.gif', save_all=True, append_images=frames[1:], duration=100, loop=0)


def chosen_frame(i):
    look = motion_look(i * .05)
    row = Image.new('RGB', (2 * 480 + 30, 500), BG)
    d = ImageDraw.Draw(row)
    row.paste(view('C', look, CORNER, (8, 8, 9), (480, 450), full=1240), (10, 40))
    row.paste(view('C', look, (52, 22, 54), (5, 8, 10), (480, 450), on_wall=True, full=1100), (500, 40))
    d.text((10, 12), 'on the floor', INK, FONT)
    d.text((500, 12), 'on a wall', INK, FONT)
    return row.quantize(160, dither=Image.Dither.NONE)


def chosen():
    """Body C alone, 20 frames a second, as the game would move it."""
    with Pool(4) as pool:
        frames = pool.map(chosen_frame, range(120))
    frames[0].save(HERE / 'mockup-body-c-motion.gif', save_all=True, append_images=frames[1:], duration=50, loop=0)


def modules():
    near, far = dict(size=(270, 290), full=800), dict(size=(270, 170), full=1080)
    c = lambda **k: view('C', Look(**k), CORNER, (8, 12, 11), **near)
    tens = lambda **k: view('C', Look(**k), (90, 26, 134), (8, 11, 8), **far)      # ten blocks away, as the game shows it
    kinds = [('Beam I', dict(beam=1)), ('Beam II', dict(beam=2)), ('Sensors I', dict(sensors=1)),
             ('Sensors II', dict(sensors=2)), ('Mount I', dict(mount=1)), ('Mount II', dict(mount=2))]
    pairs = [('no modules', {}), ('Beam II + Sensors I', dict(beam=2, sensors=1)), ('Beam I + Mount II', dict(beam=1, mount=2)),
             ('Sensors II + Mount I', dict(sensors=2, mount=1)), ('Beam II, folded away', dict(status='off', open=0, beam=2))]
    walls = lambda **k: view('C', Look(**k), (52, 22, 54), (3, 8, 12), on_wall=True, **near)
    sheet([('one module', [(n, c(**k)) for n, k in kinds]),
           ('the same, ten blocks away', [(n, tens(**k)) for n, k in kinds]),
           ('two kinds at once', [(n, c(**k)) for n, k in pairs] + [('Beam II + Mount I, wall', walls(beam=2, mount=1))])],
          'Modules: the barrel is Beam, the eye and aerial are Sensors, the ring under the gun is Mount').save(HERE / 'mockup-modules.png')


def smoke(s, at, n, seed):
    """Square grey puffs climbing from a point."""
    for i in range(n):
        k = (i * 53 + seed * 17) % 97
        x, y, z = at[0] + (k % 9 - 4) * (.4 + i / n), at[1] + 2 + i * 22 / n, at[2] + (k // 9 % 9 - 4) * (.4 + i / n)
        g = 60 + k % 50
        size = 1 + k % 2
        s.box((x, y, z), (x + size, y + size, z + size), lambda f, w, h: [[(g, g, g)] * w for _ in range(h)])


def damage():
    panels = []
    for label, look, puffs in (('undamaged', Look('firing', heat=.7), 0), ('scorched: damage begun', Look('firing', heat=.9, wear=1), 5),
                               ('failing: cracks glow, a coil is gone', Look('firing', heat=1, wear=2), 14),
                               ('destroyed', Look('off', wear=3), 22)):
        s = Scene()
        ground(s, -5, -7, 6, 4)
        place(s, 'C', look)
        smoke(s, (8, 14, 6), puffs, 3)
        panels.append((label, s.render(CORNER, (8, 13, 11), (340, 360), full=960)))
    sheet([('overheat protection off', panels)], 'What running it too hot does to the gun').save(HERE / 'mockup-damage.png')


TOPICS = {'body': body, 'lamps': lamps, 'motion': motion, 'chosen': chosen, 'modules': modules, 'damage': damage}

if __name__ == '__main__':
    for name in sys.argv[1:] or TOPICS:
        TOPICS[name]()
        print(name)
