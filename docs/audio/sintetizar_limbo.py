"""Sintetiza el ambiente, la música y los efectos del Limbo (sin servicios externos). Necesita numpy y ffmpeg.
Uso: python sintetizar_limbo.py [bucle|ceniza|almas|osario|efectos ...]  (desde la raíz del proyecto)"""
import os, subprocess, sys
import numpy as np
SR = 44100
DEST = 'src/main/resources/assets/ancestralcraft/sounds/'


def t(s): return np.arange(int(s * SR)) / SR
def nota(m): return 440 * 2 ** ((m - 69) / 12)


def filtro(x, bajo, alto, suave=.35):
    f = np.fft.rfftfreq(len(x), 1 / SR); X = np.fft.rfft(x); lf = np.log2(np.maximum(f, 1))
    X *= 1 / (1 + np.exp(-(lf - np.log2(bajo)) / suave)) * 1 / (1 + np.exp((lf - np.log2(alto)) / suave))
    return np.fft.irfft(X, len(x))


def reverb(x, seg=5., mezcla=.5, brillo=3500, semilla=1):
    """Cola de caverna: ruido que decae, distinto en cada oído."""
    r = np.random.default_rng(semilla); n = int(seg * SR); env = np.exp(-np.arange(n) / SR * 6.9 / seg); sal = []
    for _ in range(2):
        ir = filtro(r.standard_normal(n), 120, brillo) * env; ir /= np.sqrt((ir ** 2).sum())
        m = len(x) + n; k = 1 << (m - 1).bit_length()
        w = np.fft.irfft(np.fft.rfft(x, k) * np.fft.rfft(ir, k), k)[:m]
        w[:len(x)] = w[:len(x)] * mezcla + x * (1 - mezcla); w[len(x):] *= mezcla; sal.append(w)
    return np.stack(sal)


def env(n, a, d):
    a = max(1, int(a * SR)); d = max(1, int(d * SR)); e = np.ones(n); a = min(a, n); d = min(d, n)
    e[:a] = np.sin(np.linspace(0, np.pi / 2, a)) ** 2; e[-d:] *= np.cos(np.linspace(0, np.pi / 2, d)) ** 2
    return e


def coro(m, s, r, brillo=5):
    """Colchón: varias voces algo desafinadas con pocos armónicos."""
    x = t(s); y = np.zeros(len(x))
    for _ in range(5):
        f = nota(m) * 2 ** (r.uniform(-7, 7) / 1200); vib = .004 * np.sin(2 * np.pi * r.uniform(.12, .35) * x + r.uniform(0, 6))
        fase = 2 * np.pi * np.cumsum(f * (1 + vib)) / SR + r.uniform(0, 6)
        for h in range(1, brillo + 1): y += np.sin(h * fase) / h ** 1.7
    return y * env(len(x), s * .35, s * .45) / 5


def campana(m, s, parciales=((1, 1, 1), (2.76, .5, .6), (5.4, .25, .35), (8.9, .12, .2))):
    x = t(s); f = nota(m)
    return sum(a * np.sin(2 * np.pi * f * p * x) * np.exp(-x * 4.5 / (s * d)) for p, a, d in parciales) * np.minimum(1, x / .004)


def hueso(m, s=.5): return campana(m, s, ((1, 1, .5), (3.9, .4, .15), (9.2, .2, .08)))


def tambor(s=1.6, f=52):
    x = t(s); return np.sin(2 * np.pi * (f * x + 14 * (1 - np.exp(-x * 18)) / 18 * 6)) * np.exp(-x * 4) * np.minimum(1, x / .003)


def poner(pista, y, s, g=1.):
    i = int(s * SR); y = y[:max(0, len(pista) - i)]; pista[i:i + len(y)] += y * g


def guardar(nombre, x, nivel=.7, q=3):
    x = np.atleast_2d(x); x = x / np.abs(x).max() * nivel; ruta = DEST + nombre + '.ogg'; os.makedirs(os.path.dirname(ruta), exist_ok=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', str(len(x)), '-i', '-', '-c:a', 'libvorbis', '-q:a', str(q), ruta],
                   input=x.T.astype('<f4').tobytes(), check=True)
    print(nombre, f'{x.shape[1] / SR:.1f}s', os.path.getsize(ruta) // 1024, 'KB')


def bucle():
    """Viento de caverna de 32 s sin costura: la cola se funde con el principio."""
    r = np.random.default_rng(7); s, c = 32, 6; n = int((s + c) * SR); x = np.arange(n) / SR; sal = []
    for k in range(2):
        v = filtro(r.standard_normal(n), 90, 420); w = filtro(r.standard_normal(n), 500, 1400)
        o1 = .55 + .45 * np.sin(2 * np.pi * x / 16 + k * .8); o2 = np.maximum(0, np.sin(2 * np.pi * x / 10.67 + 2 + k * .5)) ** 3
        d = sum(np.sin(2 * np.pi * f * x + k) * a for f, a in ((55, .5), (55.25, .4), (82.5, .22), (110.5, .1)))
        sal.append(v / v.std() * o1 * .5 + w / w.std() * o2 * .12 + d * .5)
    y = np.stack(sal); m = int(c * SR); L = int(s * SR); f = np.sin(np.linspace(0, np.pi / 2, m))
    z = y[:, :L].copy(); z[:, :m] = z[:, :m] * f + y[:, L:L + m] * np.cos(np.linspace(0, np.pi / 2, m)); guardar('limbo/bucle', z, .5, 2)


def cancion(nombre, acordes, seg, melodia, semilla, brillo, extra=None):
    r = np.random.default_rng(semilla); total = len(acordes) * seg + 4; seca = np.zeros(int(total * SR)); mojada = seca.copy()
    for i, ac in enumerate(acordes):
        for j, m in enumerate(ac): poner(mojada, coro(m, seg * 1.45, r, brillo), i * seg, .5 if j else .8)
    for s, m, g in melodia(r, len(acordes), seg): poner(mojada, campana(m, 5), s, g)
    if extra: extra(r, seca, mojada, seg, len(acordes))
    y = reverb(seca * .75 + mojada, 5.5, .55, 4200, semilla); y *= env(y.shape[1], 2.5, 5); guardar('musica/' + nombre, y, .62, 2)


def ceniza():
    ac = [(38, 50, 57, 65), (34, 50, 58, 65), (36, 48, 55, 64), (33, 45, 57, 60), (38, 53, 57, 62), (31, 50, 55, 62), (33, 49, 57, 64), (38, 50, 57, 62)]
    frase = {0: (77, 74, 69), 1: (70, 74), 3: (72, 69, 64), 4: (81, 77, 74), 5: (74, 70), 7: (69, 74)}
    def mel(r, n, seg):
        for i, ns in frase.items():
            for j, m in enumerate(ns): yield i * seg + 2 + j * 2.3 + r.uniform(-.1, .1), m, .5 - j * .08
    cancion('limbo_ceniza', ac, 9.5, mel, 11, 5)


def almas():
    ac = [(45, 57, 64, 71), (41, 57, 64, 69), (45, 60, 64, 76), (40, 55, 64, 71), (41, 60, 65, 72), (43, 59, 62, 71), (45, 57, 64, 72)]
    def mel(r, n, seg):                                        # gotas de cristal
        esc = (76, 79, 81, 83, 84, 88, 91)
        s = 1.5
        while s < n * seg - 3:
            m = esc[r.integers(len(esc))]; yield s, m, r.uniform(.12, .3)
            if r.random() < .4: yield s + .28, m + 7 if m < 84 else m - 5, .14
            s += r.uniform(1.1, 3.4)
    def aire(r, seca, moj, seg, n):
        v = filtro(r.standard_normal(len(moj)), 900, 3200); x = np.arange(len(moj)) / SR; moj += v / v.std() * .05 * np.maximum(0, np.sin(2 * np.pi * x / 13)) ** 2
    cancion('limbo_almas', ac, 11, mel, 23, 3, aire)


def osario():
    ac = [(40, 52, 55, 59), (41, 53, 57, 60), (40, 52, 59, 64), (38, 50, 53, 57), (36, 52, 55, 60), (41, 53, 56, 60), (40, 52, 55, 64)]
    def mel(r, n, seg):
        for i, m in ((1, 72), (3, 69), (5, 68), (6, 76)): yield i * seg + 4, m, .3
    def huesos(r, seca, moj, seg, n):
        paso = seg / 16; patron = {0: 64, 3: 67, 6: 64, 7: 71, 10: 65, 14: 64}
        for i in range(1, n):
            poner(seca, tambor(), i * seg, 1.5); poner(seca, tambor(1.2, 46), i * seg + paso * 8.06, .9)
            if i % 3 == 0: continue
            for p, m in patron.items():
                if r.random() < .8: poner(seca, hueso(m + 12, .45), i * seg + p * paso + r.uniform(-.015, .015), r.uniform(.25, .5))
    cancion('limbo_osario', ac, 10.5, mel, 37, 6, huesos)


def efectos():
    r = np.random.default_rng(5)
    for i, ms in enumerate(((45, 52), (50, 51), (40, 47, 57)), 1):  # ecos lejanos
        x = np.zeros(int(4 * SR))
        for m in ms: poner(x, coro(m + 12, 3.6, r, 4), 0, .5)
        poner(x, campana(ms[0] + 24, 3), .4, .35); poner(x, filtro(r.standard_normal(2 * SR), 200, 900) * env(2 * SR, 1, 1) * .5, .8)
        y = reverb(x, 5, .85, 2200, i); guardar(f'limbo/eco{i}', y[:, :int(7 * SR)] * env(int(7 * SR), .3, 2.5), .5, 2)
    x = np.zeros(int(2.6 * SR))                                       # sello: golpe, llama y acorde
    poner(x, tambor(1.2, 70), 0, 1.2); poner(x, filtro(r.standard_normal(int(1.8 * SR)), 300, 2600) * env(int(1.8 * SR), .15, 1.5) * 3, .05, .5)
    for j, m in enumerate((62, 69, 74, 81)): poner(x, campana(m, 2.2), .12 + j * .09, .5)
    guardar('limbo/sello', reverb(x, 2.5, .3).mean(0)[:int(4 * SR)] * env(int(4 * SR), .001, 1.2), .85)
    x = np.zeros(int(5 * SR)); g = filtro(r.standard_normal(5 * SR), 30, 160); poner(x, g / g.std() * env(5 * SR, .8, 2.5) * .5, 0)
    for _ in range(26):                                              # piedras que caen
        s = r.uniform(.4, 4); n = int(r.uniform(.12, .4) * SR); p = filtro(r.standard_normal(n), 80, r.uniform(400, 1500)); poner(x, p / p.std() * np.exp(-np.arange(n) / n * 6), s, r.uniform(.2, .7))
    guardar('limbo/pasadizo', reverb(x, 3, .3, 1800).mean(0)[:int(7 * SR)] * env(int(7 * SR), .05, 2), .9)
    x = np.zeros(int(2.2 * SR))                                       # corazón perdido: latido que se apaga y cristal roto
    poner(x, tambor(.8, 48), 0, 1.6); poner(x, tambor(.8, 42), .3, 1.1)
    for j, m in enumerate((74, 73, 67, 61)): poner(x, campana(m, 1.2), .35 + j * .14, .4)
    guardar('limbo/corazon_perdido', reverb(x, 1.8, .3).mean(0)[:int(3 * SR)] * env(int(3 * SR), .001, 1), .8)
    x = np.zeros(int(2.4 * SR)); poner(x, tambor(.7, 58), 0, 1.3); poner(x, tambor(.7, 62), .28, 1.3)
    for j, m in enumerate((62, 66, 69, 74, 78)): poner(x, campana(m, 1.8), .3 + j * .1, .45)
    guardar('limbo/corazon_ganado', reverb(x, 1.8, .3).mean(0)[:int(3.2 * SR)] * env(int(3.2 * SR), .001, 1.2), .8)


if __name__ == '__main__':
    todo = dict(bucle=bucle, ceniza=ceniza, almas=almas, osario=osario, efectos=efectos)
    for n in sys.argv[1:] or todo: todo[n]()
