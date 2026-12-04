"""Genera behavior_pack/entities/player.json: el player.json vanilla más un grupo de vida máxima por valor.

Uso: python tools/generar_salud.py tools/player_vanilla.json behavior_pack/entities/player.json
"""
import json
import sys

VIDA_MIN = 1
VIDA_MAX = 110


def nombre(n):
    return f"ancestralcraft:salud_{n}"


def nombre_empuje(n):
    return f"ancestralcraft:empuje_{n}"


def generar(vanilla):
    ent = vanilla["minecraft:entity"]
    grupos = ent.setdefault("component_groups", {})
    eventos = ent.setdefault("events", {})
    todos = [nombre(n) for n in range(VIDA_MIN, VIDA_MAX + 1)]
    for n in range(VIDA_MIN, VIDA_MAX + 1):
        grupos[nombre(n)] = {"minecraft:health": {"value": n, "max": n}}
        eventos[nombre(n)] = {
            "add": {"component_groups": [nombre(n)]},
            "remove": {"component_groups": [g for g in todos if g != nombre(n)]},
        }
    # Resistencia al empuje de la armadura: 0, 5, ..., 100 (centésimas).
    empujes = [nombre_empuje(n) for n in range(0, 101, 5)]
    for n in range(0, 101, 5):
        grupos[nombre_empuje(n)] = {"minecraft:knockback_resistance": {"value": n / 100}}
        eventos[nombre_empuje(n)] = {
            "add": {"component_groups": [nombre_empuje(n)]},
            "remove": {"component_groups": [g for g in empujes if g != nombre_empuje(n)]},
        }
    return vanilla


def main(args):
    entrada, salida = args
    with open(entrada, encoding="utf-8") as f:
        vanilla = json.load(f)
    with open(salida, "w", encoding="utf-8") as f:
        json.dump(generar(vanilla), f, indent=2, ensure_ascii=False)
        f.write("\n")


if __name__ == "__main__":
    main(sys.argv[1:])
