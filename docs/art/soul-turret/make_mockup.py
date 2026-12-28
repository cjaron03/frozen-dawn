"""Draws the Soul Turret mockup. Needs the turret modules' art: until that branch merges, set SWEEP_ART to its
docs/art/sweep-turret folder."""
import math
import os
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path.insert(0, os.environ.get('SWEEP_ART', str(HERE.parent / 'sweep-turret')))

import screen as S
from bodies import glow, hatch
from make_mockups import *
from texel import Pose, block_tex, move, turn

CYAN, WHITE, VIOLET = (0x7f, 0xe0, 0xe8), (0xe2, 0xff, 0xf8), (0x6b, 0x45, 0xd8)
OUT = Path(__file__).resolve().parent / 'mockup-soul-turret.png'
FULL = dict(beam=2, sensors=2, mount=2)


def soul(s, pose, spin=30):
    """A bright cube tumbling inside four shards, just clear of the gun's back."""
    p = pose.then(turn('y', spin)).then(turn('x', 45))
    s.box((-1.5, -1.5, -1.5), (1.5, 1.5, 1.5), glow(WHITE), p)
    for a in range(4):
        s.box((-1, 3, -1), (1, 4, 1), glow(VIOLET if a % 2 else CYAN), pose.then(turn('z', 90 * a + spin)))


def bricks(s, x0, x1, y0, y1, z0, z1):
    t = block_tex('stone_bricks')
    for x in range(x0, x1):
        for y in range(y0, y1):
            for z in range(z0, z1):
                s.box((x * 16, y * 16, z * 16), (x * 16 + 16, y * 16 + 16, z * 16 + 16), lambda f, w, h: t)


def turret(s, look, target=None, out=0, yaw=0, pitch=0, wall=False):
    """The box where it stands, and the gun `out` units above it (or off the wall), looking at the target."""
    parts, pivot, _ = hatch(look, wall)
    for lo, hi, tex, *own in parts.mount:
        s.box(lo, hi, tex, *own)
    at = (pivot[0], pivot[1], pivot[2] + out) if wall else (pivot[0], pivot[1] + out, pivot[2])
    if target: yaw, pitch = aim_at(target, at)
    head = move(*at).then(turn('y', yaw)).then(turn('x', -pitch))
    for lo, hi, tex, *own in parts.head:
        s.box(lo, hi, tex, head.then(own[0]) if own else head)
    soul(s, head.then(move(0, 0, -12)))
    for k in range(6, int(out) - 8, 7):
        c = (pivot[0], pivot[1], pivot[2] + k) if wall else (pivot[0], pivot[1] + k, pivot[2])
        s.box(tuple(v - .5 for v in c), tuple(v + (3 if i == (2 if wall else 1) else .5) for i, v in enumerate(c)),
              glow(VIOLET if k % 2 else CYAN))
    if look.status == 'firing':
        a, _ = ray(head)
        d = head.dir((0, 0, 1))
        for k in (28, 70): bolt(s, tuple(p + k * q for p, q in zip(a, d)), d)
        flash(s, head)


class Lowered:
    """A scene whose floor is some units down."""
    def __init__(self, s, by): self.s, self.by = s, by
    def box(self, lo, hi, tex, pose=Pose(), **k): self.s.box(lo, hi, tex, move(0, -self.by, 0).then(pose), **k)


def field(kind, **kit):
    s = Scene(11, TINT)
    ground(s, -7, -7, 9, 12)
    bricks(s, -3, 3, 0, 3, 3, 4)
    zombie(s, 8, 112, facing=180)
    if kind == 'rest': turret(s, Look('watching', **kit), yaw=-28, pitch=6)
    if kind == 'rising': turret(s, Look('watching', **kit), (8, 22, 112), out=32)
    if kind == 'up': turret(s, Look('firing', heat=.5, **kit), (8, 22, 112), out=62)
    return s


def side(kind, **kit):
    """On a wall, with a pillar beside it that hides a zombie farther along."""
    s = Scene(11, TINT)
    ground(s, -9, -1, 6, 8, y=-32)
    bricks(s, -8, 5, -2, 3, -1, 0)
    bricks(s, -3, -2, -2, 2, 0, 2)
    zombie(Lowered(s, 32), -88, 24, facing=90)
    if kind == 'rest': turret(s, Look('watching', **kit), yaw=20, pitch=0, wall=True)
    if kind == 'out': turret(s, Look('firing', heat=.5, **kit), (-88, -10, 24), out=48, wall=True)
    return s


def page(fitted):
    """The modules page with a fourth row. The rows sit closer and the word Inventory goes, so the screen keeps its size."""
    im = S.screen('watching')
    d = S.ImageDraw.Draw(im)
    d.rectangle((3, 30, S.W - 4, S.H - 3), fill=S.HULL)
    for x in (4, S.W - 7): S.rivet(d, x, S.H - 7)
    S.plate(d, 6, 33, 294, 131, S.PLATE, True)
    S.plate(d, 6, 134, 294, 216, S.PLATE, True)
    S.text(im, 12, 39, 'Modules', S.YELLOW)
    S.text(im, 58, 39, 'Two of a kind make tier II', S.MUTED)
    S.button(im, 248, 35, 42, 'Back')
    for i, (kind, name, does) in enumerate(S.MODULES):
        y = 52 + i * 19
        S.plate(d, 12, y, 29, y + 17, S.WELL, True)
        S.item(im, 13, y + 1, kind, 2)
        S.text(im, 35, y + 1, name + ' II', S.INK)
        S.text(im, 35, y + 10, does[1], S.MUTED)
        for p in range(2):
            d.rectangle((272 + p * 9, y + 5, 278 + p * 9, y + 11), fill=S.YELLOW, outline=S.LIP)
    y = 109
    S.plate(d, 12, y, 29, y + 17, S.WELL, True)
    t = S.Image.open(S.ITEMS / 'architect_soul.png').convert('RGBA').crop((0, 0, 16, 16))
    im.paste(t, (13, y + 1), t)
    if not fitted:
        im.paste(S.Image.blend(im.crop((13, y + 1, 29, y + 17)), S.Image.new('RGB', (16, 16), S.WELL), .75), (13, y + 1))
    S.text(im, 35, y + 1, 'Architect Soul', CYAN if fitted else S.DIM)
    S.text(im, 35, y + 10, 'Sees for itself, gun hovers' if fitted else 'Empty', S.MUTED if fitted else S.DIM)
    d.rectangle((281, y + 5, 287, y + 11), fill=CYAN if fitted else (0x20, 0x25, 0x1a), outline=S.LIP)
    for r in range(4):
        for c in range(9):
            x, y = 69 + c * 18, 138 + r * 18 + (4 if r == 3 else 0)
            S.plate(d, x - 1, y - 1, x + 16, y + 16, S.WELL, True)
    if not fitted: im.paste(t, (69, 196), t)
    return im.resize((S.W * 2, S.H * 2), S.Image.NEAREST)


if __name__ == '__main__':
    draw = lambda s, eye, at: s.render(eye, at, (400, 340), full=700, sky=NIGHT)
    far, off = ((-150, 110, -60), (0, 28, 52)), ((60, 40, 150), (-20, 0, 20))
    sheet([('On the floor: a wall hides a zombie that is standing still',
            [('1. Nothing in sight: it looks around', draw(field('rest', **FULL), *far)),
             ('2. It lifts until it can see over', draw(field('rising', **FULL), *far)),
             ('3. It stops there and fires', draw(field('up', **FULL), *far))]),
           ('On a wall: a pillar hides the zombie',
            [('settled', draw(side('rest', **FULL), *off)), ('it slides out from the wall instead', draw(side('out', **FULL), *off)),
             ('close, hovering', draw(field('up', **FULL), (70, 96, -44), (8, 72, 8)))]),
           ('The Modules page: a fourth slot', [('empty', page(False)), ('fitted', page(True))])],
          'Soul Turret: an Architect Soul in a Sweep Turret').save(OUT)
