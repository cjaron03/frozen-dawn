#!/usr/bin/env python3
"""Write the descent's structure templates (CH-44, CH-45) from one layout per piece.

Every piece is a solid box carved from a readable layout: its room, its stair down from the piece above, its
hole down to the piece below, and its dressing. The output is the same bytes on every run.

The route is one straight stair line per joint. It runs down one block per block along x, needs three blocks of
air above every step (Minecraft cannot walk down a step with less), and crosses the joint where the upper
piece's exit (the hole in its floor) sits directly above the lower piece's entry (the top of its stair).

Pieces are drawn in one frame (arrive going east along the north row, leave going west along the south row);
every other piece is turned half a turn, so the stack switches back and stays compact.

    python3 tools/generate_descent_templates.py           # write the templates
    python3 tools/generate_descent_templates.py --check   # exit 1 if a committed template is stale
    python3 tools/generate_descent_templates.py --layout  # print the layout table for DescentLayout
"""
import argparse
import gzip
import io
import random
import struct
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parents[1]/'src'/'main'/'resources'/'data'/'frozendawn'/'structure'/'descent'
DATA_VERSION = 3955  # 1.21.1
AIR = 'minecraft:air'

# --- a small NBT writer -------------------------------------------------------


class Byte(int):
    pass


class Int(int):
    pass


class Double(float):
    pass


class TagList(list):
    def __init__(self, kind, items):
        super().__init__(items)
        self.kind = kind


def _kind(value):
    if isinstance(value, Byte):
        return 1
    if isinstance(value, Int):
        return 3
    if isinstance(value, Double):
        return 6
    if isinstance(value, str):
        return 8
    if isinstance(value, TagList):
        return 9
    if isinstance(value, dict):
        return 10
    raise TypeError(value)


def _utf(text):
    raw = text.encode('utf-8')
    return struct.pack('>H', len(raw))+raw


def _payload(value):
    kind = _kind(value)
    if kind == 1:
        return struct.pack('>b', value)
    if kind == 3:
        return struct.pack('>i', value)
    if kind == 6:
        return struct.pack('>d', value)
    if kind == 8:
        return _utf(value)
    if kind == 9:
        return struct.pack('>bi', value.kind if value else 0, len(value))+b''.join(_payload(v) for v in value)
    out = b''
    for key, item in value.items():
        out += struct.pack('>b', _kind(item))+_utf(key)+_payload(item)
    return out+b'\x00'


def nbt_bytes(root):
    raw = b'\x0a'+_utf('')+_payload(root)
    buffer = io.BytesIO()
    with gzip.GzipFile(filename='', mode='wb', fileobj=buffer, mtime=0) as stream:
        stream.write(raw)
    return buffer.getvalue()


# --- block states -------------------------------------------------------------

def parse(state):
    if '[' not in state:
        return state, {}
    name, rest = state[:-1].split('[', 1)
    return name, dict(kv.split('=') for kv in rest.split(','))


def fmt(name, props):
    return name if not props else name+'['+','.join(f'{k}={v}' for k, v in sorted(props.items()))+']'


TURN = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
FACING_2D = {'south': 0, 'west': 1, 'north': 2, 'east': 3}
CCW = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}
STEP = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}


def turned(state):
    name, props = parse(state)
    if 'facing' in props and props['facing'] in TURN:
        props['facing'] = TURN[props['facing']]
    return fmt(name, props)


# Blocks the player stands among; a template lists the solid ones first, as vanilla saves them.
NON_FULL = ('stairs', 'slab', 'candle', 'campfire', 'fence', 'pointed_dripstone', 'carpet', 'descent_', 'lantern',
            'trapdoor', 'button', 'pressure_plate', 'ladder', 'cobweb')


def is_full(state):
    name = parse(state)[0]
    return name != AIR and not any(part in name for part in NON_FULL)


# --- a piece --------------------------------------------------------------------

class Piece:
    def __init__(self, name, size, fill):
        self.name = name
        self.size = size
        self.blocks = {}
        self.paintings = []
        self.entry = None
        self.exit = None
        self.route = []  # the feet positions of the stair line, for the mockups
        X, Y, Z = size
        for x in range(X):
            for y in range(Y):
                for z in range(Z):
                    self.blocks[(x, y, z)] = fill(x, y, z) if callable(fill) else fill

    def inside(self, x, y, z):
        X, Y, Z = self.size
        return 0 <= x < X and 0 <= y < Y and 0 <= z < Z

    def set(self, x, y, z, state):
        if not self.inside(x, y, z):
            raise ValueError(f'{self.name}: {(x, y, z)} is outside {self.size}')
        self.blocks[(x, y, z)] = state

    def get(self, x, y, z):
        return self.blocks[(x, y, z)]

    def fill(self, a, b, state):
        for x in range(min(a[0], b[0]), max(a[0], b[0])+1):
            for y in range(min(a[1], b[1]), max(a[1], b[1])+1):
                for z in range(min(a[2], b[2]), max(a[2], b[2])+1):
                    self.set(x, y, z, state(x, y, z) if callable(state) else state)

    def painting(self, variant, facing, low, width, height):
        """A painting hung in the air blocks from ``low`` (its lowest, left-most tile seen from the room)."""
        self.paintings.append((variant, facing, low, width, height))

    def painting_tiles(self, facing, low, width, height):
        dx, dz = STEP[CCW[facing]]
        return [(low[0]+dx*i, low[1]+j, low[2]+dz*i) for i in range(width) for j in range(height)]

    # The stair line: feet at f(k) = (x0 + k*dx, y0 - k, z), with three blocks of air above each step.
    def stair_line(self, through, facing, step, ks):
        dx, _ = STEP[facing]
        x0, y0, z = through
        for k in ks:
            fx, fy = x0+k*dx, y0-k
            if self.inside(fx, fy, z):
                self.route.append((fx, fy, z))
            for dy in (0, 1, 2):
                if self.inside(fx, fy+dy, z):
                    self.set(fx, fy+dy, z, AIR)
        for k in ks:
            fx, fy = x0+k*dx, y0-k
            if k != ks[-1] and self.inside(fx, fy-1, z):
                self.set(fx, fy-1, z, step(fx, fy-1, z))

    def arrive(self, entry, facing, step, floor_y=0, under=None):
        """The stair from the piece above: it comes in at ``entry`` (the top layer) and lands on the floor."""
        self.entry = entry
        dx, _ = STEP[facing]
        land = entry[1]-(floor_y+1)
        self.stair_line(entry, facing, step, list(range(-2, land+1)))
        if under:  # fill the space under the steps, so the stair reads as built
            for k in range(-1, land):
                fx, fy = entry[0]+k*dx, entry[1]-k
                for y in range(floor_y+1, fy-1):
                    self.set(fx, y, entry[2], under)

    def leave(self, start, facing, step=None):
        """The stair down to the piece below, from feet at ``start``; its exit is where it leaves the bottom."""
        dx, _ = STEP[facing]
        k_exit = start[1]+1  # feet one below the box
        self.stair_line(start, facing, step or (lambda *a: AIR), list(range(0, k_exit+2)))
        self.exit = (start[0]+k_exit*dx, 0, start[2])

    def turn(self):
        """Half a turn about the vertical axis."""
        X, Y, Z = self.size
        t = lambda p: (X-1-p[0], p[1], Z-1-p[2])
        self.blocks = {t(p): turned(s) for p, s in self.blocks.items()}
        self.paintings = [(v, TURN[f], t(low), w, h) for v, f, low, w, h in self.paintings]
        self.entry = t(self.entry) if self.entry else None
        self.exit = t(self.exit) if self.exit else None
        self.route = [t(r) for r in self.route]
        return self

    # --- output ---------------------------------------------------------------
    def entities(self):
        out = []
        hung = {}
        for variant, facing, low, width, height in self.paintings:
            for tile in self.painting_tiles(facing, low, width, height):
                if tile in hung:  # two paintings in one block knock each other off their walls
                    raise ValueError(f'{self.name}: {variant} shares {tile} with {hung[tile]}')
                hung[tile] = variant
        for variant, facing, low, width, height in self.paintings:
            tiles = self.painting_tiles(facing, low, width, height)
            behind = STEP[TURN[facing]]
            for x, y, z in tiles:
                if self.get(x, y, z) != AIR:
                    raise ValueError(f'{self.name}: {variant} hangs in {self.get(x, y, z)} at {(x, y, z)}')
                if not is_full(self.get(x+behind[0], y, z+behind[1])):
                    raise ValueError(f'{self.name}: {variant} has no wall behind {(x, y, z)}')
            # The attachment block, as Painting.calculateBoundingBox centres a painting on it: tiles run from
            # -(width-1)//2 to width//2 along the counter-clockwise side, and likewise upward.
            dx, dz = STEP[CCW[facing]]
            along = (width-1)//2
            ax, ay, az = low[0]+dx*along, low[1]+(height-1)//2, low[2]+dz*along
            out.append({
                'blockPos': TagList(3, [Int(ax), Int(ay), Int(az)]),
                'nbt': {'facing': Byte(FACING_2D[facing]), 'id': 'minecraft:painting',
                        'TileX': Int(ax), 'TileY': Int(ay), 'TileZ': Int(az),
                        'variant': 'frozendawn:descent/'+variant},
                'pos': TagList(6, [Double(ax+0.5), Double(ay+0.5), Double(az+0.5)]),
            })
        return out

    def nbt(self):
        palette, index, blocks = [], {}, []
        order = sorted(self.blocks.items(), key=lambda item: (not is_full(item[1]), item[0][1], item[0][2], item[0][0]))
        for (x, y, z), state in order:
            if state not in index:
                index[state] = len(palette)
                name, props = parse(state)
                entry = {'Name': name}
                if props:
                    entry['Properties'] = {k: props[k] for k in sorted(props)}
                palette.append(entry)
            blocks.append({'pos': TagList(3, [Int(x), Int(y), Int(z)]), 'state': Int(index[state])})
        X, Y, Z = self.size
        return {'DataVersion': Int(DATA_VERSION), 'blocks': TagList(10, blocks), 'entities': TagList(10, self.entities()),
                'palette': TagList(10, palette), 'size': TagList(3, [Int(X), Int(Y), Int(Z)])}


# --- materials ------------------------------------------------------------------

def stairs(block, facing):
    return f'minecraft:{block}_stairs[facing={facing},half=bottom,shape=straight,waterlogged=false]'


def mix(seed, *weighted):
    """A seeded per-position choice among (state, weight) pairs, the same on every run."""
    def pick(x, y, z):
        rnd = random.Random(f'{seed}:{x}:{y}:{z}')
        total = sum(w for _, w in weighted)
        roll = rnd.uniform(0, total)
        for state, weight in weighted:
            roll -= weight
            if roll <= 0:
                return state
        return weighted[-1][0]
    return pick


def mc(name):
    return 'minecraft:'+name


def fd(name, **props):
    return fmt('frozendawn:'+name, props)


def instrument(name, facing):
    return fd(name, facing=facing, playing='false')


def mark(name, facing):
    return fd(name, facing=facing)


# --- the chamber frame ------------------------------------------------------------
# Interior x 1..X-2, z 1..Z-2, feet 1..H. Arrive going east down the north row (z = 1) from the
# top-west corner, land facing the east wall, where the motif hangs. Leave going west along the south row
# (z = Z-2) through a hole three blocks long in the floor.

def chamber(name, interior, walls, floor, ceiling, step_block, under):
    W, D, H = interior
    X, Y, Z = W+2, H+2, D+2

    def shell(x, y, z):
        if y == 0:
            return floor(x, y, z) if callable(floor) else floor
        if y == Y-1:
            return ceiling(x, y, z) if callable(ceiling) else ceiling
        if x in (0, X-1) or z in (0, Z-1):
            return walls(x, y, z) if callable(walls) else walls
        return AIR
    p = Piece(name, (X, Y, Z), shell)
    p.arrive((2, Y-1, 1), 'east', lambda *a: stairs(step_block, 'west'), under=under)
    p.leave((X-3, 1, Z-2), 'west')
    return p


def motif(p, variant, width, height, y=2):
    """The era's motif on the east wall, centred across the room."""
    X, _, Z = p.size
    z0 = 1+((Z-2)-width)//2
    p.painting(variant, 'west', (X-2, y, z0), width, height)


def eye_mark(p, name):
    """The era's mark, set in the north wall at eye height beside the landing."""
    p.set(p.size[0]-4, 2, 0, mark(name, 'south'))


def mid_z(p):
    return (p.size[2]-1)//2


# --- the pieces -------------------------------------------------------------------

def site():
    # Light-gray concrete, aged: a room on top, a plain stair under its floor down to the house.
    W, D, H, S = 9, 7, 4, 4  # interior, and the stair's depth below the room floor
    X, Z = W+2, D+2
    Y = S+H+2
    concrete = mc('light_gray_concrete')
    p = Piece('site', (X, Y, Z), concrete)
    p.fill((1, S+1, 1), (W, S+H, D), AIR)
    p.leave((1, S+1, 1), 'east', lambda *a: stairs('polished_andesite', 'west'))
    p.entry = (2, S+1, mid_z(p))
    zc = mid_z(p)
    # The seated figure at its desk, facing the slot on the east wall.
    p.set(W-2, S+1, zc, fd('descent_seated_figure', facing='east', half='lower'))
    p.set(W-2, S+2, zc, fd('descent_seated_figure', facing='east', half='upper'))
    p.set(W-1, S+1, zc, mc('smooth_stone_slab[type=top,waterlogged=false]'))
    p.set(W, S+2, zc, fd('descent_slot', facing='west'))
    # The shaft's hole in the ceiling over the south-west corner, clear of the stair and the desk, with a ladder on
    # the west wall from the floor up through it. DescentShaft carries the ladder on to the surface.
    p.shaft = (1, Y-1, D)
    for y in range(S+1, Y):
        p.set(1, y, D, mc('ladder[facing=east,waterlogged=false]'))
    age_site(p, W, D, H, S, zc)
    return p


def age_site(p, W, D, H, S, zc):
    """The owner's pass (2026-12-12): the room has aged. The concrete crumbles in two-block patches to powder and
    tuff; powder, which falls, only where a full block holds it up. Rubble lies along the south and east walls, clear
    of the stair, the ladder, the desk and the hole; cobwebs hang in three ceiling corners and one dripstone tip from
    the ceiling. Still no logos, posters, IDs or lights."""
    concrete = mc('light_gray_concrete')
    patch = mix('site-age', (concrete, 70), (mc('light_gray_concrete_powder'), 18), (mc('tuff'), 12))
    X, Y, Z = p.size
    for y in range(Y):
        for x in range(X):
            for z in range(Z):
                if p.get(x, y, z) != concrete or (x, y, z) == (1, S, D):  # the ladder stands on concrete
                    continue
                state = patch(x//2, y//2, z//2)
                if state == mc('light_gray_concrete_powder') and (y == 0 or not is_full(p.get(x, y-1, z))):
                    state = mc('tuff')
                p.set(x, y, z, state)
    rubble = mix('site-rubble', (None, 72), (mc('gravel'), 14), (mc('cobblestone_slab[type=bottom,waterlogged=false]'), 14))
    edge = [(x, D) for x in range(4, W+1)] + [(W, z) for z in range(2, D) if z != zc]
    for x, z in edge:
        state = rubble(x, S+1, z)
        if state and p.get(x, S+1, z) == AIR and is_full(p.get(x, S, z)):
            p.set(x, S+1, z, state)
    for x, z in ((W, D), (W, 1), (2, 1)):
        if p.get(x, S+H, z) == AIR:
            p.set(x, S+H, z, mc('cobweb'))
    p.set(5, S+H, 3, mc('pointed_dripstone[thickness=tip,vertical_direction=down,waterlogged=false]'))


def house_1816():
    spruce = mc('spruce_planks')
    walls = lambda x, y, z: mc('stripped_spruce_log[axis=y]') if (x in (0, 10) and z in (0, 6)) else spruce
    p = chamber('house_1816', (9, 5, 4), walls, spruce, mc('spruce_planks'), 'spruce', spruce)
    motif(p, 'house_1816', 4, 2)
    p.painting('portrait_1816', 'south', (8, 2, 1), 1, 2)  # clear of the sampler's corner
    eye_mark(p, 'descent_ink_mark')
    # A table with the music box and one candle; a chair drawn up to it.
    p.set(8, 1, 2, mc('spruce_slab[type=top,waterlogged=false]'))
    p.set(8, 1, 3, mc('spruce_slab[type=top,waterlogged=false]'))
    p.set(8, 2, 2, instrument('descent_music_box', 'west'))
    p.set(8, 2, 3, mc('candle[candles=1,lit=true,waterlogged=false]'))
    p.set(7, 1, 3, stairs('spruce', 'west'))
    return p


def maunder():
    plaster = mc('calcite')
    walls = lambda x, y, z: mc('dark_oak_planks') if y == 1 else plaster
    p = chamber('maunder', (10, 5, 5), walls, mc('polished_andesite'), mc('dark_oak_planks'), 'stone_brick',
                mc('stone_bricks'))
    motif(p, 'maunder', 5, 2, y=3)
    eye_mark(p, 'descent_panel_mark')
    p.set(8, 1, mid_z(p), instrument('descent_church_bell', 'west'))
    for z in (2, 4):  # two pews facing the bell
        p.set(6, 1, z, stairs('dark_oak', 'west'))
    p.set(1, 1, 4, mc('dark_oak_slab[type=bottom,waterlogged=false]'))
    p.set(1, 2, 4, mc('candle[candles=3,lit=true,waterlogged=false]'))
    return p.turn()


def famine():
    stone = mix('famine', (mc('cobblestone'), 5), (mc('mossy_cobblestone'), 2), (mc('stone_bricks'), 3))
    p = chamber('famine', (9, 5, 5), stone, mc('cobblestone'), mc('stone_bricks'), 'cobblestone', mc('cobblestone'))
    motif(p, 'famine', 5, 3)
    eye_mark(p, 'descent_glass_mark')
    p.set(8, 1, mid_z(p), instrument('descent_monastery_bell', 'west'))
    p.set(1, 1, 4, mc('candle[candles=1,lit=true,waterlogged=false]'))
    return p


def late_antique():
    tiles = lambda x, y, z: mc(('white_terracotta', 'terracotta', 'orange_terracotta')[(x+z) % 3]) \
        if 2 <= x <= 9 and 2 <= z <= 5 else mc('cut_sandstone')
    walls = lambda x, y, z: mc('cut_sandstone') if y in (1, 5) else mc('smooth_sandstone')
    p = chamber('late_antique', (10, 6, 5), walls, tiles, mc('smooth_sandstone'), 'smooth_sandstone',
                mc('smooth_sandstone'))
    motif(p, 'late_antique', 6, 3)
    eye_mark(p, 'descent_mosaic_mark')
    p.set(8, 1, 4, mc('chiseled_sandstone'))
    p.set(8, 2, 4, instrument('descent_lyre', 'west'))
    p.set(8, 1, 3, mc('candle[candles=1,lit=true,waterlogged=false]'))
    return p.turn()


def bronze_age():
    walls = lambda x, y, z: mc('stripped_spruce_log[axis=y]') if (x % 3 == 0 and z in (0, 7)) else \
        mix('bronze', (mc('cobblestone'), 2), (mc('packed_mud'), 3))(x, y, z)
    p = chamber('bronze_age', (9, 6, 4), walls, mc('coarse_dirt'), mc('spruce_planks'), 'cobblestone',
                mc('cobblestone'))
    motif(p, 'bronze_age', 6, 2)
    eye_mark(p, 'descent_bronze_mark')
    p.set(8, 1, 3, instrument('descent_bronze_lur', 'west'))
    p.set(5, 1, 4, mc('campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]'))
    return p


def four_kiloyear():
    p = chamber('four_kiloyear', (9, 5, 5), mc('mud_bricks'), mc('packed_mud'), mc('mud_bricks'), 'mud_brick',
                mc('mud_bricks'))
    motif(p, 'four_kiloyear', 5, 3)
    eye_mark(p, 'descent_clay_mark')
    p.set(8, 1, mid_z(p), instrument('descent_bull_lyre', 'west'))
    p.set(1, 1, 4, mc('candle[candles=1,lit=true,waterlogged=false]'))
    return p.turn()


def eight_kiloyear():
    p = chamber('eight_kiloyear', (9, 7, 4), mc('white_terracotta'), mc('packed_mud'), mc('stripped_oak_log[axis=x]'),
                'mud_brick', mc('mud_bricks'))
    motif(p, 'eight_kiloyear', 7, 2)
    eye_mark(p, 'descent_plaster_mark')
    p.set(8, 1, 4, instrument('descent_drum_and_whistle', 'west'))
    p.set(5, 1, 4, mc('campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]'))
    return p


def younger_dryas():
    rubble = mix('dryas', (mc('cobblestone'), 3), (mc('stone'), 4), (mc('andesite'), 2))
    p = chamber('younger_dryas', (12, 5, 8), rubble, mc('coarse_dirt'), mc('stone'), 'cobblestone', mc('cobblestone'))
    motif(p, 'younger_dryas', 3, 6, y=1)
    # Two T-pillars in the enclosure, set back from the route.
    for x in (5, 9):
        p.fill((x, 1, 3), (x, 4, 3), mc('smooth_stone'))
        p.fill((x-1, 5, 3), (x+1, 5, 3), mc('smooth_stone'))
    eye_mark(p, 'descent_carved_mark')
    p.set(11, 1, 4, instrument('descent_stone_whistle', 'west'))
    return p.turn()


def rock(seed):
    return mix(seed, (mc('stone'), 6), (mc('tuff'), 2), (mc('andesite'), 2), (mc('cobblestone'), 1))


def glacial_maximum():
    W, D, H = 10, 8, 5
    X, Y, Z = W+2, H+2, D+2
    stone = rock('glacial')
    p = Piece('glacial_maximum', (X, Y, Z), stone)
    rnd = random.Random('glacial_maximum')
    for x in range(1, X-1):
        for z in range(1, Z-1):
            top = H - (1 if rnd.random() < 0.35 else 0) - (1 if x in (1, X-2) or z in (1, Z-2) else 0)
            for y in range(1, top+1):
                p.set(x, y, z, AIR)
    p.fill((X-2, 1, 1), (X-2, H, Z-2), AIR)  # the painted wall stays flat
    p.arrive((2, Y-1, 1), 'east', stone)
    p.leave((X-3, 1, Z-2), 'west')
    for x, z in ((3, 3), (4, 6), (7, 2)):
        p.set(x, 0, z, mc('packed_ice'))
    p.set(1, 1, 7, mc('pointed_dripstone[thickness=tip,vertical_direction=up,waterlogged=false]'))
    motif(p, 'glacial_maximum', 8, 3)
    eye_mark(p, 'descent_ochre_mark')
    p.set(8, 1, 5, instrument('descent_bone_flute', 'west'))
    return p


def crawl():
    # The glacial chamber's stair comes down to a mouth; from there a belly crawl one block high and one wide, with a
    # one-block drop every third block, runs on to chamber zero's stair (owner, 2026-12-11). Its floor holds a
    # player on their belly (DescentCrawl). The box runs two columns past the exit, so the headroom of chamber
    # zero's first steps stays inside the stack.
    X, Y, Z = 26, 12, 3
    stone = rock('crawl')
    floor = fd('descent_crawl_floor')
    p = Piece('crawl', (X, Y, Z), stone)
    p.arrive((2, Y-1, 1), 'east', stone, floor_y=3)  # lands with feet at (9, 4)
    cells = [(10, 4), (10, 5), (10, 6), (11, 4), (11, 5)]  # the mouth: the last block a player stands in
    y = 4
    for x in range(12, 23):
        cells.append((x, y))
        if (x-11) % 3 == 0:  # the drop
            y -= 1
            cells.append((x, y))
    for x, cy in cells:
        p.set(x, cy, 1, AIR)
    for x, cy in cells:
        if p.get(x, cy-1, 1) != AIR:
            p.set(x, cy-1, 1, floor)
            p.route.append((x, cy, 1))
    for x, cy in ((23, 0), (23, 1), (24, 0)):  # out over chamber zero's stair
        p.set(x, cy, 1, AIR)
    p.exit = (23, 0, 1)
    return p.turn()


def chamber_zero():
    # A small sea cave. Floor at y = 4 over the crack; the entry steps come down the north row.
    W, D, H, F = 11, 7, 5, 4
    X, Y, Z = W+2, F+H+2, D+2
    stone = rock('zero')
    p = Piece('chamber_zero', (X, Y, Z), stone)
    rnd = random.Random('chamber_zero')
    for x in range(1, X-1):
        for z in range(1, Z-1):
            edge = x in (1, X-2) or z in (1, Z-2)
            top = F+H-(1 if rnd.random() < 0.4 else 0)-(1 if edge else 0)
            for y in range(F+1, top+1):
                p.set(x, y, z, AIR)
    p.arrive((2, Y-1, 1), 'east', stone, floor_y=F)
    # The frozen shore along the east end: sea ice, then packed ice, then blue ice at its edge.
    for z in range(1, Z-1):
        p.set(X-2, F, z, mc('ice'))
        p.set(X-3, F, z, mc('ice'))
        p.set(X-4, F, z, mc('blue_ice'))
        p.set(X-5, F, z, mc('packed_ice'))
    # The midden: bone and gravel against the south wall.
    for x, y, z, s in ((3, F+1, Z-2, 'bone_block[axis=y]'), (4, F+1, Z-2, 'gravel'), (3, F+1, Z-3, 'gravel'),
                       (3, F+2, Z-2, 'bone_block[axis=x]')):
        p.set(x, y, z, mc(s))
    # The cold hearth, ringed by its stones, unlit.
    hx, hz = 7, 4
    p.set(hx, F+1, hz, mc('campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]'))
    for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        p.set(hx+dx, F, hz+dz, mc('cobblestone'))
    # The ochre lump, its scratches facing the hearth.
    p.set(4, F+1, 2, mc('red_terracotta'))
    p.painting('chamber_zero_scratches', 'south', (4, F+1, 3), 1, 1)
    # The crack: one block wide, down through the floor into blue ice, closing after four blocks.
    for x in (8, 9):
        for y in range(1, F+1):
            p.set(x, y, 6, AIR)
            p.set(x, y, 5, mc('blue_ice'))
            p.set(x, y, 7, mc('blue_ice'))
        p.set(x, 0, 6, mc('blue_ice'))
    for y in range(1, F+1):
        p.set(7, y, 6, mc('blue_ice'))
        p.set(10, y, 6, mc('blue_ice'))
    # The drip, over the hearth stones.
    dy = max(y for y in range(F+1, Y-1) if p.get(hx, y, hz) == AIR)
    p.set(hx, dy, hz, fd('descent_drip'))
    p.exit = (hx-1, F+1, hz)  # the end of the route: on the hearth stones, beside the drip
    return p.turn()


PIECES = [site, house_1816, maunder, famine, late_antique, bronze_age, four_kiloyear, eight_kiloyear,
          younger_dryas, glacial_maximum, crawl, chamber_zero]


def build():
    return [make() for make in PIECES]


def origins(pieces):
    """Each piece's minimum corner, with the site's at (0, 0, 0): each entry directly under the exit above."""
    out = [(0, 0, 0)]
    for upper, lower in zip(pieces, pieces[1:]):
        o = out[-1]
        ex = (o[0]+upper.exit[0], o[1]+upper.exit[1], o[2]+upper.exit[2])
        out.append((ex[0]-lower.entry[0], ex[1]-1-lower.entry[1], ex[2]-lower.entry[2]))
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--check', action='store_true')
    parser.add_argument('--layout', action='store_true')
    args = parser.parse_args()
    pieces = build()
    if args.layout:
        for p in pieces:  # DescentLayout's table
            print(f'piece("{p.name}", new Vec3i({", ".join(map(str, p.size))}), '
                  f'new BlockPos({", ".join(map(str, p.entry))}), new BlockPos({", ".join(map(str, p.exit))})),')
        print(f'SHAFT = new BlockPos({", ".join(map(str, pieces[0].shaft))});')
        return 0
    stale = []
    for p in pieces:
        path = OUT/f'{p.name}.nbt'
        data = nbt_bytes(p.nbt())
        if args.check:
            if not path.exists() or path.read_bytes() != data:
                stale.append(path.name)
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    expected = {f'{p.name}.nbt' for p in pieces}
    extra = sorted(f.name for f in OUT.glob('*.nbt') if f.name not in expected) if OUT.exists() else []
    if args.check and (stale or extra):
        print('stale: '+', '.join(stale+extra), file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
