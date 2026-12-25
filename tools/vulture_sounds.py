"""Sintetiza los sonidos del buitre (OGG mono). Necesita numpy, scipy y ffmpeg."""
import os
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt

SR = 44100
OUT = 'src/main/resources/assets/voley/sounds/vulture/'
rng = np.random.default_rng(11)


def band(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], 'bandpass', fs=SR, output='sos'), x)


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    e[:a] = np.linspace(0, 1, a)
    e[n - r:] *= np.linspace(1, 0, r) ** 1.5
    return e


def hiss(dur):
    """Siseo ronco: ruido agudo con un temblor de garganta."""
    n = int(dur * SR)
    t = np.arange(n) / SR
    y = band(rng.standard_normal(n), 1400, 5200) + 0.5 * band(rng.standard_normal(n), 600, 1400)
    y *= 1 + 0.35 * np.sin(2 * np.pi * 31 * t)
    return y / np.abs(y).max() * env(n, dur * 0.2, dur * 0.5)


def grunt(dur, f0, f1, rough=34):
    """Gruñido rasposo y grave que cae."""
    n = int(dur * SR)
    f = np.linspace(f0, f1, n) * (1 + 0.05 * band(rng.standard_normal(n), 15, 80) * 4)
    saw = 2 * ((np.cumsum(f) / SR) % 1) - 1
    src = saw + 0.7 * rng.standard_normal(n)
    src *= 1 + 0.85 * np.sin(2 * np.pi * rough * np.arange(n) / SR)
    y = band(src, 300, 700) + 0.8 * band(src, 900, 1400) + 0.4 * band(src, 2000, 2900)
    y = np.tanh(y / np.abs(y).max() * 3)
    return y * env(n, 0.03, dur * 0.4)


def silence(dur):
    return np.zeros(int(dur * SR))


def flap():
    n = int(0.42 * SR)
    y = band(rng.standard_normal(n), 60, 420)
    return y * np.sin(np.linspace(0, np.pi, n) ) ** 3


def save(name, y, peak=0.85):
    y = y / np.abs(y).max() * peak
    pcm = (y * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], input=pcm, check=True)


os.makedirs(OUT, exist_ok=True)
save('ambient1', hiss(0.8), 0.6)
save('ambient2', np.concatenate([grunt(0.28, 210, 160), silence(0.1), grunt(0.34, 200, 140)]))
save('ambient3', np.concatenate([grunt(0.3, 230, 170), hiss(0.45) * 0.6]))
save('hurt', grunt(0.3, 420, 270, rough=55))
save('death', np.concatenate([grunt(0.4, 360, 190, rough=45), silence(0.06), grunt(0.6, 210, 80, rough=22), hiss(0.5) * 0.35]))
save('flap', flap(), 0.6)
