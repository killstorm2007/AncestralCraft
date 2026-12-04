"""La Hidra: cuerpo, cabezas, bola de aliento, sonidos y cabeza trofeo.

Uso: python tools/generar_hidra.py   (después de generar_objetos.py y generar_mobs.py, que limpian carpetas)
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bbmodel  # noqa: E402
import referencia_java  # noqa: E402
import textos  # noqa: E402
from generar_mobs import _copiar, _escribir, CLIENTE_JAVA, JAVA_ASSETS, NS  # noqa: E402

CORTADAS = (NS + ":cortadas_a", NS + ":cortadas_b")
VOLANDO = NS + ":volando"
ANIM = "animation.%s.hidra." % NS
ATAQUES = ("garra", "mordida", "aliento", "coletazo", "rugido")
SONIDOS = ("rugido", "dano", "muerte", "aleteo", "aliento", "mordida")


def animaciones():
    ref = referencia_java.animacion(os.path.join(CLIENTE_JAVA, "animation", "HidraAnimations.java"))
    r = {}
    for nombre, a in ref.items():
        huesos = {}
        for (hueso, canal), claves in a["canales"].items():
            destino = huesos.setdefault(hueso, {}).setdefault(canal, {})
            for t, v, interp in claves:
                v = [bbmodel._n(x) for x in v]
                destino["%.4f" % t] = {"post": v, "lerp_mode": "catmullrom"} if interp == "catmullrom" else v
        anim = {"animation_length": bbmodel._n(a["duracion"]), "bones": huesos}
        if a["bucle"]:
            anim["loop"] = True
        elif nombre == "muerte":
            anim["loop"] = "hold_on_last_frame"
        r[ANIM + nombre] = anim
    r[ANIM + "caminar"]["anim_time_update"] = "q.modified_distance_moved * 0.1"
    return {"format_version": "1.8.0", "animations": r}


def cliente():
    nombres = ("reposo", "caminar", "volar", "muerte", "cuellos") + ATAQUES
    return {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": NS + ":hidra",
        "materials": {"default": "entity_alphatest"},
        "textures": {"default": "textures/entity/hidra"},
        "geometry": {"default": "geometry.%s.hidra" % NS},
        "render_controllers": ["controller.render.%s.hidra" % NS],
        "animations": {n: ANIM + n for n in nombres},
        "scripts": {
            "scale": "3.0",
            # Los ataques los lanza el servidor con playAnimation.
            "animate": [
                {"reposo": "q.is_alive && !q.property('%s')" % VOLANDO},
                {"volar": "q.is_alive && q.property('%s')" % VOLANDO},
                {"caminar": "q.is_alive && !q.property('%s') && q.modified_move_speed > 0.01" % VOLANDO},
                {"cuellos": "q.is_alive"},
                {"muerte": "!q.is_alive"}],
        },
    }}}


def render():
    partes = [{"*": True}]
    for i in range(8):
        bit = "math.mod(math.floor(q.property('%s') / %d), 2)" % (CORTADAS[i // 4], 2 ** (i % 4))
        for hueso in ("cabeza_%d" % (i + 1), "mandibula_%d" % (i + 1)):
            partes.append({hueso: "%s == 0" % bit})
    return {"format_version": "1.10.0", "render_controllers": {"controller.render.%s.hidra" % NS: {
        "geometry": "Geometry.default", "materials": [{"*": "Material.default"}],
        "textures": ["Texture.default"], "part_visibility": partes}}}


def entidad(nombre, ancho, alto, extra=None, propiedades=None, familias=("monster", "mob")):
    c = {
        "minecraft:type_family": {"family": list(familias) + [NS]},
        "minecraft:health": {"value": 500, "max": 500},
        "minecraft:collision_box": {"width": ancho, "height": alto},
        "minecraft:physics": {"has_gravity": False, "has_collision": False},
        "minecraft:knockback_resistance": {"value": 1},
        # El agua, el fuego y las caídas no le hacen nada; el resto lo reparte el script.
        "minecraft:damage_sensor": {"triggers": [
            {"cause": c_, "deals_damage": "no"} for c_ in ("fall", "fire", "fire_tick", "lava", "suffocation", "drowning")]},
        "minecraft:fire_immune": {},
        "minecraft:conditional_bandwidth_optimization": {},
    }
    c.update(extra or {})
    descripcion = {"identifier": NS + ":" + nombre, "is_spawnable": False, "is_summonable": True}
    if propiedades:
        descripcion["properties"] = propiedades
    return {"format_version": "1.26.50", "minecraft:entity": {"description": descripcion, "components": c}}


# El tronco mide 4,4 × 4,6 bloques entre Y 2,2 y 6,8 y las patas llegan al suelo; la caja del Java se quedaba corta.
CAJA_CABEZA = 2.4


def golpeable(ancho, alto):
    return {"hitboxes": [{"width": ancho, "height": alto, "pivot": [0, alto / 2, 0]}]}


def sencillo(nombre, textura, geometria):
    return {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": NS + ":" + nombre,
        "materials": {"default": "entity_alphatest"},
        "textures": {"default": textura},
        "geometry": {"default": geometria},
        "render_controllers": ["controller.render.default"],
    }}}


def geometria_vacia(nombre, cubo=None):
    hueso = {"name": "raiz", "pivot": [0, 0, 0]}
    if cubo:
        hueso["cubes"] = [cubo]
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.%s.%s" % (NS, nombre), "texture_width": 16, "texture_height": 16},
        "bones": [hueso]}]}


def cuellos_vivos():
    """HidraModel.moverCuellos sin la mirada: balanceo de cada cuello, cabezas alzadas y siseo con la boca.

    En Java los radianes se suman a la pose; aquí, los mismos en grados.
    """
    def g(radianes):
        return bbmodel._n(math.degrees(radianes))

    def onda(velocidad, desfase, amplitud):
        return "math.sin(q.life_time * %s + %s) * %s" % (g(velocidad * 20), g(desfase), g(amplitud))

    huesos = {}
    for i in range(8):
        f, lado, n = i * 0.9, 1 if i < 4 else -1, i + 1
        periodo = 180 + i * 11
        fase = "math.mod(q.life_time * 20 + %d, %d)" % (i * 37, periodo)
        siseo = "(%s < 26 ? math.sin(%s * %s) : 0)" % (fase, fase, bbmodel._n(180 / 26))
        huesos["cuello_%d_a" % n] = {"rotation": [onda(0.06, f * 1.3, 0.10), onda(0.045, f, 0.18), 0]}
        huesos["cuello_%d_b" % n] = {"rotation": [onda(0.07, f + 0.5, 0.12), onda(0.055, f + 1.0, 0.20 * lado), 0]}
        huesos["cuello_%d_c" % n] = {"rotation": [onda(0.08, f + 2.0, 0.14), onda(0.065, f + 2.5, 0.16), 0]}
        huesos["cuello_%d_d" % n] = {"rotation": ["%s - %s * %s" % (onda(0.09, f + 3.0, 0.10), siseo, g(0.25)), 0, 0]}
        huesos["cabeza_%d" % n] = {"rotation": [
            "%s + %s - %s * %s" % (g(-0.45), onda(0.1, f, 0.08), siseo, g(0.2)),
            onda(0.075, f + 1.5, 0.12),
            "%s + %s * %s" % (onda(0.05, f, 0.10), siseo, g(0.15 * lado))]}
        huesos["mandibula_%d" % n] = {"rotation": [
            "math.max(%s + %s, %s * %s)" % (g(0.05), onda(0.08, f, 0.04), siseo, g(0.55)), 0, 0]}
    return {"loop": True, "bones": huesos}


def geometria_trofeo(bb):
    """La cabeza 1 de la Hidra, con su misma textura, encajada en un bloque y mirando al norte."""
    huesos = {h["name"]: h for h in bbmodel.geometria(bb, "x")["minecraft:geometry"][0]["bones"]}
    cubos = huesos["cabeza_1"]["cubes"] + huesos["mandibula_1"]["cubes"]
    minimo = [min(c["origin"][i] for c in cubos) for i in range(3)]
    maximo = [max(c["origin"][i] + c["size"][i] for c in cubos) for i in range(3)]
    s = min(15.0 / (maximo[i] - minimo[i]) for i in range(3))
    centro = [(minimo[0] + maximo[0]) / 2, minimo[1], (minimo[2] + maximo[2]) / 2]
    r = [{"origin": [bbmodel._n((c["origin"][i] - centro[i]) * s) for i in range(3)],
          "size": [bbmodel._n(v * s) for v in c["size"]], "uv": c["uv"]} for c in cubos]
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.%s.cabeza_hidra" % NS, "texture_width": bb["resolution"]["width"],
                        "texture_height": bb["resolution"]["height"]},
        "bones": [{"name": "craneo", "pivot": [0, 0, 0], "cubes": r}]}]}


def bloque_trofeo():
    id_ = NS + ":cabeza_hidra"
    return {"format_version": "1.26.60", "minecraft:block": {
        "description": {"identifier": id_, "menu_category": {"category": "construction"},
                        "traits": {"minecraft:placement_direction": {
                            "enabled_states": ["minecraft:cardinal_direction"], "y_rotation_offset": 180}}},
        "components": {
            "minecraft:display_name": "tile." + id_ + ".name",
            "minecraft:destructible_by_mining": {"seconds_to_destroy": 1},
            "minecraft:geometry": "geometry.%s.cabeza_hidra" % NS,
            "minecraft:material_instances": {"*": {"texture": id_, "render_method": "alpha_test"}},
            "minecraft:collision_box": [{"origin": [-7, 0, -7], "size": [14, 11, 14]}],
            "minecraft:selection_box": {"origin": [-7, 0, -7], "size": [14, 11, 14]},
        },
        "permutations": [
            {"condition": "q.block_state('minecraft:cardinal_direction') == '%s'" % d,
             "components": {"minecraft:transformation": {"rotation": [0, g, 0]}}}
            for d, g in (("north", 0), ("west", 90), ("south", 180), ("east", -90))],
    }}


def _sumar(ruta, clave, nuevo):
    with open(ruta, encoding="utf-8") as f:
        datos = json.load(f)
    datos[clave].update(nuevo)
    _escribir(ruta, datos)


def sonidos(raiz, rp):
    with open(os.path.join(raiz, JAVA_ASSETS, "sounds.json"), encoding="utf-8") as f:
        java = json.load(f)
    definiciones = {}

    def copiar(s):
        s = s.split(":")[1]
        destino = "sounds/%s/%s" % (NS, s)
        _copiar(os.path.join(raiz, JAVA_ASSETS, "sounds", *s.split("/")) + ".ogg", os.path.join(rp, destino) + ".ogg")
        return destino

    for n in SONIDOS:
        d = java["entity.hidra." + n]
        definiciones["%s.hidra.%s" % (NS, n)] = {
            "category": "hostile", "subtitle": d["subtitle"], "sounds": [copiar(s) for s in d["sounds"]]}
    definiciones[NS + ".musica.hidra"] = {"category": "music", "sounds": [
        {"name": copiar(s["name"]), "stream": True} for s in java["music.hidra"]["sounds"]]}
    _sumar(os.path.join(rp, "sounds", "sound_definitions.json"), "sound_definitions", definiciones)


def textos_del_trofeo(rp):
    for idioma, java in textos.IDIOMAS.items():
        ruta = os.path.join(rp, "texts", idioma + ".lang")
        with open(os.path.join(textos.LANG_JAVA, java + ".json"), encoding="utf-8") as f:
            nombres = json.load(f)
        with open(ruta, encoding="utf-8") as f:
            lineas = f.read()
        clave = "block.%s.cabeza_hidra" % NS
        nuevas = ["tile.%s:cabeza_hidra.name=%s" % (NS, nombres[clave]),
                  "entity.%s:hidra.name=%s" % (NS, nombres["entity.%s.hidra" % NS]),
                  "entity.%s:hidra_cabeza.name=%s" % (NS, nombres["entity.%s.hidra" % NS])]
        nuevas += ["%s=%s" % (k, v) for k, v in nombres.items() if k.startswith("subtitles.%s.hidra" % NS)]
        with open(ruta, "w", encoding="utf-8") as f:
            f.write(lineas + "".join(n + "\n" for n in nuevas if n + "\n" not in lineas))


# La barra propia: una imagen entera por estado. El nombre de la barra es «hidra:<estado>».
MARCA = "hidra:"
PASOS = 32  # niveles por tramo (de 2 px)
ROJO_V, MORADO_V, AZUL_V, GRIETAS_V = 20, 28, 36, 44


def estados_barra():
    return (["n%d" % n for n in range(3 * PASOS + 1)] + ["p%d" % n for n in range(PASOS + 1)] + ["f1", "f2"])


def imagen_barra(tira, estado):
    """BarraHidra.dibujar: marco, tres tramos (furia, fase 2, fase 1) y grietas en los gastados."""
    from PIL import Image
    destello = {"f1": 2, "f2": 1}.get(estado)
    n = {"f1": 2 * PASOS, "f2": PASOS}[estado] if destello else int(estado[1:])
    r = tira.crop((0, 0, 240, 18))
    for i, v in enumerate((ROJO_V, MORADO_V, AZUL_V)):
        x = 18 + i * 70
        ancho = min(max(n - i * PASOS, 0), PASOS) * 2
        if ancho:
            r.alpha_composite(tira.crop((0, v, ancho, v + 6)), (x, 8))
            if i == 0 and estado[0] == "p":  # la furia late
                r.alpha_composite(Image.new("RGBA", (ancho, 6), (255, 176, 112, 110)), (x, 8))
        elif i:
            r.alpha_composite(tira.crop((0, GRIETAS_V, 64, GRIETAS_V + 6)), (x, 8))
        if destello == i:
            r.paste((255, 255, 255, 255), (x, 8, x + 64, 14))
    return r


def ui_barra():
    """Solo cambia las barras cuyo nombre lleva la marca; el Wither y el dragón siguen igual."""
    def nombre(extra):
        return [{"binding_type": "collection_details", "binding_collection_name": "boss_bars"},
                {"binding_name": "#bossName", "binding_type": "collection",
                 "binding_collection_name": "boss_bars"}] + extra

    def vista(origen, destino):
        return {"binding_type": "view", "source_property_name": origen, "target_property_name": destino}

    normal = "((#bossName - '%s') = #bossName)" % MARCA
    return {"namespace": "hud", "boss_health_panel": {"controls": [
        {"normal": {"type": "panel", "size": ["100%", "100%"], "bindings": nombre([vista(normal, "#visible")]),
                    "controls": [
                        {"boss_name@boss_name_panel": {}},
                        {"progress_bar_for_collections@common.progress_bar_for_collections": {"offset": [0, 10]}}]}},
        {"hidra": {"type": "image", "size": [240, 18], "anchor_from": "top_middle", "anchor_to": "top_middle",
                   "bindings": nombre([
                       vista("('textures/ui/hidra/' + (#bossName - '%s'))" % MARCA, "#texture"),
                       vista("(not %s)" % normal, "#visible")])}},
    ]}}


def barra(raiz, bp, rp):
    from PIL import Image
    tira = Image.open(os.path.join(raiz, "datos", "barra_hidra.png")).convert("RGBA")
    destino = os.path.join(rp, "textures", "ui", "hidra")
    os.makedirs(destino, exist_ok=True)
    for e in estados_barra():
        imagen_barra(tira, e).save(os.path.join(destino, e + ".png"))
    _escribir(os.path.join(rp, "ui", "hud_screen.json"), ui_barra())
    # Entidad sin cuerpo que solo lleva la barra: así su nombre (el estado) no se ve sobre la Hidra.
    # Bedrock no toma el nombre de la etiqueta: cada estado es un grupo con su nombre fijo y un evento.
    e = entidad("hidra_barra", 0, 0, familias=("inanimate",))
    grupos = {s: {"minecraft:boss": {"hud_range": 100, "should_darken_sky": True, "name": MARCA + s}}
              for s in estados_barra()}
    eventos = {"%s:barra_%s" % (NS, s): {"remove": {"component_groups": [g for g in grupos if g != s]},
                                         "add": {"component_groups": [s]}} for s in grupos}
    eventos["minecraft:entity_spawned"] = {"add": {"component_groups": ["n%d" % (3 * PASOS)]}}
    e["minecraft:entity"].update({"component_groups": grupos, "events": eventos})
    _escribir(os.path.join(bp, "entities", "hidra_barra.json"), e)
    _escribir(os.path.join(rp, "entity", "hidra_barra.entity.json"),
              sencillo("hidra_barra", "textures/entity/hidra", "geometry.%s.hidra_cabeza" % NS))


def generar(raiz, bp, rp):
    tex = os.path.join(raiz, JAVA_ASSETS, "textures")
    bb = bbmodel.cargar(os.path.join(raiz, "..", "blockbench", "hidra.bbmodel"))
    geo = bbmodel.geometria(bb, "geometry.%s.hidra" % NS)
    geo["minecraft:geometry"][0]["description"].update(
        {"visible_bounds_width": 40, "visible_bounds_height": 24, "visible_bounds_offset": [0, 6, 0]})
    modelos, ent = os.path.join(rp, "models", "entity"), os.path.join(rp, "entity")
    _escribir(os.path.join(modelos, "hidra.geo.json"), geo)
    _escribir(os.path.join(modelos, "hidra_cabeza.geo.json"), geometria_vacia("hidra_cabeza"))
    _escribir(os.path.join(modelos, "bola_hidra.geo.json"), geometria_vacia(
        "bola_hidra", {"origin": [-6, -6, -6], "size": [12, 12, 12], "uv": [0, 0]}))
    anims = animaciones()
    anims["animations"][ANIM + "cuellos"] = cuellos_vivos()
    _escribir(os.path.join(rp, "animations", "hidra.animation.json"), anims)
    _escribir(os.path.join(rp, "render_controllers", "hidra.render_controllers.json"), render())
    _copiar(os.path.join(tex, "entity", "hidra.png"), os.path.join(rp, "textures", "entity", "hidra.png"))
    _escribir(os.path.join(ent, "hidra.entity.json"), cliente())
    _escribir(os.path.join(ent, "hidra_cabeza.entity.json"),
              sencillo("hidra_cabeza", "textures/entity/hidra", "geometry.%s.hidra_cabeza" % NS))
    _escribir(os.path.join(ent, "bola_hidra.entity.json"),
              sencillo("bola_hidra", "textures/entity/hidra", "geometry.%s.bola_hidra" % NS))

    propiedades = {c: {"type": "int", "range": [0, 15], "default": 0, "client_sync": True} for c in CORTADAS}
    propiedades[VOLANDO] = {"type": "bool", "default": False, "client_sync": True}
    jefe = {"minecraft:persistent": {}}
    _escribir(os.path.join(bp, "entities", "hidra.json"),
              entidad("hidra", 6, 7, dict(jefe, **{"minecraft:custom_hit_test": golpeable(7, 7.5)}), propiedades))
    _escribir(os.path.join(bp, "entities", "hidra_cabeza.json"), entidad(
        "hidra_cabeza", CAJA_CABEZA, CAJA_CABEZA,
        {"minecraft:custom_hit_test": golpeable(CAJA_CABEZA, CAJA_CABEZA)}))
    _escribir(os.path.join(bp, "entities", "bola_hidra.json"),
              entidad("bola_hidra", 0.1, 0.1, familias=("inanimate",)))

    _escribir(os.path.join(rp, "models", "blocks", "cabeza_hidra.geo.json"), geometria_trofeo(bb))
    _escribir(os.path.join(bp, "blocks", "cabeza_hidra.json"), bloque_trofeo())
    _copiar(os.path.join(tex, "entity", "hidra.png"), os.path.join(rp, "textures", "blocks", "cabeza_hidra.png"))
    _sumar(os.path.join(rp, "textures", "terrain_texture.json"), "texture_data",
           {NS + ":cabeza_hidra": {"textures": "textures/blocks/cabeza_hidra"}})
    _sumar_bloques(os.path.join(rp, "blocks.json"))
    barra(raiz, bp, rp)
    sonidos(raiz, rp)
    textos_del_trofeo(rp)


def _sumar_bloques(ruta):
    with open(ruta, encoding="utf-8") as f:
        datos = json.load(f)
    datos[NS + ":cabeza_hidra"] = {"sound": "stone"}
    _escribir(ruta, datos)


def main():
    raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    generar(raiz, os.path.join(raiz, "behavior_pack"), os.path.join(raiz, "resource_pack"))
    print("Hidra generada.")


if __name__ == "__main__":
    main()
