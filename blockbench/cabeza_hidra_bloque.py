"""Genera el modelo de bloque y la textura de la Cabeza de Hidra (trofeo) a partir de la cabeza 1
de la hidra (blockbench/hidra.bbmodel), escalada para caber en un bloque.
Uso: python cabeza_hidra_bloque.py <carpeta assets/ancestralcraft>"""
import json
import os
import random
import sys

from PIL import Image

ASSETS = sys.argv[1]
modelo = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "hidra.bbmodel"), encoding="utf-8"))
cubos = [e for e in modelo["elements"] if e["name"].endswith("_1_c") and not e["name"].startswith(("cuello", "pua"))]

# Encajar en 16x16x16: escala uniforme y centrado (la cabeza mira a -z = norte).
mn = [min(c["from"][k] for c in cubos) for k in range(3)]
mx = [max(c["to"][k] for c in cubos) for k in range(3)]
s = min(15.0 / (mx[0] - mn[0]), 15.0 / (mx[1] - mn[1]), 15.5 / (mx[2] - mn[2]))
cen = [(mn[0] + mx[0]) / 2, mn[1], (mn[2] + mx[2]) / 2]
conv = lambda p: [round(8 + (p[0] - cen[0]) * s, 3), round((p[1] - cen[1]) * s, 3), round(8 + (p[2] - cen[2]) * s, 3)]

# Textura 32x32 por zonas: escamas (0-15, 0-15), hueso (16-31, 0-15), mandíbula (0-15, 16-31), ojo (16-23, 16-23).
random.seed(7)
im = Image.new("RGBA", (32, 32))
for y in range(32):
    for x in range(32):
        r = random.random()
        if x < 16 and y < 16:
            c = (10, 13, 22) if r < 0.2 else (44, 74, 122) if r < 0.45 else (27, 42, 74)
            if y < 3: c = tuple(min(255, v + 25) for v in c)
            if y > 12: c = tuple(int(v * 0.6) for v in c)
        elif y < 16:
            c = (207, 196, 168) if r < 0.7 else (160, 150, 125)
            if y > 11: c = (120, 110, 90)
        elif x < 16:
            c = (22, 34, 60) if r < 0.6 else (12, 18, 32)
        elif x < 24 and y < 24:
            c = (95, 240, 255) if 1 < x - 16 < 6 and 1 < y - 16 < 6 else (10, 13, 22)
        else:
            c = (27, 42, 74)
        im.putpixel((x, y), c + (255,))
os.makedirs(os.path.join(ASSETS, "textures/block"), exist_ok=True)
im.save(os.path.join(ASSETS, "textures/block/cabeza_hidra.png"))


def zona(nombre):
    if any(k in nombre for k in ("cuerno", "cresta", "dientes")):
        return [16, 0, 32, 16]
    if nombre.startswith("mandibula"):
        return [0, 16, 16, 32]
    return [0, 0, 16, 16]


elementos = []
for c in cubos:
    uv = zona(c["name"])
    uv = [v / 2 for v in uv]                                   # las UV de un modelo de bloque van de 0 a 16
    caras = {d: {"uv": uv, "texture": "#t"} for d in ("north", "south", "east", "west", "up", "down")}
    if c["name"].startswith("craneo"):
        # Ojos cian en los costados del cráneo.
        caras["east"] = {"uv": [8, 8, 12, 12], "texture": "#t"}
        caras["west"] = {"uv": [8, 8, 12, 12], "texture": "#t"}
    elementos.append({"name": c["name"], "from": conv(c["from"]), "to": conv(c["to"]), "faces": caras})

bloque = {"credit": "AncestralCraft - generado desde blockbench/hidra.bbmodel",
          "textures": {"t": "ancestralcraft:block/cabeza_hidra", "particle": "ancestralcraft:block/cabeza_hidra"},
          "elements": elementos,
          "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.6, 0.6, 0.6]},
                      "ground": {"translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
                      "fixed": {"rotation": [0, 180, 0], "scale": [0.7, 0.7, 0.7]},
                      "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
                      "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4, 0.4, 0.4]},
                      "head": {"translation": [0, 3, 0], "scale": [1, 1, 1]}}}
os.makedirs(os.path.join(ASSETS, "models/block"), exist_ok=True)
json.dump(bloque, open(os.path.join(ASSETS, "models/block/cabeza_hidra.json"), "w"), indent=1)

estados = {"variants": {f"facing={d}": ({"model": "ancestralcraft:block/cabeza_hidra", "y": y} if y else {"model": "ancestralcraft:block/cabeza_hidra"})
                        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
os.makedirs(os.path.join(ASSETS, "blockstates"), exist_ok=True)
json.dump(estados, open(os.path.join(ASSETS, "blockstates/cabeza_hidra.json"), "w"), indent=1)
os.makedirs(os.path.join(ASSETS, "items"), exist_ok=True)
json.dump({"model": {"type": "minecraft:model", "model": "ancestralcraft:block/cabeza_hidra"}},
          open(os.path.join(ASSETS, "items/cabeza_hidra.json"), "w"), indent=1)
print(len(elementos), "piezas, escala %.2f" % s)
