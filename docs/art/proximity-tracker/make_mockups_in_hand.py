"""Owner pass 1 mockups: the tracker's screen moves from a floating HUD panel onto the held tracker, and each ping
sends a wave out that lights the dots as it reaches them.

Draft for owner approval, 2026-12-15. The handheld is drawn from its real item model and textures (one model unit is
one texel, 16 to a block); the live screen fills the model's glass, 6 by 9 texels, at 8 screen pixels a texel.
The first-person view is an 854 x 480 window (GUI scale 2).
Run from anywhere: python3 docs/art/proximity-tracker/make_mockups_in_hand.py
It drew the pistol-grip body, replaced on 2026-12-22 by the slide body (make_mockups_pull_out.py, D). To redraw its sheets
or any script that imports them, check out ba3739f0, the last commit with the old models and textures.
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

from make_mockups import C, FONT, label, mul, scaled, tex

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
MODELS = ROOT / 'src/main/resources/assets/frozendawn/models/item'
TEXTURES = ROOT / 'src/main/resources/assets/frozendawn/textures'

# ---------------------------------------------------------------- the screen (screen pixels, 8 to a texel)

PX = 8
GLASS = (1, 1, 7, 10)  # texels u0 v0 u1 v1 of the glass inside the bezel, on the 8 x 11 screen face
SW, SH = (GLASS[2] - GLASS[0]) * PX, (GLASS[3] - GLASS[1]) * PX  # 48 x 72
APEX, RADIUS, TALL = (SW // 2, SH - 4), 25, 2.3  # the fan is stretched up the tall glass: TALL x as deep as wide
WAVE_TICKS = 16  # the wave crosses 32 blocks in 0.8 s, two blocks a tick
BLIPS = [(-30, 7, 0), (10, 19, 1), (-40, 27, 0)]  # bearing (deg, + right), blocks, height (+1 above, -1 below)
CHEVRON = {1: ['010', '111'], -1: ['111', '010']}


def glyphs(im, x, y, text, colour, k=1):
    for ch in text:
        for i, b in enumerate(FONT[ch]):
            if b == '1':
                ImageDraw.Draw(im).rectangle((x + i % 3 * k, y + i // 3 * k, x + i % 3 * k + k - 1,
                                              y + i // 3 * k + k - 1), fill=colour)
        x += 4 * k


def at(bearing, r, jitter=0):
    a = math.radians(bearing)
    return round(APEX[0] + jitter + r * math.sin(a)), round(APEX[1] - TALL * r * math.cos(a))


def display(age, blips=BLIPS, jitter=0):
    """age: ticks since the ping, 0 to 39. The glass, SW x SH screen pixels."""
    im = Image.new('RGB', (SW, SH), C['screen'])
    d = ImageDraw.Draw(im)
    for r in (RADIUS / 4, RADIUS / 2, RADIUS * 3 / 4, RADIUS):  # rings at 8, 16, 24 and 32 blocks
        for t in range(-60, 61):
            im.putpixel(at(t, r, jitter), C['screen2'])
    for t in (-60, 60):
        for r in range(RADIUS + 1):
            im.putpixel(at(t, r, jitter), C['cyan3'])
    # The wave: a bright front with a short dimmer wake, out from the apex to the rim, then gone.
    front = RADIUS * age / WAVE_TICKS
    if age <= WAVE_TICKS:
        for wake, colour in ((2, C['cyan3']), (1, C['cyan2']), (0, C['cyan'])):
            r = front - wake
            if r > 0:
                for t in range(-60, 61):
                    im.putpixel(at(t, r, jitter), colour)
    im.putpixel(at(0, 0, jitter), C['glint'] if age < 2 else C['cyan'])
    # A dot lights white as the wave reaches it, then fades to the next ping.
    for bearing, dist, height in blips:
        reached = dist * WAVE_TICKS / 32
        if age < reached:
            continue
        since = age - reached
        colour = C['glint'] if since < 3 else C['cyan'] if since < 16 else C['cyan2'] if since < 28 else C['cyan3']
        x, y = at(bearing, dist * RADIUS / 32, jitter)
        d.rectangle((x - 1, y - 1, x, y), fill=colour)
        if height:
            tone = C['amber'] if since < 16 else C['amber2']
            for row, bits in enumerate(CHEVRON[height]):
                for col, b in enumerate(bits):
                    if b == '1':
                        im.putpixel((x + 2 + col, y - 2 + row), tone)
    # Readout: the nearest blip in whole metres, shown once the wave has reached it.
    seen = [b[1] for b in blips if age >= b[1] * WAVE_TICKS / 32]
    text = f'{min(seen):02d}' if seen else '--'
    glyphs(im, SW - 18 + jitter, 3, text, C['cyan'] if seen else C['cyan2'], k=2)  # top right, clear of the LED
    return im


def screen_face(age, **kw):
    """The 8 x 11 screen face at screen resolution: the bezel texture with the live glass inset."""
    face = Image.open(TEXTURES / 'item/proximity_tracker/screen_on.png').convert('RGB').crop((0, 0, 8, 11))
    face = face.resize((8 * PX, 11 * PX), Image.NEAREST)
    face.paste(display(age, **kw), (GLASS[0] * PX, GLASS[1] * PX))
    return face


# ---------------------------------------------------------------- the real item model, posed in camera space

SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}
NORMAL = {'up': (0, 1, 0), 'down': (0, -1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0)}


def model_quads(name, screen=None):
    """Texel quads [(corners in model units, colour, emissive)] for an item model; the screen face is subdivided."""
    m = json.loads((MODELS / f'{name}.json').read_text())
    textures = {k: v.split(':')[1] for k, v in m['textures'].items()}
    out = []
    for e in m['elements']:
        (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
        bright = e.get('light_emission', 0) > 0 or any(f.get('emissivity') for f in e['faces'].values())
        for side, f in e['faces'].items():
            key = f['texture'][1:]
            img = Image.open(TEXTURES / (textures[key] + '.png')).convert('RGB')
            u0, v0, u1, v1 = f.get('uv', (0, 0, 16, 16))
            if side == 'up' and key == 'screen' and screen is not None:
                img, k = screen, PX
            else:
                k = 1
            nu, nv = max(1, round(abs(u1 - u0) * k)), max(1, round(abs(v1 - v0) * k))
            for iu in range(nu):
                for iv in range(nv):
                    a, b, a2, b2 = iu / nu, iv / nv, (iu + 1) / nu, (iv + 1) / nv
                    colour = img.getpixel((int(u0 * k + iu * (u1 - u0) / abs(u1 - u0 or 1)), int(v0 * k + iv)))
                    out.append((face_corners(side, (x0, y0, z0), (x1, y1, z1), a, b, a2, b2), colour, side,
                                key in ('screen', 'led', 'emitter') and 'on' in textures[key]))
    return out


def face_corners(side, lo, hi, a, b, a2, b2):
    """Corners of the (a..a2, b..b2) part of a face, u across and v down as Minecraft maps them."""
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    lx, ly, lz = lambda t: x0 + (x1 - x0) * t, lambda t: y1 - (y1 - y0) * t, lambda t: z0 + (z1 - z0) * t
    if side == 'up':
        return [(lx(a), y1, lz(b)), (lx(a2), y1, lz(b)), (lx(a2), y1, lz(b2)), (lx(a), y1, lz(b2))]
    if side == 'down':
        return [(lx(a), y0, lz(1 - b)), (lx(a2), y0, lz(1 - b)), (lx(a2), y0, lz(1 - b2)), (lx(a), y0, lz(1 - b2))]
    if side == 'north':
        return [(lx(1 - a), ly(b), z0), (lx(1 - a2), ly(b), z0), (lx(1 - a2), ly(b2), z0), (lx(1 - a), ly(b2), z0)]
    if side == 'south':
        return [(lx(a), ly(b), z1), (lx(a2), ly(b), z1), (lx(a2), ly(b2), z1), (lx(a), ly(b2), z1)]
    if side == 'west':
        return [(x0, ly(b), lz(a)), (x0, ly(b), lz(a2)), (x0, ly(b2), lz(a2)), (x0, ly(b2), lz(a))]
    return [(x1, ly(b), lz(1 - a)), (x1, ly(b), lz(1 - a2)), (x1, ly(b2), lz(1 - a2)), (x1, ly(b2), lz(1 - a))]


def box_quads(lo, hi, colour):
    """A plain box in model units, one quad a face (the arm and hand)."""
    return [(face_corners(s, lo, hi, 0, 0, 1, 1), colour, s, False) for s in SHADE]


def pose(quads, pitch, yaw, roll, centre=(8, 6, 9)):
    def rot(p, origin=centre):
        x, y, z = (p[i] - origin[i] for i in range(3))
        a = math.radians(pitch)
        y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
        a = math.radians(yaw)
        x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
        a = math.radians(roll)
        x, y = x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a)
        return x, y, z
    return [([rot(p) for p in pts], colour, side, glow, rot(NORMAL[side], (0, 0, 0))) for pts, colour, side, glow in quads]


def draw(im, quads, origin, scale, light=0.45, eye=70):
    """Perspective from a camera eye texels behind the picture plane; far quads first, back faces dropped."""
    d = ImageDraw.Draw(im)

    def proj(p):
        f = eye / (eye - p[2])
        return origin[0] + p[0] * scale * f, origin[1] - p[1] * scale * f

    for pts, colour, side, glow, normal in sorted(quads, key=lambda q: sum(p[2] for p in q[0]) / 4):
        centre = [sum(p[i] for p in pts) / 4 for i in range(3)]
        to_eye = (-centre[0], -centre[1], eye - centre[2])
        if sum(a * b for a, b in zip(normal, to_eye)) <= 0:
            continue
        poly = [proj(p) for p in pts]
        rgb = colour if glow else mul(colour, SHADE[side] * light)
        d.polygon(poly, fill=rgb, outline=rgb)


# ---------------------------------------------------------------- first person

W, H = 854, 480


def cave():
    im = Image.new('RGB', (W, H))
    rock = tex('deepslate')
    for y in range(H):
        for x in range(W):
            k = 0.10 + 0.10 * min(1, (abs(x - W / 2) / (W / 2)) ** 1.5 + (abs(y - H / 2) / (H / 2)) ** 1.5)
            im.putpixel((x, y), mul(rock.getpixel(((x // 6) % 16, (y // 6) % 16)), k))
    return im


def hud_chrome(im):
    """Crosshair and hotbar at GUI scale 2, tracker selected."""
    d = ImageDraw.Draw(im)
    d.rectangle((W // 2 - 1, H // 2 - 9, W // 2, H // 2 + 8), fill=(220, 220, 220))
    d.rectangle((W // 2 - 9, H // 2 - 1, W // 2 + 8, H // 2), fill=(220, 220, 220))
    hx, hy = W // 2 - 182, H - 44
    d.rectangle((hx, hy, hx + 363, hy + 43), fill=(40, 40, 40), outline=(90, 90, 90), width=2)
    for i in range(9):
        d.rectangle((hx + 2 + i * 40, hy + 2, hx + 41 + i * 40, hy + 41), outline=(70, 70, 70), width=2)
    d.rectangle((hx, hy, hx + 43, hy + 43), outline=(230, 230, 230), width=2)


SLEEVE, SKIN = C['sleeve'], C['skin']


def one_hand(age, **kw):
    """Option A: right hand, raised to the lower right, screen tipped up toward the eye; the rest of the view stays clear."""
    im = cave()
    q = model_quads('proximity_tracker_on_body', screen_face(age, **kw))
    q += box_quads((5.5, -14, 8), (10.5, -1, 13), SLEEVE)        # forearm under the grip
    q += box_quads((5.5, -1.5, 7.5), (10.5, 4.5, 13.5), SKIN)    # fist round the grip
    draw(im, pose(q, pitch=62, yaw=-12, roll=-8), (W - 245, H - 190), 15)
    hud_chrome(im)
    return im


def two_hands(age, **kw):
    """Option B: both hands, held low in the middle like a map, screen square to the eye."""
    im = cave()
    q = model_quads('proximity_tracker_on_body', screen_face(age, **kw))
    q += box_quads((1, 3, 9), (4, 8, 14), SKIN) + box_quads((0.5, -12, 9.5), (4, 3, 14), SLEEVE)
    q += box_quads((12, 3, 9), (15, 8, 14), SKIN) + box_quads((12, -12, 9.5), (15.5, 3, 14), SLEEVE)
    draw(im, pose(q, pitch=72, yaw=0, roll=0), (W // 2, H - 150), 15)
    hud_chrome(im)
    return im


# ---------------------------------------------------------------- sheets

def sheet_in_hand():
    out = Image.new('RGB', (1760, 1140), C['bg'])
    label(out, (10, 8), 'IN THE HAND: no floating panel. The screen lives on the held tracker\'s glass (6 x 9 texels, 8 screen '
                        'pixels a texel). 854 x 480 window, GUI scale 2, 3 ticks after a ping: the wave has passed the nearest dot.')
    label(out, (10, 34), 'A: one hand, raised lower right, screen tipped toward you')
    out.paste(one_hand(6), (10, 52))
    label(out, (890, 34), 'B: both hands, low in the middle like a map, screen square on')
    out.paste(two_hands(6), (890, 52))
    label(out, (10, 548), 'Close-up of A at 3x the window (what a 2560 x 1440 screen shows at about 1.5x)')
    a = one_hand(6).crop((W - 470, H - 420, W, H - 46))
    out.paste(scaled(a, 2), (10, 566))
    label(out, (980, 548), 'Third person and in the item frame: the same live screen, small')
    q = model_quads('proximity_tracker_on_body', screen_face(6))
    third = Image.new('RGB', (300, 260), mul(C['bg'], 0.8))
    draw(third, pose(q, pitch=35, yaw=35, roll=0), (150, 140), 11, light=0.9)
    out.paste(third, (980, 566))
    label(out, (980, 836), 'The screen switched off or with no cell charge stays the plain glass it is today.')
    return out


def sheet_wave():
    out = Image.new('RGB', (1560, 1060), C['bg'])
    label(out, (10, 8), 'THE PING WAVE, the glass and bezel at screen pixels x3. Every 2 s a wave leaves the apex and crosses the 32 blocks in 0.8 s '
                        '(2 blocks a tick); each dot lights white as the wave reaches it, then fades until the next ping.')
    label(out, (10, 24), 'Sound: the ping as the wave leaves; the return beep when the wave reaches the nearest dot, '
                        'so a closer mover answers sooner (and higher, as now). Readout fills in as the wave passes.')
    x = 10
    frames = ((0, 'tick 0: ping, wave leaves'), (4, 'tick 4: wave at 8 m;', '7 m dot lights, return beep'),
              (10, 'tick 10: wave at 20 m;', 'ABOVE dot lights'), (14, 'tick 14: wave at 28 m;', 'the last dot'),
              (24, 'tick 24: fading'), (38, 'tick 38: before the next ping'))
    for age, *name in frames:
        p = scaled(screen_face(age), 3)
        for i, line in enumerate(name):
            label(out, (x, 46 + 12 * i), line)
        out.paste(p, (x, 76))
        x += p.width + 40
    y = 76 + 11 * PX * 3 + 30
    for x, lines, face in (
            (10, ('Near a Stillpoint or Aggregate:', 'half the dots never light;', 'the picture shakes a pixel a tick.'),
             screen_face(16, blips=[(-30, 7, 0), (-40, 27, 0)], jitter=1)),
            (282, ('No mover: the wave crosses', 'an empty fan; no return beep,', 'readout --.'), screen_face(16, blips=[])),
            (554, ('Height: an amber chevron, up for', 'ABOVE and down for BELOW,', 'replaces the words, which no longer fit.'),
             screen_face(16, blips=[(-25, 12, 1), (30, 20, -1)]))):
        for i, line in enumerate(lines):
            label(out, (x, y + 12 * i), line)
        out.paste(scaled(face, 3), (x, y + 40))
    return out.crop((0, 0, 1560, y + 40 + 11 * PX * 3 + 10))


def main():
    for name, fn in (('in-hand', sheet_in_hand), ('wave', sheet_wave)):
        path = HERE / f'mockup-{name}.png'
        fn().save(path)
        print(path)


if __name__ == '__main__':
    main()
