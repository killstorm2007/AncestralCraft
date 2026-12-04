"""Entidades de las habilidades de las espadas: la media luna del Tajo y las cabezas espectrales.

Uso: python tools/generar_espadas.py   (después de generar_mobs.py, que limpia las carpetas de entidades)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bbmodel  # noqa: E402
from generar_mobs import _copiar, _escribir, JAVA_ASSETS, NS  # noqa: E402

CENTRO_CABEZA = (0, 4, 4)


def entidad(nombre, propiedades=None):
    descripcion = {"identifier": NS + ":" + nombre, "is_spawnable": False, "is_summonable": True}
    if propiedades:
        descripcion["properties"] = propiedades
    return {"format_version": "1.26.50", "minecraft:entity": {"description": descripcion, "components": {
        "minecraft:type_family": {"family": [NS, "inanimate"]},
        "minecraft:health": {"value": 1, "max": 1},
        "minecraft:collision_box": {"width": 0.1, "height": 0.1},
        "minecraft:physics": {"has_gravity": False, "has_collision": False},
        "minecraft:pushable_by_entity": {},
        "minecraft:damage_sensor": {"triggers": [{"cause": "all", "deals_damage": "no"}]},
    }}}


def geometria_cabeza(hidra):
    """La primera cabeza de la Hidra con su mandíbula, centrada en el origen."""
    g = bbmodel.geometria(hidra, "geometry.%s.cabeza_espectral" % NS)
    geo = g["minecraft:geometry"][0]
    huesos = {h["name"]: h for h in geo["bones"]}
    cabeza, mandibula = huesos["cabeza_1"], huesos["mandibula_1"]
    d = [c - p for c, p in zip(CENTRO_CABEZA, cabeza["pivot"])]
    for hueso in (cabeza, mandibula):
        hueso["pivot"] = [round(a + b, 4) for a, b in zip(hueso["pivot"], d)]
        for cubo in hueso.get("cubes", []):
            cubo["origin"] = [round(a + b, 4) for a, b in zip(cubo["origin"], d)]
    cabeza.pop("rotation", None)
    cabeza.pop("parent", None)
    geo["bones"] = [cabeza, mandibula]
    return g


def geometria_tajo():
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.%s.tajo" % NS, "texture_width": 144, "texture_height": 32,
                        "visible_bounds_width": 6, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0, 0]},
        "bones": [{"name": "luna", "pivot": [0, 0, 0], "cubes": [{
            "origin": [-24, 0, -12], "size": [48, 0, 24],
            "uv": {"up": {"uv": [24, 0], "uv_size": [48, 24]}, "down": {"uv": [72, 0], "uv_size": [48, 24]}}}]}],
    }]}


def cliente(nombre, textura, controlador, animaciones, escala, texturas=None):
    return {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": NS + ":" + nombre,
        "materials": {"default": "entity_emissive_alpha"},
        "textures": texturas or {"default": textura},
        "geometry": {"default": "geometry.%s.%s" % (NS, nombre)},
        "render_controllers": [controlador],
        "animations": {k: "animation.%s.%s.%s" % (NS, nombre, k) for k in animaciones},
        "scripts": {"animate": list(animaciones), "scale": str(escala)},
    }}}


def generar(raiz, bp, rp):
    limbo = {NS + ":limbo": {"type": "bool", "default": False, "client_sync": True}}
    _escribir(os.path.join(bp, "entities", "tajo.json"), entidad("tajo", limbo))
    _escribir(os.path.join(bp, "entities", "cabeza_espectral.json"), entidad("cabeza_espectral"))

    ent, geo = os.path.join(rp, "entity"), os.path.join(rp, "models", "entity")
    _escribir(os.path.join(geo, "tajo.geo.json"), geometria_tajo())
    _escribir(os.path.join(geo, "cabeza_espectral.geo.json"),
              geometria_cabeza(bbmodel.cargar(os.path.join(raiz, "..", "blockbench", "hidra.bbmodel"))))

    tex = os.path.join(raiz, JAVA_ASSETS, "textures", "entity")
    for nombre in ("tajo_ancestral", "tajo_limbo", "hidra"):
        destino = "cabeza_espectral" if nombre == "hidra" else nombre
        _copiar(os.path.join(tex, nombre + ".png"), os.path.join(rp, "textures", "entity", destino + ".png"))

    _escribir(os.path.join(ent, "tajo.entity.json"), cliente(
        "tajo", None, "controller.render.%s.tajo" % NS, ["girar"], 1.0,
        {"ancestral": "textures/entity/tajo_ancestral", "limbo": "textures/entity/tajo_limbo"}))
    _escribir(os.path.join(rp, "render_controllers", "tajo.render_controllers.json"), {
        "format_version": "1.8.0", "render_controllers": {"controller.render.%s.tajo" % NS: {
            "geometry": "Geometry.default", "materials": [{"*": "Material.default"}],
            "arrays": {"textures": {"Array.luna": ["Texture.ancestral", "Texture.limbo"]}},
            "textures": ["Array.luna[q.property('%s:limbo')]" % NS]}}})
    _escribir(os.path.join(ent, "cabeza_espectral.entity.json"), cliente(
        "cabeza_espectral", "textures/entity/cabeza_espectral", "controller.render.default", ["morder"], 0.8))

    # La media luna se ensancha en la del Limbo (4 bloques frente a 3) y va algo inclinada.
    ancho = "q.property('%s:limbo') ? 1.333 : 1" % NS
    _escribir(os.path.join(rp, "animations", "tajo.animation.json"), {"format_version": "1.8.0", "animations": {
        "animation.%s.tajo.girar" % NS: {"loop": True, "bones": {"luna": {
            "rotation": ["q.target_x_rotation", 0, 12], "scale": [ancho, 1, ancho]}}}}})
    _escribir(os.path.join(rp, "animations", "cabeza_espectral.animation.json"), {
        "format_version": "1.8.0", "animations": {"animation.%s.cabeza_espectral.morder" % NS: {
            "loop": True, "bones": {
                "mandibula_1": {"rotation": ["12 + math.sin(q.life_time * 400) * 10", 0, 0]},
                "cabeza_1": {"rotation": ["q.target_x_rotation", 0, 0]}}}}})


def main():
    raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    generar(raiz, os.path.join(raiz, "behavior_pack"), os.path.join(raiz, "resource_pack"))
    print("Entidades de las espadas generadas.")


if __name__ == "__main__":
    main()
