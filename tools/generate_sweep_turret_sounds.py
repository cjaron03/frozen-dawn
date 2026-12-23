#!/usr/bin/env python3
"""Sweep Turret sounds: the head's servo, the lock-on chirp, and a plasma gun of its own.

Pure synthesis from fixed-seed noise, so the output is the same on every run. Writes mono 44.1 kHz Vorbis (oggenc -q 5
with a fixed serial; Minecraft attenuates only mono sounds by distance) to
src/main/resources/assets/frozendawn/sounds/block/sweep_turret/:

    servo       loop, 1 s    the head turning
    lock        0.34 s       the laser settles on a target
    fire_1..3   0.42 s       one bolt leaving; three of them, a little apart in pitch, for the game to pick from
    hit         0.3 s        a bolt landing
    fire_stop   0.6 s        the coil winds down after the last bolt
    overheat    1.5 s        the breech slams and the shutters vent
    warning     loop, 1 s    past the heat limit with the cutoff off

Every partial and modulation in a loop fits a whole number of cycles in it, and its noise is filtered over the loop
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


def tone(n, freq, shape=math.sin, start=0.0):
    """An oscillator that follows freq(seconds)."""
    phase, out = start, []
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


def servo():
    """A geared motor: a 180 Hz whine and its teeth at 720 Hz, wavering a little, with dry grit."""
    n = RATE
    whirr = tone(n, lambda t: 180 + 6 * math.cos(TAU * 3 * t), saw)
    teeth = tone(n, lambda t: 720 + 24 * math.cos(TAU * 3 * t))
    ring = tone(n, lambda t: 1440 + 48 * math.cos(TAU * 3 * t))
    grit = sweep(noise(7741, n), lambda t: 2600, 2.5, loop=True)
    chop = lambda t: 0.25 * (0.6 + 0.4 * math.sin(TAU * 30 * t))
    return finish(drive(mix((whirr, 0.5), (teeth, 0.24), (ring, 0.08), (grit, chop)), 1.2), 0.5)


def lock():
    """Two short pips and a longer one a fourth higher."""
    n = int(0.34 * RATE)
    out = [0.0] * n
    for at, length, f in ((0.0, 0.045, 1480), (0.075, 0.045, 1480), (0.15, 0.17, 1976)):
        for i in range(int(length * RATE)):
            t = i / RATE
            env = min(1.0, t / 0.002) * min(1.0, (length - t) / 0.02)
            out[int(at * RATE) + i] += env * math.tanh(1.8 * (math.sin(TAU * f * t) + 0.3 * math.sin(TAU * 2 * f * t)))
    return finish(out, 0.6)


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
    """A crack and a sizzle."""
    n = int(0.3 * RATE)
    knock = tone(n, lambda t: 90 + 420 * math.exp(-t / 0.012))
    burst = sweep(noise(6073, n), lambda t: 900 + 4200 * math.exp(-t / 0.03), 1.1)
    fry = sweep(noise(6079, n), lambda t: 4200, 1.6)
    chop = lambda t: 0.35 * math.exp(-t / 0.09) * (0.5 + 0.5 * math.sin(TAU * 47 * t))
    return finish(drive(mix((knock, lambda t: math.exp(-t / 0.035)), (burst, lambda t: 1.3 * math.exp(-t / 0.04)), (fry, chop)), 1.5), 0.6, 0.06)


def fire_stop():
    """The gun's note sags two octaves and the mouth shuts, with a relay's tick at the end."""
    n = int(0.6 * RATE)
    note = tone(n, lambda t: 110 * 2 ** (-2 * t / 0.6), saw)
    high = tone(n, lambda t: 1760 * 2 ** (-3.2 * t / 0.6))
    mouth = sweep(note, lambda t: 1600 * math.exp(-t / 0.18) + 180, 2.5)
    hiss = sweep(noise(6029, n), lambda t: 3800 * math.exp(-t / 0.3) + 500, 1.2)
    tick = sweep(noise(6037, n), lambda t: 2400, 3)
    out = mix((mouth, lambda t: 1.6 * math.exp(-t / 0.25)), (high, lambda t: 0.22 * math.exp(-t / 0.16)), (hiss, lambda t: 0.5 * math.exp(-t / 0.12)),
              (tick, lambda t: 1.4 * math.exp(-(t - 0.44) / 0.006) if t >= 0.44 else 0.0))
    return finish(drive(out, 1.4), 0.75, 0.05)


def overheat():
    """The breech slams, then the shutters let the heat out: a long jet of steam that thins away."""
    n = int(1.5 * RATE)
    slam = tone(n, lambda t: 62 + 120 * math.exp(-t / 0.02))
    clank = mix(*((tone(n, lambda t, f=f: f), g) for f, g in ((431, 0.5), (1093, 0.35), (1787, 0.25), (2741, 0.15))))
    jet = sweep(noise(6043, n), lambda t: 5200 * math.exp(-t / 0.9) + 900, 0.9)
    low = sweep(noise(6047, n), lambda t: 520, 1.0)
    env = lambda t: 0.0 if t < 0.09 else min(1.0, (t - 0.09) / 0.05) * math.exp(-(t - 0.09) / 0.5)
    out = mix((slam, lambda t: 1.2 * math.exp(-t / 0.07)), (clank, lambda t: 0.6 * math.exp(-t / 0.05)), (jet, lambda t: 1.5 * env(t)),
              (low, lambda t: 0.9 * env(t)))
    return finish(drive(out, 1.3), 0.85, 0.3)


def warning():
    """A field klaxon, two honks a second, over crackling insulation."""
    n = RATE
    gate = lambda t: max(0.0, min(1.0, 40 * (t * 2 % 1) , 40 * (0.55 - t * 2 % 1)))
    horn = mix((tone(n, lambda t: 440, saw), 0.7), (tone(n, lambda t: 587, saw), 0.5))
    horn = sweep(horn, lambda t: 1300, 1.6, loop=True)
    fry = sweep(noise(6053, n), lambda t: 3400, 1.5, loop=True)
    pops = {int(t * RATE) for t in (0.06, 0.13, 0.31, 0.38, 0.47, 0.62, 0.71, 0.77, 0.93)}
    env, crackle = 0.0, []
    for i, s in enumerate(fry):
        env = 1.0 if i in pops else env * 0.997
        crackle.append(s * env)
    return finish(drive(mix((horn, gate), (crackle, 1.1)), 1.6), 0.7)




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


def held(loop, seconds, rise=0.0):
    """A loop held for a while, its pitch climbing by `rise` over it as the gun heats."""
    out, pos, n = [], 0.0, len(loop)
    for i in range(int(seconds * RATE)):
        a = int(pos)
        out.append(loop[a % n] * (1 - (pos - a)) + loop[(a + 1) % n] * (pos - a))
        pos += 1 + rise * i / (seconds * RATE)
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
    # Laid to mockup-firing-motion.gif: the head turns, the laser locks, eighteen bolts, and it winds down.
    yield 'an-engagement', timeline(5.4, (0.35, turn(0.35), 0.35), (0.75, s['lock'], 0.6), *volley(s, 1.3, 18, 0.75),
                                    *((1.6 + EVERY * i, s['hit'], 0.4) for i in range(18)), (3.95, s['fire_stop'], 0.5), (4.45, turn(0.5), 0.3))
    yield 'an-overheat', timeline(5.6, *volley(s, 0.1, 22), (3.4, s['overheat'], 0.95))
    yield 'burning-up', timeline(5.4, *volley(s, 0.1, 34, 0.7), (1.0, held(s['warning'], 4.1), 0.45))


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--audition', type=Path, help='also write WAV auditions to this folder')
    args = parser.parse_args()
    sounds = {f.__name__: f() for f in (servo, lock, fire_1, fire_2, fire_3, hit, fire_stop, overheat, warning)}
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
