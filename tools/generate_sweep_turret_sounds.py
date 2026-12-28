#!/usr/bin/env python3
"""Sweep Turret sounds: a plasma gun's own shot, and a worn military mount around it.

The shot and the soul are pure synthesis from fixed-seed noise. The rest is built on CC0 recordings already kept in tools/audio_sources
(motor, latch, clank, compressed air, klaxon, groaning metal), with a little of the gun's plasma under them; which goes
where, and by whom, is in tools/audio_sources/sweep_turret/SOURCES.md. The output is the same on every run. Writes mono
44.1 kHz Vorbis (ffmpeg, then oggenc -q 5 with a fixed serial; Minecraft attenuates only mono sounds by distance) to
src/main/resources/assets/frozendawn/sounds/block/sweep_turret/:

    servo       loop, 2 s    the head turning
    lock        0.75 s       the laser settles on a target; the latch snaps home at 0.3 s
    fire_1..3   0.42 s       one bolt leaving; three of them, a little apart in pitch, for the game to pick from
    hit         0.5 s        a bolt landing
    fire_stop   1.3 s        the coil winds down after the last bolt, and the barrel ticks
    overheat    2.4 s        the breech slams and the shutters vent
    warning     loop, 2 s    past the heat limit with the cutoff off
    soul        loop, 2 s    the Architect Soul behind the gun, awake

In a loop everything wraps round the end, every tone fits a whole number of cycles, and filters and echoes run over it
twice with the first pass thrown away, so the ends meet without a click. Pass --audition DIR to also write WAV files:
each sound alone, the loops three times over, one whole engagement, one overheating, and one gun burning up.
"""
import argparse
import math
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

RATE = 44100
ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'src/main/resources/assets/frozendawn/sounds/block/sweep_turret'
TAU = 2 * math.pi
SOURCES = ROOT / 'tools/audio_sources'
AIRLOCK = SOURCES / 'airlock/recordings'
GROAN = SOURCES / 'resonant/metal_groan_cc0.mp3'
KLAXON = SOURCES / 'room_oxygen/klaxon-584001-hq.mp3'


def noise(seed, n):
    """White noise in -1..1 from a small linear congruential generator."""
    out = []
    for _ in range(n):
        seed = (seed * 1103515245 + 12345) & 0x7fffffff
        out.append(seed / 0x3fffffff - 1.0)
    return out


def sweep(samples, cutoff, q=1.0, mode='band', loop=False):
    """A state-variable filter whose cutoff follows cutoff(seconds)."""
    low = band = 0.0
    out = []
    for turn in range(2 if loop else 1):
        out = []
        for i, s in enumerate(samples):
            g = math.tan(math.pi * min(cutoff(i / RATE), 18000) / RATE)
            high = (s - low - (g + 1 / q) * band) / (1 + g * (g + 1 / q))
            mid = band + g * high
            deep = low + g * mid
            band, low = mid + g * high, deep + g * mid
            out.append({'low': deep, 'band': mid / q, 'high': high}[mode])
    return out


def tone(n, freq, shape=math.sin):
    """An oscillator that follows freq(seconds)."""
    phase, out = 0.0, []
    for i in range(n):
        out.append(shape(phase))
        phase += TAU * freq(i / RATE) / RATE
    return out


def saw(p):
    """A soft saw: eight partials, so it never aliases."""
    return sum(math.sin(k * p) / k for k in range(1, 9)) * 0.6


def mix(*parts):
    """[(samples, level)], the level a number or a function of seconds."""
    out = [0.0] * max(len(s) for s, _ in parts)
    for s, level in parts:
        for i, v in enumerate(s):
            out[i] += v * (level(i / RATE) if callable(level) else level)
    return out


def drive(samples, k):
    return [math.tanh(k * s) for s in samples]


def finish(samples, peak=0.85, tail=0.0):
    top = max(abs(s) for s in samples)
    n, fade = len(samples), tail * RATE
    return [peak * s / top * (min(1.0, (n - i) / fade) if fade else 1.0) for i, s in enumerate(samples)]


def recording(path, speed=1.0, start=0.0, end=None):
    """Part of a recording, slowed or sped like tape, at full level with 4 ms fades."""
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', str(path), '-ac', '1', '-ar', str(RATE), '-f', 's16le', '-'],
                         capture_output=True, check=True).stdout
    x = struct.unpack(f'<{len(raw) // 2}h', raw)[int(start * RATE):int(end * RATE) if end else None]
    out = []
    for i in range(int((len(x) - 2) / speed)):
        a = int(i * speed)
        part = i * speed - a
        out.append(x[a] * (1 - part) + x[a + 1] * part)
    top, fade = max(map(abs, out)), int(0.004 * RATE)
    return [v / top * min(1, i / fade, (len(out) - i) / fade) for i, v in enumerate(out)]


def grains(x, n, seed, size):
    """A seamless bed: overlapping windows from random places in a recording, laid round a circle."""
    hop = n / round(2 * n / int(size * RATE))
    w = int(hop * 2)
    pick = noise(seed, 400)[100:]
    out = [0.0] * n
    for k in range(round(n / hop)):
        a, at = int((pick[k] * 0.5 + 0.5) * (len(x) - w - 1)), int(k * hop)
        for i in range(w):
            out[(at + i) % n] += x[a + i] * math.sin(math.pi * i / w)
    return finish(out, 1.0)


def fading(samples, seconds):
    return [s * math.exp(-i / RATE / seconds) for i, s in enumerate(samples)]


def low(samples, cutoff, loop=False):
    return sweep(samples, lambda t: cutoff, 0.8, 'low', loop)


def room(samples, wet, loop=False):
    """A small metal room: four damped echoes in a ring, then two smears."""
    source = samples * 2 if loop else samples
    ring = [0.0] * len(source)
    for ms in (29.7, 37.1, 41.1, 43.7):
        size = int(ms * RATE / 1000)
        line, dull, p = [0.0] * size, 0.0, 0
        for i, s in enumerate(source):
            echo = line[p]
            dull = 0.6 * echo + 0.4 * dull
            line[p] = s + 0.72 * dull
            ring[i] += echo
            p = (p + 1) % size
    for ms in (5.0, 1.7):
        size = int(ms * RATE / 1000)
        line, p = [0.0] * size, 0
        for i, s in enumerate(ring):
            echo = line[p]
            line[p] = s + 0.7 * echo
            ring[i] = echo - 0.7 * line[p]
            p = (p + 1) % size
    return [a + wet * b for a, b in zip(samples, ring[-len(samples):])]


def roar(seed, n, rate):
    """Brown noise through six all-passes sliding together, the roar the Sever Lash is built on. A loop of n samples."""
    level, brown = 0.0, []
    for s in noise(seed, n):
        level = level * 0.995 + s * 0.07
        brown.append(level)
    brown = low(brown, 900, True)
    state, back = [0.0] * 6, 0.0
    for turn in range(2):
        out = []
        for i, s in enumerate(brown):
            if i % 16 == 0:
                f = 250 * (2600 / 250) ** (0.5 - 0.5 * math.cos(TAU * rate * i / RATE))
                a = (math.tan(math.pi * f / RATE) - 1) / (math.tan(math.pi * f / RATE) + 1)
            y = s + 0.55 * back
            for k in range(6):
                z = a * y + state[k]
                state[k] = y - a * z
                y = z
            back = y
            out.append(0.5 * (s + y))
    return finish(out, 1.0)


def mounted(samples, wet, k, peak, tail=0.0, loop=False):
    """The last steps every sound but the shot shares: the room, the drive, and nothing under 40 Hz."""
    return finish(sweep(drive(room(samples, wet, loop), k), lambda t: 40, 0.7, 'high', loop), peak, tail)


def servo():
    """A small machine running, with a loose rattle and a 58 Hz hum."""
    n = 2 * RATE
    motor = grains(low(recording(AIRLOCK / 'foley100/machine_03.ogg', 0.8), 3200), n, 811, 0.2)
    rattle = grains(recording(AIRLOCK / 'rattle1.wav', 0.7, 0.12, 0.48), n, 823, 0.16)
    return mounted(mix((motor, 1.0), (rattle, 0.16), (tone(n, lambda t: 58, saw), 0.22)), 0.12, 1.3, 0.6, loop=True)


def lock():
    """The coil charges up through a squeaking latch, which snaps home."""
    n = int(0.75 * RATE)
    climb = lambda t: 300 + 1500 * min(1, t / 0.3) ** 2
    swell = lambda t: min(1, t / 0.25) ** 2 * (1 if t < 0.3 else math.exp(-(t - 0.3) / 0.09))
    charge = mix((tone(n, climb), lambda t: 0.28 * swell(t)), (tone(n, lambda t: 1.52 * climb(t)), lambda t: 0.14 * swell(t)))
    return mounted(timeline(0.75, (0, recording(AIRLOCK / 'squeakyclick1.wav', 0.85), 0.55),
                            (0.3, recording(AIRLOCK / 'clank1.wav', 1.5, 0.1), 0.7), (0, charge, 1)), 0.18, 1.3, 0.7, 0.1)


def bolt(pitch, seed):
    """A blaster: a struck steel cable, where the high notes arrive before the low ones, so the whole chord dives. Under it
    a square plasma note falls with it, a thump, and a crack of air."""
    n = int(0.42 * RATE)
    dive = lambda t: pitch * (170 + 2600 * math.exp(-t / 0.045))
    cable = mix((tone(n, dive), 0.9), (tone(n, lambda t: 1.52 * dive(t * 1.12)), 0.5), (tone(n, lambda t: 2.31 * dive(t * 1.3)), 0.28))
    plasma = sweep(tone(n, lambda t: 0.5 * dive(t), saw), lambda t: 500 + 5000 * math.exp(-t / 0.06), 2.0)
    thump = tone(n, lambda t: 52 + 150 * math.exp(-t / 0.018))
    crack = sweep(noise(seed, n), lambda t: 1100 + 5200 * math.exp(-t / 0.03), 1.0)
    on = lambda t: min(1.0, t / 0.0015)
    dry = mix((cable, lambda t: 0.9 * on(t) * math.exp(-t / 0.085)), (plasma, lambda t: 1.0 * on(t) * math.exp(-t / 0.1)),
              (thump, lambda t: 1.0 * on(t) * math.exp(-t / 0.05)), (crack, lambda t: 0.9 * on(t) * math.exp(-t / 0.028)))
    late = int(0.062 * RATE)                                                # one short slap back, for size
    return finish(drive([v + (0.22 * dry[i - late] if i >= late else 0.0) for i, v in enumerate(dry)], 1.7), 0.85, 0.08)


def fire_1(): return bolt(1.0, 6011)
def fire_2(): return bolt(0.94, 6053)
def fire_3(): return bolt(1.07, 6067)


def hit():
    """A thump, struck metal and a spit of air."""
    thump = tone(int(0.2 * RATE), lambda t: 55 + 160 * math.exp(-t / 0.02))
    return mounted(timeline(0.5, (0, fading(thump, 0.05), 1), (0, fading(recording(AIRLOCK / 'clank1.wav', 1.1, 0.1), 0.09), 0.6),
                            (0.015, fading(recording(AIRLOCK / 'air_short.mp3', 1.2, 0.3), 0.1), 0.6)), 0.12, 1.8, 0.75, 0.1)


def fire_stop():
    """The shot's chord sinks, the breech clanks open with a breath of air, and the barrel ticks as it cools."""
    n = int(1.3 * RATE)
    sink = lambda t: 60 + 420 * math.exp(-t / 0.16)
    chord = mix((tone(n, sink), 0.9), (tone(n, lambda t: 1.52 * sink(t)), 0.5), (tone(n, lambda t: 2.31 * sink(t)), 0.28))
    tick = recording(AIRLOCK / 'clank1.wav', 2.6, 0.1, 0.3)
    return mounted(timeline(1.3, (0, fading(low(chord, 1500), 0.16), 0.5), (0.06, recording(AIRLOCK / 'clank1.wav', 0.75, 0.1), 0.9),
                            (0.12, fading(recording(AIRLOCK / 'air_short.mp3', 0.75, 0.3), 0.25), 0.45),
                            (0.62, tick, 0.25), (0.78, tick, 0.17), (1.0, tick, 0.1)), 0.2, 1.3, 0.75, 0.2)


def overheat():
    """The breech slams shut, compressed air bursts out of the shutters, and the hot metal groans."""
    boom = tone(int(0.5 * RATE), lambda t: 42 + 70 * math.exp(-t / 0.03))
    return mounted(timeline(2.4, (0, fading(boom, 0.12), 0.9), (0, recording(AIRLOCK / 'clank1.wav', 0.5, 0.1), 1),
                            (0.1, recording(AIRLOCK / 'mechanical2.wav', 0.75), 0.5),
                            (0.22, recording(AIRLOCK / 'air_long.mp3', 0.6, 1.3, 2.4), 0.5),
                            (0.28, recording(AIRLOCK / 'air_long.mp3', 0.85, 1.55), 0.6),
                            (0.7, fading(recording(GROAN, 0.7, 1.8, 3.0), 0.6), 0.35)), 0.22, 1.5, 0.88, 0.5)


def warning():
    """A klaxon once every two seconds, over straining metal and the plasma roar."""
    horn = timeline(2, (0, recording(KLAXON, 0.82, 0, 0.85), 1))
    strain = grains(recording(GROAN, 0.6, 1.8, 4.0), 2 * RATE, 877, 0.4)
    return mounted(mix((horn, 0.8), (strain, 0.3), (roar(881, 2 * RATE, 0.5), 0.5)), 0.2, 1.6, 0.8, loop=True)


def soul():
    """A low hum in two close voices that beat once a loop, with a thin glassy chord breathing over it."""
    n = 2 * RATE
    breath = lambda t: 0.55 - 0.45 * math.cos(TAU * t / 2)
    hum = mix((tone(n, lambda t: 65), 0.8), (tone(n, lambda t: 65.5), 0.8), (low(tone(n, lambda t: 130, saw), 420, True), 0.5))
    glass = mix((tone(n, lambda t: 390), 0.5), (tone(n, lambda t: 593), 0.35), (tone(n, lambda t: 901), 0.2))
    return finish(room(mix((hum, 1), (glass, lambda t: 0.16 * breath(t))), 0.15, True), 0.6)


def write_wav(path, samples):
    with wave.open(str(path), 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b''.join(struct.pack('<h', int(max(-1, min(1, s)) * 32767)) for s in samples))


def write_ogg(path, samples):
    with tempfile.TemporaryDirectory() as tmp:
        wav = Path(tmp) / 'tone.wav'
        write_wav(wav, samples)
        subprocess.run(['oggenc', '-Q', '-q', '5', '-s', '71907', '-o', str(path), str(wav)], check=True)


def timeline(seconds, *cues):
    """[(start, samples, level)] laid over silence."""
    out = [0.0] * int(seconds * RATE)
    for at, samples, level in cues:
        for i, s in enumerate(samples):
            if int(at * RATE) + i < len(out):
                out[int(at * RATE) + i] += level * s
    return out


def held(loop, seconds):
    """A loop held for a while, faded at both ends."""
    out = [loop[i % len(loop)] for i in range(int(seconds * RATE))]
    fade = int(0.03 * RATE)
    return [s * min(1, i / fade, (len(out) - i) / fade) for i, s in enumerate(out)]


EVERY = 0.15                                                                # seconds from one bolt to the next


def volley(s, at, count, level=0.8):
    """Cues for a run of bolts, the three takes in a fixed shuffle."""
    return [(at + EVERY * i, s[f'fire_{(i * 5 + i // 3) % 3 + 1}'], level) for i in range(count)]


def auditions(s):
    turn = lambda t: held(s['servo'], t)
    yield 'servo-looped-3x', s['servo'] * 3
    yield 'warning-looped-3x', s['warning'] * 3
    yield 'soul-looped-3x', s['soul'] * 3
    # Laid to mockup-firing-motion.gif: the head turns, the laser locks, eighteen bolts, and it winds down.
    yield 'an-engagement', timeline(5.4, (0.35, turn(0.35), 0.35), (0.75, s['lock'], 0.6), *volley(s, 1.3, 18, 0.75),
                                    *((1.6 + EVERY * i, s['hit'], 0.4) for i in range(18)), (3.95, s['fire_stop'], 0.5), (4.45, turn(0.5), 0.3))
    yield 'an-overheat', timeline(6, *volley(s, 0.1, 22), (3.4, s['overheat'], 0.95))
    yield 'burning-up', timeline(5.4, *volley(s, 0.1, 34, 0.7), (1.0, held(s['warning'], 4.1), 0.45))


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--audition', type=Path, help='also write WAV auditions to this folder')
    args = parser.parse_args()
    sounds = {f.__name__: f() for f in (servo, lock, fire_1, fire_2, fire_3, hit, fire_stop, overheat, warning, soul)}
    OUT.mkdir(parents=True, exist_ok=True)
    for name, samples in sounds.items():
        write_ogg(OUT / f'{name}.ogg', samples)
        print(OUT / f'{name}.ogg')
    if args.audition:
        args.audition.mkdir(parents=True, exist_ok=True)
        for name, samples in [*sounds.items(), *auditions(sounds)]:
            write_wav(args.audition / f'{name}.wav', finish(samples, 0.9) if '-' in name else samples)
            print(args.audition / f'{name}.wav')


if __name__ == '__main__':
    main()
