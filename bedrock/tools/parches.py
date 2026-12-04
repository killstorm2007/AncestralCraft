"""Arreglos de escaleras que solo se aplican al add-on (el generador de Java tiene estos fallos).

1. Escaleras rectas (torres y subida a la atalaya) que acaban en un bloque entero que hay que saltar:
   ese bloque se cambia por un peldaño.
2. Pozo tras el trono: la abertura del norte dejaba una caída de unos 8 bloques junto a la llegada.
"""
import math

import bloques

PASO = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
PELDANO = "minecraft:deepslate_brick_stairs[facing=%s]"
BARANDA = "minecraft:deepslate_brick_wall"
POZO_X, POZO_Z, SUELO_Y = 10, 306 + 36, 64


def es_aire(estado):
    return bloques.partes(estado)[0] == "air"


def _peldano_hacia(estado, cara):
    nombre, p = bloques.partes(estado)
    return nombre.endswith("_stairs") and p.get("facing", "north") == cara and p.get("half") != "top"


def _entero(estado):
    nombre = bloques.partes(estado)[0]
    return not (nombre in ("air", "water") or nombre.endswith(("_stairs", "_slab", "_wall", "_carpet", "candle")))


def ultimo_peldano(bloque, x, y, z):
    """Si el peldaño de (x, y, z) es el último de un tramo y delante queda un bloque que saltar,
    devuelve ((x, y, z) de ese bloque, estado nuevo); si no, None. `bloque(x, y, z)` da el estado de Java."""
    estado = bloque(x, y, z)
    cara = bloques.partes(estado)[1].get("facing", "north")
    if not _peldano_hacia(estado, cara):
        return None
    dx, dz = PASO[cara]
    delante = (x + dx, y + 1, z + dz)
    if not _entero(bloque(*delante)):
        return None
    # Un tramo de verdad (tres peldaños seguidos) y sitio para pasar.
    if not all(_peldano_hacia(bloque(x - dx * n, y - n, z - dz * n), cara) for n in (1, 2)):
        return None
    libres = [(x, y + 1, z), (x, y + 2, z), (delante[0], y + 2, delante[2]), (delante[0], y + 3, delante[2])]
    if not all(es_aire(bloque(*p)) for p in libres):
        return None
    return delante, PELDANO % cara


def barandas_del_pozo():
    r = [(POZO_X + 1, SUELO_Y + 1, POZO_Z - n) for n in (2, 3, 4)]
    for dx in range(1, 7):
        for dz in range(-6, 0):
            if 4.5 < math.hypot(dx, dz) <= 5.5 and math.atan2(dx, -dz) <= 0.9:
                r.append((POZO_X + dx, SUELO_Y + 1, POZO_Z + dz))
    return [(p, BARANDA) for p in r]
