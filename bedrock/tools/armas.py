"""Armas de asta de la Parca y del caballero: Java las coloca por código (animation/Empunadura) y los brazos las
siguen. Aquí se hace la misma cuenta y se hornea a fotogramas de Bedrock.

Espacio de Java: píxeles, -y arriba, -z al frente; giros en orden ZYX. Los grados coinciden con los de Bedrock.
"""
import math
import os
import re

import referencia_java

FPS = 24


def sumar(a, b, k=1.0):
    return [x + y * k for x, y in zip(a, b)]


def punto(a, b):
    return sum(x * y for x, y in zip(a, b))


def cruz(a, b):
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]


def unitario(a):
    n = math.sqrt(punto(a, a)) or 1.0
    return [x / n for x in a]


def mezcla(a, b, k):
    return [x + (y - x) * k for x, y in zip(a, b)]


# Matrices 3×3 como lista de filas.
def columnas(x, y, z):
    return [[x[i], y[i], z[i]] for i in range(3)]


def por(m, n):
    return [[sum(m[i][k] * n[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def vec(m, v):
    return [punto(f, v) for f in m]


def traspuesta(m):
    return [list(c) for c in zip(*m)]


def matriz(euler):
    """Rz · Ry · Rx, en radianes."""
    x, y, z = euler
    rx = [[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]]
    ry = [[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]]
    rz = [[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]]
    return por(rz, por(ry, rx))


def euler(m):
    return [math.atan2(m[2][1], m[2][2]), math.asin(max(-1.0, min(1.0, -m[2][0]))), math.atan2(m[1][0], m[0][0])]


def orientacion(punta, hoja):
    y = unitario([-v for v in punta])
    x = unitario(sumar(hoja, y, -punto(hoja, y)))
    return columnas(x, y, cruz(x, y))


def recorrido(ruta, nombre):
    """Lee el array de posturas: (t, centro, punta, hoja, agarre, apoyo)."""
    with open(ruta, encoding="utf-8") as f:
        src = f.read()
    cuerpo = re.search(nombre + r" = \{(.*?)\};", src, re.S).group(1)
    r = []
    for args in re.findall(r"postura\((.*?)\)", cuerpo):
        n = [float(v.strip().rstrip("F")) for v in args.split(",")]
        r.append((n[0], n[1:4], unitario(n[4:7]), unitario(n[7:10]), n[10], n[11]))
    return r


def en(camino, t):
    if t <= camino[0][0]:
        return camino[0]
    for a, b in zip(camino, camino[1:]):
        if t > b[0]:
            continue
        k = (t - a[0]) / (b[0] - a[0])
        k = k * k * (3 - 2 * k)
        return (t, mezcla(a[1], b[1], k), unitario(mezcla(a[2], b[2], k)), unitario(mezcla(a[3], b[3], k)),
                a[4] + (b[4] - a[4]) * k, a[5] + (b[5] - a[5]) * k)
    return camino[-1]


def brazo(hombro, largo_brazo, largo_antebrazo, mano, codo):
    """Giros del brazo y del antebrazo para llevar la mano a `mano` con el codo hacia `codo`."""
    hacia = sumar(mano, hombro, -1)
    d = math.sqrt(punto(hacia, hacia))
    d = max(abs(largo_brazo - largo_antebrazo) + 0.1, min(largo_brazo + largo_antebrazo - 0.05, d))
    hacia = unitario(hacia)
    fuera = unitario(sumar(codo, hacia, -punto(codo, hacia)))
    a = (largo_brazo ** 2 - largo_antebrazo ** 2 + d * d) / (2 * d)
    h = math.sqrt(max(0.0, largo_brazo ** 2 - a * a))
    dir_brazo = sumar([v * a for v in hacia], fuera, h)
    dir_ante = sumar([v * d for v in hacia], dir_brazo, -1)
    lado = unitario(cruz(hacia, fuera))
    if lado[0] < 0:
        lado = [-v for v in lado]
    r1 = orientacion([-v for v in dir_brazo], lado)
    r2 = orientacion([-v for v in dir_ante], lado)
    return euler(r1), euler(por(traspuesta(r1), r2))


def postura_parca(p, huesos):
    _, centro, punta, hoja, agarre, apoyo = p
    giro = orientacion(punta, hoja)
    alta = sumar(centro, punta, apoyo)
    baja = sumar(centro, punta, -apoyo)
    siega = max(0.0, min(1.0, (-punta[2] - 0.2) * 2))
    otro = max(0.0, min(1.0, (agarre - 5) / 8)) * (1 - siega)
    der, ante_der = brazo(huesos["brazo_der"][0], 6, 5.5, alta, mezcla([1, 0.6, 0.5], [0.6, -1, 0.2], siega))
    izq, ante_izq = brazo(huesos["brazo_izq"][0], 6, 5.5, baja, mezcla([-1, 0.6, 0.5], [-1, -0.7, 0.3], otro))
    return {"guadana": (euler(giro), sumar(centro, punta, agarre)), "brazo_der": (der, None),
            "antebrazo_der": (ante_der, None), "brazo_izq": (izq, None), "antebrazo_izq": (ante_izq, None)}


MANO = [1.0, 11.5, 0.0]


def postura_caballero(p, huesos):
    _, centro, punta, hoja, agarre, apoyo = p
    giro_brazo = orientacion([-v for v in unitario(centro)], [1, 0, 0])
    giro_arma = orientacion(punta, unitario(cruz(punta, hoja)))
    a_brazo = traspuesta(giro_brazo)
    origen = sumar(vec(a_brazo, [v * agarre for v in punta]), MANO)
    r = {"brazo_der": (euler(giro_brazo), None), "alabarda": (euler(por(a_brazo, giro_arma)), origen)}
    pos_izq, rot_izq = huesos["brazo_izq"]
    izq = rot_izq
    if apoyo > 0:
        mano = sumar(vec(giro_brazo, MANO), huesos["brazo_der"][0])
        o = sumar(mano, pos_izq, -1)
        b = punto(o, punta)
        disc = b * b - punto(o, o) + MANO[1] ** 2
        s = -b + math.sqrt(disc) if disc > 0 else -b
        direccion = unitario(sumar([v * max(4.5, s) for v in punta], o))
        actual = vec(matriz(rot_izq), [0, 1, 0])
        izq = euler(orientacion([-v for v in mezcla(actual, direccion, apoyo)], [1, 0, 0]))
    r["brazo_izq"] = (izq, None)
    return r


MODELOS = {"parca": ("Parca", "SIEGA", postura_parca), "caballero_espectral": ("CaballeroEspectral", "GOLPE",
                                                                              postura_caballero)}


def reposo_de(huesos_java):
    """{hueso: (posición relativa al padre en Java, giro en radianes)} desde referencia_java.modelo."""
    r = {}
    for n, h in huesos_java.items():
        base = huesos_java[h["padre"]]["pivote_abs"] if h["padre"] else [0.0, 24.0, 0.0]
        d = [a - b for a, b in zip(h["pivote_abs"], base)]
        r[n] = ([d[0], -d[1], d[2]], [math.radians(v) for v in h["rotacion_grados"]])
    return r


def _cerca(valor, anterior):
    """El mismo ángulo sin saltos de vuelta entera."""
    return valor + 360 * round((anterior - valor) / 360)


def hornear(modelo, cliente_java, duracion):
    """(huesos fijos para la postura de reposo, canales del ataque como diferencia con ella)."""
    clase, array, calcular = MODELOS[modelo]
    ruta = os.path.join(cliente_java, "model", clase + "Model.java")
    huesos = reposo_de(referencia_java.modelo(ruta))
    camino = recorrido(ruta, array)

    def deltas(t):
        r = {}
        for h, (giro, pos) in calcular(en(camino, t), huesos).items():
            rest_pos, rest_giro = huesos[h]
            canal = {"rotation": [math.degrees(a - b) for a, b in zip(giro, rest_giro)]}
            if pos is not None:
                d = sumar(pos, rest_pos, -1)
                canal["position"] = [d[0], -d[1], d[2]]
            r[h] = canal
        return r

    def n(v):
        return [round(x, 3) + 0.0 for x in v]

    inicial = deltas(0.0)
    for canales in inicial.values():
        canales["rotation"] = [_cerca(v, 0) for v in canales["rotation"]]
    ataque, previo = {}, {h: c["rotation"] for h, c in inicial.items()}
    for i in range(int(math.ceil(duracion * FPS)) + 1):
        t = min(duracion, i / FPS)
        for h, canales in deltas(t).items():
            giro = [_cerca(v, a) for v, a in zip(canales["rotation"], previo[h])]
            previo[h] = giro
            destino = ataque.setdefault(h, {})
            destino.setdefault("rotation", {})["%.4f" % t] = n(sumar(giro, inicial[h]["rotation"], -1))
            if "position" in canales:
                destino.setdefault("position", {})["%.4f" % t] = n(sumar(canales["position"], inicial[h]["position"], -1))
    return {h: {c: n(v) for c, v in cs.items()} for h, cs in inicial.items()}, ataque
