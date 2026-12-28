"""The Sweep Turret's screen and its boot, drawn in GUI pixels with the game's own font, then scaled up whole."""
import io
import math
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

GUI = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/frozendawn/textures/gui'
JAR = Path.home() / 'Library/Application Support/minecraft/versions/1.21.1/1.21.1.jar'
W, H, S = 300, 222, 3
SHEET = Image.open(GUI / 'orsa_logo_boot_sheet.png').convert('RGBA')
FONT = Image.open(io.BytesIO(zipfile.ZipFile(JAR).read('assets/minecraft/textures/font/ascii.png'))).convert('RGBA')

EDGE, HULL, PLATE, WELL = (0x0b, 0x0d, 0x09), (0x2b, 0x30, 0x22), (0x1c, 0x20, 0x17), (0x0d, 0x10, 0x0b)
LIP, SEAM = (0x4a, 0x52, 0x3a), (0x14, 0x17, 0x10)
INK, MUTED, DIM = (0xe6, 0xe2, 0xcc), (0x9a, 0x9e, 0x82), (0x5a, 0x60, 0x4a)
YELLOW, AMBER, RED, GREEN = (0xe3, 0xc0, 0x3e), (0xf0, 0x9a, 0x3c), (0xff, 0x52, 0x3c), (0x9c, 0xc4, 0x6a)
STEM = set("TIVYWMNXKZ17/-. ")                                             # letters a stencil has no bridge to cut through


def glyph(ch):
    i = ord(ch)
    g = FONT.crop((i % 16 * 8, i // 16 * 8, i % 16 * 8 + 8, i // 16 * 8 + 8)).getchannel('A')
    box = g.getbbox()
    return g, (box[2] + 1 if box else 4)


def width(s, big=1):
    return sum(glyph(c)[1] for c in s) * big - big


def text(im, x, y, s, rgb, big=1, stencil=False, right=False, centre=False):
    """Vanilla text. Big text can be cut like a stencil, with a bridge down the middle of each closed letter."""
    x -= width(s, big) if right else width(s, big) // 2 if centre else 0
    for c in s:
        g, w = glyph(c)
        if big > 1:
            g = g.resize((8 * big, 8 * big), Image.NEAREST)
        if stencil and c not in STEM:
            mid = (w - 1) * big // 2
            ImageDraw.Draw(g).rectangle((mid - (big > 2), 0, mid, 8 * big), fill=0)
        im.paste(rgb, (x, y), g)
        x += w * big
    return x


def hazard(d, x0, y0, x1, y1, a=YELLOW, b=(0x16, 0x16, 0x12), step=6, shift=0):
    for y in range(y0, y1):
        for x in range(x0, x1):
            d.point((x, y), a if ((x + y + shift) // step) % 2 else b)


def plate(d, x0, y0, x1, y1, fill=PLATE, sunk=False):
    d.rectangle((x0, y0, x1, y1), fill=fill)
    top, low = (SEAM, LIP) if sunk else (LIP, SEAM)
    d.line((x0, y0, x1, y0), top); d.line((x0, y0, x0, y1), top)
    d.line((x0, y1, x1, y1), low); d.line((x1, y0, x1, y1), low)


def rivet(d, x, y):
    d.rectangle((x, y, x + 2, y + 2), fill=LIP)
    d.point((x + 2, y + 2), SEAM); d.point((x, y), MUTED)


def button(im, x, y, w, label, on=False, rgb=YELLOW, h=14, dead=False):
    d = ImageDraw.Draw(im)
    plate(d, x, y, x + w - 1, y + h - 1, tuple(c // 4 + 8 for c in rgb) if on else HULL, on)
    if on:
        d.rectangle((x, y, x + w - 1, y + h - 1), outline=rgb)
    text(im, x + w // 2, y + (h - 7) // 2, label, DIM if dead else rgb if on else INK, centre=True)


def bar(im, x, y, w, part, rgb, marks=(), n=24, over=0):
    """A row of cells, lit from the left; the last `over` cells are the red past the safe limit."""
    d = ImageDraw.Draw(im)
    plate(d, x, y, x + w, y + 8, WELL, True)
    cell = (w - 2) / n
    for i in range(n):
        a, b = x + 2 + round(i * cell), x + round((i + 1) * cell)
        hot = i >= n - over
        lit = i < round(part * n)
        c = (RED if hot else rgb) if lit else (0x3a, 0x18, 0x12) if hot else (0x20, 0x25, 0x1a)
        d.rectangle((a, y + 2, b, y + 6), fill=c)


def disc(d, cx, cy, r, rgb, fill=None):
    """A blocky ring, one pixel wide."""
    for y in range(-r, r + 1):
        for x in range(-r, r + 1):
            q = math.hypot(x, y)
            if q <= r + .3 and fill and q < r - .6:
                d.point((cx + x, cy + y), fill)
            if abs(q - r) < .55:
                d.point((cx + x, cy + y), rgb)


def dial(im, cx, cy, r, dots=(), target=None, arc=45, facing=0, on=True, beam=None, fixed=False):
    """From above, north up. The arc is what the gun covers; a dot is anything the trackers saw move."""
    d = ImageDraw.Draw(im)
    dim = (0x3a, 0x42, 0x2c) if on else (0x26, 0x2a, 0x20)
    disc(d, cx, cy, r, LIP, WELL)
    if on and not fixed:
        for y in range(-r, r + 1):
            for x in range(-r, r + 1):
                q = math.hypot(x, y)
                a = (math.degrees(math.atan2(x, -y)) - facing + 180) % 360 - 180
                if q < r - 1 and abs(a) <= arc and (x + y) % 2 == 0:
                    d.point((cx + x, cy + y), (0x35, 0x3c, 0x20))
    for k in (r // 3, 2 * r // 3):
        disc(d, cx, cy, k, dim)
    d.line((cx - r + 1, cy, cx + r - 1, cy), dim); d.line((cx, cy - r + 1, cx, cy + r - 1), dim)
    ends = lambda a, q: (cx + round(math.sin(math.radians(a)) * q), cy - round(math.cos(math.radians(a)) * q))
    edge = YELLOW if on else DIM
    if fixed:
        for q in range(6, r - 1, 1 if beam else 4):
            x, y = ends(facing, q)
            d.rectangle((x, y, x + (0 if beam else 1), y), fill=RED)
        x, y = ends(facing, r - 8)
        d.rectangle((x - 4, y - 4, x + 4, y + 4), outline=RED)
        d.line((x - 6, y, x + 6, y), RED); d.line((x, y - 6, x, y + 6), RED)
    elif arc < 180:
        d.line((*ends(facing - arc, 5), *ends(facing - arc, r - 1)), edge)
        d.line((*ends(facing + arc, 5), *ends(facing + arc, r - 1)), edge)
    for i, (a, q) in enumerate(dots):
        x, y = ends(a, q * r)
        if i == target:
            if beam:
                for k in range(6, round(q * r) - 6, 7):
                    d.line((*ends(a, k), *ends(a, k + 3)), RED)
            d.rectangle((x - 1, y - 1, x + 1, y + 1), fill=INK)
            for sx in (-1, 1):
                for sy in (-1, 1):
                    d.line((x + sx * 5, y + sy * 5, x + sx * 3, y + sy * 5), RED)
                    d.line((x + sx * 5, y + sy * 5, x + sx * 5, y + sy * 3), RED)
        else:
            d.rectangle((x - 1, y - 1, x + 1, y + 1), fill=AMBER)
    d.rectangle((cx - 2, cy - 2, cx + 2, cy + 2), fill=INK if on else DIM)
    text(im, cx + 1, cy - r + 3, 'N', MUTED if on else DIM, centre=True)


# The gun has no word for a monster: whatever it shoots is a civilian with no seat. The launch manifest in the blast pit counts
# "2,184 cleared, 713 holdovers", and those are the words this screen uses.
STATES = {
    'watching': dict(word='WATCHING', rgb=GREEN, line='Nothing in the arc.', heat=.04, drawn='2 kW', dots=[(-120, .5), (95, .75)]),
    'firing': dict(word='FIRING', rgb=RED, line='Civilian, not cleared.', heat=.46, drawn='40 kW', need='40 kW', beam=True, target=0,
                   dots=[(38, .62), (62, .8), (-120, .5)], kills=18),
    'overheated': dict(word='OVERHEAT', rgb=AMBER, line='Locked for 4 seconds.', heat=1, drawn='0 kW', dots=[(38, .4), (62, .6)]),
    'unpowered': dict(word='NO POWER', rgb=AMBER, line='Needs 2 kW. Gets 0.', heat=0, drawn='0 kW', on=False),
    'fixed': dict(word='FIXED AIM', rgb=YELLOW, line='No Wall Tracker near.', heat=.04, drawn='2 kW', fixed=True),
    'override': dict(word='FIRING', rgb=RED, line='The gun is burning up.', heat=1, drawn='40 kW', need='40 kW', beam=True, target=0,
                     dots=[(38, .62), (62, .8), (20, .9)], kills=31, cutoff=False, wear=.38, past=.6),
    'modules': dict(word='WATCHING', rgb=GREEN, line='Nothing in the arc.', heat=.04, drawn='2 kW', arc=90, dots=[(-120, .5), (150, .7)],
                    slots=('beam', 'beam', 'mount')),
}


def icon(d, x, y, kind):
    """Each module's part, as it looks on the gun."""
    if kind == 'beam':
        d.rectangle((x + 2, y + 5, x + 13, y + 10), fill=(0x3c, 0x42, 0x4a)); d.rectangle((x + 2, y + 7, x + 13, y + 8), fill=AMBER)
        for k in (4, 8, 12):
            d.rectangle((x + k, y + 3, x + k + 1, y + 12), fill=(0x9a, 0x5c, 0x34))
    elif kind == 'sensor':
        d.rectangle((x + 4, y + 3, x + 11, y + 12), fill=(0x3c, 0x42, 0x4a)); d.rectangle((x + 6, y + 5, x + 9, y + 8), fill=(0x6a, 0xd0, 0xe0))
    else:
        disc(d, x + 7, y + 7, 6, YELLOW); disc(d, x + 7, y + 7, 3, (0x7a, 0x80, 0x88))


def screen(name, tick=0):
    st = dict(on=True, need='2 kW', kills=17, cutoff=True, wear=1.0, arc=45, slots=None, air=-62, run=12, past=0)
    st.update(STATES[name])
    on = st['on']
    im = Image.new('RGB', (W, H), EDGE)
    d = ImageDraw.Draw(im)
    plate(d, 1, 1, W - 2, H - 2, HULL)
    for x, y in ((4, 4), (W - 7, 4), (4, H - 7), (W - 7, H - 7)):
        rivet(d, x, y)
    text(im, 12, 5, 'ST-9', YELLOW, 2, True)
    text(im, 64, 5, 'SWEEP TURRET', INK)
    text(im, 64, 14, 'ORSA Civilian Control', MUTED)
    text(im, W - 12, 5, 'HOLDOVERS', MUTED, right=True)
    text(im, W - 12, 14, f'{st["kills"]:04d}', INK, right=True)
    hazard(d, 2, 25, W - 2, 29)

    # Left: the dial and what the gun is doing.
    plate(d, 6, 34, 134, 215, PLATE, True)
    dial(im, 70, 94, 54, st.get('dots', ()), st.get('target'), st['arc'], 45, on, st.get('beam'), st.get('fixed'))
    lit = tick % 10 < 6 or name not in ('overheated', 'override')
    d.rectangle((10, 154, 130, 171), fill=tuple(c // 5 for c in st['rgb']))
    d.rectangle((10, 154, 130, 171), outline=st['rgb'] if lit else DIM)
    big = 2 if width(st['word'], 2) < 118 else 1
    text(im, 71, 156 if big == 2 else 159, st['word'], st['rgb'], big, True, centre=True)
    text(im, 70, 176, st['line'], INK if on else MUTED, centre=True)
    button(im, 10, 189, 20, '<'); button(im, 110, 189, 20, '>')
    text(im, 70, 188, 'Facing', MUTED, centre=True); text(im, 70, 198, '045 NE', INK, centre=True)

    # Right: the switches, then the gun's own state.
    x, w = 140, 154
    plate(d, x, 34, x + w, 215, PLATE, True)
    hazard(d, x + 4, 38, x + 72, 58, step=4)
    button(im, x + 7, 41, 63, 'ARMED', True, RED)
    button(im, x + 76, 38, 74, 'Show range', h=20)
    text(im, x + 5, 63, 'Aim at', MUTED)
    dead = st.get('fixed', False)
    for i, m in enumerate(('Closest', 'First seen', 'Biggest', 'Stunned')):
        button(im, x + 4 + i % 2 * 74, 73 + i // 2 * 15, 72, m, i == 0 and not dead, dead=dead)

    def row(y, label, value, rgb=INK):
        text(im, x + 5, y, label, MUTED); text(im, x + w - 4, y, value, rgb, right=True)

    hot = st['heat'] > .7
    row(108, 'Heat', f'{st["past"] * 100:.0f}% past limit' if st['past'] else f'{st["run"]} s of fire',
        RED if st['past'] else INK)
    bar(im, x + 5, 118, w - 10, .8 * st['heat'] + .2 * st['past'], AMBER if hot else YELLOW, over=5)
    row(131, 'Barrel', f'{st["wear"] * 100:.0f}%', RED if st['wear'] < .5 else INK)
    bar(im, x + 5, 141, w - 10, st['wear'], GREEN if st['wear'] > .5 else RED)
    text(im, x + 5, 157, 'Heat cutoff', MUTED)
    button(im, x + 76, 153, 74, 'ON' if st['cutoff'] else 'OFF', True, GREEN if st['cutoff'] else RED)
    if not st['cutoff']:
        hazard(d, x + 70, 153, x + 74, 167, RED, step=3)
    row(173, 'Power', f'{st["drawn"]} of {st["need"]}', INK if on else AMBER)
    row(184, 'Cooling', f'Air, {st["air"]}\xf8C')                                          # the font's sheet keeps its degree sign at F8
    if st['slots']:
        text(im, x + 5, 196, 'Modules', MUTED); text(im, x + 5, 205, 'Beam II, Mount I', INK)
        for i, k in enumerate(st['slots']):
            sx = x + 95 + i * 19
            plate(d, sx, 196, sx + 17, 213, WELL, True); icon(d, sx + 1, 197, k)
    return im


# ---------------------------------------------------------------- the boot

ITEMS = GUI.parent / 'item'
MODULES = (('beam', 'Beam', ('10 damage a second', '12 a second, through packed ice')),
           ('sensor', 'Sensors', ('20 blocks', '20 blocks, 10 second lock')), ('mount', 'Mount', ('180 degree arc', 'Full circle')))


def item(im, x, y, kind, n=1):
    """A module's icon, with its count; none of it is a dim outline."""
    t = Image.open(ITEMS / f'turret_{kind}_module.png').convert('RGBA').crop((0, 0, 16, 16))
    im.paste(t, (x, y), t)
    if n == 0:
        im.paste(Image.blend(im.crop((x, y, x + 16, y + 16)), Image.new('RGB', (16, 16), WELL), .75), (x, y))
    if n > 1:
        text(im, x + 18, y + 10, str(n), (0x3e,) * 3, right=True)
        text(im, x + 17, y + 9, str(n), (0xff,) * 3, right=True)


def page(tiers, carried=()):
    """The modules page: what each slot does now, over the player's own slots."""
    im = screen('watching')
    d = ImageDraw.Draw(im)
    d.rectangle((3, 30, W - 4, H - 3), fill=HULL)
    for x in (4, W - 7): rivet(d, x, H - 7)
    plate(d, 6, 34, 294, 120, PLATE, True)
    plate(d, 6, 124, 294, 215, PLATE, True)
    text(im, 12, 41, 'Modules', YELLOW)
    text(im, 58, 41, 'Two of a kind make tier II', MUTED)
    button(im, 248, 37, 42, 'Back')
    for i, (kind, name, does) in enumerate(MODULES):
        y, t = 55 + i * 21, tiers[i]
        plate(d, 12, y, 29, y + 17, WELL, True)
        item(im, 13, y + 1, kind, t)
        text(im, 35, y + 1, name + (' ' + 'I' * t if t else ''), INK if t else DIM)
        text(im, 35, y + 10, does[t - 1] if t else 'Empty', MUTED if t else DIM)
        for p in range(2):
            d.rectangle((272 + p * 9, y + 5, 278 + p * 9, y + 11), fill=YELLOW if p < t else (0x20, 0x25, 0x1a), outline=LIP)
    text(im, 69, 126, 'Inventory', MUTED)
    for r in range(4):
        for c in range(9):
            x, y = 69 + c * 18, 136 + r * 18 + (4 if r == 3 else 0)
            plate(d, x - 1, y - 1, x + 16, y + 16, WELL, True)
            if r == 3 and c < len(carried): item(im, x, y, *carried[c])
    return im


LINES = (('PASS', 'BREECH INTERLOCK CLOSED'), ('PASS', 'PLASMA COIL ... 40 KW'), ('PASS', 'ORSA FIRE CONTROL v9.1.3-FRZN'),
         ('PASS', 'BEARING RING ZEROED'), ('PASS', 'BADGE READER ONLINE'), ('PASS', 'WALL TRACKER LINKED'),
         ('ARMED', 'WEAPON IS LIVE'))
STAMP, OPEN, DONE = 52, 60, 72                                              # ticks: the stencil lands, the doors part, the screen is up


def ease(t):
    t = max(0, min(1, t))
    return t * t * (3 - 2 * t)


def shutters(tick, tracker=True, armed=True):
    """The closed doors, and what the gun prints across them while it starts."""
    im = Image.new('RGB', (W, H), EDGE)
    d = ImageDraw.Draw(im)
    plate(d, 1, 1, W - 2, H - 2, PLATE)
    for y in range(12, H - 8, 18):
        d.line((3, y, W - 4, y), SEAM); d.line((3, y + 1, W - 4, y + 1), (0x24, 0x29, 0x1c))
    hazard(d, 2, 2, W - 2, 10); hazard(d, 2, H - 10, W - 2, H - 2)
    d.rectangle((14, 78, W - 15, 180), fill=WELL, outline=LIP)
    # Sights close in on the logo as it spins up.
    q = 46 - round(18 * ease((tick - 2) / 14))
    c = YELLOW if tick < 16 else RED if armed else GREEN
    for sx in (-1, 1):
        for sy in (-1, 1):
            x, y = W // 2 + sx * q, 44 + sy * q
            if y > 11:
                d.line((x, y, x - sx * 7, y), c); d.line((x, y, x, y - sy * 7), c)
    if tick >= 16:
        for a, b in ((-1, 0), (1, 0)):
            d.line((W // 2 + a * 34, 44, W // 2 + a * 60, 44), c)
    text(im, 14, 24, 'ORSA', INK, 2, True); text(im, 14, 42, 'CIVILIAN', YELLOW); text(im, 14, 52, 'CONTROL', YELLOW)
    text(im, W - 14, 24, 'ST-9', INK, 2, True, right=True); text(im, W - 14, 42, 'SWEEP', YELLOW, right=True); text(im, W - 14, 52, 'TURRET', YELLOW, right=True)
    for i, (tag, line) in enumerate(LINES):
        at = 5 + i * 6
        if tick < at:
            break
        if not tracker and i == 5:
            tag, line = 'WARN', 'NO WALL TRACKER. AIM IS FIXED'
        if not armed and i == 6:
            tag, line = 'SAFE', 'WEAPON IS SAFE. ARM TO FIRE'
        rgb = {'PASS': GREEN, 'SAFE': GREEN, 'WARN': AMBER, 'ARMED': RED}[tag]
        if tick == at:
            d.rectangle((18, 82 + i * 11, W - 19, 91 + i * 11), fill=tuple(k // 3 for k in rgb))
        text(im, 22, 83 + i * 11, '[', rgb); text(im, 45, 83 + i * 11, tag, rgb, centre=True); text(im, 66, 83 + i * 11, ']', rgb)
        text(im, 76, 83 + i * 11, line[:max(1, (tick - at + 1) * 14)], INK if tag == 'PASS' else rgb)
    rounds = round(20 * max(0, min(1, (tick - 4) / (STAMP - 6))))
    for i in range(20):                                                     # charge, one cell at a time
        x = 22 + i * 13
        d.rectangle((x, 166, x + 9, 174), fill=(RED if i > 16 else YELLOW) if i < rounds else (0x20, 0x25, 0x1a))
    if tick >= STAMP:
        big = 4 if tick == STAMP else 3
        y = 190 - (big - 3) * 4
        text(im, W // 2, y - 1, 'ARMED' if armed else 'SAFE', RED if armed else GREEN, big, True, centre=True)
    return im


def boot(tick, tracker=True, armed=True):
    """One frame, already scaled, since the game filters the logo and nothing else."""
    if tick >= DONE:
        return screen('watching' if tracker else 'fixed', tick).resize((W * S, H * S), Image.NEAREST)
    doors = shutters(tick, tracker, armed).resize((W * S, H * S), Image.NEAREST)
    size = round(48 * S * ease((tick - 1) / 8))
    if size:
        i = int(tick / 22 * 64) % 64
        logo = SHEET.crop((i % 32 * 208, i // 32 * 208, i % 32 * 208 + 208, i // 32 * 208 + 208)).resize((size, size), Image.LANCZOS)
        doors.paste(logo, (W * S // 2 - size // 2, 44 * S - size // 2), logo)
    if tick < 3:                                                            # the tube catching
        doors = Image.blend(Image.new('RGB', doors.size, EDGE), doors, (.25, .7, .45)[tick])
    if tick < OPEN:
        return doors
    slide = round(W * S / 2 * ease((tick - OPEN) / (DONE - OPEN)))
    out = screen('watching' if tracker else 'fixed', tick).resize((W * S, H * S), Image.NEAREST)
    half = W * S // 2
    out.paste(doors.crop((slide, 0, half, H * S)), (0, 0))
    out.paste(doors.crop((half, 0, W * S - slide, H * S)), (half + slide, 0))
    if 0 < slide < half:                                                    # the doors' toothed lips
        d = ImageDraw.Draw(out)
        for x in (half - slide - 4 * S, half + slide):
            d.rectangle((x, 0, x + 4 * S - 1, H * S), fill=HULL)
            for y in range(0, H * S, 12 * S):
                d.rectangle((x, y, x + 4 * S - 1, y + 6 * S - 1), fill=YELLOW)
    return out
