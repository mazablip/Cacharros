"""Sintetiza los sonidos del ave fénix (OGG mono). Necesita numpy, scipy y ffmpeg."""
import os
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt

SR = 44100
OUT = 'src/main/resources/assets/voley/sounds/phoenix/'
rng = np.random.default_rng(23)


def band(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], 'bandpass', fs=SR, output='sos'), x)


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    e[:a] = np.linspace(0, 1, a)
    e[n - r:] *= np.linspace(1, 0, r) ** 1.5
    return e


def cry(dur, notes, vibrato=6.5):
    """Canto aflautado que recorre las notas dadas, con vibrato y armónicos."""
    n = int(dur * SR)
    t = np.arange(n) / SR
    f = np.interp(np.linspace(0, 1, n), np.linspace(0, 1, len(notes)), notes)
    f = f * (1 + 0.012 * np.sin(2 * np.pi * vibrato * t))
    phase = 2 * np.pi * np.cumsum(f) / SR
    y = np.sin(phase) + 0.4 * np.sin(2 * phase) + 0.18 * np.sin(3 * phase)
    return y * env(n, dur * 0.12, dur * 0.45)


def whoosh(dur, lo, hi):
    n = int(dur * SR)
    y = band(rng.standard_normal(n), lo, hi)
    return y / np.abs(y).max() * np.sin(np.linspace(0, np.pi, n)) ** 2


def crackle(dur, rate=45):
    """Chisporroteo: chasquidos sueltos."""
    n = int(dur * SR)
    y = np.zeros(n)
    for start in rng.integers(0, n - 300, int(dur * rate)):
        y[start:start + 300] += rng.standard_normal(300) * np.exp(-np.arange(300) / 40) * rng.uniform(0.3, 1)
    y = band(y, 1500, 7000)
    return y / np.abs(y).max()


def silence(dur):
    return np.zeros(int(dur * SR))


def mix(*parts):
    out = np.zeros(max(len(p) for p in parts))
    for p in parts:
        out[:len(p)] += p
    return out


def save(name, y, peak=0.8):
    y = y / np.abs(y).max() * peak
    pcm = (y * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], input=pcm, check=True)


os.makedirs(OUT, exist_ok=True)
save('ambient1', cry(1.1, [880, 1320, 1180, 1500, 990]), 0.6)
save('ambient2', np.concatenate([cry(0.45, [990, 1480]), silence(0.08), cry(0.8, [1320, 1760, 1100])]), 0.6)
save('hurt', cry(0.32, [1900, 1500, 1150], 14))
save('death', mix(cry(1.3, [1600, 1200, 700, 420]), 0.7 * whoosh(1.3, 200, 2200), 0.6 * crackle(1.3)))
save('flap', mix(whoosh(0.4, 120, 800), 0.25 * crackle(0.4)), 0.5)
save('rebirth', mix(0.8 * whoosh(1.6, 250, 3500), 0.5 * crackle(1.6),
                    np.concatenate([silence(0.35), cry(1.2, [660, 990, 1320, 1980])])))
