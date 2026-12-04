"""Convierte las recetas generadas del mod Java al formato de Bedrock.

Uso: python tools/convertir_recetas.py   (lee src/main/generated/.../recipe, escribe en behavior_pack/recipes/)
"""
import json
import os
import shutil

NS = "ancestralcraft"
FORMATO = "1.20.30"

# La herrería de Bedrock solo acepta como base lo que tiene el tag minecraft:transformable_items
# (el equipo de diamante); el de netherita ya no se puede mejorar y la mesa no lo admite.
BASE_BEDROCK = {"minecraft:netherite_pickaxe": "minecraft:diamond_pickaxe",
                "minecraft:netherite_sword": "minecraft:diamond_sword"}


def _ingrediente(valor):
    # En Java un ingrediente puede ser un id o una lista de ids; las del mod usan siempre un id.
    if isinstance(valor, list):
        if len(valor) != 1:
            raise ValueError("ingrediente con varias opciones: %r" % (valor,))
        valor = valor[0]
    return {"item": valor}


def convertir(java, nombre_archivo):
    tipo = java.get("type")
    identificador = NS + ":" + os.path.splitext(os.path.basename(nombre_archivo))[0]
    if tipo == "minecraft:crafting_shaped":
        resultado = {"item": java["result"]["id"]}
        if java["result"].get("count", 1) != 1:
            resultado["count"] = java["result"]["count"]
        return {"format_version": FORMATO, "minecraft:recipe_shaped": {
            "description": {"identifier": identificador},
            "tags": ["crafting_table"],
            "pattern": java["pattern"],
            "key": {k: _ingrediente(v) for k, v in java["key"].items()},
            "result": resultado,
            # Sin esto, Bedrock no deja fabricarla hasta desbloquearla.
            "unlock": {"context": "AlwaysUnlocked"},
        }}
    if tipo == "minecraft:smithing_transform":
        return {"format_version": FORMATO, "minecraft:recipe_smithing_transform": {
            "description": {"identifier": identificador},
            "tags": ["smithing_table"],
            "template": java["template"],
            "base": BASE_BEDROCK.get(java["base"], java["base"]),
            "addition": java["addition"],
            "result": java["result"]["id"],
        }}
    raise ValueError("tipo de receta no soportado en %s: %s" % (nombre_archivo, tipo))


def objetos_del_addon(bp):
    """Ids de los objetos y bloques que el add-on tiene de verdad."""
    return {NS + ":" + os.path.splitext(n)[0]
            for carpeta in ("items", "blocks") for n in os.listdir(os.path.join(bp, carpeta))}


def convertir_carpeta(origen, destino, conocidos=None):
    shutil.rmtree(destino, ignore_errors=True)
    os.makedirs(destino)
    for nombre in sorted(os.listdir(origen)):
        if not nombre.endswith(".json"):
            continue
        with open(os.path.join(origen, nombre), encoding="utf-8") as f:
            java = json.load(f)
        resultado = java.get("result", {}).get("id", "")
        if conocidos is not None and resultado.startswith(NS + ":") and resultado not in conocidos:
            print("Aviso: se omite %s: el add-on todavía no tiene %s." % (nombre, resultado))
            continue
        receta = convertir(java, nombre)
        with open(os.path.join(destino, nombre), "w", encoding="utf-8") as f:
            json.dump(receta, f, indent=2, ensure_ascii=False)
            f.write("\n")


def main():
    raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    origen = os.path.join(raiz, "..", "src", "main", "generated", "data", NS, "recipe")
    bp = os.path.join(raiz, "behavior_pack")
    convertir_carpeta(origen, os.path.join(bp, "recipes"), objetos_del_addon(bp))
    print("Recetas convertidas.")


if __name__ == "__main__":
    main()
