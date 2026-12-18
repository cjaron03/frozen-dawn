#!/usr/bin/env python3
"""Arc Fence sounds: the hum of live wire (a seamless loop), its random arcing, and the zap of a shock.

Pure synthesis. The crackle and the zap's noise come from a fixed-seed generator, so the output is the same on every
run. Writes mono 44.1 kHz Vorbis (oggenc -q 5 with a fixed serial; Minecraft attenuates only mono sounds by distance)
to src/main/resources/assets/frozendawn/sounds/block/arc_fence/{hum,zap,arc1,arc2,arc3}.ogg.

The hum is exactly 2 s and every partial and modulation fits a whole number of cycles in it, so it loops without a
click. The arcs are three short crackles the game picks from at random while a wire is live. Pass --audition DIR to
also write WAV files: each sound alone, the hum looped three times, 12 s of hum with arcs, and the hum with zaps at pitches 0.9, 1.0 and 1.1 laid over it, as a mob pinned on the wire would hear them (one every 10 ticks).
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
OUT = ROOT / 'src/main/resources/assets/frozendawn/sounds/block/arc_fence'
HUM_SECONDS = 2


class Noise:
    """A small linear congruential generator: white noise in -1..1, the same every run."""

    def __init__(self, seed):
        self.state = seed

    def next(self):
        self.state = (self.state * 1103515245 + 12345) & 0x7fffffff
        return self.state / 0x3fffffff - 1.0


def hum():
    """A 60 Hz mains buzz, odd harmonics strong like a transformer, breathing a little, with sparse dry ticks."""
    n = HUM_SECONDS * RATE
    noise = Noise(4117)
    # Partials: (multiple of 60 Hz, level). Every one is a whole number of cycles in 2 s.
    partials = ((1, 0.30), (2, 0.42), (3, 0.30), (4, 0.20), (5, 0.16), (6, 0.08), (7, 0.07), (9, 0.04), (11, 0.03))
    ticks = {int(t * RATE): g for t, g in ((0.137, 0.5), (0.41, 0.3), (0.95, 0.7), (1.22, 0.35), (1.71, 0.55))}
    out, tick_env, tick_gain = [], 0.0, 0.0
    for i in range(n):
        t = i / RATE
        s = sum(g * math.sin(2 * math.pi * 60 * k * t) for k, g in partials)
        s = math.tanh(1.6 * s) / math.tanh(1.6)                       # a little saturation, for the buzz
        breathe = 0.85 + 0.15 * math.sin(2 * math.pi * 0.5 * t) * math.sin(2 * math.pi * 1.5 * t)
        if i in ticks:
            tick_env, tick_gain = 1.0, ticks[i]
        tick_env *= 0.9965
        crackle = noise.next() * tick_env * tick_gain * 0.35
        out.append(0.36 * breathe * s + crackle)
    return out


def zap():
    """0.42 s: a hard crack, a short ugly buzz at 120 Hz that sags as it dies, and a smaller second crack."""
    n = int(0.42 * RATE)
    noise = Noise(9311)
    out, phase, lp = [], 0.0, 0.0
    for i in range(n):
        t = i / RATE
        crack = noise.next() * (math.exp(-t / 0.006) + 0.55 * math.exp(-max(0.0, t - 0.085) / 0.005) * (t >= 0.085))
        f = 120 * (1 - 0.25 * t / 0.42)
        phase += 2 * math.pi * f / RATE
        saw = (phase / math.pi) % 2 - 1
        buzz_env = min(1.0, t / 0.004) * math.exp(-t / 0.11)
        grit = 1 + 0.6 * noise.next()
        buzz = math.tanh(2.5 * saw * grit) * buzz_env
        lp += 0.35 * (buzz - lp)                                      # take the fizz off the top of the buzz
        sizzle = noise.next() * 0.25 * math.exp(-t / 0.05)
        tail = min(1.0, (n - i) / (0.02 * RATE))
        out.append(tail * (0.55 * crack + 0.5 * lp + sizzle))
    peak = max(abs(s) for s in out)
    return [0.9 * s / peak for s in out]


def arc(seed, length, snaps):
    """A cluster of dry snaps, each a millisecond or two of noise, over a brief 240 Hz buzz that flickers with them."""
    n = int(length * RATE)
    noise = Noise(seed)
    times = sorted(int(abs(noise.next()) * (n - 0.03 * RATE)) for _ in range(snaps))
    out, env, buzz_env, phase = [0.0] * n, 0.0, 0.0, 0.0
    starts = set(times)
    for i in range(n):
        if i in starts:
            env = 0.6 + 0.4 * abs(noise.next())
            buzz_env = 1.0
        env *= 0.9
        buzz_env *= 0.9992
        phase += 2 * math.pi * 240 / RATE
        buzz = math.tanh(3 * math.sin(phase)) * buzz_env * 0.18
        out[i] = noise.next() * env + buzz * (1 + 0.5 * noise.next())
    tail = int(0.01 * RATE)
    for i in range(tail):
        out[n - 1 - i] *= i / tail
    peak = max(abs(s) for s in out)
    return [0.8 * s / peak for s in out]


def pitched(samples, pitch):
    """Resample as the sound engine does: pitch 2 plays twice as fast and an octave up."""
    out, pos = [], 0.0
    while pos < len(samples) - 1:
        i = int(pos)
        f = pos - i
        out.append(samples[i] * (1 - f) + samples[i + 1] * f)
        pos += pitch
    return out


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
        subprocess.run(['oggenc', '-Q', '-q', '5', '-s', '71433', '-o', str(path), str(wav)], check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--audition', type=Path, help='also write WAV auditions to this folder')
    args = parser.parse_args()
    sounds = {'hum': hum(), 'zap': zap(),
              'arc1': arc(2711, 0.18, 4), 'arc2': arc(5153, 0.30, 7), 'arc3': arc(8087, 0.12, 2)}
    OUT.mkdir(parents=True, exist_ok=True)
    for name, samples in sounds.items():
        write_ogg(OUT / f'{name}.ogg', samples)
        print(OUT / f'{name}.ogg')
    if args.audition:
        args.audition.mkdir(parents=True, exist_ok=True)
        for name, samples in sounds.items():
            write_wav(args.audition / f'{name}.wav', samples)
        loop = sounds['hum'] * 3
        write_wav(args.audition / 'hum-looped-3x.wav', loop)
        # Standing by live wire: the hum with an arc every 1.5 to 4 s, at 0.6 volume and pitch 0.8 to 1.2.
        arcs = sounds['hum'] * 6
        noise, t = Noise(77), 0.7
        while t < 11.5:
            name = ('arc1', 'arc2', 'arc3')[int(abs(noise.next()) * 3) % 3]
            start = int(t * RATE)
            for i, s in enumerate(pitched(sounds[name], 1.0 + 0.2 * noise.next())):
                if start + i < len(arcs):
                    arcs[start + i] += 0.6 * s
            t += 1.5 + 2.5 * abs(noise.next())
        write_wav(args.audition / 'hum-with-arcs.wav', arcs)
        # A mob pinned on the wire: a zap every 10 ticks (0.5 s) over the hum, pitch varying as the game would.
        mix = list(loop)
        for k, pitch in enumerate((1.0, 0.9, 1.1, 1.0, 0.9, 1.1, 1.0, 0.95)):
            start = int((0.6 + 0.5 * k) * RATE)
            for i, s in enumerate(pitched(sounds['zap'], pitch)):
                if start + i < len(mix):
                    mix[start + i] += 0.8 * s
        write_wav(args.audition / 'hum-with-pinned-mob.wav', mix)
        for path in sorted(args.audition.glob('*.wav')):
            print(path)


if __name__ == '__main__':
    main()
