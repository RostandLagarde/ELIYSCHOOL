#!/usr/bin/env python3
"""Synthesises ELIYSCHOOL's sound effects from scratch (no samples, so no licence issues).

Writes OGG Vorbis files to app/src/main/res/raw/. Needs numpy and ffmpeg (with libvorbis).
Run:  python3 tools/make_sounds.py
"""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
rng = np.random.default_rng(7)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def env(n, attack=0.005, release=0.15, sustain=1.0):
    a = int(SR * attack)
    r = int(SR * release)
    e = np.ones(n) * sustain
    if a:
        e[:a] = np.linspace(0, 1, a) * sustain
    if r and r < n:
        e[-r:] *= np.linspace(1, 0, r) ** 2
    return e


def tone(freq, sec, kind="sine", attack=0.005, release=0.12, vib=0.0):
    tt = t(sec)
    f = freq * (1 + vib * np.sin(2 * np.pi * 5.5 * tt))
    ph = 2 * np.pi * np.cumsum(f) / SR
    if kind == "sine":
        w = np.sin(ph)
    elif kind == "bell":  # sine with a few soft partials that fade quickly
        w = np.sin(ph) + 0.35 * np.sin(2 * ph) * np.exp(-tt * 9) + 0.15 * np.sin(3 * ph) * np.exp(-tt * 14)
    elif kind == "brass":
        w = sum(np.sin(k * ph) / k ** 1.1 for k in range(1, 8))
    elif kind == "square":
        w = np.tanh(3 * np.sin(ph))
    else:
        raise ValueError(kind)
    return w * env(len(tt), attack, release)


def place(buf, clip, at):
    i = int(at * SR)
    end = min(len(buf), i + len(clip))
    buf[i:end] += clip[: end - i]


def silence(sec):
    return np.zeros(int(SR * sec))


def lowpass(x, alpha):
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def bandnoise(n, lo_alpha, hi_alpha):
    """Rough band-pass: difference of two one-pole low-passes over white noise."""
    w = rng.standard_normal(n)
    return lowpass(w, hi_alpha) - lowpass(w, lo_alpha)


def note(name):
    names = {"C": 0, "C#": 1, "D": 2, "D#": 3, "E": 4, "F": 5, "F#": 6, "G": 7, "G#": 8, "A": 9, "A#": 10, "B": 11}
    pitch, octave = name[:-1], int(name[-1])
    midi = 12 * (octave + 1) + names[pitch]
    return 440.0 * 2 ** ((midi - 69) / 12)


# ---------------------------------------------------------------- sounds

def correct():
    b = silence(0.55)
    place(b, 0.5 * tone(note("E6"), 0.18, "bell", release=0.14), 0.0)
    place(b, 0.55 * tone(note("A6"), 0.40, "bell", release=0.35), 0.09)
    return b


def wrong():
    b = silence(0.5)
    place(b, 0.32 * tone(note("D#3"), 0.18, "square", release=0.06), 0.0)
    place(b, 0.32 * tone(note("C3"), 0.30, "square", release=0.2), 0.16)
    return lowpass(b, 0.25)


def tap():
    return 0.4 * tone(note("C6"), 0.06, "sine", attack=0.001, release=0.05)


def victory():
    """Short original fanfare: rising arpeggio then a held major chord."""
    b = silence(2.1)
    seq = [("C5", 0.0), ("E5", 0.11), ("G5", 0.22), ("C6", 0.33)]
    for n, at in seq:
        place(b, 0.22 * tone(note(n), 0.16, "brass", attack=0.01, release=0.08), at)
    chord = ["C5", "E5", "G5", "C6"]
    for n in chord:
        place(b, 0.13 * tone(note(n), 1.5, "brass", attack=0.02, release=0.9, vib=0.004), 0.48)
    # sparkle on top
    for i, n in enumerate(["G6", "C7", "E7", "G7"]):
        place(b, 0.08 * tone(note(n), 0.25, "bell", release=0.2), 0.55 + i * 0.07)
    return lowpass(b, 0.55)


def defeat():
    """Gentle descending 'aww' (not harsh: the learner should still feel welcome to retry)."""
    b = silence(1.6)
    seq = [("G4", 0.0, 0.32), ("F#4", 0.32, 0.32), ("F4", 0.64, 0.32), ("E4", 0.96, 0.6)]
    for n, at, d in seq:
        place(b, 0.2 * tone(note(n), d, "brass", attack=0.02, release=0.2, vib=0.012 if n == "E4" else 0.0), at)
    return lowpass(b, 0.3)


def applause():
    """Crowd applause: hundreds of short band-limited noise claps with random timing."""
    dur = 3.0
    b = silence(dur)
    n_clap = int(SR * 0.03)
    claps = [bandnoise(n_clap, 0.02, 0.45) * np.exp(-np.arange(n_clap) / (SR * 0.006)) for _ in range(24)]
    count = 520
    for _ in range(count):
        at = rng.uniform(0, dur - 0.05)
        clap = claps[rng.integers(len(claps))] * rng.uniform(0.3, 1.0)
        place(b, clap, at)
    shape = np.minimum(1, t(dur) / 0.25) * np.minimum(1, (dur - t(dur)) / 1.2)
    b *= shape
    return b / np.max(np.abs(b)) * 0.7


def level_up():
    b = silence(1.0)
    for i, n in enumerate(["G5", "B5", "D6", "G6"]):
        place(b, 0.25 * tone(note(n), 0.5 - i * 0.05, "bell", release=0.3), i * 0.08)
    return b


def message():
    b = silence(0.45)
    place(b, 0.4 * tone(note("A5"), 0.12, "bell", release=0.1), 0.0)
    place(b, 0.4 * tone(note("D6"), 0.3, "bell", release=0.25), 0.1)
    return b


SOUNDS = {
    "sfx_correct": correct,
    "sfx_wrong": wrong,
    "sfx_tap": tap,
    "sfx_victory": victory,
    "sfx_defeat": defeat,
    "sfx_applause": applause,
    "sfx_level_up": level_up,
    "sfx_message": message,
}


def write(name, data):
    data = np.clip(data, -1, 1)
    pcm = (data * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    dst = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", path, "-c:a", "libvorbis", "-q:a", "4", dst], check=True)
    os.unlink(path)
    print(dst, os.path.getsize(dst), "bytes")


if __name__ == "__main__":
    only = set(sys.argv[1:])
    for name, fn in SOUNDS.items():
        if not only or name in only:
            write(name, fn())
