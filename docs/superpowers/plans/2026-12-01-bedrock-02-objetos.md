# Port a Bedrock · Plan 2: objetos, bloque, recetas, textos, botín y tradeo

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que los 28 objetos del mod y el Bloque Ancestral existan en Bedrock con su textura, nombre, descripción, receta y comportamiento (corazones, tótem, pico 3×3, bolsa), y que aparezcan en los cofres vanilla y en el tradeo del granjero como en Java.

**Architecture:** Los JSON de objetos, textos y recetas **no se escriben a mano**: los generan scripts de Python (`bedrock/tools/`) a partir de una tabla de datos (`bedrock/datos/objetos.json`) y de los propios archivos del mod Java (recetas generadas, idiomas, texturas). Los comportamientos van en módulos TS de `bedrock/scripts/objetos/`, cada uno con su parte pura probada con vitest y una parte fina enganchada al juego con `registrar()`. Las pruebas en el juego se añaden a `PRUEBAS.md`.

**Tech Stack:** lo del plan 1 (TS + esbuild + vitest, `@minecraft/server` 2.11.0, Python 3 solo biblioteca estándar).

**Spec:** `docs/superpowers/specs/2026-12-01-port-bedrock-design.md` (sección "Objetos y bloques"). Base: plan 1 (`docs/superpowers/plans/2026-12-01-bedrock-01-base.md`).

## Global Constraints

- Todo lo del plan 1 sigue vigente: nada en `src/`, solo `bedrock/`; APIs estables; **sin commits salvo que el usuario lo pida**; descargas solo con permiso explícito; sin capturas del juego mientras el usuario usa el PC; textos en español.
- Identificadores = los de Java: `ancestralcraft:<id>` con los 28 ids de `ModItems.java` (`bolsa_ancestral`, no `bolsa`) y `ancestralcraft:bloque_ancestral`.
- Fuentes de datos (solo lectura): recetas `src/main/generated/data/ancestralcraft/recipe/*.json` (20), idiomas `src/main/resources/assets/ancestralcraft/lang/{es_es,en_us}.json`, texturas `src/main/resources/assets/ancestralcraft/textures/{item,block,entity/equipment}`, textos `item/Descripciones.java`, botín `loot/ModLoot.java`.
- **Armaduras** (valores efectivos/anunciados en Java): Ancestral defensa casco 4, pechera 10, pantalones 8, botas 4 (26 en total), durabilidad 3300/4800/4500/3900, encantabilidad 20, reparable con Lingote Ancestral; del Limbo defensa 6/12/10/6 (34), durabilidad 5500/8000/7500/6500, encantabilidad 25, reparable con Lingote Ancestral. Resistencia al empuje por pieza 0,25 (Ancestral) y 0,35 (Limbo), máximo 1.
- **Pico Ancestral:** durabilidad 3000, encantabilidad 20, daño de ataque 7, reparable con Lingote Ancestral; agacharse desactiva el 3×3.
- **Pilas:** 1 para `bolsa_ancestral`, `totem_alma`, `pico_ancestral`, armaduras y los 4 sellos; `corazon_rojo` 64 (Java no lo limita); el resto 64.
- **Rareza:** épica `lingote_ancestral`, `corazon_rojo`, `corazon_del_limbo`, `corazon_amarillo`, sellos; rara armaduras, `piedra_ancestral`, `bolsa_ancestral`, `escama_hidra`; poco común el resto (el pico no tiene rareza en Java: común).
- **Corazones:** rojo = usar (no comer), suma 1 corazón con `ganarCorazonJugador`, eructo con tono 1,2, se gasta solo si suma; amarillo = comida siempre comestible, Absorción V (amplificador 4) 2400 ticks; del Limbo = comida siempre comestible, `restaurarCorazonesJugador`.
- **Tradeo:** granjero nivel 5 (maestro): 18 esmeraldas → 3 Corazones del Limbo, 8 usos, 2 de experiencia del aldeano, multiplicador 0,2.
- **Botín de cofres** (lo que Java aplica de verdad; cada línea es una piscina aparte de 1 tirada con esa probabilidad y 1 objeto):
  - Ciudad antigua: corazón amarillo 0,10 · piedra 0,08 · ceniza del Limbo 0,10 · corazón del Limbo 0,10.
  - Cámaras de prueba, recompensa: corazón rojo 0,10 · piedra 0,08 · corazón del Limbo 0,10 · corazón amarillo 0,10.
  - Tesoro de bastión: corazón rojo 0,10 · piedra 0,08 · ceniza 0,10 · corazón del Limbo 0,10 · corazón amarillo 0,10.
  - Tesoro de ciudad del End: corazón rojo 0,15 · piedra 0,15 · corazón amarillo 0,15.
- `cabeza_hidra` (bloque trofeo) **no** está en este plan: va con la Hidra (plan 5), porque necesita su modelo.
- El bono de set del Limbo (−30 % de daño de criaturas del Limbo) **no** está en este plan: depende de saber si estás en el Limbo (plan 4).
- Versión del add-on al terminar: **0.2.0** (manifests, `VERSION` de `main.ts`).

## Review Focus

1. **Pico 3×3 junto a cofres, hornos o camas:** no se rompen ni se pierde su contenido → test `noRompeContenedores` (Task 6).
2. **Pico con Toque de seda / Fortuna sobre menas:** sueltan lo mismo que con un pico de netherita encantado igual → prueba manual P2 (Task 6).
3. **Tótem del Alma soltado al suelo o guardado en un cofre:** no se convierte en un tótem normal "gratis" que pierda el castigo → test `estadoTotem` (Task 5) y prueba T3.
4. **Bolsa con una caja de shulker llena dentro, o el jugador muere con la bolsa abierta:** no se pierde ni se duplica nada → pruebas manuales BO3 y BO4 (Task 8).
5. **Corazón Rojo con los corazones al máximo:** no se gasta → test `usarCorazonRojo` (Task 4) y prueba C1.

---

### Task 1: Tabla de objetos, generador, texturas, nombres y Bloque Ancestral

**Files:**
- Create: `bedrock/datos/objetos.json` (una entrada por objeto: `id`, `tipo` ∈ `simple|armadura|pico|comida|usable`, `pila`, `rareza`, y según tipo: `ranura` (`head|chest|legs|feet`), `set` (`ancestral|limbo`), `defensa`, `durabilidad`, `encantabilidad`)
- Create: `bedrock/tools/generar_objetos.py`, `bedrock/tools/test_generar_objetos.py`
- Generated (no editar a mano): `bedrock/behavior_pack/items/*.json`, `bedrock/behavior_pack/blocks/bloque_ancestral.json`, `bedrock/resource_pack/textures/item_texture.json`, `terrain_texture.json`, `blocks.json`, `bedrock/resource_pack/attachables/*.json` (8 armaduras), `bedrock/resource_pack/textures/items/*.png`, `textures/blocks/bloque_ancestral.png`, `textures/models/armor/{armadura_ancestral,armadura_limbo}_{1,2}.png`, líneas de objetos en `texts/{es_ES,en_US}.lang`
- Modify: `bedrock/package.json` (script `generar:objetos`; `build` lo ejecuta antes de compilar), `bedrock/tools/generar_salud.py` (grupos de empuje), `bedrock/scripts/salud/calculo.ts` (`empujeArmadura`)
- Test: `bedrock/tools/test_generar_objetos.py`, `bedrock/tests/calculo.test.ts`

**Interfaces:**
- Produces: `python tools/generar_objetos.py` (sin argumentos; rutas relativas a `bedrock/`), idempotente. Las claves de idioma son `item.ancestralcraft:<id>` (Bedrock) tomadas de `item.ancestralcraft.<id>` (Java) y `tile.ancestralcraft:bloque_ancestral.name`.
- Produces: grupo de menú creativo `ancestralcraft:objetos` (en `equipment` para armaduras y pico, en `items` para el resto) declarado como pide la versión 1.26 (comprobar el formato en la documentación oficial de Bedrock antes de escribirlo).
- Produces: `calculo.ts`: `export function empujeArmadura(piezas: string[]): number` → 0,25 por pieza Ancestral, 0,35 por pieza del Limbo, máximo 1, redondeado hacia abajo a múltiplos de 0,05. `player.json` gana grupos `ancestralcraft:empuje_0` … `ancestralcraft:empuje_100` (paso 5, `minecraft:knockback_resistance` con `value` = N/100) y sus eventos (cada uno quita solo los otros grupos de empuje). `salud.ts` aplica el de empuje igual que el de vida.

- [ ] **Step 1: Tests de Python que fallan** (`test_generar_objetos.py`, con la tabla real):
  - `generar()` crea 28 archivos de objeto y 1 de bloque.
  - `casco_limbo.json` tiene `minecraft:wearable` con `slot` `slot.armor.head` y `protection` 6, `minecraft:durability` `max_durability` 5500, `minecraft:enchantable` `slot` `armor_head` y `value` 25, `minecraft:repairable` con `ancestralcraft:lingote_ancestral`, `minecraft:max_stack_size` 1, `minecraft:rarity` `rare`, y los tags `minecraft:is_armor` y `minecraft:transformable_items`.
  - `pico_ancestral.json`: `minecraft:durability` 3000, `minecraft:damage` 7, `minecraft:digger` con `use_efficiency` y velocidad para `minecraft:is_pickaxe_item_destructible`, tag `minecraft:is_pickaxe`.
  - `corazon_amarillo.json` y `corazon_del_limbo.json`: `minecraft:food` con `can_always_eat: true` y `nutrition` 0, más `minecraft:use_modifiers` (`use_duration` 1.6) y `minecraft:use_animation` `eat`.
  - `plantilla_mejora_limbo.json` tiene el tag `minecraft:transform_templates`; `escama_hidra.json` y `lingote_ancestral.json`, `minecraft:transform_materials`.
  - En `es_ES.lang` está `item.ancestralcraft:corazon_rojo=` con el texto de `es_es.json` de Java.
  - Las 29 texturas se copian y `item_texture.json` las referencia por id.
- [ ] **Step 2:** `python -m unittest tools/test_generar_objetos.py` → FAIL.
- [ ] **Step 3:** Escribir `datos/objetos.json` con los valores de Global Constraints e implementar `generar_objetos.py` (`format_version` de objetos y bloques de la 1.26; comprobarlo en la documentación oficial). Texturas de armadura: `humanoid/*.png` → `_1.png` y `humanoid_leggings/*.png` → `_2.png`; adjuntables con `geometry.humanoid.armor.{helmet,chestplate,leggings,boots}`. Bloque: `minecraft:destructible_by_mining` y resistencia como el bloque de netherita, suelta su objeto.
- [ ] **Step 4:** Test → PASS. `npm run generar:objetos`.
- [ ] **Step 5: Tests TS que fallan** — `empujeArmadura`: 4 Ancestrales → 1; 2 del Limbo → 0,7; 1 Ancestral + 1 del Limbo → 0,6; nada → 0. Ampliar el test de `generar_salud` (hay 21 grupos de empuje y `empuje_35` tiene `value` 0.35). → FAIL; implementar; → PASS.
- [ ] **Step 6:** `npm test` y `npm run instalar` sin errores. `PRUEBAS.md`, sección **Objetos**:
  - **O1:** en creativo, buscar "ancestral" y "limbo": salen los 28 objetos y el bloque, cada uno con su textura y nombre en español; ninguno aparece como "item.ancestralcraft…" ni con textura de cuadros.
  - **O2:** ponerse las 4 piezas de cada armadura: se ven en el cuerpo (de frente y de espaldas) y la barra de armadura marca 26 y 34 (Bedrock la limita a 20 puntos visibles: anota lo que se ve).
  - **O3:** con las 4 Ancestrales, que te golpee un zombi: casi no te empuja. `/scriptevent ancestralcraft:vida ver` muestra 24 de vida máxima (20 + 4).
  - **O4:** el Bloque Ancestral se coloca, se pica con pico de hierro o mejor y se suelta.
- [ ] **Step 7:** Cambio listo; commit solo si el usuario lo pide.

### Task 2: Recetas

**Files:**
- Create: `bedrock/tools/convertir_recetas.py`, `bedrock/tools/test_convertir_recetas.py`
- Generated: `bedrock/behavior_pack/recipes/*.json` (20)
- Modify: `bedrock/package.json` (`generar:recetas`, lo ejecuta `build`)

**Interfaces:**
- Consumes: ids y tags de Task 1.
- Produces: `convertir(java: dict) -> dict` y `python tools/convertir_recetas.py` (lee la carpeta de recetas de Java, escribe en `behavior_pack/recipes/`).

- [ ] **Step 1: Tests que fallan:**
  - `bloque_ancestral` (con forma) → `minecraft:recipe_shaped` con `description.identifier` `ancestralcraft:bloque_ancestral`, `tags` `["crafting_table"]`, el mismo `pattern`, `key.L.item` `ancestralcraft:lingote_ancestral` y `result.item` `ancestralcraft:bloque_ancestral`.
  - `botas_limbo` (herrería) → `minecraft:recipe_smithing_transform` con `tags` `["smithing_table"]`, `template` `ancestralcraft:plantilla_mejora_limbo`, `base` `ancestralcraft:botas_ancestrales`, `addition` `ancestralcraft:escama_hidra`, `result` `ancestralcraft:botas_limbo`.
  - Un tipo desconocido lanza `ValueError` con el nombre del archivo.
  - Convertir la carpeta real produce 20 archivos.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar. **Step 4:** → PASS.
- [ ] **Step 5:** `npm run instalar`. Pruebas **R1** (fabricar en la mesa: Lingote Ancestral, Bloque Ancestral, Bolsa Ancestral, los 4 sellos, Tótem del Alma, Corazón Amarillo, Ceniza del Alma, Plantilla del Limbo) y **R2** (herrería: botas de netherita + plantilla de mejora de netherita + lingote → Botas Ancestrales, **conservando sus encantamientos**; Botas Ancestrales + Plantilla del Limbo + Escama de Hidra → Botas del Limbo; lo mismo con el pico).
- [ ] **Step 6:** Cambio listo.

### Task 3: Descripciones (lore)

**Files:**
- Create: `bedrock/scripts/objetos/lore.ts` (puro: textos), `bedrock/scripts/objetos/aplicarLore.ts` (juego)
- Test: `bedrock/tests/lore.test.ts`

**Interfaces:**
- Produces (`lore.ts`): `export const COLOR: Record<"GRIS"|"BLANCO"|"ORO"|"AQUA"|"MORADO"|"VERDE"|"ROJO"|"AMARILLO", string>` = `§7 §f §6 §b §d §a §c §e`; ayudantes `ambiente(s)` → `"§7§o"+s`, `texto(s,c)`, `titulo(s,c)` → `c+"§l"+s`, `stat(n,v,c)` → `"§7 • "+n+": "+c+v`, `punto(s,c)`, `vacio()` → `""`; `export function loreDe(id: string): string[] | undefined` con los textos transcritos de `Descripciones.java` para cada objeto (los sellos con el color de `sello(...)` → el código `§` más cercano: negro §8, blanco §f, rojo §c, amarillo §e; la durabilidad de las armaduras con los valores de Global Constraints).
- Produces (`aplicarLore.ts`): cada 20 ticks, para cada jugador, recorre su inventario y equipo; a todo objeto `ancestralcraft:*` sin lore le pone `loreDe(id)` con `ItemStack.setLore` y lo vuelve a dejar en su casilla.

- [ ] **Step 1: Tests que fallan:** `loreDe("ancestralcraft:piedra_ancestral")[0]` = `"§7§oFragmento de una civilización olvidada."`; `loreDe("ancestralcraft:casco_ancestral")` contiene `"§7 • Armadura: §f26"` y `"§7 • Durabilidad de esta pieza: §f3300"`; los 28 ids tienen lore; ninguna línea pasa de 50 caracteres visibles (límite de Bedrock) — si alguna pasa, partirla en dos al transcribir; `loreDe("minecraft:stone")` es `undefined`.
- [ ] **Step 2:** → FAIL. **Step 3:** transcribir e implementar. **Step 4:** → PASS.
- [ ] **Step 5:** Implementar `aplicarLore.ts` y registrarlo. Prueba **D1**: coger de creativo 5 objetos distintos y fabricar 1 → todos muestran su descripción con colores.
- [ ] **Step 6:** Cambio listo.

### Task 4: Corazones (rojo, amarillo, del Limbo)

**Files:**
- Create: `bedrock/scripts/objetos/corazones.ts` (juego), `bedrock/scripts/objetos/reglasCorazones.ts` (puro)
- Test: `bedrock/tests/corazones.test.ts`

**Interfaces:**
- Consumes: `ganarCorazonJugador`, `restaurarCorazonesJugador` (plan 1, `salud.ts`).
- Produces (`reglasCorazones.ts`): `export function usarCorazonRojo(sumado: boolean): { gastar: boolean; sonido?: { id: "random.burp"; tono: 1.2 } }`; `export const ABSORCION = { efecto: "absorption", amplificador: 4, ticks: 2400 }`.
- Produces (`corazones.ts`): `world.afterEvents.itemUse` → corazón rojo; `world.afterEvents.itemCompleteUse` → amarillo (efecto `ABSORCION`, sin partículas ocultas) y del Limbo (`restaurarCorazonesJugador`).

- [ ] **Step 1: Tests que fallan:** `usarCorazonRojo(true)` → `{gastar: true, sonido: {id: "random.burp", tono: 1.2}}`; `usarCorazonRojo(false)` → `{gastar: false}`; `ABSORCION` con los valores de arriba.
- [ ] **Step 2–4:** FAIL → implementar → PASS.
- [ ] **Step 5:** Implementar `corazones.ts` (gastar = restar 1 a la pila de la mano principal, o vaciarla si era la última). Pruebas en supervivencia:
  - **C1:** Corazón Rojo con 20 de vida máxima → 22 y se gasta uno; con 40 ganados (usa `… vida ganar` hasta que no suba) → no se gasta.
  - **C2:** comer Corazón Amarillo → Absorción V (10 corazones amarillos) durante 2 min.
  - **C3:** con corazones perdidos (`… vida perder` ×3), comer Corazón del Limbo → vida máxima 20 y vida 20.
- [ ] **Step 6:** Cambio listo.

### Task 5: Tótem del Alma

**Files:**
- Create: `bedrock/scripts/objetos/estadoTotem.ts` (puro), `bedrock/scripts/objetos/totemAlma.ts` (juego)
- Test: `bedrock/tests/estadoTotem.test.ts`

**Interfaces:**
- Consumes: `perderCorazonJugador` (plan 1).
- Produces: marca del tótem vanilla: `ItemStack` `minecraft:totem_of_undying` con `nameTag` "Tótem del Alma", el lore de `totem_alma` y la dynamic property de objeto `ancestralcraft:alma = true`.
- Produces (`estadoTotem.ts`): `export type Accion = "convertir_a_vanilla" | "devolver_a_alma" | "salto" | "nada";` y `export function decidir(antes: { manoSecundariaMarcada: boolean }, ahora: { manoSecundaria: "alma" | "marcado" | "otro" | "vacia"; marcadosEnInventario: number; marcadosAntes: number; soltadoMarcado: boolean }): Accion[]`:
  - mano secundaria con `totem_alma` → `convertir_a_vanilla`;
  - marcados en el inventario (fuera de la mano secundaria) → `devolver_a_alma`;
  - antes había marcado en la mano secundaria y ahora no, sin que haya aparecido en el inventario ni soltado al suelo → `salto`.
- Produces (`totemAlma.ts`): cada 2 ticks aplica `decidir` por jugador; en `salto`: `perderCorazonJugador` y da 2 `ancestralcraft:esencia_alma` (al suelo si no caben). `world.afterEvents.entitySpawn` de objetos sueltos: si es un tótem marcado, se cambia por `totem_alma`.

- [ ] **Step 1: Tests que fallan** (`estadoTotem`): los tres casos de arriba; tótem marcado movido a la mochila → `devolver_a_alma` y **no** `salto`; tótem marcado soltado al suelo → **no** `salto`; nada que hacer → `["nada"]`.
- [ ] **Step 2–4:** FAIL → implementar → PASS.
- [ ] **Step 5:** Implementar `totemAlma.ts`. Pruebas en supervivencia:
  - **T1:** poner el Tótem del Alma en la mano secundaria → se ve como un tótem normal con el nombre "Tótem del Alma".
  - **T2:** con él puesto, `/damage @s 100` → no mueres, efectos del tótem, −1 corazón de vida máxima y 2 Esencias del Alma.
  - **T3:** ponerlo en la mano secundaria y pasarlo a la mochila → vuelve a ser Tótem del Alma; soltarlo al suelo con Q → en el suelo es Tótem del Alma.
  - **T4:** un tótem normal (sin marcar) en la mano secundaria funciona como siempre, sin castigo.
- [ ] **Step 6:** Cambio listo.

### Task 6: Pico Ancestral 3×3

**Files:**
- Create: `bedrock/scripts/objetos/area3x3.ts` (puro), `bedrock/scripts/objetos/picoAncestral.ts` (juego)
- Test: `bedrock/tests/area3x3.test.ts`

**Interfaces:**
- Produces (`area3x3.ts`):
  - `export function ejeDeMirada(dir: Punto): "x" | "y" | "z"` (el de mayor valor absoluto; empate → x, luego y, como `obtenerEjeDeMirada`).
  - `export function vecinos3x3(centro: Punto, eje: "x"|"y"|"z"): Punto[]` → los 8 del plano perpendicular al eje, sin el centro.
  - `export const DUROS: Record<string, number>` (dureza de los bloques muy duros: obsidiana 50, obsidiana llorosa 50, escombros ancestrales 30, bloque de netherita 50, ancla de reaparición 50, cofre del End 22,5, y los irrompibles −1: lecho de roca, marco de portal del End, pizarra profunda reforzada, barrera, bloque de comandos…); el resto vale 1,5.
  - `export function debeRomper(idCentro: string, id: string, conTags: { pico: boolean; contenedor: boolean }): boolean` → falso si es aire, si no es picable (`minecraft:is_pickaxe_item_destructible`), si es contenedor o tiene datos de bloque (cofres, barriles, hornos, tolvas, camas, carteles, generadores, cajas de shulker), o si su dureza es < 0 o > dureza del centro × 2 + 1 (como `PicoAncestralItem`).
- Produces (`picoAncestral.ts`): `world.afterEvents.playerBreakBlock` con `pico_ancestral` en la mano y sin agacharse: por cada vecino que `debeRomper`, `player.runCommand("loot spawn <pos> mine <pos> mainhand")` y luego el bloque a aire; gasta 1 de durabilidad por bloque respetando Irrompibilidad (`ItemDurabilityComponent.getDamageChance`); si el pico se rompe, para.

- [ ] **Step 1: Tests que fallan:** `ejeDeMirada({x:0.1,y:-0.9,z:0.2})` = `"y"`; `vecinos3x3({x:0,y:64,z:0},"y")` son los 8 de `y=64` con x,z ∈ {−1,0,1} salvo (0,0); con eje `"z"` todos tienen `z=0`; **`noRompeContenedores`**: `debeRomper("minecraft:stone","minecraft:chest",{pico:true,contenedor:true})` = false; obsidiana junto a piedra = false; piedra junto a obsidiana = true; lecho de roca = false; tierra (no picable) = false.
- [ ] **Step 2–4:** FAIL → implementar → PASS.
- [ ] **Step 5:** Implementar `picoAncestral.ts` (los tags de bloque con `block.hasTag`, contenedor con `block.getComponent("inventory")`). Pruebas en supervivencia:
  - **P1:** picar piedra de frente, en el suelo y en el techo → hueco 3×3 en el plano correcto; agachado → solo 1 bloque.
  - **P2:** con Fortuna III sobre una pared de mena de diamante → suelta varios diamantes por mena; con Toque de seda → suelta las menas.
  - **P3:** un cofre lleno al lado del bloque picado → el cofre sigue con todo.
  - **P4:** la durabilidad baja 9 por golpe (menos con Irrompibilidad III).
- [ ] **Step 6:** Cambio listo.

### Task 7: Botín de cofres vanilla y tradeo del granjero

**Files:**
- Create: `bedrock/tools/vanilla/` (copias oficiales, ver Step 1), `bedrock/datos/botin_cofres.json`, `bedrock/tools/generar_botin.py`, `bedrock/tools/test_generar_botin.py`
- Generated: `bedrock/behavior_pack/loot_tables/chests/...` (las 4 tablas, con la misma ruta que la vanilla), `bedrock/behavior_pack/trading/economy_trades/farmer_trades.json`

**Interfaces:**
- Produces: `botin_cofres.json` = `{ "<ruta vanilla Bedrock>": [ { "item": "ancestralcraft:…", "probabilidad": 0.1 } ] }` con las cuatro tablas de Global Constraints. `generar_botin.py` copia cada tabla vanilla y **añade** una piscina por entrada (`rolls` 1, `conditions: [{condition: random_chance, chance: p}]`, una entrada de ese objeto); y copia la del granjero añadiendo el tradeo al nivel 5.

- [ ] **Step 1:** **Pedir permiso al usuario** para descargar de `Mojang/bedrock-samples` (rama `main`): las tablas de botín de ciudad antigua, recompensa de cámaras de prueba, tesoro de bastión y tesoro de ciudad del End, y `trading/economy_trades/farmer_trades.json` (unos 5 archivos, < 50 KB en total). Buscar las rutas exactas en el repositorio antes de pedirlo y nombrarlas en la petición. Guardar en `tools/vanilla/` con su ruta original y anotar la versión en el README.
- [ ] **Step 2: Tests que fallan:** la tabla generada de ciudad del End tiene las piscinas vanilla intactas más 3 nuevas, la de `corazon_rojo` con `chance` 0.15; la de ciudad antigua no tiene `corazon_rojo` (como en Java); en `farmer_trades.json` el último nivel tiene un tradeo con `wants` 18 `minecraft:emerald` y `gives` 3 `ancestralcraft:corazon_del_limbo`, `max_uses` 8, `trader_exp` 2.
- [ ] **Step 3–4:** implementar → PASS.
- [ ] **Step 5:** Pruebas: **L1** `/loot spawn ~ ~ ~ loot "chests/end_city_treasure"` repetido unas 20 veces → aparecen corazones y piedras de vez en cuando junto al botín normal. **L2** un granjero maestro (sube uno de nivel o invócalo en una aldea y comercia hasta maestro) ofrece 18 esmeraldas → 3 Corazones del Limbo.
- [ ] **Step 6:** Cambio listo.

### Task 8: Bolsa Ancestral

**Files:**
- Create: `bedrock/behavior_pack/entities/bolsa_inventario.json` (entidad `ancestralcraft:bolsa_inventario`: invisible, sin colisión con el mundo, inmune, no se guarda sola fuera de su uso, `minecraft:inventory` 27 casillas tipo `container`, `minecraft:interact` vacío para que se pueda abrir), `bedrock/resource_pack/entity/bolsa_inventario.entity.json` (sin modelo visible)
- Create: `bedrock/scripts/objetos/bolsaIds.ts` (puro), `bedrock/scripts/objetos/bolsa.ts` (juego)
- Test: `bedrock/tests/bolsaIds.test.ts`

**Interfaces:**
- Produces (`bolsaIds.ts`): `export function nombreEstructura(idBolsa: string): string` → `"ancestralcraft:bolsa_" + idBolsa` (sin guiones; solo `[a-z0-9_]`); `export function nuevoIdBolsa(aleatorio: () => number): string` (16 caracteres hexadecimales).
- Produces (`bolsa.ts`): al usar la bolsa (`itemUse`): si no tiene `ancestralcraft:id_bolsa`, se le asigna uno; se coloca la entidad 1,5 bloques delante de los ojos del jugador (cargando su estructura `nombreEstructura(id)` si existe, con `world.structureManager.place`, o creándola nueva) y se le dice al jugador "Toca la bolsa para abrirla" (sonido de bolsa). Al cerrar (el jugador se aleja más de 4 bloques, cambia de dimensión, muere, sale del mundo o pasan 2 min sin interactuar): `structureManager.createFromWorld` guarda la entidad con su inventario en `nombreEstructura(id)` (guardado en el mundo, no en memoria) y la entidad se elimina. Una misma bolsa solo puede estar abierta una vez.

- [ ] **Step 1: Tests que fallan:** `nombreEstructura("a1b2")` = `"ancestralcraft:bolsa_a1b2"`; `nuevoIdBolsa` con un aleatorio fijo da siempre el mismo id de 16 caracteres `[0-9a-f]`.
- [ ] **Step 2–4:** FAIL → implementar → PASS.
- [ ] **Step 5:** Implementar `bolsa.ts`. **Antes de seguir**, prueba **BO1** (abrir, meter cosas, alejarse, volver a abrir → siguen ahí). Si abrir la entidad desde delante de los ojos no funciona bien en Bedrock (no se puede tocar, se ve, molesta), parar y proponer al usuario una alternativa (por ejemplo, que la bolsa se abra agachándose y tocando el suelo) antes de continuar.
- [ ] **Step 6:** Resto de pruebas: **BO2** salir del mundo con la bolsa abierta y volver → nada perdido; **BO3** guardar una caja de shulker llena y un libro escrito → salen igual; **BO4** morir con la bolsa abierta → la bolsa cae al suelo con su contenido intacto dentro (la entidad no suelta nada al suelo); **BO5** dos bolsas distintas tienen contenidos distintos.
- [ ] **Step 7:** Cambio listo.

### Task 9: Versión 0.2.0 y repaso

**Files:**
- Modify: `bedrock/behavior_pack/manifest.json`, `bedrock/resource_pack/manifest.json` (versión `[0,2,0]` en cabecera, módulos y dependencias), `bedrock/scripts/main.ts` (`VERSION = "0.2.0"`), `bedrock/README.md`, `bedrock/PRUEBAS.md`

- [ ] **Step 1:** Subir versiones. `npm test`, `npm run empaquetar` → `dist/AncestralCraft.mcaddon` sin errores; anotar su tamaño en el README.
- [ ] **Step 2:** Prueba **B2**: en el mundo de prueba del plan 1, con la versión nueva: los corazones ganados/perdidos de antes siguen igual (no se pierde progreso al actualizar).
- [ ] **Step 3:** Cambio listo; commit solo si el usuario lo pide.
