"""Traducción de bloques de Java a Bedrock: solo los que aparecen en el Limbo."""


class SinEquivalente(Exception):
    pass


CARA = {"down": 0, "up": 1, "north": 2, "south": 3, "west": 4, "east": 5}
ESCALERA = {"east": 0, "west": 1, "south": 2, "north": 3}
HORIZONTAL = {"south": 0, "west": 1, "north": 2, "east": 3}
MURO = {"none": "none", "low": "short", "tall": "tall"}
SIN_ESTADOS = {
    "air", "bedrock", "chiseled_deepslate", "cobbled_deepslate", "cracked_deepslate_bricks",
    "cracked_deepslate_tiles", "crying_obsidian", "deepslate_bricks", "deepslate_tiles", "iron_bars",
    "polished_deepslate", "raw_gold_block", "reinforced_deepslate", "smithing_table", "tuff", "bookshelf",
} | {c + "_stained_glass" for c in ("black", "pink", "purple", "red", "white", "yellow")} | {
    c + "_concrete" for c in ("black", "purple", "red", "white", "yellow")} | {
    c + "_wool" for c in ("brown", "gray", "purple", "red", "white")} | {
    "amethyst_block", "blackstone", "blue_ice", "cartography_table", "chiseled_polished_blackstone", "coarse_dirt",
    "cracked_polished_blackstone_bricks", "crafting_table", "dark_oak_fence", "dark_oak_planks", "dark_prismarine",
    "diamond_block", "emerald_block", "enchanting_table", "gilded_blackstone", "glass", "gold_block", "iron_block",
    "lodestone", "nether_wart_block", "packed_ice", "pale_moss_block", "podzol", "polished_blackstone",
    "polished_blackstone_bricks", "raw_iron_block", "red_carpet", "shroomlight", "smooth_basalt", "soul_soil",
    "spruce_planks",
}
# Mismo bloque, otro nombre en Bedrock (ojo: "snow" de Java son las capas; el bloque entero es "snow" en Bedrock).
RENOMBRES = {"cobweb": "web", "dead_bush": "deadbush", "magma_block": "magma", "red_nether_bricks": "red_nether_brick",
             "snow_block": "snow"}
CON_EJE = {"deepslate", "pearlescent_froglight", "ochre_froglight", "iron_chain", "polished_basalt", "bone_block",
           "hay_block", "pale_oak_wood", "stripped_dark_oak_log", "stripped_pale_oak_log"}
LOSAS = {"deepslate_tile_slab", "deepslate_brick_slab", "polished_deepslate_slab", "dark_oak_slab"}
# Maceta de Java → planta que guarda la entidad de bloque de la maceta de Bedrock.
MACETAS = {"potted_dead_bush": "minecraft:deadbush", "potted_wither_rose": "minecraft:wither_rose"}
VELAS = {"candle"} | {c + "_candle" for c in ("black", "orange", "red", "white", "yellow")}


def partes(java):
    nombre, _, resto = java.partition("[")
    props = dict(p.split("=") for p in resto.rstrip("]").split(",") if p)
    return nombre.removeprefix("minecraft:"), props


def mojado(java):
    return partes(java)[1].get("waterlogged") == "true"


def maceta(java):
    return MACETAS.get(partes(java)[0])


def traducir(java):
    """Los estados que faltan toman el valor por defecto de Java."""
    n, p = partes(java)
    cara = p.get("facing", "north")
    nombre, estados = n, None
    if n in SIN_ESTADOS:
        estados = {}
    elif n in RENOMBRES:
        nombre, estados = RENOMBRES[n], {}
    elif n in MACETAS:
        nombre, estados = "flower_pot", {"update_bit": False}
    elif n in CON_EJE:
        estados = {"pillar_axis": p.get("axis", "y")}
    elif n == "water":
        estados = {"liquid_depth": int(p.get("level", 0))}
    elif n.endswith("_stairs"):
        estados = {"weirdo_direction": ESCALERA[cara], "upside_down_bit": p.get("half") == "top"}
    elif n in LOSAS and p.get("type", "bottom") != "double":
        estados = {"minecraft:vertical_half": p.get("type", "bottom")}
    elif n.endswith("_wall"):
        estados = {f"wall_connection_type_{c}": MURO[p.get(c, "none")] for c in ("east", "north", "south", "west")}
        estados["wall_post_bit"] = p.get("up", "true") == "true"
    elif n in VELAS:
        estados = {"candles": int(p.get("candles", 1)) - 1, "lit": p.get("lit") == "true"}
    elif n in ("soul_lantern", "lantern"):
        estados = {"hanging": p.get("hanging") == "true"}
    elif n == "ladder":
        estados = {"facing_direction": CARA[cara]}
    elif n in ("chest", "anvil", "lectern", "blast_furnace"):
        estados = {"minecraft:cardinal_direction": cara}
    elif n == "soul_campfire":
        estados = {"minecraft:cardinal_direction": cara, "extinguished": p.get("lit") == "false"}
    elif n == "barrel":
        estados = {"facing_direction": CARA[cara], "open_bit": False}
    elif n in ("skeleton_skull", "wither_skeleton_skull"):
        estados = {"facing_direction": 1}
    elif n == "chiseled_bookshelf":
        estados = {"direction": HORIZONTAL[cara], "books_stored": 0}
    elif n == "grindstone":
        estados = {"attachment": {"floor": "standing", "ceiling": "hanging"}.get(p.get("face", "wall"), "side"),
                   "direction": HORIZONTAL[cara]}
    elif n == "amethyst_cluster":
        estados = {"minecraft:block_face": p.get("facing", "up")}
    elif n == "end_rod":
        estados = {"facing_direction": CARA[p.get("facing", "up")]}
    elif n == "soul_fire":
        estados = {"age": 0}
    elif n == "snow":
        nombre, estados = "snow_layer", {"height": int(p.get("layers", 1)) - 1, "covered_bit": False}
    elif n == "brewing_stand":
        estados = {f"brewing_stand_slot_{c}_bit": False for c in "abc"}
    elif n == "cauldron":
        estados = {"cauldron_liquid": "water", "fill_level": 0}
    elif n == "pale_moss_carpet":
        estados = {f"pale_moss_carpet_side_{c}": MURO[p.get(c, "none")] for c in ("east", "north", "south", "west")}
        estados["upper_block_bit"] = p.get("bottom", "true") == "false"
    if estados is None:
        raise SinEquivalente(java)
    return "minecraft:" + nombre, estados
