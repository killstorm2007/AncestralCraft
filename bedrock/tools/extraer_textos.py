"""Saca del código Java la forma del Códice, de los atriles y de las descripciones (los textos van en los .lang).

Uso: python tools/extraer_textos.py   (escribe datos/textos.json y datos/lore.json)
"""
import json
import os
import re

import textos

BEDROCK = textos.BEDROCK
JAVA = os.path.join(os.path.dirname(BEDROCK), "src", "main", "java", "com", "ancestralcraft")
# Constantes de LimboSantuarioGenerator y LimboAtalayaGenerator.
FORTALEZA_Z, SUELO_Y, ISLA_Z, BASE_Y = 306, 64, 690, 101

COLORES = {"GRIS": "§7", "BLANCO": "§f", "ORO": "§6", "AQUA": "§b", "MORADO": "§d", "VERDE": "§a", "ROJO": "§c",
           "AMARILLO": "§e"}
# Color del texto de cada sello (ModItems).
SELLOS = {"negro": "§8", "blanco": "§f", "rojo": "§c", "amarillo": "§e"}
DURABILIDAD = {"casco_ancestral": 3300, "pechera_ancestral": 4800, "pantalones_ancestrales": 4500,
               "botas_ancestrales": 3900, "casco_limbo": 5500, "pechera_limbo": 8000, "pantalones_limbo": 7500,
               "botas_limbo": 6500}
OTROS_NOMBRES = {"BOLSA": "bolsa_ancestral", "PLANTILLA_LIMBO": "plantilla_mejora_limbo"}


def _leer(java, *ruta):
    with open(os.path.join(java, *ruta), encoding="utf-8") as f:
        return f.read()


def estructura(java):
    codice = _leer(java, "item", "CodiceAncestral.java")
    capitulos = [{"id": i, "paginas": int(n)} for i, n in re.findall(r'new Capitulo\("(\w+)", (\d+)\)', codice)]
    camino = re.findall(r'"([\w/]+)"', re.search(r"CAMINO = List\.of\((.*?)\);", codice, re.S).group(1))
    fuente = _leer(java, "limbo", "LimboAtriles.java")
    atriles = [{"pos": [int(x), SUELO_Y + 1, FORTALEZA_Z + int(dz)], "id": i, "paginas": int(n)}
               for x, dz, i, n in re.findall(r'atril\((-?\d+), (-?\d+), Direction\.\w+, "(\w+)", "[^"]*", (\d+)\)', fuente)]
    x, dz, i, n = re.search(r'ATALAYA = new Atril\(.*?ISLA_X \+ (\d+),.*?ISLA_Z - (\d+)\), Direction\.\w+, "(\w+)", '
                            r'"[^"]*", (\d+)\)', fuente, re.S).groups()
    atriles.append({"pos": [int(x), BASE_Y, ISLA_Z - int(dz)], "id": i, "paginas": int(n)})
    return {"capitulos": capitulos, "camino": camino, "atriles": atriles, "renglones": textos.renglones()}


def _argumentos(src, desde):
    """Argumentos de la llamada cuyo paréntesis empieza en `desde`."""
    nivel, cadena, actual, r = 0, False, "", []
    for i in range(desde, len(src)):
        c = src[i]
        if cadena:
            cadena = c != '"'
        elif c == '"':
            cadena = True
        elif c == "(":
            nivel += 1
            if nivel == 1:
                continue
        elif c == ")":
            nivel -= 1
            if nivel == 0:
                return r + ([actual.strip()] if actual.strip() else [])
        elif c == "," and nivel == 1:
            r.append(actual.strip())
            actual = ""
            continue
        actual += c
    raise ValueError("paréntesis sin cerrar")


def _valor(expr, env):
    """Texto, variable, concatenación o Component.translatable(...)."""
    if expr.startswith("Component.translatable"):
        return {"translate": _valor(_argumentos(expr, expr.index("("))[0], env)}
    if expr.startswith("String.valueOf"):
        return str(env[_argumentos(expr, expr.index("("))[0]])
    partes = [json.loads(p) if p.startswith('"') else env[p] for p in (x.strip() for x in expr.split(" + "))]
    return partes[0] if len(partes) == 1 else "".join(partes)


def _traducido(clave, resto, env):
    r = {"translate": clave}
    if resto:
        r["with"] = {"rawtext": [_valor(a, env) for a in resto]}
    return r


def _linea(expr, env):
    funcion = expr[:expr.index("(")].strip()
    a = _argumentos(expr, expr.index("("))
    if funcion == "vacio":
        return [""]
    clave = _valor(a[0], env)
    if funcion == "ambiente":
        return ["§7§o", _traducido(clave, a[1:], env)]
    if funcion == "titulo":
        return [env[a[1]] + "§l", _traducido(clave, [], env)]
    if funcion == "texto":
        return [env[a[1]], _traducido(clave, a[2:], env)]
    if funcion == "punto":
        return [env[a[1]] + " • ", _traducido(clave, [], env)]
    if funcion == "stat":
        valor = _valor(a[1], env)
        fin = [env[a[2]], {"translate": valor}] if valor.startswith("desc.") else [env[a[2]] + valor]
        return ["§7 • ", {"translate": clave}, "§7: "] + fin
    raise ValueError("línea de descripción desconocida: " + expr)


def _lore(cuerpo, env):
    lineas = []
    for expr in _argumentos(cuerpo, cuerpo.index("lore(") + 4):
        partes = [{"text": p} if isinstance(p, str) else p for p in _linea(expr, env)]
        lineas.append(partes[0] if len(partes) == 1 else {"rawtext": partes})
    return lineas


def lore(java):
    src = re.sub(r"//.*", "", _leer(java, "item", "Descripciones.java"))

    def metodo(nombre):
        a = src.index("public static ItemLore %s(" % nombre)
        return src[a:src.index(";\n", src.index("return lore(", a))]

    r = {}
    for nombre in re.findall(r"public static final ItemLore (\w+) = lore\(", src):
        a = src.index("ItemLore %s = lore(" % nombre)
        r[OTROS_NOMBRES.get(nombre, nombre.lower())] = _lore(src[a:src.index(";", a)], dict(COLORES))
    for id_, d in DURABILIDAD.items():
        nombre = "armaduraLimbo" if id_.endswith("_limbo") else "armaduraAncestral"
        cuerpo = metodo(nombre)
        r[id_] = _lore(cuerpo[cuerpo.index("return"):], dict(COLORES, durabilidad=d))
    for color, c in SELLOS.items():
        cuerpo = metodo("esencia")
        env = dict(COLORES, color=color, fantasma={"translate": "entity.ancestralcraft.fantasma_" + color})
        r["esencia_" + color.replace("rojo", "roja").replace("negro", "negra").replace("blanco", "blanca")
          .replace("amarillo", "amarilla")] = _lore(cuerpo[cuerpo.index("return"):], env)
        cuerpo = metodo("sello")
        env = dict(COLORES, color=color, esencia="esencia_" + color.replace("rojo", "roja")
                   .replace("negro", "negra").replace("blanco", "blanca").replace("amarillo", "amarilla"), colorTexto=c)
        r["sello_" + color] = _lore(cuerpo[cuerpo.index("return"):], env)
    return r


def main():
    for nombre, datos in (("textos", estructura(JAVA)), ("lore", lore(JAVA))):
        with open(os.path.join(BEDROCK, "datos", nombre + ".json"), "w", encoding="utf-8") as f:
            json.dump(datos, f, ensure_ascii=False, indent=1)
    print("Textos extraídos.")


if __name__ == "__main__":
    main()
