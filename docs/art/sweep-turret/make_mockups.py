"""Draws the Sweep Turret mockups at Minecraft scale: 16 texels per block, blocky, nothing smoothed, through the game's
own 70 degree view. Run with a Python that has Pillow; name topics to draw only those (body, lamps, motion, chosen, modules,
modules-motion, damage, firing, firing-motion, arc, dusk, screen, boot).
"""
import math
import sys
from multiprocessing import Pool
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from bodies import Look, place
import screen as gui
from scenes import DUSK, NIGHT, PIVOT, TINT, TURRET, aim_at, arc, base_corner, beam, embers, laser, ray, zombie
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


def module_look(kind, tier, t):
    """One loop of 6 s for one module: unfolds, watches, turns to a target, fires, looks round again, folds."""
    def ramp(a, b): return max(0.0, min(1.0, (t - a) / (b - a)))
    def ease(a, b): return .5 - .5 * math.cos(math.pi * ramp(a, b))
    opened = ramp(.2, 1.1) * (1 - ramp(5.3, 5.9))
    out, found = {('mount', 1): (-85, 85), ('mount', 2): (90, 180)}.get((kind, tier), (25, -35))
    home = 360 if (kind, tier) == ('mount', 2) else 0
    yaw = out * ease(1.2, 2.2) + (found - out) * ease(2.4, 3.1) + (home - found) * ease(4.6, 5.3)
    look = Look('off' if t < .2 or t > 5.3 else 'watching', yaw, 8 * ease(2.4, 3.1) * (1 - ease(4.6, 5.3)), open=opened)
    k = (t - 3.2) / .25
    if 3.2 <= t < 4.45:
        look.status, look.heat = 'firing', .15 + .45 * ramp(3.2, 4.4)
        look.yaw += 13 * (abs(k % 2 - 1) * 2 - 1)
    setattr(look, kind, tier)
    if kind == 'beam' and tier == 1 and look.status == 'firing': look.kick = max(0, 1 - 1.4 * (k % 1))
    if kind == 'beam' and tier == 2 and look.status != 'off': look.pulse = int(t * 20) % 4 if look.status == 'firing' else int(t * 6) % 7
    if kind == 'sensors' and tier == 1: look.scan = 540 * ramp(1.1, 3.1) + 180 * ease(4.6, 5.3)
    if kind == 'sensors' and tier == 2 and 1.1 < t < 2.7: look.scan = 55 * math.sin(math.tau * (t - 1.1) / 1.6)
    return look


def modules_frame(i):
    row = Image.new('RGB', (3 * 310 + 10, 2 * 330 + 10), BG)
    d = ImageDraw.Draw(row)
    for n, kind in enumerate(('beam', 'sensors', 'mount')):
        for tier in (1, 2):
            x, y = 10 + n * 310, 30 + (tier - 1) * 330
            row.paste(view('C', module_look(kind, tier, i * .05), CORNER, (8, 12, 10), (300, 300), full=820), (x, y))
            d.text((x, y - 22), f'{kind.title()} {"I" * tier}', INK, FONT)
    return row.quantize(160, dither=Image.Dither.NONE)


def modules_motion():
    with Pool(4) as pool:
        frames = pool.map(modules_frame, range(120))
    frames[0].save(HERE / 'mockup-modules-motion.gif', save_all=True, append_images=frames[1:], duration=50, loop=0)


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


WALKERS = ((-26, 112), (24, 124))                                           # two zombies, seven blocks out
OVER_SHOULDER = dict(eye=(-52, 34, -58), target=(14, 16, 70))


def shot(yaw, pitch, status, walkers, red=False, plasma=False, traces=(), heat=.3, light=6, tint=TINT, vacuum=False, seed=1, painted=True):
    """The turret and what is in front of it. walkers: (x, z, zombie options)."""
    s = Scene(light, tint)
    ground(s, -10, -5, 12, 19)
    head = place(s, 'C', Look(status, yaw, pitch, heat))
    a, b = ray(head)
    for x, z, opts in walkers:
        zombie(s, x, z, **opts)
    if red:
        x, z, _ = walkers[0]
        laser(s, a, (x, 19, z - 2.4))
    if plasma:
        beam(s, a, b, vacuum, traces, painted)
        for x, z, opts in walkers:
            if opts.get('hurt'):
                d = math.dist((x, z), PIVOT[::2])
                embers(s, tuple(p + (q - p) * (d - 11) / (math.dist(a, b)) for p, q in zip(a, b)), seed)
    return s


def pass_yaw(centre, tick):
    """The beam swings 15 degrees each side of its target, one pass every 5 ticks."""
    k = tick / 5
    return centre + 15 * (abs((k + .5) % 2 - 1) * 2 - 1)


def firing():
    centre, pitch = aim_at((*[WALKERS[0][0]], 20, WALKERS[0][1]))
    both = [aim_at((x, 20, z))[0] for x, z in WALKERS]
    at = dict(size=(620, 330), **OVER_SHOULDER)
    lines = lambda yaws: [ray(place(Scene(), 'C', Look('firing', y, pitch))) for y in yaws]
    A, B = WALKERS
    sky = dict(sky=NIGHT)
    panels = [
        ('the aiming laser: at least half a second, with the lock chirp', shot(centre, pitch, 'watching', [(*A, {}), (*B, {})], red=True)),
        ('the sweep, first moment', shot(both[0] - 4, pitch, 'firing', [(*A, {}), (*B, {})], plasma=True,
                                         traces=lines([both[0] - 9]))),
        ('second: it crosses the first', shot(both[0], pitch, 'firing', [(*A, dict(hurt=True, sear=19)), (*B, {})], plasma=True,
                                             traces=lines([both[0] - 6, both[0] - 12]), heat=.5)),
        ('third: it crosses the other', shot(both[1], pitch, 'firing', [(*A, dict(sear=19)), (*B, dict(hurt=True, sear=20))],
                                            plasma=True, traces=lines([both[1] - 6, both[1] - 12, both[1] - 18]), heat=.7))]
    day = lambda p: shot(both[0], pitch, 'firing', [(*A, dict(hurt=True, sear=19)), (*B, {})], plasma=True, light=15,
                         tint=(1, 1, 1), heat=.5, painted=p)
    void = shot(both[0], pitch, 'firing', [(*A, dict(hurt=True, sear=19)), (*B, {})], plasma=True, vacuum=True, heat=.5)
    draw = lambda s, **k: s.render(**at, full=700, **k)
    drawn = [(n, draw(s, **sky)) for n, s in panels]
    sheet([('at night', drawn[:2]), ('', drawn[2:]),
           ('daylight on snow', [("with the Lash's own beam, which only adds light", draw(day(False))),
                                 ('with an orange sheath painted under it', draw(day(True)))]),
           ('vacuum', [('no air to glow, so only the core shows', draw(void, sky=((0, 0, 0), (4, 4, 8))))])],
          'Laser, then one sweep across two zombies').save(HERE / 'mockup-firing.png')


def firing_frame(i):
    t = i / 20
    walk = lambda k: WALKERS[k][1] - min(t, 3.6) * 9
    centre, pitch = aim_at((WALKERS[0][0], 20, walk(0)))
    ramp = lambda a, b: max(0.0, min(1.0, (t - a) / (b - a)))
    start, stop = 1.3, 4.0
    firing_now = start <= t < stop
    tick = lambda n: pass_yaw(centre + 8, n)                                # settles between the two, inside the arc
    n = (t - start) * 20
    yaw = tick(n) if firing_now else centre * ramp(.35, .7) * (1 - ramp(4.4, 4.9)) if t < start or t > 4.3 else centre
    dead = ramp(3.85, 4.2)
    heat = .9 * ramp(start, stop) * (1 - .7 * ramp(4.1, 5.2))
    walkers = []
    for k in (0, 1):
        z = walk(k)
        at = aim_at((WALKERS[k][0], 20, z))[0]
        crossed = firing_now and n >= 1 and min(tick(n), tick(n - 1)) - 2 <= at <= max(tick(n), tick(n - 1)) + 2
        if dead < 1:
            walkers.append((WALKERS[k][0], z, dict(stride=t * 7 if not dead else 0, hurt=crossed, fall=dead,
                                                   sear=19 + k if t > start + .3 and not dead else None)))
    lines = [ray(place(Scene(), 'C', Look('firing', tick(n - b), pitch))) for b in (1, 2, 3) if n - b >= 0] if firing_now else ()
    s = shot(yaw, pitch * ramp(.35, .7), 'firing' if firing_now else 'watching', walkers or [(0, 9999, {})],
             red=.75 <= t < start, plasma=firing_now, traces=lines, heat=heat, seed=i)
    im = s.render(size=(720, 400), full=700, sky=NIGHT, **OVER_SHOULDER)
    return im.quantize(200, dither=Image.Dither.NONE)


def firing_motion():
    with Pool(4) as pool:
        frames = pool.map(firing_frame, range(108))
    frames[0].save(HERE / 'mockup-firing-motion.gif', save_all=True, append_images=frames[1:], duration=50, loop=0)


def arcs():
    """The range arc, from where the player stands. A bank of snow one block high shows how it steps with the ground."""
    bank = lambda x, z: 96 <= z < 176 and 48 <= x < 224
    def base(light=15, tint=(1, 1, 1)):
        s = Scene(light, tint)
        ground(s, -24, -26, 25, 27)
        t = block_tex('snow')
        for x in range(3, 14):
            for z in range(6, 11):
                s.quad((x * 16, 16, z * 16), (16, 0, 0), (0, 0, 16), t, (0, 1, 0))
            s.quad((x * 16, 16, 96), (16, 0, 0), (0, -16, 0), t, (0, 0, -1), both=True)
        for z in range(6, 11):
            s.quad((48, 16, z * 16), (0, 0, 16), (0, -16, 0), t, (-1, 0, 0), both=True)
        return s
    def cover(s, **k):
        arc(s, .3, keep=lambda x, z: not bank(x, z), **k)
        arc(s, 16.3, keep=bank, **k)
    views = dict(size=(620, 380), full=760)
    stand = dict(eye=(-14, 60, -62), target=(16, 2, 70))
    ghost = base(); cover(ghost)
    frame = lambda s, lo, hi: [s.box(a, b, lambda f, w, h: [[(0x14, 0x18, 0x1c)] * w for _ in range(h)]) for a, b in edges(lo, hi)]
    frame(ghost, (0, 0, 0), (16, 9, 16))
    shown = base(); place(shown, 'C', Look()); cover(shown)
    turned = base(); place(turned, 'C', Look(), facing=30); cover(turned, yaw=30)
    night = base(6, TINT); place(night, 'C', Look()); cover(night)
    above = base(); place(above, 'C', Look(mount=1)); cover(above, half=90)
    whole = base(); place(whole, 'C', Look(mount=2, sensors=1)); cover(whole, half=180, blocks=20)
    high = dict(size=(620, 380), full=620, eye=(8, 470, -190), target=(8, 0, 92))
    sheet([('from where you stand', [('holding the turret, aiming at a spot', ghost.render(**stand, **views)),
                                     ('for ten seconds after Show Range', shown.render(**stand, **views)),
                                     ('after two turns to the left, 15 degrees each', turned.render(**stand, **views))]),
           ('', [('at night', night.render(**stand, **views, sky=NIGHT)), ('from above, Mount I', above.render(**high)),
                 ('from above, Mount II and Sensors I', whole.render(**high))])],
          'The range arc on the ground').save(HERE / 'mockup-arc.png')


def dusk():
    first, second = (222, 210), (174, 226)
    pivot = tuple(c * 16 + p for c, p in zip(TURRET, PIVOT))
    yaw, pitch = aim_at((first[0], 20, first[1]), pivot)
    look = Look('firing', yaw - 45, pitch, .5)
    turned = lambda x, z: 180 + aim_at((x, 0, z), pivot)[0]
    before = [ray(place(Scene(), 'C', Look('firing', yaw - 45 - k, pitch), tuple(c * 16 for c in TURRET), facing=45)) for k in (6, 12, 18)]
    s = base_corner([(*first, dict(facing=turned(*first), hurt=True, sear=19)),
                     (*second, dict(facing=turned(*second), stride=1))], look, True, before)
    outside = s.render((150, 26, 320), (146, 40, 150), (1240, 560), full=800, sky=DUSK)
    above = s.render((262, 175, 300), (128, 14, 128), (615, 420), full=560, sky=DUSK)
    along = s.render((318, 26, 118), (170, 34, 164), (615, 420), full=560, sky=DUSK)
    sheet([('standing ten blocks outside the gate', [('', outside)]),
           ('', [('from above', above), ('behind the zombies', along)])],
          'A base corner at dusk: Wall Tracker, floodlight, Arc Fence, gate and turret').save(HERE / 'mockup-dusk.png')


def screens():
    big = lambda n: gui.screen(n).resize((gui.W * 2, gui.H * 2), Image.NEAREST)
    pairs = (('watching', 'Watching, armed, with a Wall Tracker on its network'), ('firing', 'Firing: the target ringed, the beam on the dial')), \
            (('overheated', 'Overheated, with the cutoff on: it locks and cools'), ('override', 'Cutoff off, past the limit: the barrel wears away')), \
            (('unpowered', 'No power'), ('fixed', 'No Wall Tracker: it holds one line, straight ahead')), \
            (('modules', "Part C's three module slots"),)
    sheet([('', [(label, big(n)) for n, label in row]) for row in pairs],
          "The turret's screen, 300 x 222 GUI pixels").save(HERE / 'mockup-screen.png')


def boot():
    ticks = [*range(gui.DONE + 24)]
    frames = [gui.boot(t).quantize(128, dither=Image.Dither.NONE) for t in ticks]
    frames[0].save(HERE / 'mockup-boot.gif', save_all=True, append_images=frames[1:], duration=50, loop=0)
    stills = [gui.boot(t, k, k).resize((gui.W * 2, gui.H * 2), Image.LANCZOS) for t, k in ((14, True), (54, True), (66, True), (54, False))]
    sheet([('', [('sights closing', stills[0]), ('armed', stills[1])]), ('', [('the doors part', stills[2]), ('switched off, and no Wall Tracker', stills[3])])],
          'The military boot, 3.6 seconds with the ORSA sting').save(HERE / 'mockup-boot.png')


def edges(lo, hi, t=.5):
    """The twelve edges of a box, for the block outline."""
    out = []
    for k in range(3):
        i, j = [a for a in range(3) if a != k]
        for a in (lo[i], hi[i]):
            for b in (lo[j], hi[j]):
                p, q = [0, 0, 0], [0, 0, 0]
                p[k], q[k] = lo[k], hi[k]
                p[i], q[i], p[j], q[j] = a - t / 2, a + t / 2, b - t / 2, b + t / 2
                out.append((tuple(p), tuple(q)))
    return out


TOPICS = {'body': body, 'lamps': lamps, 'motion': motion, 'chosen': chosen, 'modules': modules, 'modules-motion': modules_motion,
          'damage': damage, 'firing': firing, 'firing-motion': firing_motion, 'arc': arcs, 'dusk': dusk, 'screen': screens, 'boot': boot}

if __name__ == '__main__':
    for name in sys.argv[1:] or TOPICS:
        TOPICS[name]()
        print(name)
