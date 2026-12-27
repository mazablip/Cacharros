"""Sintetiza los sonidos del gorrión (OGG mono). Necesita numpy y ffmpeg."""
import os
import subprocess
import numpy as np

SR = 44100
OUT = 'src/main/resources/assets/voley/sounds/sparrow/'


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


def chip(high=5200, low=3200, dur=0.07):
    """El «chip» seco del gorrión: un barrido rápido hacia abajo con algo de aspereza."""
    y = tone(dur, [high * 0.8, high, low], 90, 0.04, harmonic=0.3)
    t = np.arange(len(y)) / SR
    return y * (0.75 + 0.25 * np.sin(2 * np.pi * 140 * t))


def chirrup():
    """«Chirrip»: sube, baja y vuelve a subir."""
    return tone(0.14, [3400, 5000, 3600, 4600], 110, 0.05, harmonic=0.25)


def silence(dur):
    return np.zeros(int(dur * SR))


def save(name, y, peak=0.6):
    y = y / np.abs(y).max() * peak
    pcm = (y * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], input=pcm, check=True)


os.makedirs(OUT, exist_ok=True)
save('ambient1', np.concatenate([chip(), silence(0.16), chip(5600, 3400)]))
save('ambient2', np.concatenate([chirrup(), silence(0.1), chip(4800, 3000)]))
save('ambient3', np.concatenate([chip(), silence(0.07), chip(5400, 3300), silence(0.07), chirrup()]), 0.55)
save('hurt', tone(0.16, [6200, 4800, 3000], 60, 0.08, harmonic=0.3), 0.7)
save('death', np.concatenate([chirrup(), silence(0.1), tone(0.45, [4200, 3000, 1800], 14, 0.04)]), 0.6)
