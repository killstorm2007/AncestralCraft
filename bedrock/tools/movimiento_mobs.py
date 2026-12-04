"""Movimiento que el mod Java añade por código encima de las animaciones (setupAnim), traducido a Molang.

En Java `t` son ticks y los ángulos radianes; en Molang el tiempo va en segundos y los ángulos en grados.
Cada hueso devuelve {"rotation": [x, y, z], "position": [x, y, z]}, que Bedrock suma a las demás animaciones.
"""
import math

GRADOS = 180 / math.pi
PASO = "math.min(1, q.modified_move_speed)"


def _n(v):
    return ("%.4f" % v).rstrip("0").rstrip(".")


def _onda(fn, k, fase=0.0):
    """Mth.sin(t * k + fase)"""
    return "math.%s(q.life_time * %s + %s)" % (fn, _n(k * 20 * GRADOS), _n(fase * GRADOS))


def s(k, fase=0.0):
    return _onda("sin", k, fase)


def c(k, fase=0.0):
    return _onda("cos", k, fase)


def suma(*terminos, escala=GRADOS):
    """Suma de (coeficiente, expresión); sin expresión es una constante."""
    partes = []
    for t in terminos:
        coef, expr = t if isinstance(t, tuple) else (t, None)
        partes.append(_n(coef * escala) if expr is None else "%s * %s" % (_n(coef * escala), expr))
    return " + ".join(partes)


def pos(*terminos):
    return suma(*terminos, escala=1)


def _rot(x=0, y=0, z=0):
    return {"rotation": [x, y, z]}


def flotar(huesos):
    """FantasmaModelo.flotar, más la altura a la que los dibuja su renderer."""
    r = {
        "raiz": {"position": [0, pos(0.65 * 16, (0.15 * 16, s(0.09))), 0]},
        "cuerpo": _rot(suma((0.3, PASO), (0.04, s(0.07))), 0, suma((0.06, s(0.055)))),
        # La boca baja en vez de abrirse hacia fuera.
        "mandibula": {"rotation": [suma((-0.044, "math.max(0, %s)" % s(0.045))), 0, 0],
                      "position": [0, pos((-0.572, "math.max(0, %s)" % s(0.045))), 0]},
        "cabeza": _rot(0, 0, suma((0.07, s(0.05, 1)))),
    }
    for i in range(3):
        r["cola%d" % (i + 1)] = _rot(
            suma((0.1 + i * 0.07, s(0.13, -i * 0.9)), (0.1, PASO)),
            suma((0.08 + i * 0.05, s(0.08, -i * 0.7))))
    for i, lado in enumerate(("der", "izq")):
        signo = 1 if i == 0 else -1
        r["brazo_" + lado] = _rot(suma((0.12, s(0.09, i * 1.4)), (-0.2, PASO)), 0,
                                  suma((0.08 * signo, s(0.06, i)), 0.05 * signo))
        r["antebrazo_" + lado] = _rot(suma(-0.12, (0.1, s(0.11, i * 2.0))))
        r["cadena_" + lado] = _rot(suma((0.25, s(0.1, i * 2))), 0, suma((0.12, s(0.07, i))))
    for i in range(4):
        r["jiron_%d" % (i + 1)] = _rot(suma((0.15, s(0.11, i)), (0.3, PASO)), 0, suma((0.2, s(0.15, i * 1.3))))
    r["halo"] = {"rotation": [0, "q.life_time * %s" % _n(0.04 * 20 * GRADOS), 0], "position": [0, pos((-0.4, s(0.1))), 0]}
    return {h: v for h, v in r.items() if h in huesos}


def caballero():
    """CaballeroEspectralModel.vida (también el coloso)."""
    andar = "math.cos(q.modified_distance_moved * %s) * %s" % (_n(0.6 * GRADOS), PASO)
    return {
        "cuerpo": {"rotation": [suma((0.025, s(0.06)), (0.08, PASO)), 0, suma((0.05, andar))],
                   "position": [0, pos((-0.35, s(0.06))), 0]},
        "capa": _rot(suma(0.08, (0.06, s(0.09)), (0.35, PASO), (0.08, "%s * %s" % (s(0.4), PASO))), 0,
                     suma((0.04, s(0.07)))),
        "cabeza": _rot(0, "math.abs(q.target_y_rotation) < 2 ? (%s) : 0" % suma((0.35, s(0.025)))),
    }


def parca():
    """El final de ParcaModel.setupAnim."""
    return {
        "cuerpo": {"rotation": [suma((0.15, PASO), (0.03, s(0.05))), 0, 0], "position": [0, pos((-0.4, s(0.07))), 0]},
        "falda": _rot(suma((0.4, PASO), (0.07, s(0.11))), 0, suma((0.05, s(0.08)))),
    }


def gargola():
    """GargolaModel.vuelo."""
    # Las patas siguen a la cadera: se desplazan con el giro y el balanceo del cuerpo.
    giro = "(%s)" % suma(0.15, (0.05, s(0.07)))
    patas = [0, "%s - (2 * math.cos(%s) - math.sin(%s) - 2)" % (pos((0.6, s(0.45))), giro, giro),
             "2 * math.sin(%s) + math.cos(%s) - 1" % (giro, giro)]
    return {
        "ala_der": _rot(0, suma((0.12, c(0.45))), suma((0.35, s(0.45)))),
        "ala_izq": _rot(0, suma((-0.12, c(0.45))), suma((-0.35, s(0.45)))),
        "cuerpo": {"rotation": [suma(0.15, (0.05, s(0.07))), 0, 0], "position": [0, pos((0.6, s(0.45))), 0]},
        "cola": _rot(suma((0.15, s(0.09, 1))), suma((0.3, s(0.12)))),
        "brazo_der": _rot(suma(-0.3, (0.1, s(0.2)))),
        "brazo_izq": _rot(suma(-0.3, (0.1, s(0.2, 1)))),
        "pierna_der": {"rotation": [suma(0.4, (0.1, s(0.15))), 0, 0], "position": patas},
        "pierna_izq": {"rotation": [suma(0.4, (0.1, s(0.15, 1.5))), 0, 0], "position": patas},
        "cabeza": _rot(0, 0, suma((0.15, s(0.05)))),
    }


def mirar(mitad=False):
    """La cabeza sigue la mirada; la gárgola solo de lado y a la mitad."""
    return {"cabeza": _rot(0, "q.target_y_rotation * 0.5") if mitad
            else _rot("q.target_x_rotation", "q.target_y_rotation")}
