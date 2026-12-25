"""Synthesises every sound of Frostfall. All melodies are original.
Needs: numpy, scipy, soundfile.  Run from the repository root: python tools/sounds.py"""
import json
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import butter, fftconvolve, sosfilt

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "shared/resources/assets/frostfall"
rng = np.random.default_rng(24)


def note(n):
    """MIDI number to frequency."""
    return 440 * 2 ** ((n - 69) / 12)


def bell(freq, length, bright=1.0, decay=3.2):
    """Music box / celesta like tone: inharmonic partials that fade at different speeds."""
    t = np.arange(int(length * RATE)) / RATE
    out = np.zeros_like(t)
    for ratio, level, speed in ((1, 1, 1), (2.0, .32, 1.5), (3.01, .20 * bright, 2.4), (4.2, .13 * bright, 3.6), (6.8, .07 * bright, 6)):
        if freq * ratio < 16000:
            out += level * np.sin(2 * np.pi * freq * ratio * t + rng.uniform(0, 6)) * np.exp(-t * decay * speed)
    attack = np.minimum(t / .003, 1)
    tick = rng.normal(0, 1, len(t)) * np.exp(-t * 900) * .05 * bright
    return (out + tick) * attack * np.minimum((length - t) / .05, 1).clip(0)


def pad(freqs, length):
    """Soft string like chord."""
    t = np.arange(int(length * RATE)) / RATE
    out = sum(np.sin(2 * np.pi * f * d * t + rng.uniform(0, 6)) + .3 * np.sin(4 * np.pi * f * d * t) for f in freqs for d in (.9985, 1.0015))
    env = np.minimum(t / (length * .3), 1) * np.minimum((length - t) / (length * .35), 1)
    return out / len(freqs) * env


def add(track, start, sound, gain=1.0):
    """Mixes a sound in; whatever runs over the end wraps around so that loops are seamless."""
    i = (int(start * RATE) + np.arange(len(sound))) % len(track)
    np.add.at(track, i, sound * gain)


def room(x, seconds=1.8, wet=.3, loop=False):
    n = int(seconds * RATE)
    ir = rng.normal(0, 1, n) * np.exp(-np.linspace(0, 7, n))
    ir = sosfilt(butter(2, 5200, fs=RATE, output="sos"), ir)
    ir /= np.sqrt((ir ** 2).sum())
    if loop:
        tail = np.real(np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(ir, len(x)), len(x)))
        return x + wet * tail
    return np.concatenate([x, np.zeros(n)]) + wet * fftconvolve(np.concatenate([x, np.zeros(1)]), ir)[: len(x) + n]


def save(name, x, peak, fade=True):
    x = x - x.mean()
    x = x / np.abs(x).max() * peak
    if fade:
        x[-2000:] *= np.linspace(1, 0, 2000)
    path = OUT / "sounds" / (name.replace(".", "/") + ".ogg")
    path.parent.mkdir(parents=True, exist_ok=True)
    # written in small blocks, libsndfile overflows its stack on long vorbis buffers
    with sf.SoundFile(path, "w", RATE, 1, format="OGG", subtype="VORBIS") as f:
        for i in range(0, len(x), 4096):
            f.write(x[i:i + 4096].astype("float32"))
    print(f"{name:10} {len(x) / RATE:5.1f} s")


def sleigh(length=.16):
    t = np.arange(int(length * RATE)) / RATE
    x = sum(np.sin(2 * np.pi * f * t + rng.uniform(0, 6)) for f in rng.uniform(4300, 9800, 14))
    return x * np.exp(-t * 26) * np.minimum(t / .004, 1) / 14


def menu():
    """A slow waltz in D major, 32 bars."""
    beat = 60 / 92
    bars = 32
    x = np.zeros(int(bars * 3 * beat * RATE))
    chords = [(50, 57, 62, 66), (47, 54, 59, 62), (43, 50, 55, 59), (45, 52, 57, 61), (50, 57, 62, 66), (42, 49, 54, 57), (43, 50, 55, 59), (45, 52, 57, 64)]
    a = [(74, 2), (78, 1), (81, 1.5), (79, .5), (78, 1), (76, 2), (71, 1), (73, 2), (69, 1),
         (74, 1), (76, 1), (78, 1), (85, 2), (81, 1), (79, 1), (78, 1), (76, 1), (73, 3)]
    b = [(83, 2), (81, 1), (78, 1.5), (79, .5), (81, 1), (79, 1), (76, 1), (74, 1), (76, 2), (73, 1),
         (78, 1), (81, 1), (86, 1), (85, 1.5), (83, .5), (81, 1), (83, 1), (79, 1), (76, 1), (74, 3)]
    for part, melody in enumerate((a, b, a, b)):
        at = part * 8 * 3 * beat
        for n, length in melody:
            add(x, at + rng.uniform(0, .012), bell(note(n), 2.6, .8), .50)
            if part >= 2:
                add(x, at + .02, bell(note(n + 12), 1.6, .5, 4.5), .13)
            at += length * beat
    for bar in range(bars):
        c, at = chords[bar % 8], bar * 3 * beat
        add(x, at, bell(note(c[0]), 3, .3, 1.8), .34)
        for k, n in enumerate((c[2], c[3])):
            add(x, at + (k + 1) * beat, bell(note(n), 1.8, .4, 3), .17)
        add(x, at, pad([note(n) for n in c[1:]], 3 * beat * 1.5), .10)
        if bar >= 16:
            for k in range(3):
                add(x, at + k * beat, sleigh(), .10 if k == 0 else .055)
    save("menu", room(x, 2.4, .35, loop=True), .7, fade=False)


def wind():
    length = 20
    n = length * RATE
    f = np.fft.rfftfreq(n, 1 / RATE)
    t = np.arange(n) / RATE
    x = np.zeros(n)
    # shaping noise in the frequency domain makes the loop perfectly periodic
    for center, width, slow in ((260, .5, 2), (520, .35, 3), (980, .22, 5)):
        shape = np.exp(-(np.log(np.maximum(f, 1) / center) / width) ** 2)
        band = np.fft.irfft(np.fft.rfft(rng.normal(0, 1, n)) * shape, n)
        gust = .55 + .45 * np.sin(2 * np.pi * slow * t / length + center) * np.sin(2 * np.pi * (slow + 1) * t / length)
        x += band / band.std() * gust * (300 / center) ** .7
    save("wind", x, .6, fade=False)


def short():
    x = np.zeros(int(3.4 * RATE))
    for i, n in enumerate((86, 81, 78, 83, 76)):
        add(x, i * .34 + rng.uniform(0, .08), bell(note(n), 1.8, .7), .5)
    save("chimes", room(x, 2.6, .8), .5)

    x = np.zeros(int(1.5 * RATE))
    for start, n in ((0, 74), (.10, 78), (.20, 81), (.32, 86)):
        add(x, start, bell(note(n), 1.1, 1), .5)
        add(x, start, sleigh(), .35)
    add(x, .32, bell(note(90), 1.1, .8), .3)
    save("kill", room(x, 1.2, .35), .7)

    x = bell(note(93), .5, 1, 8) * .6
    x[: int(.16 * RATE)] += sleigh()
    save("hit", x, .6)

    save("ui.tick", bell(note(88), .16, .5, 22), .5)
    x = np.zeros(int(.5 * RATE))
    add(x, 0, bell(note(81), .4, .5, 9))
    add(x, .06, bell(note(76), .4, .5, 9))
    save("ui.close", x, .4)

    x = np.zeros(int(1.4 * RATE))
    t = np.arange(int(.12 * RATE)) / RATE
    add(x, 0, np.sin(2 * np.pi * (170 - 500 * t) * t) * np.exp(-t * 34), .8)
    for i, n in enumerate((74, 79, 83, 86, 91)):
        add(x, .09 + i * .055, bell(note(n), .9, .9, 4), .4)
    save("ui.door", room(x, 1.4, .4), .7)


menu()
wind()
short()
names = ["menu", "wind", "chimes", "kill", "hit", "ui.tick", "ui.close", "ui.door"]
(OUT / "sounds.json").write_text(json.dumps({n: {"sounds": [{"name": "frostfall:" + n.replace(".", "/"), "stream": n in ("menu", "wind")}]} for n in names}, indent="\t") + "\n")
