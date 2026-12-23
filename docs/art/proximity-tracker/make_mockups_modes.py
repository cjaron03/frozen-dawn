"""Mockups for the tracker's trails, dot sizes, friend dot, focus mode and base feed (docs/base-defense-plan.md, Task A0).

Draft for owner approval, 2026-12-22. The glass is the same 48 x 72 screen pixels as today, 8 to a model texel.
Run from anywhere: python3 docs/art/proximity-tracker/make_mockups_modes.py
"""
import math

from PIL import Image

import make_mockups_in_hand as hand
from make_mockups import C, label, scaled
from make_mockups_in_hand import CHEVRON, HERE, PX, RADIUS, SH, SW, TALL, WAVE_TICKS, glyphs

WORDS = {  # as wide as each letter needs: a 3-wide N reads as an arch
    'NO': ['1001 111', '1101 101', '1011 101', '1001 101', '1001 111'],
    'SIGNAL': ['111 1 111 1001 010 100', '100 1 100 1101 101 100', '111 1 101 1011 111 100',
               '001 1 101 1001 101 100', '111 1 111 1001 101 111'],
    'N': ['1001', '1101', '1011', '1001', '1001'],
}

SCAN = dict(arc=120, blocks=32)
FOCUS = dict(arc=40, blocks=64, wide=2)  # twice as wide as true, or it is a sliver
FEED = dict(arc=360, blocks=24)
FEED_AT, FEED_RADIUS = (24, 44), 22  # the feed is a round dial below the readout

# (bearing, blocks, height, kind, where it stood at the last ping as seen from here, or None)
YARD = [(-34, 9, 0, 'dot', (-44, 13)), (14, 20, 1, 'big', (24, 25)), (38, 13, 0, 'friend', (22, 13))]
SNOW = [(-14, 27, 0, 'dot', None), (-50, 22, 0, 'dot', None), (3, 11, 0, 'dot', None), (48, 26, 0, 'dot', None)]
FAR = [(-9, 38, 0, 'dot', (-6, 44)), (12, 57, 0, 'big', (14, 62))]
BASE = [(-40, 15, 0, 'dot', (-46, 19)), (118, 20, 0, 'dot', (112, 23)), (200, 8, 0, 'friend', (165, 9)),
        (75, 11, -1, 'big', (68, 14))]

SHAPES = {'dot': ['11', '11'], 'big': ['111', '111', '111'], 'friend': ['1111', '1001', '1001', '1111']}


def display(age, dots=(), arc=120, blocks=32, wide=1, signal=True):
    im = Image.new('RGB', (SW, SH), C['screen'])
    feed = arc == 360
    ax, ay = FEED_AT if feed else hand.APEX
    radius, tall = (FEED_RADIUS, 1) if feed else (RADIUS, TALL)

    def at(bearing, r):
        a = math.radians(bearing)
        return round(ax + wide * r * math.sin(a)), round(ay - tall * r * math.cos(a))

    def put(x, y, colour):
        if 0 <= x < SW and 0 <= y < SH:
            im.putpixel((x, y), colour)

    def word(x, y, text, colour, k):
        for j, row in enumerate(WORDS[text]):
            for i, b in enumerate(row):
                for q in range(k * k if b == '1' else 0):
                    put(x + i * k + q % k, y + j * k + q // k, colour)

    sweep = [t / 2 for t in range(-arc, arc + 1)]
    for r in [radius * i / (3 if feed else 4) for i in range(1, 4 if feed else 5)]:
        for t in sweep:
            put(*at(t, r), C['screen2'])
    if not feed:
        for t in (-arc / 2, arc / 2):
            for i in range(RADIUS * 3):
                put(*at(t, i / 3), C['cyan3'])
    if feed:  # a tick at each quarter, and N over the top one
        for t in (0, 90, 180, 270):
            for r in (radius - 1, radius):
                put(*at(t, r), C['cyan2'])
        word(ax - 2, ay - radius - 7, 'N', C['cyan'], 1)
    if not signal:
        word(16, 32, 'NO', C['amber'], 2)
        word(2, 46, 'SIGNAL', C['amber'], 2)
        return im
    front = radius * age / WAVE_TICKS
    if age <= WAVE_TICKS:
        for wake, colour in ((2, C['cyan3']), (1, C['cyan2']), (0, C['cyan'])):
            if front - wake > 0:
                for t in sweep:
                    put(*at(t, front - wake), colour)
    put(ax, ay, C['cyan'])
    if feed:  # the Wall Tracker itself
        for dx, dy in ((-1, 0), (0, -1), (-1, -1)):
            put(ax + dx, ay + dy, C['cyan'])

    def shape(bearing, dist, kind, colour):
        rows = SHAPES[kind]
        x, y = at(bearing, dist * radius / blocks)
        x, y = x - len(rows) // 2, y - len(rows) // 2
        for j, row in enumerate(rows):
            for i, b in enumerate(row):
                if b == '1':
                    put(x + i, y + j, colour)
                elif kind == 'friend':
                    put(x + i, y + j, C['screen'])
        return x + len(rows), y

    lit = [d for d in dots if age >= d[1] * WAVE_TICKS / blocks]
    for bearing, dist, height, kind, was in lit:  # trails first, so a dot always covers one
        if was:
            shape(*was, 'dot', C['cyan3'] if age - dist * WAVE_TICKS / blocks >= 16 else TRAIL)
    for bearing, dist, height, kind, was in lit:
        since = age - dist * WAVE_TICKS / blocks
        colour = C['glint'] if since < 3 else C['cyan'] if since < 16 else C['cyan2'] if since < 28 else C['cyan3']
        x, y = shape(bearing, dist, kind, colour)
        if height:
            for row, bits in enumerate(CHEVRON[height]):
                for col, b in enumerate(bits):
                    if b == '1':
                        put(x + 1 + col, y - 1 + row, C['amber'] if since < 16 else C['amber2'])
    near = min((d[1] for d in lit), default=None)
    glyphs(im, SW - 18, 3, '--' if near is None else f'{near:02d}', C['cyan2' if near is None else 'cyan'], k=2)
    return im


TRAIL = C['cyan2']
hand.display = display  # screen_face and one_hand draw this glass

PANELS = [
    ('SCAN: trails and sizes', '120 degrees, 32 blocks. Small dot,', 'big dot (above you), hollow friend.', dict(dots=YARD, **SCAN)),
    ('SCAN in deep snow', 'Four of these are noise: the dots', 'with no trail behind them.', dict(dots=YARD + SNOW, **SCAN)),
    ('FOCUS', '40 degrees, 64 blocks, 1.5 kW.', 'Rings every 16 blocks.', dict(dots=FAR, **FOCUS)),
    ('BASE FEED', 'The linked Wall Tracker, all round,', '24 blocks, north up. Rings every 8.', dict(dots=BASE, **FEED)),
    ('BASE FEED, no signal', 'Unpowered, broken, unloaded', 'or another dimension.', dict(signal=False, **FEED)),
]


def sheet():
    out = Image.new('RGB', (1560, 1010), C['bg'])
    label(out, (10, 8), 'TRACKER MODES: the glass at screen pixels x3, 17 ticks after a ping. The dim square behind a dot is '
                        'where that mover stood at the last ping, 2 s ago.')
    for i, (name, a, b, kw) in enumerate(PANELS):
        x = 10 + i * 310
        for j, text in enumerate((name, a, b)):
            label(out, (x, 34 + 13 * j), text)
        out.paste(scaled(hand.screen_face(17, **kw), 3), (x, 80))
        view = hand.one_hand(17, **kw).crop((hand.W - 400, hand.H - 390, hand.W - 100, hand.H - 46))
        out.paste(view, (x, 370))
    label(out, (10, 352), 'In the hand, 854 x 480 window')
    label(out, (10, 726), 'The dots at x10: small, big, friend, trail; then a small and a friend moving toward you.')
    dots = Image.new('RGB', (110, 24), C['screen'])
    x = 6
    for kind, colour in (('dot', C['cyan']), ('big', C['cyan']), ('friend', C['cyan']), ('dot', TRAIL)):
        for j, row in enumerate(SHAPES[kind]):
            for i, b in enumerate(row):
                if b == '1':
                    dots.putpixel((x + i, 10 + j), colour)
        x += 14
    for kind in ('dot', 'friend'):
        for dx, dy, k, colour in ((6, 4, 'dot', TRAIL), (0, 11, kind, C['cyan'])):
            for j, row in enumerate(SHAPES[k]):
                for i, b in enumerate(row):
                    if b == '1':
                        dots.putpixel((x + dx + i, dy + j), colour)
        x += 18
    out.paste(scaled(dots, 10), (10, 744))
    return out


if __name__ == '__main__':
    path = HERE / 'mockup-modes.png'
    sheet().save(path)
    print(path)
