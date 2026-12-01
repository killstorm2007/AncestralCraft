"""Boceto de la hidra en cubos grises (Blockbench, modded_entity). Escala 1/2: el renderer la duplicará."""
import json
import os
import sys

OUT = os.path.dirname(os.path.abspath(__file__)).replace("\\", "/")
G = lambda n, p, o, r=None: dict(name=n, parent=p, origin=o, **({"rotation": r} if r else {}))
C = lambda n, p, f, t: dict(name=n + "_c", parent=p, **{"from": f, "to": t})


def espejo_x(c):
    d = json.loads(json.dumps(c))
    d["name"] = d["name"].replace("_der", "_izq")
    d["parent"] = d["parent"].replace("_der", "_izq")
    if "from" in d:
        d["from"][0], d["to"][0] = -d["to"][0], -d["from"][0]
    if "origin" in d:
        d["origin"][0] = -d["origin"][0]
    if "rotation" in d:
        d["rotation"] = [d["rotation"][0], -d["rotation"][1], -d["rotation"][2]]
    return d


grupos = [G("cuerpo", "root", [0, 22, 0]), G("cola", "cuerpo", [0, 22, 28], [-8, 0, 0]),
          G("cola_b", "cola", [0, 21, 40], [6, 0, 0]), G("cola_c", "cola_b", [0, 20.5, 52], [8, 0, 0])]
cubos = [C("torso", "cuerpo", [-12, 14, -14], [12, 32, 28]),
         C("pecho", "cuerpo", [-10, 12, -17], [10, 29, -8]),
         C("vientre", "cuerpo", [-9, 12, -8], [9, 14, 26]),
         C("cola_a", "cola", [-5, 17, 28], [5, 26, 40]),
         C("cola_b", "cola_b", [-3.5, 18, 40], [3.5, 24, 52]),
         C("cola_c", "cola_c", [-2, 19, 52], [2, 23, 63]),
         C("cola_punta", "cola_c", [-4, 20, 61], [4, 22, 67])]
# púas del lomo
for i, z in enumerate(range(-10, 28, 5)):
    cubos.append(C("pua_%d" % i, "cuerpo", [-1, 32, z], [1, 36 - (i % 2), z + 3]))

# patas (delantera y trasera derecha; se reflejan)
patas_g = [G("pata_del_der", "cuerpo", [-13, 20, -9]), G("pata_tra_der", "cuerpo", [-13, 20, 23])]
patas_c = []
for nombre, z in (("pata_del_der", -9), ("pata_tra_der", 23)):
    patas_c += [C(nombre + "_muslo", nombre, [-18, 8, z - 4], [-9, 22, z + 4]),
                C(nombre + "_pierna", nombre, [-17, 1, z - 3], [-10, 9, z + 3]),
                C(nombre + "_pie", nombre, [-18, 0, z - 7], [-9, 2, z + 3])]
    for k, x in enumerate((-18, -15, -12)):
        patas_c.append(C(nombre + "_garra%d" % k, nombre, [x, 0, z - 9], [x + 2, 1.5, z - 7]))
grupos += patas_g + [espejo_x(g) for g in patas_g]
cubos += patas_c + [espejo_x(c) for c in patas_c]

# alas grandes y abiertas: brazo, 4 dedos y 3 paneles de membrana
ala_g = [G("ala_der", "cuerpo", [-10, 30, 8], [0, -10, -32])]
ala_c = [C("ala_hombro_der", "ala_der", [-20, 28, 4], [-9, 34, 12]),
         C("ala_brazo_der", "ala_der", [-64, 29, 5], [-20, 33, 10]),
         C("ala_codo_der", "ala_der", [-40, 32, 4], [-36, 38, 8]),
         C("ala_garra_der", "ala_der", [-69, 27, 1], [-63, 34, 7]),
         C("ala_dedo1_der", "ala_der", [-64, 29.5, 10], [-61, 32, 58]),
         C("ala_dedo2_der", "ala_der", [-51, 29.5, 10], [-48, 32, 54]),
         C("ala_dedo3_der", "ala_der", [-37, 29.5, 10], [-34, 32, 47]),
         C("ala_dedo4_der", "ala_der", [-24, 29.5, 10], [-21, 32, 38]),
         C("ala_membrana1_der", "ala_der", [-62, 30.5, 10], [-50, 31, 55]),
         C("ala_membrana2_der", "ala_der", [-49, 30.5, 10], [-36, 31, 50]),
         C("ala_membrana3_der", "ala_der", [-35, 30.5, 10], [-11, 31, 40])]
grupos += ala_g + [espejo_x(g) for g in ala_g]
cubos += ala_c + [espejo_x(c) for c in ala_c]

# 8 cuellos en abanico, 4 segmentos + cabeza grande con cuernos, cresta y dientes
YAW = [-100, -70, -42, -16, 16, 42, 70, 100]
# Cuello de cisne: sube alto y se curva hacia delante y abajo, para que las cabezas queden
# al alcance de la espada (~5 bloques) sin perder altura en el arco (~8,5 bloques).
ALTO = [70, 66, 62, 66, 66, 62, 66, 70]
CURVA = [(-45, -45, -45), (-42, -46, -42), (-40, -45, -45), (-45, -48, -45),
         (-45, -48, -45), (-40, -45, -45), (-42, -46, -42), (-45, -45, -45)]
ABRIR = 0.0                                   # cada segmento se abre un poco más hacia fuera
GIRO_CABEZA = 40                              # la cabeza se levanta para mirar al frente
SEG = 13
for i in range(8):
    n = i + 1
    bx = -13 + i * 26 / 7
    by = 27 + (2 if 2 <= i <= 5 else 0)
    bz = -15
    nombres = ["cuello_%d_%s" % (n, l) for l in "abcd"]
    rot = [[ALTO[i], YAW[i], 0]] + [[c, YAW[i] * ABRIR, 0] for c in CURVA[i]]
    padre = "cuerpo"
    for k, nom in enumerate(nombres):
        grupos.append(G(nom, padre, [bx, by, bz - SEG * k], rot[k]))
        r = 3.3 - 0.3 * k
        z0, z1 = bz - SEG * (k + 1) - 0.5, bz - SEG * k
        cubos.append(C(nom, nom, [bx - r, by - r, z0], [bx + r, by + r, z1]))
        cubos.append(C(nom + "_pua", nom, [bx - 0.6, by + r, z0 + 4], [bx + 0.6, by + r + 2.5, z0 + 7]))
        padre = nom
    hz = bz - SEG * 4
    c = "cabeza_%d" % n
    grupos.append(G(c, padre, [bx, by, hz], [GIRO_CABEZA, 0, 0]))
    cubos += [C("craneo_%d" % n, c, [bx - 4.5, by - 3.5, hz - 11], [bx + 4.5, by + 4, hz]),
              C("ceja_%d" % n, c, [bx - 5, by + 2.5, hz - 11], [bx + 5, by + 4.5, hz - 7]),
              C("hocico_%d" % n, c, [bx - 3.2, by - 3, hz - 20], [bx + 3.2, by + 1.5, hz - 11]),
              C("mandibula_%d" % n, c, [bx - 3, by - 6.5, hz - 19], [bx + 3, by - 3.5, hz - 6]),
              C("dientes_sup_%d" % n, c, [bx - 2.8, by - 4, hz - 19.5], [bx + 2.8, by - 3, hz - 13]),
              C("dientes_inf_%d" % n, c, [bx - 2.6, by - 3.5, hz - 18.5], [bx + 2.6, by - 2.5, hz - 14]),
              C("cresta1_%d" % n, c, [bx - 0.7, by + 4, hz - 8], [bx + 0.7, by + 7, hz - 5]),
              C("cresta2_%d" % n, c, [bx - 0.7, by + 4, hz - 4], [bx + 0.7, by + 8, hz - 1])]
    for lado, x0 in (("der", bx - 6), ("izq", bx + 4.5)):
        cubos += [C("cuerno_%s_%d" % (lado, n), c, [x0, by + 2, hz - 5], [x0 + 1.5, by + 8, hz - 2]),
                  C("cuerno_%s_punta_%d" % (lado, n), c, [x0, by + 6.5, hz - 2], [x0 + 1.5, by + 8.5, hz + 5]),
                  C("aleta_%s_%d" % (lado, n), c, [x0 + (0 if lado == "der" else 1), by - 2, hz - 4], [x0 + (0.5 if lado == "der" else 1.5), by + 2, hz + 3])]

cam = lambda pos, tgt: {"position": pos, "target": tgt, "projection": "perspective", "fov": 45}
calls = [
    {"name": "create_project", "arguments": {"format": "modded_entity", "name": "hidra", "texture_width": 256, "texture_height": 256}, "max": 60},
    {"name": "add_groups", "arguments": {"groups": grupos}, "max": 60},
    {"name": "add_cubes", "arguments": {"cubes": cubos}, "max": 60},
    {"name": "create_texture", "arguments": {"name": "gris", "fill_color": "#9a9a9a", "apply_to_all": True}, "max": 50},
    {"name": "eval_code", "arguments": {"code": "Modes.options.edit.select(); unselectAllElements(); return 1;", "undo": False}, "max": 20},
    {"name": "project_file", "arguments": {"action": "save", "path": OUT + "/hidra_pose.bbmodel"}, "max": 100},
    {"name": "capture_screenshot", "arguments": {"camera": cam([-150, 110, -175], [0, 38, -10]), "resolution": 640, "background": "#3a3d44"}, "save": "pose_frente"},
    {"name": "capture_screenshot", "arguments": {"camera": cam([225, 60, -10], [0, 40, 0]), "resolution": 640, "background": "#3a3d44"}, "save": "pose_lado"},
    {"name": "capture_screenshot", "arguments": {"camera": cam([0, 280, 1], [0, 20, 0]), "resolution": 640, "background": "#3a3d44"}, "save": "pose_arriba"},
]
json.dump(calls, open(os.path.join(OUT, "pose_calls.json"), "w"))
json.dump({"groups": grupos, "cubes": cubos}, open(os.path.join(OUT, "pose_geo.json"), "w"))
print(len(grupos), "grupos,", len(cubos), "cubos")
