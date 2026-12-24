"""Sintetiza los sonidos del cuervo (OGG mono). Necesita numpy, scipy y ffmpeg."""
import os
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt

SR = 44100
OUT = 'src/main/resources/assets/voley/sounds/crow/'
rng = np.random.default_rng(7)


def band(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], 'bandpass', fs=SR, output='sos'), x)


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    e[:a] = np.linspace(0, 1, a)
    e[n - r:] *= np.linspace(1, 0, r) ** 1.5
    return e


def caw(dur, f0, f1, rough=68):
    """Graznido: onda áspera que sube un poco y cae, filtrada por tres formantes."""
    n = int(dur * SR)
    t = np.linspace(0, 1, n)
    f = f0 + (f1 - f0) * t ** 1.4 + 45 * np.sin(np.pi * np.minimum(1, t * 3))
    f *= 1 + 0.018 * band(rng.standard_normal(n), 20, 120) * 4
    phase = np.cumsum(f) / SR
    saw = 2 * (phase % 1) - 1
    src = saw + 0.55 * rng.standard_normal(n)
    src *= 1 + 0.6 * np.sin(2 * np.pi * rough * np.arange(n) / SR)
    y = 1.0 * band(src, 900, 1500) + 0.8 * band(src, 1700, 2400) + 0.35 * band(src, 2900, 3900) + 0.25 * band(src, 400, 700)
    y = np.tanh(y / np.abs(y).max() * 3)
    return y * env(n, 0.025, dur * 0.45)


def silence(dur):
    return np.zeros(int(dur * SR))


def flap():
    n = int(0.17 * SR)
    y = band(rng.standard_normal(n), 150, 900)
    return y * np.sin(np.linspace(0, np.pi, n)) ** 2


def save(name, y, peak=0.85):
    y = y / np.abs(y).max() * peak
    pcm = (y * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], input=pcm, check=True)


os.makedirs(OUT, exist_ok=True)
save('ambient1', np.concatenate([caw(0.34, 560, 430), silence(0.12), caw(0.38, 540, 400)]))
save('ambient2', caw(0.46, 520, 380))
save('ambient3', np.concatenate([caw(0.24, 600, 480), silence(0.08), caw(0.24, 590, 470), silence(0.08), caw(0.3, 570, 420)]))
save('hurt', caw(0.2, 820, 620, rough=95))
save('death', np.concatenate([caw(0.3, 700, 420, rough=90), silence(0.05), caw(0.55, 450, 230, rough=45)]))
save('flap', flap(), 0.5)
