#!/usr/bin/env python3
"""ORSA MT-2 Proximity Tracker sounds: a short electronic ping and a softer return beep.

Pure synthesis with no noise or random input, so the output is the same on every run. Writes mono 44.1 kHz Vorbis
(oggenc -q 5 with a fixed serial; Minecraft attenuates only mono sounds by distance) to
src/main/resources/assets/frozendawn/sounds/item/proximity_tracker/{ping,return}.ogg.

The game plays the return at pitch 0.8 (32 blocks) to 1.6 (point blank). To hear that, pass --audition DIR: it also
writes WAV files of each sound and of a ping followed by its return at pitches 0.8, 1.2 and 1.6, resampled the way
the sound engine does it (pitch speeds the sound up).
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
OUT = ROOT / 'src/main/resources/assets/frozendawn/sounds/item/proximity_tracker'


def envelope(t, attack, decay):
    return min(1.0, t / attack) * math.exp(-t / decay)


def echoes(samples, taps):
    """A few fixed feedback-free taps: a small metal-cased ring, not a room."""
    out = list(samples) + [0.0] * int(max(d for d, _ in taps) * RATE)
    for delay, gain in taps:
        n = int(delay * RATE)
        for i, s in enumerate(samples):
            out[i + n] += s * gain
    return out


def ping():
    """0.45 s: a bright tone that drops a little as it starts, with a faint fifth above, and a short ring."""
    n = int(0.30 * RATE)
    phase, phase5, out = 0.0, 0.0, []
    for i in range(n):
        t = i / RATE
        f = 1480 + 420 * math.exp(-t / 0.006)  # a quick chirp down into the note
        phase += 2 * math.pi * f / RATE
        phase5 += 2 * math.pi * f * 1.5 / RATE
        env = envelope(t, 0.0015, 0.075)
        s = math.sin(phase) + 0.18 * math.sin(phase5) + 0.08 * math.sin(2 * phase)
        out.append(0.55 * env * s)
    return echoes(out, ((0.041, 0.22), (0.083, 0.12), (0.127, 0.06)))


def ret():
    """0.16 s: a rounder, quieter blip an octave below the ping, soft at both ends."""
    n = int(0.16 * RATE)
    phase, out = 0.0, []
    for i in range(n):
        t = i / RATE
        phase += 2 * math.pi * 880 / RATE
        env = envelope(t, 0.006, 0.045) * min(1.0, (n - i) / (0.01 * RATE))
        s = math.sin(phase) + 0.25 * math.sin(3 * phase) / 3
        out.append(0.42 * env * s)
    return out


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
        subprocess.run(['oggenc', '-Q', '-q', '5', '-s', '53021', '-o', str(path), str(wav)], check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--audition', type=Path, help='also write WAV auditions to this folder')
    args = parser.parse_args()
    sounds = {'ping': ping(), 'return': ret()}
    OUT.mkdir(parents=True, exist_ok=True)
    for name, samples in sounds.items():
        write_ogg(OUT / f'{name}.ogg', samples)
        print(OUT / f'{name}.ogg')
    if args.audition:
        args.audition.mkdir(parents=True, exist_ok=True)
        for name, samples in sounds.items():
            write_wav(args.audition / f'{name}.wav', samples)
        for pitch in (0.8, 1.2, 1.6):
            # Three pings two seconds apart, as in game, each with its return mixed in 0.22 s after it starts.
            seq = [0.0] * (6 * RATE)
            back = pitched(sounds['return'], pitch)
            for k in range(3):
                start = k * 2 * RATE
                for i, s in enumerate(sounds['ping']):
                    seq[start + i] += s
                for i, s in enumerate(back):
                    seq[start + int(0.22 * RATE) + i] += s
            path = args.audition / f'ping-then-return-pitch-{pitch}.wav'
            write_wav(path, seq)
            print(path)

if __name__ == '__main__':
    main()
