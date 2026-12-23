"""Mockups for the arc fence gate and the post's fault lights (docs/base-defense-plan.md, Task A0).

Draft for owner approval, 2026-12-22. 16 texels to a block, nothing smoothed.
Run from anywhere: python3 docs/art/arc-fence/make_mockups_gate.py
"""
from PIL import Image

import make_mockups as fence
from make_mockups import C, DIRS, EMISSIVE, HERE, STRANDS, box, label, line, post, sheet, wire

LIGHTS = {  # fault: (body, highlight)
    'no_power': ('f0a030', 'ffd98a'), 'wet': ('2f6bff', '8fb4ff'), 'iced': ('eef2f4', 'ffffff'),
    'too_long': ('e0322b', 'ff8a78'), 'open': ('55d67a', 'b6ffc9')}
for name, (body, high) in LIGHTS.items():
    C[name], C[name + '2'] = (tuple(bytes.fromhex(h)) for h in (body, high))
    EMISSIVE.update((name, name + '2'))


def recolour(voxels, fault):
    return {p: {'lit': fault, 'lit2': fault + '2'}.get(c, c) for p, c in voxels.items()}


def leaf(live, lamp, left):
    """Half the gate, two blocks tall, hinged at x = 0: a steel frame, the span's own strands across it, and the
    reader where the two leaves meet. Returns voxels in x 0..8, z 7..9."""
    v = {}
    for y in list(range(1, 3)) + list(range(29, 31)):                       # bottom and top rails
        box(v, 0, y, 7, 8, y + 1, 9, 'mid' if y in (2, 30) else 'steel2')
    box(v, 0, 1, 7, 2, 31, 9, lambda x, y, z: 'light' if x == 0 else 'mid')  # hinge stile
    box(v, 7, 1, 7, 8, 31, 9, lambda x, y, z: 'hazard' if (y // 2) % 2 else 'hazard2')  # meeting stile, hazard striped
    glass = ('lit', 'lit2') if live else ('glass2', 'glass')
    for s in [b + h for b in (0, 16) for h in STRANDS]:
        if 3 <= s <= 28:
            box(v, 2, s, 7, 7, s + 1, 9, lambda x, y, z: 'copper2' if x % 4 == 1 else 'copper3' if x % 4 == 3 else 'copper')
        box(v, 1, s - 1, 6, 3, s + 2, 10, lambda x, y, z: glass[1] if y == s + 1 else glass[0])  # insulators, as on a post
    if not left:                                                            # the badge reader, both sides
        box(v, 3, 14, 6, 7, 20, 10, lambda x, y, z: 'dark' if (x in (3, 6) or y in (14, 19)) else 'steel')
        for z in (6, 9):
            v[(4, 18, z)] = v[(5, 18, z)] = lamp
            v[(4, 15, z)] = v[(5, 15, z)] = 'black'
    return v


def gate(live=True, powered=True, opened=False):
    lamp = 'black' if not powered else 'open' if opened else 'lit'
    v = {}
    for left in (True, False):
        for (x, y, z), c in leaf(live and not opened, lamp, left).items():
            if opened:                                                      # swung back to +z, 90 degrees
                x, z = z - 7, 7 + x + 1
                x += 1
            v[(x if left else 15 - x, y, z)] = c
    for y in range(32):                                                     # hinge posts, joined to the strands beside
        for x in (0, 15):
            if y % 16 in STRANDS:
                box(v, x, y, 7, x + 1, y + 1, 9, 'copper2')
            else:
                box(v, x, y, 7, x + 1, y + 1, 9, 'steel2')
    return v


def run(live=True, gate_at=3, length=7, **state):
    """A fence two high with the gate in the middle."""
    posts = {(x, y, 0) for x in (0, length - 1) for y in (0, 1)}
    wires = (line(1, length - 1) | line(1, length - 1, 1)) - {(gate_at, 0, 0), (gate_at, 1, 0)}
    s = fence.Scene()
    floor = {(x, -1, z) for x in range(length) for z in range(-1, 3)}
    for p in floor:
        s.block(*p, 'snow', lambda *q: q in floor)
    cells = posts | wires | {(gate_at, 0, 0), (gate_at, 1, 0)}
    for x, y, z in posts:
        sides = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in cells}
        s.model((x * 16, y * 16, 0), recolour(post(True, sides, y == 1, y == 0), 'lit' if live else 'no_power'))
    for x, y, z in wires:
        sides = {k for k, d in DIRS.items() if (x + d[0], y, z + d[1]) in cells}
        s.model((x * 16, y * 16, 0), wire(sides, 0, {k for k in sides if (x + DIRS[k][0], y, 0) in posts}))
    s.model((gate_at * 16, 0, 0), gate(live, **state))
    return s


def front(s, size=(560, 330)):
    return s.render_eye((66, 1.62 * 16, 72), (56, 15, 0), size, fov=45, sky=((0x8f, 0xa6, 0xb8), (0xc9, 0xd4, 0xda)))


GATES = [
    ('shut, paid, live: reader lamp cyan', dict()),
    ('open for a badge: the gate goes dark and its lamp green; the rest of the span stays live', dict(opened=True)),
    ('unpaid: reader lamp out, an empty hand works it (here the whole span is out too, so its posts show amber)', dict(live=False, powered=False)),
]


def sheet_gate():
    panels = []
    for name, state in GATES:
        s = run(**state)
        panels += [(name, front(s)), ('', s.render(3))]
    return sheet(panels, 2, 'ARC FENCE GATE: one wide, two high, in a run of fence. Left: standing 4 blocks off, zoomed in a little. Right: from above.',
                 'Two leaves that swing back, steel frame, the span\'s own strands across, hazard stripes where they meet, '
                 'a badge reader on the right leaf.')


FAULTS = [('live', None), ('amber: no power', 'no_power'), ('blue: water on the wire', 'wet'),
          ('white: iced over', 'iced'), ('red: more than 16 wires', 'too_long')]


def fault_scene(fault):
    s = fence.Scene()
    floor = {(x, -1, z) for x in range(3) for z in range(2)}
    for p in floor:
        s.block(*p, 'snow', lambda *q: q in floor)
    s.model((0, 0, 0), recolour(post(True, {'e'}), fault) if fault else post(True, {'e'}))
    for x in (1, 2):
        s.model((x * 16, 0, 0), wire({'e', 'w'}, 3 if fault == 'iced' else 0, {'w'} if x == 1 else ()))
    return s


def sheet_faults():
    panels = [(name, fault_scene(f).render(4)) for name, f in FAULTS]
    row = fence.Scene()
    floor = {(x, -1, z) for x in range(-1, 14) for z in range(-1, 3)}
    for p in floor:
        row.block(*p, 'snow', lambda *q: q in floor, 6)
    for i, (_, f) in enumerate(FAULTS):
        v = post(True, {'e'})
        row.model((i * 48, 0, 0), recolour(v, f) if f else v, 6)
        row.model((i * 48 + 16, 0, 0), wire({'e', 'w'}, 3 if f == 'iced' else 0, {'w'}), 6)
    far = row.render_eye((104, 26, 150), (104, 6, 0), (900, 330), sky=((0x1b, 0x22, 0x3c), (0x5a, 0x55, 0x66)))
    top = sheet(panels, 5, 'FAULT LIGHTS: a dead post says why on its insulators. A dead post was plain dark glass before.',
                'With several faults at once: red, then blue, then white, then amber.')
    out = Image.new('RGB', (top.width, top.height + far.height + 40), C['bg'])
    out.paste(top, (0, 0))
    label(out, (16, top.height + 4), 'All five at dusk from 9 blocks, same order')
    out.paste(far, (16, top.height + 20))
    return out


def main():
    for name, fn in (('gate', sheet_gate), ('faults', sheet_faults)):
        path = HERE / f'mockup-{name}.png'
        fn().save(path)
        print(path)


if __name__ == '__main__':
    main()
