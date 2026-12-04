"""Genera los objetos y el Bloque Ancestral del add-on a partir de datos/objetos.json y de los recursos del mod Java.

Uso: python tools/generar_objetos.py   (escribe en bedrock/behavior_pack/ y bedrock/resource_pack/)
"""
import json
import os
import shutil

import textos

NS = "ancestralcraft"
FORMATO = "1.26.60"
JAVA_ASSETS = os.path.join("..", "src", "main", "resources", "assets", NS)

# ranura -> (ranura de wearable, ranura de encantamiento, geometría, capa de textura)
RANURAS = {
    "head": ("slot.armor.head", "armor_head", "helmet", 1),
    "chest": ("slot.armor.chest", "armor_torso", "chestplate", 1),
    "legs": ("slot.armor.legs", "armor_legs", "leggings", 2),
    "feet": ("slot.armor.feet", "armor_feet", "boots", 1),
}
OCULTAR_CAPA_VANILLA = {
    "head": "variable.helmet_layer_visible = 0.0;",
    "chest": "variable.chest_layer_visible = 0.0;",
    "legs": "variable.leg_layer_visible = 0.0;",
    "feet": "variable.boot_layer_visible = 0.0;",
}
GRUPO_EQUIPO = NS + ":itemGroup.name.equipo"
GRUPO_OBJETOS = NS + ":itemGroup.name.objetos"
DESCRIPCION_PACK = {
    "es_ES": "Corazones, el Limbo y sus fantasmas.",
    "es_MX": "Corazones, el Limbo y sus fantasmas.",
    "en_US": "Hearts, the Limbo and its ghosts.",
}
NOMBRES_GRUPO = {
    "es_ES": {GRUPO_EQUIPO: "Equipo ancestral", GRUPO_OBJETOS: "Objetos ancestrales"},
    "es_MX": {GRUPO_EQUIPO: "Equipo ancestral", GRUPO_OBJETOS: "Objetos ancestrales"},
    "en_US": {GRUPO_EQUIPO: "Ancestral gear", GRUPO_OBJETOS: "Ancestral items"},
}
# El mod Java no tiene estos nombres en sus idiomas.
NOMBRES_QUE_FALTAN = {"es_ES": {"parca": "Parca"}, "es_MX": {"parca": "Parca"}, "en_US": {"parca": "Reaper"}}
HUEVO = {"es_ES": "Huevo generador de %s", "es_MX": "Huevo generador de %s", "en_US": "%s Spawn Egg"}
IDIOMAS_JAVA = textos.IDIOMAS


def _escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _copiar(origen, destino):
    os.makedirs(os.path.dirname(destino), exist_ok=True)
    shutil.copyfile(origen, destino)


def _es_equipo(o):
    return o["tipo"] in ("armadura", "pico", "espada")


def componentes(o):
    id_ = NS + ":" + o["id"]
    c = {
        "minecraft:icon": id_,
        "minecraft:display_name": {"value": "item." + id_},
        "minecraft:max_stack_size": o["pila"],
        "minecraft:rarity": o["rareza"],
    }
    tags = []
    if o.get("mano_secundaria"):
        c["minecraft:allow_off_hand"] = True
    if o.get("resistente_fuego"):
        c["minecraft:fire_resistant"] = {"value": True}
    reparar = {"repair_items": [{"items": [NS + ":lingote_ancestral"], "repair_amount": "q.max_durability * 0.25"}]}
    if o["tipo"] == "armadura":
        ranura, encantar, _, _ = RANURAS[o["ranura"]]
        c["minecraft:wearable"] = {"slot": ranura, "protection": o["defensa"]}
        c["minecraft:durability"] = {"max_durability": o["durabilidad"]}
        c["minecraft:enchantable"] = {"slot": encantar, "value": o["encantabilidad"]}
        c["minecraft:repairable"] = reparar
        tags += ["minecraft:is_armor", "minecraft:trimmable_armors", "minecraft:transformable_items"]
    elif o["tipo"] == "pico":
        c["minecraft:durability"] = {"max_durability": o["durabilidad"]}
        c["minecraft:damage"] = o["dano"]
        c["minecraft:hand_equipped"] = True
        c["minecraft:enchantable"] = {"slot": "pickaxe", "value": o["encantabilidad"]}
        c["minecraft:repairable"] = reparar
        c["minecraft:digger"] = {
            "use_efficiency": True,
            "destroy_speeds": [
                {"block": {"tags": "q.any_tag('minecraft:is_pickaxe_item_destructible')"}, "speed": 11}
            ],
        }
        tags += ["minecraft:is_pickaxe", "minecraft:is_tool", "minecraft:transformable_items"]
    elif o["tipo"] == "espada":
        c["minecraft:durability"] = {"max_durability": o["durabilidad"]}
        c["minecraft:damage"] = o["dano"]
        c["minecraft:hand_equipped"] = True
        c["minecraft:can_destroy_in_creative"] = False
        c["minecraft:enchantable"] = {"slot": "sword", "value": o["encantabilidad"]}
        c["minecraft:repairable"] = reparar if "reparar" not in o else {
            "repair_items": [{"items": [o["reparar"]], "repair_amount": "q.max_durability * 0.25"}]}
        c["minecraft:digger"] = {"destroy_speeds": [{"block": "minecraft:web", "speed": 15}]}
        tags += ["minecraft:is_sword", "minecraft:is_tool", "minecraft:transformable_items"]
    elif o["tipo"] == "comida":
        c["minecraft:food"] = {"can_always_eat": True, "nutrition": 0, "saturation_modifier": 0}
        c["minecraft:use_modifiers"] = {"use_duration": 1.6, "movement_modifier": 0.35}
        c["minecraft:use_animation"] = "eat"
    if o.get("material_herreria"):
        tags.append("minecraft:transform_materials")
    if o.get("plantilla_herreria"):
        tags.append("minecraft:transform_templates")
    if tags:
        c["minecraft:tags"] = {"tags": tags}
    return c


def objeto(o):
    grupo = GRUPO_EQUIPO if _es_equipo(o) else GRUPO_OBJETOS
    return {
        "format_version": FORMATO,
        "minecraft:item": {
            "description": {
                "identifier": NS + ":" + o["id"],
                "menu_category": {"category": "equipment" if _es_equipo(o) else "items", "group": grupo},
            },
            "components": componentes(o),
        },
    }


def bloque(b):
    id_ = NS + ":" + b["id"]
    return {
        "format_version": FORMATO,
        "minecraft:block": {
            "description": {"identifier": id_, "menu_category": {"category": "construction"}},
            "components": {
                "minecraft:display_name": "tile." + id_ + ".name",
                "minecraft:destructible_by_mining": {"seconds_to_destroy": b["dureza"]},
                "minecraft:destructible_by_explosion": False,
                "minecraft:movable": {"movement_type": "immovable"},
                "minecraft:geometry": "minecraft:geometry.full_block",
                "minecraft:material_instances": {"*": {"texture": id_}},
            },
        },
    }


def adjuntable(o):
    _, _, geo, capa = RANURAS[o["ranura"]]
    return {
        "format_version": "1.10.0",
        "minecraft:attachable": {
            "description": {
                "identifier": NS + ":" + o["id"],
                "materials": {"default": "armor", "enchanted": "armor_enchanted"},
                "textures": {
                    "default": "textures/models/armor/armadura_%s_%d" % (o["set"], capa),
                    "enchanted": "textures/misc/enchanted_item_glint",
                },
                "geometry": {"default": "geometry.humanoid.armor." + geo},
                "scripts": {"parent_setup": OCULTAR_CAPA_VANILLA[o["ranura"]]},
                "render_controllers": ["controller.render.armor"],
            }
        },
    }


def catalogo(objetos, bloques):
    equipo = [NS + ":" + o["id"] for o in objetos if _es_equipo(o)]
    resto = [NS + ":" + o["id"] for o in objetos if not _es_equipo(o)]
    return {
        "format_version": FORMATO,
        "minecraft:crafting_items_catalog": {
            "categories": [
                {"category_name": "equipment", "groups": [
                    {"group_identifier": {"icon": NS + ":casco_ancestral", "name": GRUPO_EQUIPO}, "items": equipo}]},
                {"category_name": "items", "groups": [
                    {"group_identifier": {"icon": NS + ":corazon_rojo", "name": GRUPO_OBJETOS}, "items": resto}]},
            ]
        },
    }


def lang(raiz, idioma, objetos, bloques):
    with open(os.path.join(raiz, JAVA_ASSETS, "lang", IDIOMAS_JAVA[idioma] + ".json"), encoding="utf-8") as f:
        java = json.load(f)
    lineas = ["pack.description=" + DESCRIPCION_PACK[idioma]]
    for o in objetos:
        clave = o.get("clave_nombre", "item.%s.%s" % (NS, o["id"]))
        lineas.append("item.%s:%s=%s" % (NS, o["id"], java[clave]))
    for b in bloques:
        lineas.append("tile.%s:%s.name=%s" % (NS, b["id"], java["block.%s.%s" % (NS, b["id"])]))
    with open(os.path.join(raiz, "datos", "mobs.json"), encoding="utf-8") as f:
        mobs = json.load(f)["mobs"]
    for m in mobs:
        nombre = java.get("entity.%s.%s" % (NS, m["id"])) or NOMBRES_QUE_FALTAN[idioma][m["id"]]
        lineas.append("entity.%s:%s.name=%s" % (NS, m["id"], nombre))
        lineas.append("item.spawn_egg.entity.%s:%s.name=%s" % (NS, m["id"], HUEVO[idioma] % nombre))
    familias = {m["sonidos"] for m in mobs}
    lineas += ["%s=%s" % (k, v) for k, v in java.items()
               if k.startswith("subtitles.") and k.split(".")[2] in familias]
    for clave, texto in NOMBRES_GRUPO[idioma].items():
        lineas.append(clave + "=" + texto)
    lineas += textos.lineas_lang(idioma)
    return "\n".join(lineas) + "\n"


def generar(raiz, bp, rp):
    with open(os.path.join(raiz, "datos", "objetos.json"), encoding="utf-8") as f:
        datos = json.load(f)
    objetos, bloques = datos["objetos"], datos["bloques"]
    tex_java = os.path.join(raiz, JAVA_ASSETS, "textures")

    for carpeta in (os.path.join(bp, "items"), os.path.join(bp, "blocks"), os.path.join(rp, "attachables"),
                    os.path.join(rp, "textures", "items")):
        shutil.rmtree(carpeta, ignore_errors=True)

    item_texture = {}
    for o in objetos:
        _escribir(os.path.join(bp, "items", o["id"] + ".json"), objeto(o))
        if "icono" in o:  # textura del juego
            item_texture[NS + ":" + o["id"]] = {"textures": o["icono"]}
        else:
            _copiar(os.path.join(tex_java, "item", o["id"] + ".png"),
                    os.path.join(rp, "textures", "items", o["id"] + ".png"))
            item_texture[NS + ":" + o["id"]] = {"textures": "textures/items/" + o["id"]}
        if o["tipo"] == "armadura":
            _escribir(os.path.join(rp, "attachables", o["id"] + ".json"), adjuntable(o))
    _escribir(os.path.join(rp, "textures", "item_texture.json"),
              {"resource_pack_name": NS, "texture_name": "atlas.items", "texture_data": item_texture})

    terrain, blocks_json = {}, {"format_version": "1.21.40"}
    for b in bloques:
        _escribir(os.path.join(bp, "blocks", b["id"] + ".json"), bloque(b))
        _copiar(os.path.join(tex_java, "block", b["id"] + ".png"), os.path.join(rp, "textures", "blocks", b["id"] + ".png"))
        terrain[NS + ":" + b["id"]] = {"textures": "textures/blocks/" + b["id"]}
        blocks_json[NS + ":" + b["id"]] = {"sound": b["sonido"]}
    _escribir(os.path.join(rp, "textures", "terrain_texture.json"),
              {"resource_pack_name": NS, "texture_name": "atlas.terrain", "padding": 8, "num_mip_levels": 4,
               "texture_data": terrain})
    _escribir(os.path.join(rp, "blocks.json"), blocks_json)

    for s in ("ancestral", "limbo"):
        for capa, carpeta in ((1, "humanoid"), (2, "humanoid_leggings")):
            _copiar(os.path.join(tex_java, "entity", "equipment", carpeta, "armadura_%s.png" % s),
                    os.path.join(rp, "textures", "models", "armor", "armadura_%s_%d.png" % (s, capa)))

    _escribir(os.path.join(bp, "item_catalog", "crafting_item_catalog.json"), catalogo(objetos, bloques))

    for idioma in IDIOMAS_JAVA:
        ruta = os.path.join(rp, "texts", idioma + ".lang")
        os.makedirs(os.path.dirname(ruta), exist_ok=True)
        with open(ruta, "w", encoding="utf-8") as f:
            f.write(lang(raiz, idioma, objetos, bloques))


def main():
    raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    generar(raiz, os.path.join(raiz, "behavior_pack"), os.path.join(raiz, "resource_pack"))
    print("Objetos generados.")


if __name__ == "__main__":
    main()
