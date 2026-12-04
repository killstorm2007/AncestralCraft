# AncestralCraft Bedrock, plan 4: el Limbo

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** El Limbo de Java existe en el End lejano de Bedrock, la Parca destierra allí y valen sus reglas (versión 0.4.0).

**Architecture:** El Limbo se genera con el mod Java en un mundo de conversión; herramientas Python propias leen los `.mca` y escriben piezas `.mcstructure` de 32×32×32 más índices JSON. El script del add-on coloca las piezas en segundo plano y aplica las reglas dentro de la caja.

**Tech Stack:** Python 3 (solo biblioteca estándar) + unittest; TypeScript, vitest, `@minecraft/server` 2.11.0.

**Spec:** `docs/superpowers/specs/2026-12-01-port-bedrock-design.md` (secciones «El Limbo», «Parca y destierro»). Referencia de comportamiento: `src/main/java/com/ancestralcraft/limbo/` en el commit `578d09f`.

## Cambios respecto al diseño (se aprueban con este plan)

1. **Sin Amulet.** Conversor propio con la biblioteca estándar y una tabla de bloques. No hay que instalar nada; un bloque sin equivalente detiene la conversión.
2. **Altura sin desplazar.** Cada punto de Java (x, y, z) va a (150000 + x, y, 150000 + z) del End. El recorrido ocupa de Y≈3 a ≈255; lo que pase de 255 (cielo del cráter, de 256 a 383) se corta. El conversor lista cualquier bloque construido que quede cortado. La altura a la que aparece la Hidra (233 + 30) se baja en el plan 5.
3. **Piezas de 32×32×32** (no 64×alto×64): una pieza uniforme se rellena con un solo `fillBlocks` (máximo 32768) y cada colocación tira menos.
4. **Rescate de pozos:** la herramienta calcula de antemano las trampas (`trampas.json`) en vez de una lista de caminos.
5. **Guardias:** valen las cifras del Java actual (10 caballeros, 4 colosos, **14** gárgolas), no las 10 del diseño.
6. **Cofres:** las tres pociones propias (Velocidad III, Regeneración III, Curación III) no existen en Bedrock; se dan las vanilla más fuertes (velocidad II, regeneración II, curación II), con las mismas probabilidades.
7. **Armadura del Limbo:** el −30 % se aplica en `beforeEvents.entityHurt` (daño reducido de verdad), no devolviendo vida después.
8. **Aspecto:** la niebla es la de Java, pero la luz ambiental del End no se puede oscurecer. Se verá más claro que en Java.

## Global Constraints

- No modificar nada en `src/`, `build.gradle` ni en los recursos del mod. Todo va en `bedrock/` (más `run/limbo_bedrock/`, mundo de conversión).
- Sin commits salvo que el usuario los pida (sustituye al paso «Commit» de cada tarea). No cambiar de rama ni usar stash: otra sesión comparte la carpeta.
- Descargar archivos de Internet requiere permiso explícito del usuario.
- Solo APIs estables; sin experimentos; `min_engine_version` 1.26.60.
- Los identificadores no cambian entre versiones; actualizar no puede obligar a rehacer el mundo.
- Presupuesto: `.mcaddon` < 100 MB y piezas en disco < 250 MB. Si no se alcanza, parar y avisar.
- Textos del juego en español, copiados del Java.
- Pruebas: `npm test` en `bedrock/` debe quedar en verde al final de cada tarea.

## Constantes (usadas por varias tareas)

```
ORIGEN   = (150000, 0, 150000)          dimensión: minecraft:the_end
CAJA     = x -160..159, z -64..831, y 0..255        (coordenadas Java)
PIEZA    = 32 (10 × 8 × 28 = 2240 piezas)
SUELO_Y  = 64      LLEGADA = (0, 65, -14)
ABISMO   = (0, 120), radio 7; escape si y <= 36; cuenta si y <= 66
FORTALEZA = (0, 306)      ISLA = (0, 690)
BASE_ATALAYA_Y = 101, RADIO_ATALAYA = 16, RADIO_NUCLEO = 4.5,
SUBIDA_POR_VUELTA = 22, VUELTAS = 6, VENTANA_LLEGADA = 1.6
ALTARES (negro, blanco, rojo, amarillo) = (-21,67,302) (-21,67,328) (21,67,302) (21,67,328)
PUERTA   = x 9..11, z 335..336, y 65..69
VELAS_PUERTA = x 8, 9, 11, 12; y 71; z 334
DESTIERRO = 60..140 del abismo
```

## Review Focus

1. El mundo se cierra a mitad de la colocación: al volver sigue donde iba, sin ticking areas olvidadas (Tarea 6).
2. Llega una versión con piezas cambiadas y jugadores dentro del Limbo: nadie queda enterrado ni cae; los altares abiertos siguen abiertos (Tareas 6 y 11).
3. Un jugador muere, se desconecta o cambia de dimensión dentro del Limbo: se le quitan niebla y `en_limbo` y no pierde corazones fuera (Tarea 7).
4. Un jugador sin cama o con la cama destruida sale por el abismo: aparece sobre suelo firme del Overworld, nunca en Y=32767 ni en el vacío (Tarea 7).
5. La limpieza de mobs no toca nada fuera de la caja ni elimina jugadores, objetos caídos o proyectiles (Tarea 7).

---

### Task 1: Mundo de conversión generado por el mod Java

**Files:** Create `bedrock/tools/generar_limbo_java.py`, `bedrock/tools/rcon.py`, `bedrock/tools/test_rcon.py`.

**Interfaces — Produces:** `run/limbo_bedrock/dimensions/ancestralcraft/limbo/region/*.mca` con toda la CAJA generada; `rcon.paquete(id:int, tipo:int, cuerpo:str)->bytes`, `rcon.Rcon(host, puerto, clave).comando(texto)->str`; `generar_limbo_java.tandas(caja)->list[tuple[int,int,int,int]]` (rectángulos de bloques de ≤256 chunks para `forceload add`).

- [ ] Prueba: `paquete(1, 3, "abc")` es `<i len=13><i 1><i 3>b"abc\0\0"`; `tandas(CAJA)` cubre los 20×56 chunks sin repetir y ninguna pasa de 256. Verla fallar, implementar, verla pasar.
- [ ] El script: arranca `gradlew.bat runServer --args="--world limbo_bedrock nogui"` en segundo plano (no toca `server.properties`; usa su RCON 127.0.0.1:25576), ejecuta `execute in ancestralcraft:limbo run forceload add …` por tandas, espera la línea de registro `Gran lago y atalaya terminados`, hace `save-all flush`, `forceload remove all` y `stop`.
- [ ] Ejecutarlo en segundo plano (tarda varios minutos). Esperado: el registro contiene `Santuario del Limbo construido` y `Gran lago y atalaya terminados (cima en Y=233)`.
- [ ] No borrar `run/limbo_bedrock/` después: su `level.dat` conserva la semilla, necesaria para que una actualización cambie solo las piezas que cambió el mod (para regenerar se borra solo `dimensions/ancestralcraft/limbo`).

### Task 2: Lector de mundos Java

**Files:** Create `bedrock/tools/nbt.py`, `bedrock/tools/anvil.py`, `bedrock/tools/test_anvil.py`.

**Interfaces — Produces:**
- `nbt.leer(b: bytes, little=False) -> dict`; `nbt.escribir(raiz: dict, little=False) -> bytes`, con tipos explícitos `Byte, Short, Int, Long, IntArray, LongArray, Lista`.
- `anvil.Mundo(carpeta_region).bloque(x,y,z) -> str` en forma canónica `"minecraft:oak_stairs[facing=east,half=top]"` (propiedades ordenadas; sin corchetes si no hay); `Mundo.seccion(cx, sy, cz) -> tuple[list[str], list[int]]` (paleta, 4096 índices en orden y,z,x).

- [ ] Pruebas: ida y vuelta NBT en big y little endian; desempaquetado de `data` con 4 y 5 bits (los índices no cruzan palabras); un `.mca` sintético de un chunk (zlib) devuelve el bloque puesto; pedir un chunk ausente lanza `ChunkAusente`.
- [ ] Implementar; `npm test` en verde.
- [ ] Comprobación real: `bloque(0,64,0)` del mundo de la Tarea 1 es `minecraft:crying_obsidian`.

### Task 3: Traducción de bloques y escritura de `.mcstructure`

**Files:** Create `bedrock/tools/bloques.py`, `bedrock/tools/mcstructure.py`, `bedrock/tools/test_bloques.py`, `bedrock/tools/test_mcstructure.py`.

**Interfaces — Produces:**
- `bloques.traducir(java: str) -> tuple[str, dict]` (nombre y estados Bedrock); desconocido → `SinEquivalente`.
- `mcstructure.escribir(tam=(32,32,32), paleta: list[tuple[str,dict]], indices: list[int], entidades_bloque: dict[int,dict]) -> bytes`; índices en orden x, y, z (z varía más rápido); NBT little-endian; `format_version` 1; segunda capa toda a -1; versión de bloque 18153475.

- [ ] Pruebas con al menos: `air`; los deepslate; `deepslate_brick_stairs[facing=east,half=bottom]` → `weirdo_direction 0, upside_down_bit false` (west 1, south 2, north 3); losa superior → `minecraft:vertical_half top`; muro con conexiones → `wall_connection_type_*` y `wall_post_bit`; `candle[candles=4,lit=true]` → `candles 3, lit true`; `soul_lantern[hanging=true]`; `iron_chain[axis=x]` → `pillar_axis x`; `water[level=0]` → `liquid_depth 0`; `pink_stained_glass`; un bloque inventado lanza `SinEquivalente`.
- [ ] Prueba de `mcstructure`: releer con `nbt.leer(little=True)` devuelve tamaño, paleta e índices; un índice fuera de la paleta es error.
- [ ] La tabla cubre además: cofre, barril, atril, yunque, muela, mesa de herrería, librerías, escalera de mano, hoguera de almas, calaveras, barrotes, telaraña, oro en bruto, roca madre, deepslate reforzada, luz de rana perlada. Cualquier otro que aparezca en la Tarea 4 se añade con su prueba.
- [ ] Estados no reconocidos como `waterlogged=true` se listan como aviso.

### Task 4: Conversión del recorrido

**Files:** Create `bedrock/tools/convertir_limbo.py`, `bedrock/tools/malla.py`, `bedrock/tools/test_convertir_limbo.py`. Output: `bedrock/behavior_pack/structures/limbo/*.mcstructure`, `bedrock/datos/limbo/{index,llegadas,trampas,paleta}.json`. Modify `bedrock/package.json` (script `convertir:limbo`, fuera de `generar` porque necesita el mundo Java) y `bedrock/tools/empaquetar.mjs` si no incluye `structures/`.

**Interfaces — Produces:**
- `index.json`: `{"version": <sha1 8 hex del conjunto>, "piezas": [{"x","y","z","hash"} + ("estructura": "limbo:p_X_Y_Z" | "relleno": <bloque>)]}`, `x,y,z` = esquina en coordenadas Java; ordenadas por tesela de 160×160 y de abajo arriba.
- `llegadas.json`: lista de `[x,y,z]` de pies. `trampas.json`: `[{"celda":[x,y,z], "salida":[x,y,z]}]`. `paleta.json`: lista única de `{name, states}`.
- `malla.puntos_de_pie(bloques)`, `malla.salen(nodos, destinos) -> set` (BFS inverso: subir 1, bajar hasta 3, escaleras de mano trepables, sin pisar agua).

- [ ] Pruebas sobre mundos sintéticos pequeños: pieza uniforme → `relleno`, sin fichero; mezcla → estructura; mismo contenido → mismo `hash`; borde x/z de la CAJA y `y=0` forzados a `minecraft:deepslate` (la capa que la rodea); cofre con entidad de bloque `LootTable: "loot_tables/chests/ancestralcraft/limbo_fortaleza.json"`; en un pozo de 3 de hondo con paredes, sus celdas salen en `trampas` y la salida es el nodo bueno más cercano.
- [ ] `llegadas`: suelo sólido, 3 de aire, y entre 30 y 150, a 60..140 del abismo, fuera de `|x|<40 && -40<z<120+34` y a más de 152 de FORTALEZA, y desde el que se llega a la LLEGADA o al abismo. Prueba de cada exclusión.
- [ ] `trampas`: solo fuera de las estructuras (misma condición que `LimboRescate.enEstructura`), y entre 8 y 176, calculando con la PUERTA abierta.
- [ ] Ejecutar la conversión real en segundo plano. Esperado: 2240 piezas listadas, `llegadas` con 200 o más puntos (muestreados), ningún `SinEquivalente`, resumen de tamaños y de bloques construidos por encima de Y 255.
- [ ] `npm run empaquetar` y medir. **Punto de parada:** si supera el presupuesto o se corta algo construido, informar al usuario antes de seguir.

### Task 5: Comprobar la paleta en el juego

**Files:** Create `bedrock/scripts/pruebas/pruebaPaleta.ts`. Modify `bedrock/scripts/main.ts`.

- [ ] `/scriptevent ancestralcraft:prueba_paleta`: `BlockPermutation.resolve(name, states)` para cada entrada de `paleta.json`; lista las que fallen; termina con «La paleta es válida» o el número de fallos. Además coloca la pieza que contiene la LLEGADA delante del jugador para mirarla (fuera del Limbo, en creativo).
- [ ] **Punto de parada:** instalar y pedir al usuario que lo ejecute. Corregir la tabla de la Tarea 3 hasta que pase.

### Task 6: Colocación del Limbo

**Files:** Create `bedrock/scripts/limbo/{constantes,reglasColocacion,colocacion,comandos}.ts`, `bedrock/tests/colocacion.test.ts`. Modify `main.ts`, `estado/estado.ts` (claves de mundo).

**Interfaces — Produces:**
- `constantes.ts`: las Constantes; `aEnd(p)`, `aJava(p)`, `enCaja(dimId, pos): boolean`.
- `pendientes(index, hashes: string): number[]` (índices de pieza a colocar; `hashes` = 8 caracteres por pieza en la propiedad `ancestralcraft:limbo_piezas`, ≈18 k, bajo el límite de 32767); `marcar(hashes, i, hash): string`; `teselas(index, indices)`.
- `colocacion.ts`: `limboListo(): boolean`, `progreso(): number` (0–100), `alColocarPieza(f: (indice) => void)`.

- [ ] Pruebas: mundo nuevo → todas pendientes; tras marcar, esa deja de estarlo (reanudación); cambiar un hash en el índice → solo esa; índice con más piezas que antes; `progreso` 0 y 100; `enCaja` en los bordes exactos y en otra dimensión.
- [ ] Colocación: por tesela, `conChunksCargados`; `structureManager.place` o `fillBlocks`; 2 piezas por tick como máximo; guardar tras cada pieza; si una falla, registrar, esperar 10 s y reintentar sin avanzar; los chunks no cargados no cuentan como colocados.
- [ ] Al recolocar con jugadores dentro (Review Focus 2): quien quede en la pieza recolocada se lleva a la LLEGADA.
- [ ] Empieza sola al cargar el mundo. `/scriptevent ancestralcraft:limbo estado|reconstruir|ir` solo para operadores.
- [ ] **Punto de parada:** el usuario deja que se forme el Limbo en un mundo de prueba, cierra a la mitad, vuelve a entrar, y lo recorre con `:limbo ir`. Anotar cuánto tarda y si hay tirones.

### Task 7: Reglas del Limbo

**Files:** Create `bedrock/scripts/limbo/{reglas,zona,proteccion,salida}.ts`, `bedrock/tests/limbo.test.ts`, `bedrock/resource_pack/fogs/limbo.json`, `bedrock/resource_pack/particles/polvo_rosa.json`. Modify `objetos/picoAncestral.ts`, `PRUEBAS.md`.

**Interfaces — Produces:** `colocable(itemId, esBloque): boolean`, `enAbismo(posJava): "no"|"cayendo"|"escapa"`, `limitar(posJava)`, `debeEliminarse(typeId, familias): boolean`, `toleraAgua(ultimo: number|undefined, ahora: number): boolean`; en `zona.ts`, `jugadoresEnLimbo(): Player[]`.

- [ ] Pruebas: `colocable` verdadero para bloques, cubos, `flint_and_steel`, `fire_charge`, `redstone`, `string`, calaveras; falso para comida, sellos, espada. `enAbismo` en radio 8.5 y y 66/36. `toleraAgua` con 39 y 40 ticks. `debeEliminarse`: zombi sí; `ancestralcraft:*`, jugador, `minecraft:item`, `xp_orb`, flecha no.
- [ ] Protección con `beforeEvents.playerBreakBlock`, `playerInteractWithBlock`, `itemUse` (cubos) y `explosion` (`setImpactedBlocks([])`); el Pico Ancestral no rompe nada dentro.
- [ ] Agua: `perderCorazonJugador` como mucho cada 40 ticks.
- [ ] Salida: sin daño de caída (efecto de caída lenta mientras está «cayendo»); destino = punto de aparición del jugador si tiene suelo y 2 de aire; si no, spawn del mundo buscando el bloque más alto, cargando el chunk antes. Mensaje «Has escapado del Limbo.».
- [ ] Cada segundo: sincronizar `en_limbo` con `enCaja`; `fog @s push ancestralcraft:limbo limbo` al entrar y `fog @s remove limbo` al salir (también tras morir o reconectar); limitar a la caja; limpiar mobs (Java descarta todos, incluidas mascotas: se avisa en README); rescate: 20 s sin alejarse 14 bloques y en una celda de `trampas` → a su `salida`, con «Las almas abren un camino para sacarte del pozo.».
- [ ] Niebla `#0c0b10`, de 12 a 96; agua `#e6e6ee`. Faro rosa cada 10 ticks en los cuatro puntos de `emitirFaroRosa`.
- [ ] Añadir a `PRUEBAS.md` un paso por regla.

### Task 8: La Parca destierra

**Files:** Create `bedrock/scripts/limbo/destierro.ts`, `bedrock/tests/destierro.test.ts`. Modify `mobs/parca.ts`.

**Interfaces — Consumes:** `alDesterrar(f)`, `limboListo()`, `progreso()`, `llegadas.json`.

- [ ] Prueba: `elegirLlegada(llegadas, aleatorio)` devuelve un elemento; lista vacía → LLEGADA.
- [ ] Sin terminar: mensaje «El Limbo aún se está formando: N %» y no se destierra (sustituye al mensaje actual). Terminado: guardar `punto_regreso`, «La Parca te ha desterrado al Limbo.», cargar la zona, teletransportar. Si el teletransporte falla, el jugador se queda donde estaba.
- [ ] Dentro del Limbo romper una cama no invoca (ya lo cubre `estaEnLimbo`).

### Task 9: Aparición de fantasmas

**Files:** Create `bedrock/scripts/limbo/{reglasAparicion,aparicion}.ts`, `bedrock/tests/aparicion.test.ts`.

**Interfaces — Produces:** `zonaSegura(x,z)`, `enCavernaFortaleza(x,z)`, `elegirTipo(r: 0..99, enFortaleza): string`, `tamanoGrupo(a, b, cercanos): number`.

- [ ] Pruebas: segura si `|x|<34 && -40<z<148`; fortaleza si distancia a (0,306) < 135; cortes de `elegirTipo` fuera 45/72/90 (negro/blanco/rojo/amarillo) y dentro 25/45/75; grupo 1 salvo 1 de 5 → 2 o 3, sin pasar de 8.
- [ ] Cada 30 ticks por jugador (no espectador): máximo 8 mobs del mod en ±48/24/48; probabilidad 1/4; a 14..36 en x y z, dy −6..6, suelo sólido y 3 de aire. Partículas de almas y humo y sonido de escape de alma.

### Task 10: Guardias de la atalaya

**Files:** Create `bedrock/scripts/limbo/{reglasGuardias,guardias}.ts`, `bedrock/tests/guardias.test.ts`.

**Interfaces — Consumes:** `ponerPosadero(g, pos)`. **Produces:** `posaderos(): Punto[]`, `puntoDescansillo(n, aleatorio)`, `puntoPlaza(aleatorio)`, `nivelDe(posJava): number | "plaza"` (fórmulas de `LimboAtalayaGenerator.posaderos/puntoEnDescansillo/puntoEnPlaza` y `LimboEvents.guardiasAtalaya`).

- [ ] Pruebas: 55 posaderos (5 pisos × 11); el primero de n=1 es (7,124,674); descansillo n a y = 101 + 22n; plaza en z 668..671.
- [ ] Cada segundo con un jugador a ±40 de la ISLA entre y 91 y 243: 2 caballeros en el descansillo cercano (máx. 10), un coloso por descansillo (máx. 4); cada 10 s, gárgolas dormidas en posaderos libres a más de 12 del jugador (máx. 14).
- [ ] Verificar que caballero, coloso y gárgola no desaparecen por distancia; si el generador no los marca persistentes, corregir `tools/generar_mobs.py` con su prueba.

### Task 11: Altares y pasadizo

**Files:** Create `bedrock/scripts/limbo/{reglasAltares,altares}.ts`, `bedrock/tests/altares.test.ts`.

**Interfaces — Consumes:** `alColocarPieza`. **Produces:** `indiceAltar(posJava): number`, `resolver(mascara, altar, item): {mascara, aviso, gasta, abre}`; máscara en la propiedad de mundo `ancestralcraft:altares`.

- [ ] Pruebas: columna del altar con |dy|≤2; sello correcto gasta y marca el bit; repetido → «Este altar ya tiene su sello.»; sello equivocado → «Este altar rechaza ese sello. Pide el Sello X.»; sin sello, la pista de las velas; el cuarto → `abre`.
- [ ] Efectos como `colocarSello` y `abrirPasadizo`: vitral y 4 velas encendidas del color sobre el altar, velitas del pedestal, vela sobre la puerta, mensajes a 96 bloques; abrir PUERTA.
- [ ] Al recolocar una pieza, reaplicar la máscara (Review Focus 2).

### Task 12: Botín de la fortaleza y armadura del Limbo

**Files:** Modify `bedrock/tools/generar_botin.py`, `bedrock/datos/botin_cofres.json`, `mobs/golpes.ts`, `mobs/reglasGolpe.ts` y sus pruebas.

**Interfaces — Produces:** `danoEnLimbo(dano, piezas: string[], atacanteEnLimbo: boolean): number`.

- [ ] Prueba del generador: `loot_tables/chests/ancestralcraft/limbo_fortaleza.json` con las 9 tiradas, probabilidades y cantidades del JSON de Java y las pociones sustituidas.
- [ ] Prueba: 4 piezas y atacante en el Limbo → ×0.7; 3 piezas, sin atacante o atacante fuera → igual. Aplicarlo también al daño mágico que ya maneja `golpes.ts`, una sola vez.

### Task 13: Versión 0.4.0

**Files:** Modify `main.ts` (`VERSION`), `package.json`, manifests, `README.md` (instalación, formación del Limbo, mascotas, luz del End), `PRUEBAS.md` (sección «Limbo»).

- [ ] `npm test` en verde; `npm run instalar`; `npm run empaquetar` y anotar el tamaño.
- [ ] Revisión final de todo el plan por un revisor nuevo; corregir lo importante.
- [ ] Pedir al usuario la sección «Limbo» de `PRUEBAS.md`, incluida una actualización con una pieza cambiada y, si puede, un segundo jugador.

## Fuera de este plan

Plan 5: Hidra, su arena (y la exclusión de apariciones durante la pelea), música y `cabeza_hidra`.
