"""Genera los mobs del add-on a partir de datos/mobs.json, blockbench/*.bbmodel y los recursos del mod Java.

Uso: python tools/generar_mobs.py   (escribe en bedrock/behavior_pack/ y bedrock/resource_pack/)
"""
import json
import math
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bbmodel  # noqa: E402
import movimiento_mobs as mov  # noqa: E402
import armas  # noqa: E402
import referencia_java  # noqa: E402

NS = "ancestralcraft"
JAVA_ASSETS = os.path.join("..", "src", "main", "resources", "assets", NS)
DORMIDA = NS + ":dormida"
DESPIERTA = "!q.property('%s')" % DORMIDA


def cargar_mobs(raiz):
    with open(os.path.join(raiz, "datos", "mobs.json"), encoding="utf-8") as f:
        return json.load(f)["mobs"]


def _escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _copiar(origen, destino):
    os.makedirs(os.path.dirname(destino), exist_ok=True)
    shutil.copyfile(origen, destino)


# ---------------------------------------------------------------- cliente

CLIENTE_JAVA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "java", "com",
                            "ancestralcraft", "entity", "client")
CLASES = {"fantasma_negro": "FantasmaNegro", "fantasma_blanco": "FantasmaBlanco", "fantasma_rojo": "FantasmaRojo",
          "fantasma_amarillo": "FantasmaAmarillo", "caballero_espectral": "CaballeroEspectral", "gargola": "Gargola",
          "parca": "Parca"}


def animaciones_java(modelo):
    """Los fotogramas salen del código Java, que es lo que manda (los .bbmodel se quedaron atrás)."""
    ref = referencia_java.animacion(os.path.join(CLIENTE_JAVA, "animation", CLASES[modelo] + "Animations.java"))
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
        r["animation.%s.%s.%s" % (NS, modelo, nombre)] = anim
    return r


def mandibula_que_baja(anim):
    """FantasmaModelo: la boca casi no gira hacia fuera; baja (2,6 px por radián)."""
    canales = anim["bones"].get("mandibula")
    if not canales or "rotation" not in canales:
        return
    giros, posiciones = {}, {}
    for t, v in canales["rotation"].items():
        x, y, z = v["post"] if isinstance(v, dict) else v
        boca = max(0.0, -x)
        giros[t] = [bbmodel._n(-boca * 0.2), y, z]
        posiciones[t] = [0, bbmodel._n(-math.radians(boca) * 2.6), 0]
    canales["rotation"], canales["position"] = giros, posiciones


def empunar(modelo, r):
    """La Parca y el caballero llevan el arma por un recorrido; sus fotogramas de arma y brazos se sustituyen."""
    base = "animation.%s.%s." % (NS, modelo)
    ataque = r[base + "ataque"]
    fijo, canales = armas.hornear(modelo, CLIENTE_JAVA, ataque["animation_length"])
    for nombre, anim in r.items():
        for hueso in fijo:
            anim["bones"].pop(hueso, None)
    r[base + "vida"]["bones"].update(fijo)
    ataque["bones"].update(canales)


def animaciones_de(modelo, bb, huesos):
    r = animaciones_java(modelo)
    vida = {"caballero_espectral": mov.caballero, "parca": mov.parca, "gargola": mov.gargola}.get(modelo)
    base = "animation.%s.%s." % (NS, modelo)
    r[base + "vida"] = {"loop": True, "bones": vida() if vida else mov.flotar(huesos)}
    r[base + "mirar"] = {"loop": True, "bones": mov.mirar(mitad=modelo == "gargola")}
    if modelo.startswith("fantasma"):
        for anim in r.values():
            if "bones" in anim and anim is not r[base + "vida"]:
                mandibula_que_baja(anim)
    if modelo in armas.MODELOS:
        empunar(modelo, r)
    mover = r.get(base + "mover") or r.get(base + "caminar")
    if mover:
        # applyWalk(pos, velocidad, 2.0, 2.5): avanza 0,1 s por unidad andada.
        mover["anim_time_update"] = "q.modified_distance_moved * 0.1"
    return {"format_version": "1.8.0", "animations": r}


def controlador(modelo, entrar, salir):
    return {"format_version": "1.10.0", "animation_controllers": {
        "controller.animation.%s.%s.ataque" % (NS, modelo): {"initial_state": "normal", "states": {
            "normal": {"transitions": [{"ataque": entrar}]},
            "ataque": {"animations": ["ataque"], "transitions": [{"normal": salir}], "blend_transition": 0.1},
        }}}}


def cliente(m):
    base = "animation.%s.%s." % (NS, m["modelo"])
    anims = {corto: base + largo for corto, largo in m["animaciones"].items()}
    anims["vida"], anims["mirar"] = base + "vida", base + "mirar"
    if m["id"] == "gargola":
        animar = [{a: DESPIERTA} for a in ("reposo", "vida", "mirar")]  # el ataque lo lanza el servidor
    else:
        anims["control_ataque"] = "controller.animation.%s.%s.ataque" % (NS, m["modelo"])
        animar = ["reposo", {"mover": "math.min(1, q.modified_move_speed * 2.5)"}, "vida", "mirar", "control_ataque"]
    efectos = {"sound_effects": {"tajo": NS + ".parca.tajo"}} if m["id"] == "parca" else {}
    return {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        **efectos,
        "identifier": NS + ":" + m["id"],
        "materials": {"default": m["material"]},
        "textures": {"default": "textures/entity/" + m["id"]},
        "geometry": {"default": "geometry.%s.%s" % (NS, m["modelo"])},
        "render_controllers": ["controller.render.default"],
        "animations": anims,
        "scripts": {"animate": animar},
        "spawn_egg": {"base_color": m["huevo"][0], "overlay_color": m["huevo"][1]},
    }}}


def sonidos(raiz, rp, mobs):
    with open(os.path.join(raiz, JAVA_ASSETS, "sounds.json"), encoding="utf-8") as f:
        java = json.load(f)
    familias = {m["sonidos"] for m in mobs}
    definiciones = {}
    for clave, d in java.items():
        partes = clave.split(".")
        if partes[0] != "entity" or partes[1] not in familias:
            continue
        rutas = []
        for s in d["sounds"]:
            s = s.split(":")[1]
            destino = "sounds/%s/%s" % (NS, s)
            _copiar(os.path.join(raiz, JAVA_ASSETS, "sounds", *s.split("/")) + ".ogg", os.path.join(rp, destino) + ".ogg")
            rutas.append(destino)
        definiciones["%s.%s.%s" % (NS, partes[1], partes[2])] = {
            "category": "hostile", "subtitle": d["subtitle"], "sounds": rutas}
    _escribir(os.path.join(rp, "sounds", "sound_definitions.json"),
              {"format_version": "1.20.20", "sound_definitions": definiciones})

    entidades = {}
    for m in mobs:
        pre = "%s.%s." % (NS, m["sonidos"])
        ev = {"ambient": pre + "reposo", "hurt": pre + "dano", "death": pre + "muerte"}
        if "volumen_pasos" in m:
            ev["step"] = {"sound": pre + "pasos", "volume": m["volumen_pasos"], "pitch": [0.9, 1.1]}
        entidades[NS + ":" + m["id"]] = {"volume": 1.0, "pitch": m["tono"], "events": ev}
    _escribir(os.path.join(rp, "sounds.json"), {"entity_sounds": {"entities": entidades}})


# ---------------------------------------------------------------- servidor

def entidad(m):
    es_fantasma = m["sonidos"] == "fantasma"
    jugador = {"test": "is_family", "subject": "other", "value": "player"}
    ambiente = {"value": m["intervalo_ambiente"], "range": m["intervalo_ambiente"] / 2, "event_name": "ambient"}
    c = {
        "minecraft:type_family": {"family": ["monster", "mob", NS] + (["fantasma"] if es_fantasma else [])},
        "minecraft:health": {"value": m["vida"], "max": m["vida"]},
        "minecraft:attack": {"damage": m["dano"]},
        "minecraft:collision_box": {"width": m["ancho"], "height": m["alto"]},
        "minecraft:knockback_resistance": {"value": m["resistencia_empuje"]},
        "minecraft:physics": {},
        "minecraft:pushable_by_block": {},
        "minecraft:pushable_by_entity": {},
        "minecraft:nameable": {},
        "minecraft:experience_reward": {"on_death": "q.last_hit_by_player ? 5 : 0"},
        "minecraft:ambient_sound_interval": ambiente,
        "minecraft:conditional_bandwidth_optimization": {},
    }
    if m["persistente"]:
        c["minecraft:persistent"] = {}
    else:
        c["minecraft:despawn"] = {"despawn_from_distance": {}}
    if "escala" in m:
        c["minecraft:scale"] = {"value": m["escala"]}
        c["minecraft:variable_max_auto_step"] = {"base_value": 1, "jump_prevented_value": 1}
    if es_fantasma:
        c["minecraft:loot"] = {"table": "loot_tables/entities/%s.json" % m["id"]}
        c["minecraft:damage_sensor"] = {"triggers": [{"cause": "fall", "deals_damage": "no"}]}

    descripcion = {"identifier": NS + ":" + m["id"], "is_spawnable": True, "is_summonable": True}
    if m["id"] == "gargola":
        descripcion["properties"] = {DORMIDA: {"type": "bool", "default": True, "client_sync": True}}
        c["minecraft:physics"] = {"has_gravity": False}
        ambiente["event_name"] = "undefined"  # dormida no suena (por defecto sonaría "ambient")
        ambiente["event_names"] = [{"event_name": "ambient", "condition": DESPIERTA}]
    else:
        c.update({
            "minecraft:movement": {"value": m["velocidad"]},
            "minecraft:movement.basic": {},
            "minecraft:jump.static": {},
            "minecraft:navigation.walk": {"can_walk": True, "avoid_water": True, "can_path_over_water": True},
            "minecraft:follow_range": {"value": m["vision"], "max": m["vision"]},
            "minecraft:behavior.random_stroll": {"priority": 5, "speed_multiplier": m["paseo"]},
            "minecraft:behavior.look_at_player": {"priority": 6, "look_distance": m["mirada"]},
            "minecraft:behavior.random_look_around": {"priority": 7},
            "minecraft:behavior.hurt_by_target": {"priority": 1},
            "minecraft:behavior.nearest_attackable_target": {
                "priority": 2, "must_see": True, "reselect_targets": True, "within_radius": m["vision"],
                "entity_types": [{"filters": jugador, "max_dist": m["vision"]}]},
        })
        if not es_fantasma:
            c["minecraft:behavior.float"] = {"priority": 0}
        if m["id"] == "parca":
            c["minecraft:behavior.delayed_attack"] = {
                "priority": 2, "attack_once": False, "track_target": True, "require_complete_path": False,
                "random_stop_interval": 0, "reach_multiplier": m["alcance"], "speed_multiplier": m["persecucion"],
                "attack_duration": 0.95, "hit_delay_pct": 0.47}
        else:
            c["minecraft:behavior.melee_box_attack"] = {
                "priority": 2, "track_target": True, "speed_multiplier": m["persecucion"],
                "cooldown_time": m["entre_golpes"]}
    return {"format_version": "1.26.50", "minecraft:entity": {"description": descripcion, "components": c}}


def botin(m):
    return {"pools": [{"rolls": 1, "conditions": [{"condition": "random_chance", "chance": 0.25}],
                       "entries": [{"type": "item", "name": m["esencia"], "weight": 1}]}]}


def aparicion(m):
    def condicion(etiqueta):
        return {
            "minecraft:spawns_on_surface": {},
            "minecraft:spawns_underground": {},
            "minecraft:difficulty_filter": {"min": "easy", "max": "hard"},
            "minecraft:weight": {"default": 15},
            "minecraft:herd": {"min_size": 1, "max_size": 1},
            "minecraft:biome_filter": {"test": "has_biome_tag", "operator": "==", "value": etiqueta},
        }
    return {"format_version": "1.8.0", "minecraft:spawn_rules": {
        "description": {"identifier": NS + ":" + m["id"], "population_control": "monster"},
        "conditions": [condicion("soulsand_valley"), condicion("deep_dark")]}}


def generar(raiz, bp, rp):
    mobs = cargar_mobs(raiz)
    for c in ("entity", "animations", "animation_controllers", "sounds", os.path.join("models", "entity"),
              os.path.join("textures", "entity")):
        shutil.rmtree(os.path.join(rp, c), ignore_errors=True)
    for c in ("spawn_rules", os.path.join("loot_tables", "entities")):
        shutil.rmtree(os.path.join(bp, c), ignore_errors=True)

    for modelo in sorted({m["modelo"] for m in mobs}):
        bb = bbmodel.cargar(os.path.join(raiz, "..", "blockbench", modelo + ".bbmodel"))
        geo = bbmodel.geometria(bb, "geometry.%s.%s" % (NS, modelo))
        huesos = {h["name"] for h in geo["minecraft:geometry"][0]["bones"]}
        _escribir(os.path.join(rp, "models", "entity", modelo + ".geo.json"), geo)
        _escribir(os.path.join(rp, "animations", modelo + ".animation.json"), animaciones_de(modelo, bb, huesos))
        if modelo != "gargola":
            if modelo == "parca":
                c = controlador(modelo, "q.is_delayed_attacking", "!q.is_delayed_attacking")
                # El silbido de la guadaña avisa antes de que llegue el golpe.
                for control in c["animation_controllers"].values():
                    control["states"]["ataque"]["sound_effects"] = [{"effect": "tajo"}]
            else:
                c = controlador(modelo, "v.attack_time > 0", "q.any_animation_finished")
            _escribir(os.path.join(rp, "animation_controllers", modelo + ".animation_controllers.json"), c)

    for m in mobs:
        _escribir(os.path.join(rp, "entity", m["id"] + ".entity.json"), cliente(m))
        _copiar(os.path.join(raiz, JAVA_ASSETS, "textures", "entity", m["id"] + ".png"),
                os.path.join(rp, "textures", "entity", m["id"] + ".png"))
        _escribir(os.path.join(bp, "entities", m["id"] + ".json"), entidad(m))
        if "esencia" in m:
            _escribir(os.path.join(bp, "loot_tables", "entities", m["id"] + ".json"), botin(m))
            _escribir(os.path.join(bp, "spawn_rules", m["id"] + ".json"), aparicion(m))
    sonidos(raiz, rp, mobs)


def main():
    raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    generar(raiz, os.path.join(raiz, "behavior_pack"), os.path.join(raiz, "resource_pack"))
    print("Mobs generados.")


if __name__ == "__main__":
    main()
