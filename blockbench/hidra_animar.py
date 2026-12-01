"""Crea las 9 animaciones de la hidra en blockbench/hidra.bbmodel, guarda, hace capturas de
fotogramas clave y exporta modelo, animaciones y textura a JSON para integrarlos en el mod."""
import json
import os

OUT = os.path.dirname(os.path.abspath(__file__)).replace("\\", "/")
B = "C:/Users/adrie/Downloads/AncestralCraft 26.3/blockbench/"
N = range(1, 9)


def kf(*pares, i="catmullrom"):
    return [{"time": t, "values": v, "interpolation": i} for t, v in pares]


def canal(hueso, valores, canal_="rotation"):
    return {"bone": hueso, "channel": canal_, "replace": True, "keyframes": valores}


def lado(nombre, signo):
    """Para huesos espejados: signo +1 en el derecho, -1 en el izquierdo."""
    return [nombre + "_der", nombre + "_izq"], [signo, -signo]


animaciones = {}

# REPOSO: cuellos ondulando con desfase, cola meciéndose, alas respirando.
huesos = []
for n in N:
    f = (n % 4) * 0.35
    huesos.append(canal("cuello_%d_a" % n, kf((0, [0, 0, 0]), (0.75 + f / 2, [3, 2, 0]), (1.5 + f / 2, [-2, -2, 0]), (3, [0, 0, 0]))))
    huesos.append(canal("cuello_%d_c" % n, kf((0, [0, 0, 0]), (1.0, [-4, 0, 0]), (2.0, [4, 0, 0]), (3, [0, 0, 0]))))
    huesos.append(canal("cabeza_%d" % n, kf((0, [0, 0, 0]), (1.2 + f / 3, [5, 3 if n < 5 else -3, 0]), (3, [0, 0, 0]))))
huesos += [canal("cola", kf((0, [0, 0, 0]), (1.5, [0, 8, 0]), (3, [0, 0, 0]))),
           canal("cola_b", kf((0, [0, 0, 0]), (1.5, [0, 10, 0]), (3, [0, 0, 0]))),
           canal("cola_c", kf((0, [0, 0, 0]), (1.5, [0, 14, 0]), (3, [0, 0, 0]))),
           canal("ala_der", kf((0, [0, 0, 0]), (1.5, [0, 0, -4]), (3, [0, 0, 0]))),
           canal("ala_izq", kf((0, [0, 0, 0]), (1.5, [0, 0, 4]), (3, [0, 0, 0])))]
animaciones["reposo"] = ("loop", 3.0, huesos)

# CAMINAR: patas en diagonal, cuerpo que sube y baja.
animaciones["caminar"] = ("loop", 1.2, [
    canal("pata_del_der", kf((0, [25, 0, 0]), (0.6, [-25, 0, 0]), (1.2, [25, 0, 0]))),
    canal("pata_tra_izq", kf((0, [25, 0, 0]), (0.6, [-25, 0, 0]), (1.2, [25, 0, 0]))),
    canal("pata_del_izq", kf((0, [-25, 0, 0]), (0.6, [25, 0, 0]), (1.2, [-25, 0, 0]))),
    canal("pata_tra_der", kf((0, [-25, 0, 0]), (0.6, [25, 0, 0]), (1.2, [-25, 0, 0]))),
    canal("cuerpo", kf((0, [0, 0, 0]), (0.3, [0, 1, 0]), (0.6, [0, 0, 0]), (0.9, [0, 1, 0]), (1.2, [0, 0, 0])), "position"),
    canal("cola", kf((0, [0, -8, 0]), (0.6, [0, 8, 0]), (1.2, [0, -8, 0])))])

# VOLAR: aleteo amplio, patas recogidas, cola estirada.
animaciones["volar"] = ("loop", 1.0, [
    canal("ala_der", kf((0, [0, 0, -30]), (0.5, [0, 0, 28]), (1.0, [0, 0, -30]))),
    canal("ala_izq", kf((0, [0, 0, 30]), (0.5, [0, 0, -28]), (1.0, [0, 0, 30]))),
    canal("cuerpo", kf((0, [0, 2, 0]), (0.5, [0, -2, 0]), (1.0, [0, 2, 0])), "position"),
    canal("pata_del_der", kf((0, [-45, 0, 0]), (1.0, [-45, 0, 0]))),
    canal("pata_del_izq", kf((0, [-45, 0, 0]), (1.0, [-45, 0, 0]))),
    canal("pata_tra_der", kf((0, [-60, 0, 0]), (1.0, [-60, 0, 0]))),
    canal("pata_tra_izq", kf((0, [-60, 0, 0]), (1.0, [-60, 0, 0]))),
    canal("cola", kf((0, [8, 0, 0]), (1.0, [8, 0, 0])))])

# GARRA: zarpazo con la pata delantera derecha, el cuerpo acompaña.
animaciones["garra"] = ("once", 0.8, [
    canal("pata_del_der", kf((0, [0, 0, 0]), (0.3, [70, 0, -15]), (0.45, [-40, 0, 5]), (0.8, [0, 0, 0]))),
    canal("cuerpo", kf((0, [0, 0, 0]), (0.3, [-6, 0, 3]), (0.45, [5, 0, -2]), (0.8, [0, 0, 0])))])

# MORDIDA: todas las cabezas se lanzan hacia delante y abajo.
huesos = []
for n in N:
    huesos.append(canal("cuello_%d_d" % n, kf((0, [0, 0, 0]), (0.2, [12, 0, 0]), (0.35, [-25, 0, 0]), (0.6, [0, 0, 0]))))
    huesos.append(canal("cabeza_%d" % n, kf((0, [0, 0, 0]), (0.2, [15, 0, 0]), (0.35, [-15, 0, 0]), (0.6, [0, 0, 0]))))
animaciones["mordida"] = ("once", 0.6, huesos)

# ALIENTO: cabezas atrás para coger aire y luego estiradas soltando el cono (3 s).
huesos = []
for n in N:
    huesos.append(canal("cuello_%d_c" % n, kf((0, [0, 0, 0]), (0.4, [15, 0, 0]), (0.7, [-8, 0, 0]), (2.6, [-8, 0, 0]), (3.0, [0, 0, 0]))))
    huesos.append(canal("cabeza_%d" % n, kf((0, [0, 0, 0]), (0.4, [25, 0, 0]), (0.7, [-12, 0, 0]), (2.6, [-12, 0, 0]), (3.0, [0, 0, 0]))))
animaciones["aliento"] = ("once", 3.0, huesos)

# COLETAZO: giro del cuerpo y barrido de la cola.
animaciones["coletazo"] = ("once", 1.0, [
    canal("cuerpo", kf((0, [0, 0, 0]), (0.3, [0, 25, 0]), (0.6, [0, -30, 0]), (1.0, [0, 0, 0]))),
    canal("cola", kf((0, [0, 0, 0]), (0.3, [0, -35, 0]), (0.6, [0, 45, 0]), (1.0, [0, 0, 0]))),
    canal("cola_b", kf((0, [0, 0, 0]), (0.35, [0, -30, 0]), (0.65, [0, 40, 0]), (1.0, [0, 0, 0]))),
    canal("cola_c", kf((0, [0, 0, 0]), (0.4, [0, -30, 0]), (0.7, [0, 40, 0]), (1.0, [0, 0, 0])))])

# RUGIDO: cabezas al cielo y alas desplegadas.
huesos = [canal("ala_der", kf((0, [0, 0, 0]), (0.4, [0, 0, -25]), (1.2, [0, 0, -25]), (1.5, [0, 0, 0]))),
          canal("ala_izq", kf((0, [0, 0, 0]), (0.4, [0, 0, 25]), (1.2, [0, 0, 25]), (1.5, [0, 0, 0])))]
for n in N:
    huesos.append(canal("cuello_%d_b" % n, kf((0, [0, 0, 0]), (0.4, [20, 0, 0]), (1.2, [22, 0, 0]), (1.5, [0, 0, 0]))))
    huesos.append(canal("cabeza_%d" % n, kf((0, [0, 0, 0]), (0.4, [35, 0, 0]), (1.2, [38, 0, 0]), (1.5, [0, 0, 0]))))
animaciones["rugido"] = ("once", 1.5, huesos)

# MUERTE: se ladea, las alas caen y los cuellos se desploman (se queda en la última pose).
huesos = [canal("cuerpo", kf((0, [0, 0, 0]), (1.5, [0, 0, 25]))),
          canal("cuerpo", kf((0, [0, 0, 0]), (1.5, [0, -6, 0])), "position"),
          canal("ala_der", kf((0, [0, 0, 0]), (1.5, [0, 0, 30]))),
          canal("ala_izq", kf((0, [0, 0, 0]), (1.5, [0, 0, -30])))]
for n in N:
    huesos.append(canal("cuello_%d_a" % n, kf((0, [0, 0, 0]), (1.2 + n * 0.05, [-35, 0, 0]))))
    huesos.append(canal("cabeza_%d" % n, kf((0, [0, 0, 0]), (1.5, [-20, 0, 0]))))
animaciones["muerte"] = ("hold", 1.6, huesos)

cam = lambda pos, tgt: {"position": pos, "target": tgt, "projection": "perspective", "fov": 45}
calls = [{"name": "project_file", "arguments": {"action": "open", "path": B + "hidra.bbmodel"}, "max": 60},
         {"name": "eval_code", "arguments": {"code": "Animation.all.slice().forEach(a=>a.remove(false)); return Animation.all.length;", "undo": False}, "max": 60}]
for nombre, (bucle, largo, huesos) in animaciones.items():
    calls += [{"name": "create_animation", "arguments": {"name": nombre, "loop": bucle, "length": largo}, "max": 80},
              {"name": "set_keyframes", "arguments": {"animation": nombre, "bones": huesos}, "max": 80}]
calls += [
    {"name": "project_file", "arguments": {"action": "save", "path": B + "hidra.bbmodel"}, "max": 80},
    {"name": "render_animation", "arguments": {"animation": "garra", "times": [0, 0.3, 0.45],
                                               "camera": cam([-150, 80, -150], [0, 25, -10]), "resolution": 420}, "save": "anim_garra"},
    {"name": "render_animation", "arguments": {"animation": "aliento", "times": [0.4, 1.5],
                                               "camera": cam([-150, 80, -150], [0, 25, -10]), "resolution": 420}, "save": "anim_aliento"},
    {"name": "render_animation", "arguments": {"animation": "volar", "times": [0, 0.5],
                                               "camera": cam([0, 160, -200], [0, 30, 0]), "resolution": 420}, "save": "anim_volar"},
    {"name": "eval_code", "arguments": {"code": "Project.modded_entity_version='1.17'; return Codecs.modded_entity.compile();", "result_file": OUT + "/exp_hidra_modelo.json"}, "max": 60},
    {"name": "eval_code", "arguments": {"code": "return AnimationCodec.codecs.modded_entity.compileFile(BBAnimation.all.slice());", "result_file": OUT + "/exp_hidra_anim.json"}, "max": 60},
    {"name": "eval_code", "arguments": {"code": "return Texture.all.map(t=>({name:t.name,w:t.width,h:t.height,data:t.getDataURL()}));", "result_file": OUT + "/exp_hidra_tex.json"}, "max": 60},
]
json.dump(calls, open(os.path.join(OUT, "animar_calls.json"), "w"))
print(len(calls), "llamadas")
