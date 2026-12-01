"""Construye la hidra final (pose de cisne), genera las UVs, pinta la textura y guarda
blockbench/hidra.bbmodel con capturas. Uso: python hidra_pintar.py (tras hidra_pose.py)."""
import json
import os

OUT = os.path.dirname(os.path.abspath(__file__)).replace("\\", "/")
B = "C:/Users/adrie/Downloads/AncestralCraft 26.3/blockbench/"
geo = json.load(open(os.path.join(OUT, "pose_geo.json")))
cubos = [c["name"] for c in geo["cubes"]]
T = lambda e, f="all": {"element": e, "faces": f}

ESCAMA, ESCAMA2, NEGRO, VIENTRE, MEMBRANA, HUESO, OJO = (
    "#1b2a4a", "#2c4a7a", "#0a0d16", "#4a6a8a", "#3a5878", "#cfc4a8", "#5ff0ff")

hueso = [c for c in cubos if any(k in c for k in ("cuerno", "pua", "dientes", "garra", "cresta", "codo"))]
claros = [c for c in cubos if c.startswith(("vientre", "pecho"))]
membranas = [c for c in cubos if "membrana" in c]
base = [{"element": "*", "color": ESCAMA}]
base += [{"element": c, "color": VIENTRE} for c in claros]
base += [{"element": c, "color": MEMBRANA} for c in membranas]
base += [{"element": c, "color": HUESO} for c in hueso]
base += [{"element": "mandibula_%d_c" % n, "color": "#16223c"} for n in range(1, 9)]

ops = []
# Escamas: moteado azul/negro en todo lo que no es hueso ni membrana.
for c in cubos:
    if c in hueso or c in membranas:
        continue
    ops.append({"type": "noise", "target": T(c), "color": NEGRO, "color2": ESCAMA2, "opacity": 0.45 if c not in claros else 0.2})
    # Volumen: luz arriba, sombra abajo en las caras laterales.
    ops.append({"type": "gradient", "target": T(c, ["north", "south", "east", "west"]),
                "stops": [{"at": 0, "color": "#5a7cb0", "opacity": 0.35}, {"at": 0.5, "color": ESCAMA, "opacity": 0},
                          {"at": 1, "color": "#05070c", "opacity": 0.6}]})
    ops.append({"type": "gradient", "target": T(c, ["up"]),
                "stops": [{"at": 0, "color": "#3f62a0", "opacity": 0.3}, {"at": 1, "color": "#3f62a0", "opacity": 0.1}]})
# Membranas: venas oscuras y borde más claro.
for c in membranas:
    ops.append({"type": "gradient", "target": T(c, ["up", "down"]),
                "stops": [{"at": 0, "color": "#6d8fb4", "opacity": 0.5}, {"at": 1, "color": "#101828", "opacity": 0.6}]})
    ops.append({"type": "noise", "target": T(c, ["up", "down"]), "color": "#22344f", "color2": "#56789c", "opacity": 0.3})
# Hueso: base más oscura, punta clara.
for c in hueso:
    ops.append({"type": "gradient", "target": T(c),
                "stops": [{"at": 0, "color": "#efe6cf", "opacity": 0.5}, {"at": 1, "color": "#6d6450", "opacity": 0.6}]})
# Ojos cian brillantes en los lados del cráneo y franja de escamas negras en la ceja.
for n in range(1, 9):
    for cara in ("east", "west"):
        ops.append({"type": "rect", "target": T("craneo_%d_c" % n, [cara]), "from": [0.05, 0.25], "to": [0.3, 0.45], "color": OJO})
        ops.append({"type": "rect", "target": T("craneo_%d_c" % n, [cara]), "from": [0.3, 0.25], "to": [0.36, 0.45], "color": NEGRO})
    ops.append({"type": "rect", "target": T("craneo_%d_c" % n, ["north"]), "from": [0.1, 0.2], "to": [0.3, 0.38], "color": OJO})
    ops.append({"type": "rect", "target": T("craneo_%d_c" % n, ["north"]), "from": [0.7, 0.2], "to": [0.9, 0.38], "color": OJO})
    ops.append({"type": "noise", "target": T("ceja_%d_c" % n), "color": NEGRO, "color2": "#121a2e", "opacity": 0.7})
    ops.append({"type": "rect", "target": T("hocico_%d_c" % n, ["north"]), "from": [0.15, 0.1], "to": [0.3, 0.3], "color": NEGRO})
    ops.append({"type": "rect", "target": T("hocico_%d_c" % n, ["north"]), "from": [0.7, 0.1], "to": [0.85, 0.3], "color": NEGRO})
# Lomo: franja negra a lo largo de la espalda y la cola.
for c in ("torso_c", "cola_a_c", "cola_b_c", "cola_c_c"):
    ops.append({"type": "rect", "target": T(c, ["up"]), "from": [0.38, 0], "to": [0.62, 1], "color": NEGRO, "opacity": 0.8})

cam = lambda pos, tgt: {"position": pos, "target": tgt, "projection": "perspective", "fov": 45}
llamadas = [c for c in json.load(open(os.path.join(OUT, "pose_calls.json")))
            if c["name"] not in ("project_file", "capture_screenshot")]
llamadas += [
    {"name": "eval_code", "arguments": {"code": "Modes.options.edit.select(); return 1;", "undo": False}, "max": 20},
    {"name": "generate_texture_template", "arguments": {"name": "hidra", "pixel_density": 16, "color": ESCAMA}, "max": 300},
    {"name": "eval_code", "arguments": {"code": "Texture.all.filter(t=>t.name.startsWith('gris')).forEach(t=>t.remove(true)); return Texture.all.map(t=>t.name+' '+t.width+'x'+t.height);", "undo": False}, "max": 300},
    {"name": "paint_faces", "arguments": {"targets": base}, "max": 200},
    {"name": "paint_texture", "arguments": {"ops": ops}, "max": 300},
    {"name": "project_file", "arguments": {"action": "save", "path": B + "hidra.bbmodel"}, "max": 100},
    {"name": "capture_screenshot", "arguments": {"camera": cam([-150, 95, -165], [0, 30, -10]), "resolution": 900, "background": "#3a3d44"}, "save": "final_frente"},
    {"name": "capture_screenshot", "arguments": {"camera": cam([210, 55, -20], [0, 30, 0]), "resolution": 900, "background": "#3a3d44"}, "save": "final_lado"},
    {"name": "capture_screenshot", "arguments": {"camera": cam([-60, 40, -110], [0, 30, -40]), "resolution": 900, "background": "#3a3d44"}, "save": "final_cabezas"},
]
json.dump(llamadas, open(os.path.join(OUT, "pintar_calls.json"), "w"))
print(len(llamadas), "llamadas,", len(ops), "operaciones de pintura")
