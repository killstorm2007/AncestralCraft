"""Detalla la textura de la Parca cara por cara (pliegues, tejido, hueso, madera y metal).

Uso: parca_pintar.py <textura original> <textura destino> [vista previa]
Las caras UV se leen de ParcaModel.java.
"""
import math
import random
import re
import sys

import numpy as np
from PIL import Image

orig, destino = sys.argv[1:3]
J = open('src/main/java/com/ancestralcraft/entity/client/model/ParcaModel.java', encoding='utf8').read()
N = r'(-?[\d.]+)F'
cubos, poses, padre = [], {}, {}
for m in re.finditer(r'PartDefinition (\w+) = (\w+)\.addOrReplaceChild\((.*?)\);\r?\n', J, re.S):
    p, pa, t = m.groups()
    padre[p] = pa
    q = re.search(r'PartPose\.offset(?:AndRotation)?\(([^)]*)\)', t).group(1)
    v = [float(x.strip().rstrip('F')) for x in q.split(',')]
    poses[p] = (v + [0] * 6)[:6]
    for c in re.finditer(r'texOffs\((\d+), (\d+)\)\.addBox\(' + ', '.join([N] * 6), t):
        g = list(map(float, c.groups()))
        cubos.append((p, int(g[0]), int(g[1]), g[2:5], g[5:8]))


def caras(u, v, w, h, d):
    return {'abajo': (u + d, v, w, d), 'arriba': (u + d + w, v, w, d), 'der': (u, v + d, d, h),
            'norte': (u + d, v + d, w, h), 'izq': (u + d + w, v + d, d, h), 'sur': (u + 2 * d + w, v + d, w, h)}


O = np.array(Image.open(orig).convert('RGBA'))
A = O.copy()
hecho = set()


def mez(a, b, k):
    k = max(0, min(1, k))
    return tuple(a[i] + (b[i] - a[i]) * k for i in range(3))


def rampa(cs, k):
    k = max(0, min(.999, k)) * (len(cs) - 1)
    i = int(k)
    return mez(cs[i], cs[i + 1], k - i)


TELA = [(11, 8, 17), (24, 19, 35), (41, 33, 57), (62, 51, 84), (90, 76, 116)]
HUESO = [(92, 78, 66), (146, 130, 108), (192, 179, 152), (222, 212, 188), (242, 236, 218)]
MADERA = [(24, 14, 10), (46, 29, 20), (74, 48, 31), (104, 70, 44)]
METAL = [(38, 40, 54), (78, 82, 100), (126, 131, 152), (182, 188, 206), (240, 246, 255)]


def material(p, dim):
    if p == 'guadana':
        return 'madera' if dim[1] > 5 else 'metal'
    if p == 'hoja':
        return 'metal'
    if p == 'cabeza' or dim == [2, 2, 2]:
        return 'hueso'
    return 'tela'


def tela(x, y, i, j, W, H, c, cara, ruido, f1, f2):
    t = j / max(1, H - 1)
    if c[2] > 75 and c[2] > c[1] * 1.8:                    # ribete: bordado morado
        return (176, 92, 232) if (x + y) % 4 == 0 else (112, 48, 158) if x % 2 else (74, 30, 108)
    if cara in ('arriba', 'abajo'):
        k = .36 + .12 * math.sin((i + j) * 1.1 + f1)
    else:                                                  # pliegues que caen y se abren hacia abajo
        onda = (math.sin(i * 1.65 + f1 + .45 * math.sin(j * .5 + f2)) * .6
                + math.sin(i * .8 + f2 - j * .12) * .4)
        k = .38 + onda * (.17 + .14 * t) - .10 * t
    k += .035 if (x + y) % 2 else -.035                    # trama
    k += (ruido - .5) * .10
    if j == 0:
        k += .13
    if j == H - 1:
        k += .10 if i % 3 else -.16                        # bajo deshilachado
    if ruido < .025:
        k += .22                                           # hilo suelto
    elif ruido > .975:
        k -= .22                                           # quemadura
    return rampa(TELA, k)


def hueso(x, y, i, j, W, H, c, ruido, grietas):
    if c[2] > 180 and c[1] < 130:                          # ojos
        return (236, 130, 255) if i % 2 else (178, 60, 250)
    if sum(c) / 3 < 60:                                    # cuencas y boca
        return (14, 8, 20)
    k = .80 - .28 * j / max(1, H - 1) + (ruido - .5) * .20
    if i in (0, W - 1):
        k -= .14
    if (i, j) in grietas:
        k -= .38
    elif (i - 1, j) in grietas:
        k += .10
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):        # sombra alrededor de las cuencas
        if 0 <= y + b < 128 and 0 <= x + a < 128 and O[y + b, x + a, 3] and O[y + b, x + a, :3].astype(int).sum() < 130:
            k -= .20
            break
    return rampa(HUESO, k)


for n, (p, u, v, pos, (w, h, d)) in enumerate(cubos):
    mat = material(p, [w, h, d])
    for cara, (x0, y0, fw, fh) in caras(u, v, w, h, d).items():
        r = random.Random(n * 31 + sum(map(ord, cara)))
        f1, f2 = r.random() * 6, r.random() * 6
        W, H = math.ceil(fw), math.ceil(fh)
        grietas = set()
        if mat == 'hueso' and fw * fh > 30:
            for _ in range(2):
                a, b = r.randrange(W), r.randrange(max(1, H - 4))
                for _ in range(r.randrange(3, 6)):
                    grietas.add((a, b))
                    b += 1
                    a += r.choice((-1, 0, 0, 1))
        for j in range(H):
            for i in range(W):
                x, y = int(x0) + i, int(y0) + j
                if not (0 <= x < 128 and 0 <= y < 128) or O[y, x, 3] == 0 or (x, y) in hecho:
                    continue
                hecho.add((x, y))
                c = tuple(int(q) for q in O[y, x, :3])
                ruido = r.random()
                if mat == 'tela':
                    nuevo = tela(x, y, i, j, W, H, c, cara, ruido, f1, f2)
                elif mat == 'hueso':
                    nuevo = hueso(x, y, i, j, W, H, c, ruido, grietas)
                elif mat == 'madera':
                    if j % 13 in (4, 5, 6):                # tira de cuero
                        nuevo = rampa(TELA, {4: .75, 5: .45, 6: .15}[j % 13])
                    else:
                        nuevo = rampa(MADERA, .48 + .24 * math.sin(j * .33 + f1 + i * 2) + (ruido - .5) * .30)
                else:
                    k = .10 + (sum(c) / 3 - 40) / 215 * .56 + .13 * math.sin((i + j * 2) * .9 + f1) + (ruido - .5) * .12
                    if j == H - 1 and H > 1:
                        k += .24                           # filo
                    if ruido < .05:
                        k -= .20                           # mella
                    nuevo = rampa(METAL, k)
                    if ruido > .97:
                        nuevo = mez(nuevo, (110, 62, 52), .35)   # óxido
                A[y, x, :3] = [int(max(0, min(255, q))) for q in nuevo]

# Calavera: nariz, pómulos y dientes (la cara norte de la cabeza empieza en 11,30).
A[34, 14, :3] = (40, 28, 34)
A[35, 14, :3] = (22, 14, 22)
for x in (12, 16):
    A[35, x, :3] = (120, 104, 88)
for x in range(12, 17):
    A[36, x, :3] = (232, 224, 200) if x % 2 == 0 else (70, 54, 48)
    A[37, x, :3] = (18, 10, 18)
Image.fromarray(A).save(destino)


# ---------------------------------------------------------------- vista previa
def rot(x, y, z):
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
            @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def mundo(p):
    M, T = np.eye(3), np.zeros(3)
    while p in poses:
        q = poses[p]
        R = rot(*q[3:])
        T = R @ T + np.array(q[:3])
        M = R @ M
        p = padre[p]
    return M, T


def dibujar(tex, yaw, esc=14, an=560, al=720):
    img = np.full((al, an, 3), (105, 115, 125), float)
    Z = np.full((al, an), 1e9)
    V = rot(.12, yaw, 0)
    yy, xx = np.mgrid[0:al, 0:an]
    P = np.stack([(xx - an / 2) / esc, (yy - 270) / esc, np.full(xx.shape, -100.)], -1)
    for p, u, v, pos, (w, h, d) in cubos:
        M, T = mundo(p)
        M, T = V @ M, V @ T
        o = (P - T) @ M
        dr = M.T @ np.array([0, 0, 1.])
        dr[abs(dr) < 1e-9] = 1e-9
        lo = np.array(pos)
        hi = lo + np.array([w, h, d])
        t1, t2 = (lo - o) / dr, (hi - o) / dr
        f = caras(u, v, w, h, d)
        # Primero las caras delanteras y después las traseras, para ver a través de los agujeros.
        for lejos in (False, True):
            T3 = np.maximum(t1, t2) if lejos else np.minimum(t1, t2)
            t = T3.min(-1) if lejos else T3.max(-1)
            eje = T3.argmin(-1) if lejos else T3.argmax(-1)
            ok = np.minimum(t1, t2).max(-1) < np.maximum(t1, t2).min(-1)
            q = o + t[..., None] * dr - lo
            X, Y, D = q[..., 0], q[..., 1], q[..., 2]
            s = -dr if lejos else dr
            for e, cara, a, b, luz in ((2, 'norte' if s[2] > 0 else 'sur', X if s[2] > 0 else w - X, Y, .95),
                                       (0, 'der' if s[0] > 0 else 'izq', d - D if s[0] > 0 else D, Y, .75),
                                       (1, 'abajo' if s[1] > 0 else 'arriba', X, d - D, 1.1)):
                x0, y0, fw, fh = f[cara]
                m = ok & (eje == e) & (t < Z)
                tx = np.clip(x0 + np.clip(a, 0, fw - .01), 0, 127).astype(int)
                ty = np.clip(y0 + np.clip(b, 0, fh - .01), 0, 127).astype(int)
                c = tex[ty, tx]
                m &= c[..., 3] > 25
                img[m] = np.minimum(255, c[m][:, :3] * luz * 1.25)
                Z[m] = t[m]
    return img


if len(sys.argv) > 3:
    vistas = [dibujar(O, .5), dibujar(A, .5), dibujar(A, math.pi + .5)]
    Image.fromarray(np.hstack(vistas).astype('uint8')).save(sys.argv[3])
