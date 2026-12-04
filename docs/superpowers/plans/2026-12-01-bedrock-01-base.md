# Port a Bedrock · Plan 1: base del add-on, prueba del End y sistema de vida

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Crear el proyecto `bedrock/` (behavior pack + resource pack + scripts TS) que se compila, se instala en el Bedrock del PC y se empaqueta en `.mcaddon`. Comprobar si el End lejano sirve para el Limbo y dejar listos el estado guardado y el sistema de vida máxima del que dependen los demás planes.

**Architecture:** El código TypeScript en `bedrock/scripts/` se compila con esbuild a un solo `main.js` dentro del behavior pack. La lógica pura (cálculo de vida, migraciones) va en módulos sin `@minecraft/server`, probados con vitest. Los módulos que tocan el juego son finos y se prueban a mano en un mundo de prueba (`bedrock/PRUEBAS.md`). La vida máxima se cambia con grupos de componentes de `player.json`, generados por un script de Python.

**Tech Stack:** Node 24, TypeScript, esbuild, vitest, `@minecraft/server` y `@minecraft/server-ui` (última versión estable, sin `-beta`), Python 3 (solo biblioteca estándar).

**Spec:** `docs/superpowers/specs/2026-12-01-port-bedrock-design.md`

**Serie de planes** (cada uno se escribe cuando termina el anterior):
1. Base, prueba del End y vida (este plan).
2. Objetos, bloques, recetas, botín de cofres y tradeo.
3. Mobs normales (fantasmas, caballero, coloso, gárgola, Parca sin destierro).
4. Limbo: conversión con Amulet, colocación por piezas, reglas, Parca con destierro.
5. Hidra y arena del jefe.

## Global Constraints

- No se modifica nada en `src/`, `build.gradle` ni en los recursos del mod Java.
- Todo el add-on vive en `bedrock/`. Espacio de nombres `ancestralcraft:`. Los identificadores no cambian nunca entre versiones.
- Solo APIs estables de `@minecraft/server` / `@minecraft/server-ui` (debe funcionar en un Realm sin experimentos).
- Estado en dynamic properties con número de versión de esquema; al cargar se migra.
- Vida: base 20, mínimo 2, máximo 100 (sin armadura), ±2 por corazón; armadura ancestral +1 por pieza, del Limbo +2 por pieza. Valores posibles de vida máxima: 1–110.
- Origen previsto del Limbo: End, x = 150 000, z = 150 000.
- **No hacer commits salvo que el usuario lo pida.** Los pasos "Commit" de este plan se sustituyen por "dejar el cambio listo y avisar"; se hacen solo con permiso.
- Descargar archivos de Internet (p. ej. `player.json` de Mojang) requiere el permiso explícito del usuario antes de hacerlo.
- Mientras el usuario usa el PC, no tomar capturas de pantalla del juego: las pruebas en el juego las hace el usuario siguiendo `PRUEBAS.md`, o se hacen cuando él lo indique.
- Carpeta de desarrollo de Bedrock en este PC: `%APPDATA%\Minecraft Bedrock\Users\Shared\games\com.mojang\development_behavior_packs` y `…\development_resource_packs`.
- Respuestas y textos para el usuario en español.

## Review Focus

1. **El jugador muere y reaparece:** su vida máxima debe seguir siendo la calculada (los grupos de `player.json` podrían reiniciarse al reaparecer) → se reaplica en `playerSpawn` (Task 4, prueba manual V3).
2. **Al cambiar la vida máxima no debe curarse ni matar al jugador:** la vida actual queda en `min(vida_anterior, nueva_máxima)` (Task 4, test `vidaTrasCambio` + prueba V2).
3. **Jugador nuevo o mundo antiguo sin propiedades:** los valores ausentes cuentan como 0 y el esquema viejo se migra sin errores (Task 3, tests de migración).
4. **Ya en el mínimo y pierde otro corazón:** no cambia nada y no se acumulan corazones perdidos "fantasma" (Task 4, test `perderCorazon en el mínimo`).
5. **El servidor se cierra durante la prueba del End:** no debe quedar ninguna ticking area olvidada → limpieza al arrancar (Task 2, prueba E3).

---

### Task 1: Proyecto `bedrock/`, compilación, instalación y empaquetado

**Files:**
- Create: `bedrock/package.json`, `bedrock/tsconfig.json`, `bedrock/.gitignore` (`node_modules/`, `dist/`)
- Create: `bedrock/behavior_pack/manifest.json`, `bedrock/behavior_pack/pack_icon.png`
- Create: `bedrock/resource_pack/manifest.json`, `bedrock/resource_pack/pack_icon.png`, `bedrock/resource_pack/texts/es_ES.lang`, `en_US.lang`, `languages.json`
- Create: `bedrock/scripts/main.ts`, `bedrock/scripts/registro.ts`
- Create: `bedrock/tools/construir.mjs`, `bedrock/tools/instalar.mjs`, `bedrock/tools/empaquetar.mjs`
- Create: `bedrock/README.md`, `bedrock/PRUEBAS.md`
- Test: `bedrock/tests/registro.test.ts`

**Interfaces:**
- Produces: `npm run build` → `bedrock/dist/AncestralCraft_BP/` y `bedrock/dist/AncestralCraft_RP/` (packs completos, con `scripts/main.js`); `npm run instalar` → copia ambos a las carpetas de desarrollo; `npm run empaquetar` → `bedrock/dist/AncestralCraft.mcaddon`; `npm test` → vitest.
- Produces: `registro.ts`: `export function registrar(nombre: string, iniciar: () => void): void` y `export function iniciarTodo(): string[]` (llama a cada `iniciar` en orden de registro, captura y anota en consola los errores de cada módulo sin parar los demás, devuelve los nombres que arrancaron bien). Los módulos de planes posteriores se enganchan así.

- [ ] **Step 1:** Ver la última versión estable con `npm view @minecraft/server versions --json` y `npm view @minecraft/server-ui versions --json`; elegir la mayor sin `-beta`/`-rc`/`-preview`. Anotar en `README.md` las versiones elegidas y la `min_engine_version` que les corresponde.
- [ ] **Step 2: Test que falla** — `tests/registro.test.ts`:
  - `iniciarTodo` llama a los módulos en orden de registro (`["a","b"]`).
  - si `b` lanza un error, `a` y `c` arrancan igual y el resultado es `["a","c"]`.
- [ ] **Step 3:** `npm install` (dev: `typescript`, `esbuild`, `vitest`; deps: las dos de `@minecraft/*` con versión exacta). Ejecutar `npm test` → FAIL (`registrar` no existe).
- [ ] **Step 4:** Implementar `registro.ts`. `npm test` → PASS.
- [ ] **Step 5:** Manifests. BP: `format_version` 2, uuid de cabecera y de módulos nuevos (generarlos con `crypto.randomUUID()` una vez y fijarlos), módulo `data` y módulo `script` (`language: javascript`, `entry: scripts/main.js`), dependencias por `module_name` a las dos APIs y por uuid al RP. RP: módulo `resources`, dependencia al BP. Nombre "AncestralCraft", versión `[0,1,0]`.
- [ ] **Step 6:** `main.ts`: llama a `iniciarTodo()` en `system.run` y, cuando un jugador entra (`world.afterEvents.playerSpawn` con `initialSpawn`), le envía `§5AncestralCraft§r cargado (v0.1.0)`.
- [ ] **Step 7:** `tools/construir.mjs`: esbuild de `scripts/main.ts` (bundle, formato esm, `external: ["@minecraft/*"]`, target es2023) a `dist/AncestralCraft_BP/scripts/main.js`, y copia de `behavior_pack/` y `resource_pack/`. `instalar.mjs` borra y copia a las carpetas de desarrollo (ruta de Global Constraints). `empaquetar.mjs`: zip de ambos packs en `.mcaddon` (usar `Compress-Archive` de PowerShell por `child_process`, sin dependencias nuevas). Scripts npm: `build`, `instalar` (build + instalar), `empaquetar` (build + empaquetar), `test`.
- [ ] **Step 8:** `npm run instalar` sin errores; aparecen las dos carpetas en `development_*_packs`.
- [ ] **Step 9:** `PRUEBAS.md` con la prueba **B1**: crear un mundo de prueba "AncestralCraft pruebas" (creativo, trucos activados), activar ambos packs y entrar → sale el mensaje del Step 6 y el registro de contenido no muestra errores de script. `README.md`: instalación con `.mcaddon`, desarrollo con `npm run instalar`, versiones elegidas.
- [ ] **Step 10:** El usuario hace B1 (o lo hacemos cuando él lo indique). Esperado: mensaje en el chat.
- [ ] **Step 11:** Cambio listo; commit solo si el usuario lo pide.

### Task 2: Prueba del End lejano (decide End o Overworld)

**Files:**
- Create: `bedrock/scripts/zonas/cargaChunks.ts`, `bedrock/scripts/pruebas/pruebaEnd.ts`
- Modify: `bedrock/scripts/main.ts` (registrar el módulo), `bedrock/PRUEBAS.md`
- Test: `bedrock/tests/cargaChunks.test.ts`

**Interfaces:**
- Produces: `cargaChunks.ts` (lo reutiliza el plan 4):
  - `export function nombreArea(id: string): string` → `"ac_" + id` (prefijo para reconocer las áreas propias).
  - `export function comandoAñadir(id: string, desde: Vector3, hasta: Vector3): string` → `tickingarea add x1 y1 z1 x2 y2 z2 ac_<id>` con coordenadas enteras.
  - `export function comandoQuitar(id: string): string` → `tickingarea remove ac_<id>`.
  - `export async function conChunksCargados<T>(dim: Dimension, id: string, desde: Vector3, hasta: Vector3, accion: () => T | Promise<T>, maxTicks = 600): Promise<T>`: añade el área, espera (con `system.waitTicks(20)`) hasta que `dim.getBlock` en las cuatro esquinas devuelva un bloque, ejecuta `accion`, y quita el área siempre (también si falla). Si pasan `maxTicks`, quita el área y lanza `Error("chunks sin cargar: " + id)`.
  - `export function limpiarAreasHuerfanas(dim: Dimension): void`: lista `tickingarea list` y quita todas las que empiecen por `ac_`. Se llama al arrancar el script en las tres dimensiones.
- Produces: `scriptevent ancestralcraft:prueba_end` (solo operadores) que lleva al jugador al End a (150 000, 100, 150 000).

- [ ] **Step 1: Test que falla** — `comandoAñadir("t", {x:1.7,y:2,z:-3.2}, {x:20,y:5,z:9})` → `"tickingarea add 1 2 -4 20 5 9 ac_t"` (suelo de cada coordenada); `comandoQuitar("t")` → `"tickingarea remove ac_t"`. Run `npm test` → FAIL.
- [ ] **Step 2:** Implementar las funciones puras. `npm test` → PASS.
- [ ] **Step 3:** Implementar `conChunksCargados` y `limpiarAreasHuerfanas` con `dimension.runCommand`.
- [ ] **Step 4:** `pruebaEnd.ts`: con `system.afterEvents.scriptEventReceive` id `ancestralcraft:prueba_end` y `sourceEntity` jugador operador (`player.commandPermissionLevel >= CommandPermissionLevel.GameDirectors`): con `conChunksCargados` en el End (área 3×3 chunks alrededor del destino) pone una plataforma 5×5 de obsidiana en Y 99 y teletransporta al jugador a Y 100. Al enviar `ancestralcraft:prueba_end volver` lo lleva al spawn del Overworld.
- [ ] **Step 5:** `npm run instalar`. Añadir a `PRUEBAS.md`:
  - **E1** (mundo nuevo, sin haber entrado nunca al End): `/scriptevent ancestralcraft:prueba_end` → apareces en la plataforma, sin caer. Anotar: ¿aparece la barra del dragón? ¿algún mensaje o sonido? ¿se ven islas exteriores? ¿el movimiento tiembla?
  - **E2**: volver con `… volver` y repetir: debe funcionar igual.
  - **E3**: cerrar el mundo justo después de lanzar la prueba, volver a entrar y ejecutar `/tickingarea list` → no queda ninguna `ac_*`.
- [ ] **Step 6:** El usuario hace E1–E3. **Decisión:** si E1 arranca la pelea del dragón o hay temblores, anotar en el spec "Limbo en Overworld lejano (plan B)" y avisar al usuario; si no, queda el End. El resultado se apunta en `PRUEBAS.md` y en la sección Riesgos del spec.
- [ ] **Step 7:** Cambio listo; commit solo si el usuario lo pide.

### Task 3: Estado guardado con versión de esquema

**Files:**
- Create: `bedrock/scripts/estado/esquema.ts` (puro), `bedrock/scripts/estado/estado.ts` (enlace con el juego)
- Test: `bedrock/tests/esquema.test.ts`

**Interfaces:**
- Produces (`esquema.ts`, puro):
  - `export interface Almacen { get(clave: string): string | number | boolean | undefined; set(clave: string, valor: string | number | boolean | undefined): void; }`
  - `export const VERSION_ESQUEMA = 1;`
  - `export type Migracion = (a: Almacen) => void;` y `export const MIGRACIONES: Record<number, Migracion>` (la clave es la versión de destino; vacía en este plan).
  - `export function migrar(a: Almacen): number` → lee `ancestralcraft:esquema` (ausente = 0), aplica en orden las migraciones de `versión+1 … VERSION_ESQUEMA`, guarda la nueva versión y la devuelve.
  - `export function leerEntero(a: Almacen, clave: string, porDefecto = 0): number` (ausente o no numérico → `porDefecto`; decimales → `Math.trunc`).
- Produces (`estado.ts`): `export function almacenMundo(): Almacen` (sobre `world.getDynamicProperty/setDynamicProperty`), `export function almacenJugador(p: Player): Almacen`. Al iniciar: `migrar(almacenMundo())`; en `playerSpawn` con `initialSpawn`: `migrar(almacenJugador(p))`.
- Claves de jugador fijadas por el spec: `ancestralcraft:corazones_perdidos`, `ancestralcraft:corazones_ganados`, `ancestralcraft:espera_agua`, `ancestralcraft:en_limbo`, `ancestralcraft:punto_regreso`.

- [ ] **Step 1: Tests que fallan** (con un `Almacen` en memoria sobre un `Map`):
  - almacén vacío → `migrar` devuelve `1` y guarda `ancestralcraft:esquema = 1`.
  - con `MIGRACIONES[2]` de prueba que pone `x = "ok"` y `VERSION_ESQUEMA` simulado a 2 (inyectar versión por parámetro opcional `hasta = VERSION_ESQUEMA`): desde 1 se aplica solo la 2; desde 2 no se aplica nada.
  - `leerEntero` con `undefined` → 0, con `"abc"` → 0, con `3.9` → 3.
- [ ] **Step 2:** `npm test` → FAIL.
- [ ] **Step 3:** Implementar `esquema.ts` (firma final `migrar(a: Almacen, hasta = VERSION_ESQUEMA): number`). `npm test` → PASS.
- [ ] **Step 4:** Implementar `estado.ts` y registrarlo con `registrar("estado", …)`.
- [ ] **Step 5:** `npm run instalar`; prueba **S1** en `PRUEBAS.md`: entrar al mundo y ejecutar `/scriptevent ancestralcraft:estado` → el chat muestra `esquema mundo 1, jugador 1` (añadir ese manejador en `estado.ts`, solo operadores).
- [ ] **Step 6:** Cambio listo; commit solo si el usuario lo pide.

### Task 4: Vida máxima (corazones del Limbo y armaduras) con `player.json`

**Files:**
- Create: `bedrock/tools/generar_salud.py`, `bedrock/tools/player_vanilla.json` (copia de la vanilla, ver Step 1)
- Create: `bedrock/behavior_pack/entities/player.json` (generado; el script de construcción no lo edita a mano)
- Create: `bedrock/scripts/salud/calculo.ts` (puro), `bedrock/scripts/salud/salud.ts` (enlace con el juego)
- Modify: `bedrock/package.json` (script `generar:salud`), `bedrock/README.md` (aviso de conflicto con otros add-ons que cambien `player.json`)
- Test: `bedrock/tests/calculo.test.ts`, `bedrock/tools/test_generar_salud.py`

**Interfaces:**
- Consumes: `Almacen`, `leerEntero`, `almacenJugador` (Task 3); `registrar` (Task 1).
- Produces (`calculo.ts`, puro; port de `LimboHealthData`):
  - constantes `SALUD_BASE = 20`, `SALUD_MINIMA = 2`, `SALUD_POR_CORAZON = 2`, `SALUD_MAXIMA = 100`, `MAX_CORAZONES_GANADOS = (SALUD_MAXIMA - SALUD_BASE) / SALUD_POR_CORAZON` (= 40; comprobar contra `LimboHealthData.java:18` y usar el valor de allí si difiere).
  - `export function saludObjetivo(ganados: number, perdidos: number): number` → `clamp(20 + 2·ganados − 2·perdidos, 2, 100)`.
  - `export function bonusArmadura(piezas: string[]): number` → +1 por cada id de armadura ancestral, +2 por cada id de armadura del Limbo (ids: `ancestralcraft:casco_ancestral`, `pechera_ancestral`, `pantalones_ancestrales`, `botas_ancestrales`, `casco_limbo`, `pechera_limbo`, `pantalones_limbo`, `botas_limbo`).
  - `export function saludMaximaTotal(ganados: number, perdidos: number, piezas: string[]): number` → `clamp(saludObjetivo + bonus, 1, 110)`.
  - `export function vidaTrasCambio(vidaActual: number, nuevaMaxima: number): number` → `min(vidaActual, nuevaMaxima)`.
  - `export function ganarCorazon(ganados: number, perdidos: number): { ganados: number; cambiado: boolean }` → no pasa de `MAX_CORAZONES_GANADOS`.
  - `export function perderCorazon(ganados: number, perdidos: number): { perdidos: number; cambiado: boolean }` → si `saludObjetivo` ya es 2, no cambia.
  - `export function restaurarCorazones(): { perdidos: 0 }`.
- Produces (`salud.ts`), usado por los planes 2 y 4:
  - `export function aplicarSalud(p: Player): void` (calcula `saludMaximaTotal` con la armadura puesta y, si difiere de la última aplicada, dispara `ancestralcraft:salud_<N>` con `p.triggerEvent` y deja la vida actual en `vidaTrasCambio`).
  - `export function ganarCorazonJugador(p: Player): boolean`, `perderCorazonJugador(p: Player): boolean`, `restaurarCorazonesJugador(p: Player): void` (guardan en `almacenJugador` y llaman a `aplicarSalud`).
  - Reaplicación: en `playerSpawn` (inicial y reaparición) y cada 20 ticks para cada jugador (cambios de armadura).
- Produces (`player.json`): grupos `ancestralcraft:salud_1` … `ancestralcraft:salud_110`, cada uno con `minecraft:health {"value": N, "max": N}`; eventos `ancestralcraft:salud_N` que añaden su grupo y quitan los otros 109. El resto del archivo es la vanilla sin tocar; su `minecraft:health` base se deja como está (el grupo añadido lo sustituye).

- [ ] **Step 1:** **Pedir permiso al usuario** para descargar `player.json` de la versión actual desde el repositorio oficial de Mojang `bedrock-samples` (rama `main`, `behavior_pack/entities/player.json`), indicando nombre, origen y tamaño aproximado. Con el permiso, guardarlo en `tools/player_vanilla.json` y anotar en README la versión de la que viene.
- [ ] **Step 2: Test de Python que falla** — `tools/test_generar_salud.py` (unittest): al generar desde un `player.json` mínimo de prueba: hay 110 grupos; `salud_37` tiene `value` y `max` 37; el evento `salud_37` añade `salud_37` y su lista de quitar tiene 109 elementos sin `salud_37`; el resto de claves del archivo de entrada sigue igual. Run `python -m unittest tools/test_generar_salud.py` → FAIL.
- [ ] **Step 3:** Implementar `generar_salud.py` (`python tools/generar_salud.py tools/player_vanilla.json behavior_pack/entities/player.json`). Test → PASS. Generar el archivo real.
- [ ] **Step 4: Tests de TS que fallan** — `calculo.test.ts`:
  - `saludObjetivo(0,0)=20`, `(40,0)=100`, `(41,0)=100`, `(0,9)=2`, `(0,50)=2`.
  - `bonusArmadura` con las 4 ancestrales = 4, con las 4 del Limbo = 8, mezcla de 2+2 = 6, con ids ajenos = 0.
  - `saludMaximaTotal(40,0, 4 del Limbo) = 108`; `(0,9, [])= 2`.
  - `vidaTrasCambio(15, 10)=10`, `(8, 20)=8`.
  - `perderCorazon en el mínimo`: `perderCorazon(0, 9)` → `{perdidos: 9, cambiado: false}`.
  - `ganarCorazon(40, 0)` → `{ganados: 40, cambiado: false}`; `ganarCorazon(3,1)` → `{ganados: 4, cambiado: true}`.
- [ ] **Step 5:** `npm test` → FAIL. Implementar `calculo.ts`. `npm test` → PASS.
- [ ] **Step 6:** Implementar `salud.ts` (leer armadura con `p.getComponent("equippable").getEquipment(EquipmentSlot.Head|Chest|Legs|Feet)`; vida con `p.getComponent("health")`). Comando de prueba para operadores: `/scriptevent ancestralcraft:vida ganar|perder|restaurar|ver` (muestra ganados, perdidos y vida máxima). Registrar con `registrar("salud", …)`.
- [ ] **Step 7:** `npm run instalar`. Pruebas en `PRUEBAS.md` (modo supervivencia):
  - **V1:** `ver` → 20. `ganar` ×3 → 26 de máximo (13 corazones en la barra). `perder` ×5 → 22.
  - **V2:** con la vida a la mitad, `perder` → la vida actual no sube; con la vida llena y `ganar`, la vida actual no salta al nuevo máximo (queda igual).
  - **V3:** con 26 de máximo, morir (`/kill`) y reaparecer → sigue en 26.
  - **V4:** `restaurar` → vuelve a 20 + ganados.
  - **V5:** salir y volver a entrar al mundo → se mantiene.
- [ ] **Step 8:** El usuario hace V1–V5. Si V3 falla (se reinicia al reaparecer), confirmar que la reaplicación de `playerSpawn` lo corrige; si la vida actual se cura al cambiar de grupo (V2), ajustar `aplicarSalud` para guardar la vida antes de `triggerEvent` y fijarla un tick después con `system.run`.
- [ ] **Step 9:** Cambio listo; commit solo si el usuario lo pide.
