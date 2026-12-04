"""Convierte los modelos de Blockbench del mod (formato "modded entity", bbmodel 5.0) a geometría y animaciones de Bedrock.

El eje X de Blockbench va al revés que el de Java y Bedrock, que comparten los mismos números.
"""
import json


def cargar(ruta):
    with open(ruta, encoding="utf-8") as f:
        return json.load(f)


def _n(v):
    """Número corto para el JSON: sin -0.0 ni decimales de sobra."""
    r = round(float(v), 4) + 0.0
    return int(r) if r == int(r) else r


def _caras(uv, tam):
    """UV por cara con tamaños sin redondear: Java no los redondea y el UV de caja de Bedrock sí."""
    u, v = uv
    w, h, d = tam
    caras = {
        "north": ([u + d, v + d], [w, h]),
        "south": ([u + 2 * d + w, v + d], [w, h]),
        "east": ([u, v + d], [d, h]),
        "west": ([u + d + w, v + d], [d, h]),
        "up": ([u + d, v], [w, d]),
        "down": ([u + d + w, v + d], [w, -d]),
    }
    return {c: {"uv": [_n(x) for x in a], "uv_size": [_n(x) for x in b]} for c, (a, b) in caras.items()}


def _cubo(e):
    a, b = e["from"], e["to"]
    tam = [b[i] - a[i] for i in range(3)]
    return {"origin": [_n(-b[0]), _n(a[1]), _n(a[2])], "size": [_n(t) for t in tam],
            "uv": _caras(e.get("uv_offset", [0, 0]), tam)}


def geometria(bb, identificador):
    elementos = {e["uuid"]: e for e in bb["elements"]}
    grupos = {g["uuid"]: g for g in bb["groups"]}
    huesos = [{"name": "raiz", "pivot": [0, 0, 0]}]

    def recorrer(nodos, padre):
        for nodo in nodos:
            if not isinstance(nodo, dict):
                continue
            g = grupos[nodo["uuid"]]
            x, y, z = g["origin"]
            hueso = {"name": g["name"], "parent": padre, "pivot": [_n(-x), _n(y), _n(z)]}
            rx, ry, rz = g.get("rotation", [0, 0, 0])
            if rx or ry or rz:
                hueso["rotation"] = [_n(-rx), _n(-ry), _n(rz)]
            cubos = [_cubo(elementos[h]) for h in nodo["children"] if isinstance(h, str)]
            if cubos:
                hueso["cubes"] = cubos
            huesos.append(hueso)
            recorrer(nodo["children"], g["name"])

    recorrer(bb["outliner"], "raiz")
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {
            "identifier": identificador,
            "texture_width": bb["resolution"]["width"],
            "texture_height": bb["resolution"]["height"],
            "visible_bounds_width": 4,
            "visible_bounds_height": 5,
            "visible_bounds_offset": [0, 1.5, 0],
        },
        "bones": huesos,
    }]}


SIGNOS = {"rotation": (-1, -1, 1), "position": (-1, 1, 1)}


def animaciones(bb, prefijo):
    r = {}
    for a in bb["animations"]:
        huesos = {}
        for an in a["animators"].values():
            canales = {}
            for k in sorted(an.get("keyframes", []), key=lambda k: k["time"]):
                p, s = k["data_points"][0], SIGNOS[k["channel"]]
                valor = [_n(float(p[e]) * s[i]) for i, e in enumerate("xyz")]
                clave = "%.4f" % k["time"]
                canales.setdefault(k["channel"], {})[clave] = (
                    {"post": valor, "lerp_mode": "catmullrom"} if k["interpolation"] == "catmullrom" else valor)
            if canales:
                huesos[an["name"]] = canales
        anim = {"animation_length": _n(a["length"]), "bones": huesos}
        if a["loop"] == "loop":
            anim["loop"] = True
        r["animation.%s.%s" % (prefijo, a["name"])] = anim
    return {"format_version": "1.8.0", "animations": r}
