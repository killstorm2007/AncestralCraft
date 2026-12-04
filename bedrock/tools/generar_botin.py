"""Añade el botín del mod a las tablas vanilla de cofres y el tradeo al granjero.

Lee las copias oficiales de tools/vanilla/ (de Mojang/bedrock-samples) y escribe en behavior_pack/ con la misma
ruta, para sustituir a las vanilla. Si faltan las copias, no hace nada y lo avisa.

Uso: python tools/generar_botin.py
"""
import json
import os

RUTA_GRANJERO = os.path.join("trading", "economy_trades", "farmer_trades.json")


def anadir_piscinas(tabla, entradas):
    """Una piscina por entrada: 1 tirada, con probabilidad, de 1 objeto (como ModLoot.java)."""
    piscinas = tabla.setdefault("pools", [])
    for e in entradas:
        piscinas.append({
            "rolls": 1,
            "conditions": [{"condition": "random_chance", "chance": e["probabilidad"]}],
            "entries": [{"type": "item", "name": e["item"], "weight": 1}],
        })
    return tabla


def anadir_tradeo(tabla):
    """Granjero maestro: 18 esmeraldas -> 3 Corazones del Limbo (8 usos, 2 de experiencia)."""
    ultimo = tabla["tiers"][-1]
    grupos = ultimo.setdefault("groups", [])
    tradeo = {
        "wants": [{"item": "minecraft:emerald", "quantity": 18, "price_multiplier": 0.2}],
        "gives": [{"item": "ancestralcraft:corazon_del_limbo", "quantity": 3}],
        "trader_exp": 2,
        "max_uses": 8,
        "reward_exp": True,
    }
    # En un grupo propio para que siempre se ofrezca (no compite con los vanilla al sortear).
    grupos.append({"num_to_select": 1, "trades": [tradeo]})
    return tabla


RUTA_FORTALEZA = os.path.join("loot_tables", "chests", "ancestralcraft", "limbo_fortaleza.json")
# (objeto, probabilidad, mínimo, máximo), como chests/limbo_fortaleza.json de Java.
FORTALEZA = [
    ("ancestralcraft:ceniza_limbo", 0.15, 3, 4), ("minecraft:diamond", 0.2, 5, 6),
    ("ancestralcraft:corazon_del_limbo", 0.15, 1, 4), ("ancestralcraft:corazon_rojo", 0.12, 1, 2),
    ("ancestralcraft:corazon_amarillo", 0.15, 1, 4), ("minecraft:experience_bottle", 0.25, 1, 8),
    ("minecraft:netherite_scrap", 0.1, 1, 3), ("minecraft:raw_gold", 0.2, 1, 8),
]
# Bedrock no tiene pociones propias: las vanilla más fuertes en su lugar.
POCIONES = ["strong_swiftness", "strong_regeneration", "strong_healing"]


def tabla_fortaleza():
    piscinas = [{
        "rolls": 1,
        "conditions": [{"condition": "random_chance", "chance": p}],
        "entries": [{"type": "item", "name": n, "weight": 1,
                     "functions": [{"function": "set_count", "count": {"min": a, "max": b}}]}],
    } for n, p, a, b in FORTALEZA]
    piscinas.append({
        "rolls": {"min": 1, "max": 4},
        "conditions": [{"condition": "random_chance", "chance": 0.2}],
        "entries": [{"type": "item", "name": "minecraft:potion", "weight": 1,
                     "functions": [{"function": "set_potion", "id": i}]} for i in POCIONES],
    })
    return {"pools": piscinas}


RUTA_TESORO = os.path.join("loot_tables", "chests", "ancestralcraft", "limbo_tesoro.json")


def tabla_tesoro(java):
    """Convierte chests/limbo_tesoro.json de Java: una tirada por piscina, con probabilidad y cantidad."""
    piscinas = []
    for p in java["pools"]:
        entradas = []
        for e in p["entries"]:
            funciones = []
            for f in e.get("modifier", e.get("functions", [])):
                tipo = f.get("type", f.get("function", "")).split(":")[-1]
                if tipo == "set_count":
                    c = f["count"]
                    funciones.append({"function": "set_count", "count": {"min": c["min"], "max": c["max"]}
                                      if isinstance(c, dict) else c})
                elif tipo == "enchant_with_levels":
                    funciones.append({"function": "enchant_with_levels", "levels": f["levels"], "treasure": True})
                else:
                    raise ValueError("función de botín sin traducir: " + tipo)
            entrada = {"type": "item", "name": e["name"], "weight": e.get("weight", 1)}
            if funciones:
                entrada["functions"] = funciones
            entradas.append(entrada)
        piscina = {"rolls": p["rolls"], "entries": entradas}
        if "condition" in p:
            piscina["conditions"] = [{"condition": "random_chance", "chance": p["condition"]["chance"]}]
        piscinas.append(piscina)
    return {"pools": piscinas}


def _leer(ruta):
    with open(ruta, encoding="utf-8") as f:
        return json.load(f)


def _escribir(ruta, datos):
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    with open(ruta, "w", encoding="utf-8") as f:
        json.dump(datos, f, indent=2, ensure_ascii=False)
        f.write("\n")


def generar(vanilla, bp, botin):
    for ruta, entradas in botin.items():
        _escribir(os.path.join(bp, ruta), anadir_piscinas(_leer(os.path.join(vanilla, ruta)), entradas))
    _escribir(os.path.join(bp, RUTA_GRANJERO), anadir_tradeo(_leer(os.path.join(vanilla, RUTA_GRANJERO))))


def main():
    raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    vanilla = os.path.join(raiz, "tools", "vanilla")
    _escribir(os.path.join(raiz, "behavior_pack", RUTA_FORTALEZA), tabla_fortaleza())
    if not os.path.isdir(vanilla):
        print("Aviso: faltan las tablas vanilla en tools/vanilla/; no se genera el botín.")
        return
    java = os.path.join(raiz, "..", "src", "main", "resources", "data", "ancestralcraft", "loot_table", "chests",
                        "limbo_tesoro.json")
    _escribir(os.path.join(raiz, "behavior_pack", RUTA_TESORO), tabla_tesoro(_leer(java)))
    generar(vanilla, os.path.join(raiz, "behavior_pack"), _leer(os.path.join(raiz, "datos", "botin_cofres.json")))
    print("Botín y tradeo generados.")


if __name__ == "__main__":
    main()
