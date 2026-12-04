"""Mundo de conversión Java → piezas .mcstructure de 32³ e índices del Limbo.

Necesita run/limbo_bedrock (generar_limbo_java.py). Coordenadas de salida: las de Java.
"""
import hashlib
import json
import math
import os
import random
import sys

import anvil
import bloques
import malla
import mcstructure
import parches

BEDROCK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REGIONES = os.path.join(os.path.dirname(BEDROCK), "run", "limbo_bedrock", "dimensions", "ancestralcraft",
                        "limbo", "region")
ESTRUCTURAS = os.path.join(BEDROCK, "behavior_pack", "structures", "limbo")
DATOS = os.path.join(BEDROCK, "datos", "limbo")

X0, Z0, ANCHO, PROF, ALTO, P = -160, -64, 320, 896, 256, 32
TESELA = 160
CUBO = 8
BOTIN = "loot_tables/chests/ancestralcraft/limbo_fortaleza.json"
TESORO = "loot_tables/chests/ancestralcraft/limbo_tesoro.json"
COFRES_TESORO = {(-14, 66, 340), (-14, 66, 341), (-14, 66, 342), (-1, 65, 339), (-2, 65, 345), (1, 65, 337)}
RELLENABLES = {"minecraft:air", "minecraft:deepslate", "minecraft:cobbled_deepslate", "minecraft:tuff"}
# Constantes del Java (ver el plan 4).
LLEGADA = (0, 65, -14)
ABISMO_Z, FORTALEZA_Z, LAGO_Z, SUELO_Y = 120, 306, 622, 64
PUERTA = [(x, y, z) for x in range(9, 12) for y in range(65, 70) for z in (335, 336)]
NATURALES = {"minecraft:air", "minecraft:deepslate", "minecraft:cobbled_deepslate", "minecraft:deepslate_tiles",
             "minecraft:polished_deepslate", "minecraft:tuff"}


def orden_piezas():
    """Esquinas de todas las piezas, por tesela de 160×160 y de abajo arriba."""
    todas = [(x, y, z) for x in range(X0, X0 + ANCHO, P) for y in range(0, ALTO, P) for z in range(Z0, Z0 + PROF, P)]
    return sorted(todas, key=lambda p: ((p[2] - Z0) // TESELA, (p[0] - X0) // TESELA, p[1], p[2], p[0]))


def forzar_borde(ids, esquina, roca):
    """La caja se rodea de roca y se apoya en roca: nada cuelga sobre el vacío del End."""
    x0, y0, z0 = esquina
    for x in (X0, X0 + ANCHO - 1):
        if x0 <= x < x0 + P:
            a = (x - x0) * P * P
            ids[a:a + P * P] = bytes([roca]) * (P * P)
    for z in (Z0, Z0 + PROF - 1):
        if z0 <= z < z0 + P:
            ids[z - z0::P] = bytes([roca]) * (P * P)
    if y0 == 0:
        for x in range(P):
            ids[x * P * P:x * P * P + P] = bytes([roca]) * P


def enterrar(vol, ancho, prof, alto, opacos, rocas, base):
    """La roca con las seis caras tapadas se vuelve deepslate: no se ve y así pesa mucho menos.

    vol[(x*prof + z)*alto + y]. Cada columna se mira como una máscara de bits.
    """
    es_opaco = bytes(ord("1") if i in opacos else ord("0") for i in range(256))
    es_roca = bytes(ord("1") if i in rocas else ord("0") for i in range(256))

    def mascaras(tabla):
        return [int(vol[a:a + alto].translate(tabla)[::-1], 2) for a in range(0, len(vol), alto)]

    o, r = mascaras(es_opaco), mascaras(es_roca)
    for x in range(1, ancho - 1):
        for z in range(1, prof - 1):
            c = x * prof + z
            tapada = r[c] & (o[c] << 1) & (o[c] >> 1) & o[c - 1] & o[c + 1] & o[c - prof] & o[c + prof]
            while tapada:
                bit = tapada & -tapada
                vol[c * alto + bit.bit_length() - 1] = base
                tapada ^= bit


def capas_lisas(ids, paleta, mojados, orden):
    """Cuántas capas seguidas, en ese orden de y, son del mismo bloque rellenable. Devuelve (alto, bloque)."""
    primero, n = None, 0
    for y in orden:
        capa = set()
        for x in range(P):
            capa.update(ids[x * P * P + y * P:x * P * P + y * P + P])
        if len(capa) != 1:
            break
        g = capa.pop()
        if paleta[g][0] not in RELLENABLES or g in mojados or primero not in (None, g):
            break
        primero, n = g, n + 1
    return n, paleta[primero][0] if n else None


def describir_pieza(esquina, ids, paleta, mojados, macetas=None):
    """Entrada del índice y bytes del .mcstructure (None si basta con rellenar)."""
    x, y, z = esquina
    entrada = {"x": x, "y": y, "z": z}
    usados = sorted(set(ids))
    if len(usados) == 1 and paleta[usados[0]][0] in RELLENABLES and usados[0] not in mojados:
        entrada["relleno"] = paleta[usados[0]][0]
        entrada["hash"] = hashlib.sha1(entrada["relleno"].encode()).hexdigest()[:8]
        return entrada, None
    b, bloque_b = capas_lisas(ids, paleta, mojados, range(P))
    a, bloque_a = capas_lisas(ids, paleta, mojados, range(P - 1, b - 1, -1))
    alto = P - a - b
    if a or b:
        recortado = bytearray()
        for lx in range(P):
            recortado += ids[lx * P * P + b * P:lx * P * P + (b + alto) * P]
        ids = recortado
        usados = sorted(set(ids))
    if b:
        entrada["abajo"] = {"alto": b, "bloque": bloque_b}
    if a:
        entrada["arriba"] = {"alto": a, "bloque": bloque_a}
    locales = {g: i for i, g in enumerate(usados)}
    indices = [locales[g] for g in ids]
    cofres = {g for g in usados if paleta[g][0] == "minecraft:chest"}
    entidades = {i: {"id": "Chest", "LootTable": TESORO if (x + i // (alto * P), y + b + i // P % alto, z + i % P)
                     in COFRES_TESORO else BOTIN} for i, g in enumerate(ids) if g in cofres} if cofres else {}
    for i, g in enumerate(ids):
        if macetas and g in macetas:
            entidades[i] = {"id": "FlowerPot", "PlantBlock": mcstructure.bloque(macetas[g], {})}
    guardan = {g for g in usados if paleta[g][0] in ("minecraft:chest", "minecraft:barrel")}
    if guardan:  # posiciones relativas a la esquina de la pieza
        entrada["cofres"] = [[i // (alto * P), i // P % alto + b, i % P] for i, g in enumerate(ids) if g in guardan]
    agua = [i for i, g in enumerate(ids) if g in mojados] if mojados.intersection(usados) else ()
    datos = mcstructure.escribir((P, alto, P), [paleta[g] for g in usados], indices, entidades, agua)
    entrada["estructura"] = f"limbo:p_{(x - X0) // P}_{y // P}_{(z - Z0) // P}"
    entrada["hash"] = hashlib.sha1(datos + json.dumps(entrada, sort_keys=True).encode()).hexdigest()[:8]
    return entrada, datos


def en_estructura(x, z):
    """LimboRescate.enEstructura: santuario, fortaleza, túnel, lago y atalaya."""
    if abs(x) < 70 and -45 < z < ABISMO_Z + 40:
        return True
    if x * x + (z - FORTALEZA_Z) ** 2 < 150 ** 2:
        return True
    if abs(x) < 24 and FORTALEZA_Z < z < LAGO_Z:
        return True
    return (x / 160) ** 2 + ((z - LAGO_Z) / 175) ** 2 < 1


def zona_de_llegada(x, z):
    """Dónde puede soltar la Parca: roca natural a 60..140 del abismo."""
    if not 60 <= math.hypot(x, z - ABISMO_Z) <= 140:
        return False
    if abs(x) < 40 and -40 < z < ABISMO_Z + 34:
        return False
    return x * x + (z - FORTALEZA_Z) ** 2 >= 152 ** 2


def agrupar_trampas(r, trampas, buenos):
    """{nodo atrapado: salida}: cada grupo contiguo sale al nodo bueno más cercano."""
    cubos = {}
    for n in buenos:
        x, y, z = r.xyz(n)
        cubos.setdefault((x // CUBO, y // CUBO, z // CUBO), []).append((x, y, z, n))
    pendientes, salida = set(trampas), {}
    vecinos = [dx + dy + dz for dx in (-r.prof * r.alto, 0, r.prof * r.alto) for dy in (-1, 0, 1)
               for dz in (-r.alto, 0, r.alto)]
    while pendientes:
        grupo = [pendientes.pop()]
        for n in grupo:  # la lista crece mientras se recorre
            for d in vecinos:
                if n + d in pendientes:
                    pendientes.remove(n + d)
                    grupo.append(n + d)
        centro = tuple(round(sum(v) / len(grupo)) for v in zip(*(r.xyz(n) for n in grupo)))
        mejor = _mas_cercano(cubos, centro)
        if mejor is not None:
            for n in grupo:
                salida[n] = mejor
    return salida


def _mas_cercano(cubos, centro):
    c = tuple(v // CUBO for v in centro)
    mejor, distancia = None, math.inf
    for radio in range(0, 9):
        if (radio - 1) * CUBO > distancia:
            break
        for dx in range(-radio, radio + 1):
            for dz in range(-radio, radio + 1):
                paso = 1 if max(abs(dx), abs(dz)) == radio else max(1, 2 * radio)
                for dy in range(-radio, radio + 1, paso):
                    for x, y, z, n in cubos.get((c[0] + dx, c[1] + dy, c[2] + dz), ()):
                        d = math.dist((x, y, z), centro)
                        if d < distancia:
                            mejor, distancia = n, d
    return mejor


def categoria(java):
    nombre = bloques.partes(java)[0]
    if nombre == "water":
        return malla.AGUA
    if nombre == "ladder":
        return malla.ESCALERA
    if nombre == "air" or nombre.endswith(("candle", "_skull", "_carpet")) or nombre in (
            "cobweb", "dead_bush", "snow", "soul_fire"):
        return malla.LIBRE
    return malla.SOLIDO


def arreglar(volumen, paleta, global_de):
    """Aplica parches.py sobre el volumen ya leído."""
    def indice(x, y, z):
        return ((x - X0) * PROF + z - Z0) * ALTO + y

    def bloque(x, y, z):
        if not (X0 <= x < X0 + ANCHO and Z0 <= z < Z0 + PROF and 0 <= y < ALTO):
            return "minecraft:air"
        nombre, estados = paleta[volumen[indice(x, y, z)]]
        cara = {v: k for k, v in bloques.ESCALERA.items()}.get(estados.get("weirdo_direction"))
        if nombre.endswith("_stairs"):
            return "%s[facing=%s,half=%s]" % (nombre, cara, "top" if estados.get("upside_down_bit") else "bottom")
        # Nombres de Java para lo que parches.py necesita distinguir.
        return nombre.replace("_candle", "candle").replace("vertical_half", "slab")

    peldanos = {i for i, (n, e) in enumerate(paleta) if n.endswith("_stairs") and not e.get("upside_down_bit")}
    cambios = {}
    for g in peldanos:
        i = volumen.find(g)
        while i >= 0:
            columna, y = divmod(i, ALTO)
            x, z = divmod(columna, PROF)
            r = parches.ultimo_peldano(bloque, x + X0, y, z + Z0)
            if r:
                cambios[r[0]] = r[1]
            i = volumen.find(g, i + 1)
    cambios.update(parches.barandas_del_pozo())
    for p, estado in cambios.items():
        volumen[indice(*p)] = global_de(estado)
    print(f"escaleras arregladas: {len(cambios)} bloques", flush=True)


def leer_piezas(mundo):
    """Recorre la caja: devuelve la paleta global, las piezas y la rejilla para caminar."""
    paleta, claves, mojados = [], {}, set()
    categorias, macetas = {}, {}
    rejilla = malla.Rejilla(ANCHO, PROF, ALTO)
    piezas = {}
    volumen = bytearray(ANCHO * PROF * ALTO)

    def global_de(java):
        nombre, estados = bloques.traducir(java)
        planta = bloques.maceta(java)
        clave = (nombre, tuple(sorted(estados.items())), bloques.mojado(java), categoria(java), planta)
        if clave not in claves:
            claves[clave] = len(paleta)
            if bloques.mojado(java):
                mojados.add(len(paleta))
            categorias[len(paleta)] = categoria(java)
            if planta:
                macetas[len(paleta)] = planta
            paleta.append((nombre, estados))
        return claves[clave]

    roca = global_de("minecraft:deepslate")
    for esquina in orden_piezas():
        x0, y0, z0 = esquina
        ids = bytearray(P ** 3)
        for sx in (0, 16):
            for sy in (0, 16):
                for sz in (0, 16):
                    locales, indices = mundo.seccion((x0 + sx) >> 4, (y0 + sy) >> 4, (z0 + sz) >> 4)
                    tabla = bytes(global_de(j) for j in locales).ljust(256, b"\0")
                    seccion = bytes(indices).translate(tabla)
                    for x in range(16):
                        for y in range(16):
                            a = (sx + x) * P * P + (sy + y) * P + sz
                            ids[a:a + 16] = seccion[(y << 8) + x:(y << 8) + x + 256:16]
        forzar_borde(ids, esquina, roca)
        for x in range(P):
            for z in range(P):
                a = ((x0 - X0 + x) * PROF + z0 - Z0 + z) * ALTO + y0
                volumen[a:a + P] = ids[x * P * P + z:x * P * P + z + P * P:P]
    arreglar(volumen, paleta, global_de)
    # Para caminar y para enterrar se mira el volumen entero.
    rejilla.datos = volumen.translate(bytes(categorias.get(i, 0) for i in range(256)))
    naturales = {i for i, (n, _) in enumerate(paleta) if n in NATURALES - {"minecraft:air"}}
    opacos = naturales | {i for i, (n, _) in enumerate(paleta)
                          if n.endswith(("_bricks", "chiseled_deepslate", "bedrock", "crying_obsidian"))}
    enterrar(volumen, ANCHO, PROF, ALTO, opacos, naturales - {roca}, roca)
    for x0, y0, z0 in orden_piezas():
        ids = bytearray(P ** 3)
        for x in range(P):
            for z in range(P):
                a = ((x0 - X0 + x) * PROF + z0 - Z0 + z) * ALTO + y0
                ids[x * P * P + z:x * P * P + z + P * P:P] = volumen[a:a + P]
        piezas[x0, y0, z0] = ids
    return paleta, mojados, piezas, rejilla, macetas


def main():
    paleta, mojados, piezas, rejilla, macetas = leer_piezas(anvil.Mundo(REGIONES))
    os.makedirs(ESTRUCTURAS, exist_ok=True)
    os.makedirs(DATOS, exist_ok=True)
    for viejo in os.listdir(ESTRUCTURAS):
        if viejo.endswith(".mcstructure"):
            os.remove(os.path.join(ESTRUCTURAS, viejo))
    indice, total, usados = [], 0, set()
    for esquina in orden_piezas():
        ids = piezas.pop(esquina)
        usados.update(ids)
        entrada, datos = describir_pieza(esquina, ids, paleta, mojados, macetas)
        indice.append(entrada)
        if datos:
            total += len(datos)
            with open(os.path.join(ESTRUCTURAS, entrada["estructura"].split(":")[1] + ".mcstructure"), "wb") as f:
                f.write(datos)

    def guardar(nombre, valor):
        with open(os.path.join(DATOS, nombre), "w", encoding="utf-8") as f:
            json.dump(valor, f, separators=(",", ":"))

    version = hashlib.sha1("".join(e["hash"] for e in indice).encode()).hexdigest()[:8]
    guardar("index.json", {"version": version, "piezas": indice})
    guardar("paleta.json", [{"name": n, "states": s} for n, s in
                            {json.dumps(paleta[i]): paleta[i] for i in sorted(usados)}.values()])
    con_fichero = sum("estructura" in e for e in indice)
    print(f"{len(indice)} piezas, {con_fichero} ficheros, {total / 1e6:.0f} MB en disco, versión {version}")

    print("Buscando por dónde se puede caminar…", flush=True)

    def nodo(x, y, z):
        return rejilla.indice(x - X0, y, z - Z0)

    def java(i):
        x, y, z = rejilla.xyz(i)
        return [x + X0, y, z + Z0]

    for x, y, z in PUERTA:  # las trampas se miden con el pasadizo abierto
        rejilla.datos[nodo(x, y, z)] = malla.LIBRE
    nodos = rejilla.puntos_de_pie()
    destinos = {nodo(*LLEGADA)}
    destinos |= {nodo(x, y, ABISMO_Z + dz) for x in range(-10, 11) for dz in range(-10, 11)
                 for y in range(SUELO_Y - 4, SUELO_Y + 5) if x * x + dz * dz <= 110}
    buenos = malla.salen(rejilla, nodos, destinos)
    print(f"{len(nodos)} puntos de pie, {len(buenos)} con salida", flush=True)

    candidatas = []
    for i in sorted(buenos):
        x, y, z = java(i)
        if 30 <= y <= 150 and zona_de_llegada(x, z) and rejilla.datos[i + 2] == malla.LIBRE \
                and rejilla.datos[i - 1] == malla.SOLIDO and rejilla.datos[i] == malla.LIBRE:
            candidatas.append([x, y, z])
    random.Random(1).shuffle(candidatas)
    guardar("llegadas.json", candidatas[:400])
    print(f"llegadas: {len(candidatas)} candidatas, {min(len(candidatas), 400)} guardadas")

    atrapados = set()
    for i in nodos - buenos:
        x, y, z = java(i)
        if 8 <= y <= 176 and not en_estructura(x, z):
            atrapados.add(i)
    salidas, celdas = [], {}
    numero = {}
    for i, s in sorted(agrupar_trampas(rejilla, atrapados, buenos).items()):
        if s not in numero:
            numero[s] = len(salidas)
            salidas.append(java(s))
        x, y, z = java(i)
        celdas.setdefault(f"{x},{z}", []).append([y, numero[s]])
    guardar("trampas.json", {"salidas": salidas, "celdas": celdas})
    print(f"trampas: {len(atrapados)} puntos, {len(salidas)} salidas, "
          f"{os.path.getsize(os.path.join(DATOS, 'trampas.json')) / 1e3:.0f} kB")

    arriba = set()
    mundo = anvil.Mundo(REGIONES)
    for cx in range(X0 >> 4, (X0 + ANCHO) >> 4):
        for cz in range(Z0 >> 4, (Z0 + PROF) >> 4):
            for sy in range(ALTO >> 4, 24):
                locales, _ = mundo.seccion(cx, sy, cz)
                arriba.update(b for b in locales if b.partition("[")[0] not in NATURALES)
        mundo.olvidar()
    print("Bloques construidos por encima de Y 255:", sorted(arriba) or "ninguno")


if __name__ == "__main__":
    sys.exit(main())
