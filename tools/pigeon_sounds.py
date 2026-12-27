"""Sintetiza los sonidos del pichoncito (OGG mono). Necesita numpy y ffmpeg."""
import os
import subprocess
import numpy as np

SR = 44100
OUT = 'src/main/resources/assets/voley/sounds/pigeon_chick/'


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    e[:a] = np.linspace(0, 1, a)
    e[n - r:] *= np.linspace(1, 0, r) ** 1.5
    return e


def tone(dur, notes, vibrato=0.0, depth=0.0, harmonic=0.15):
    """Silbido que recorre las notas dadas."""
    n = int(dur * SR)
    t = np.arange(n) / SR
    f = np.interp(np.linspace(0, 1, n), np.linspace(0, 1, len(notes)), notes)
    f = f * (1 + depth * np.sin(2 * np.pi * vibrato * t))
    phase = 2 * np.pi * np.cumsum(f) / SR
    return (np.sin(phase) + harmonic * np.sin(2 * phase)) * env(n, min(0.02, dur / 4), dur * 0.5)


def peep(high=3200):
    return tone(0.13, [high * 0.72, high, high * 0.85], 40, 0.01)


def coo(dur=0.45, base=520):
    """Arrullo de cría: grave, suave y con un temblor."""
    y = tone(dur, [base, base * 1.18, base * 0.92], harmonic=0.3)
    t = np.arange(len(y)) / SR
    return y * (0.65 + 0.35 * np.sin(2 * np.pi * 22 * t))


def silence(dur):
    return np.zeros(int(dur * SR))


def save(name, y, peak=0.6):
    y = y / np.abs(y).max() * peak
    pcm = (y * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], input=pcm, check=True)


os.makedirs(OUT, exist_ok=True)
save('ambient1', np.concatenate([peep(3000), silence(0.09), peep(3400)]))
save('ambient2', np.concatenate([peep(3100), silence(0.06), peep(3300), silence(0.06), peep(3600)]))
save('ambient3', coo(), 0.55)
save('hurt', tone(0.2, [3800, 3000, 2500], 30, 0.03), 0.7)
save('death', np.concatenate([peep(2800), silence(0.12), tone(0.5, [2400, 1900, 1300], 9, 0.02)]), 0.6)
