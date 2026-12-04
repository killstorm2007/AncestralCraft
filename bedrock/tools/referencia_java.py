"""Lee los modelos y animaciones del código Java del mod, solo para comprobar la conversión a Bedrock.

Devuelve las posiciones absolutas y con Y hacia arriba (Java cuenta hacia abajo desde 24), que es como las usa Bedrock.
"""
import math
import re

NUM = r"(-?\d+(?:\.\d+)?)F?"


def _nums(texto):
    return [float(n) for n in re.findall(r"-?\d+(?:\.\d+)?", texto.replace("F", ""))]


def modelo(ruta):
    with open(ruta, encoding="utf-8") as f:
        src = f.read()
    src = src[src.index("createLayer()"):]
    huesos, variables = {}, {"partdefinition": (None, (0.0, 0.0, 0.0))}
    patron = re.compile(
        r'PartDefinition (\w+) = (\w+)\.addOrReplaceChild\("(\w+)",\s*CubeListBuilder\.create\(\)(.*?),\s*'
        r'PartPose\.(\w+)(?:\(([^)]*)\))?\);', re.S)
    for var, padre_var, nombre, cubos, pose, args in patron.findall(src):
        padre, base = variables[padre_var]
        n = _nums(args) if args else []
        dx, dy, dz = n[:3] if pose.startswith("offset") else (0.0, 0.0, 0.0)
        rot = n[3:6] if pose == "offsetAndRotation" else [0.0, 0.0, 0.0]
        abs_ = (base[0] + dx, base[1] + dy, base[2] + dz)
        variables[var] = (nombre, abs_)
        lista = []
        for u, v, caja in re.findall(r"\.texOffs\((-?\d+), (-?\d+)\)\.addBox\((.*?), new CubeDeformation", cubos, re.S):
            x, y, z, w, h, d = _nums(caja)
            lista.append({"texoffs": [float(u), float(v)], "tam": [w, h, d],
                          "origen_abs": [abs_[0] + x, 24 - (abs_[1] + y + h), abs_[2] + z]})
        huesos[nombre] = {"padre": padre, "pivote_abs": [abs_[0], 24 - abs_[1], abs_[2]],
                          "rotacion_grados": [math.degrees(r) for r in rot], "cubos": lista}
    return huesos


def animacion(ruta):
    with open(ruta, encoding="utf-8") as f:
        src = f.read()
    r = {}
    for nombre, cuerpo in re.findall(r"AnimationDefinition (\w+) = (.*?)\.build\(\);", src, re.S):
        canales = {}
        for hueso, destino, claves in re.findall(
                r'addAnimation\("(\w+)",\s*new AnimationChannel\(AnimationChannel\.Targets\.(\w+),(.*?)\n\s*\)\)', cuerpo, re.S):
            canales[(hueso, destino.lower())] = [
                (float(t), _nums(vec), interp.lower()) for t, vec, interp in re.findall(
                    r"new Keyframe\(" + NUM + r", KeyframeAnimations\.\w+\((.*?)\), AnimationChannel\.Interpolations\.(\w+)\)",
                    claves)]
        r[nombre.lower()] = {"duracion": float(re.search(r"withLength\(" + NUM, cuerpo).group(1)),
                             "bucle": ".looping()" in cuerpo, "canales": canales}
    return r
