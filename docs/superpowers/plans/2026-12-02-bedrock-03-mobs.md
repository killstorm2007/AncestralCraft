# Port a Bedrock · Plan 3: fantasmas, caballero, coloso, gárgola y Parca

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que los 8 mobs normales del mod existan en Bedrock con su modelo, animaciones, sonidos, estadísticas, ataques y botín, que los fantasmas aparezcan en el Valle de Almas y la Oscuridad Profunda, y que romper una cama invoque a la Parca.

**Architecture:** Los modelos, animaciones, sonidos y archivos de cliente los genera un script de Python a partir de `blockbench/*.bbmodel` y de los recursos del mod; el código Java sirve de referencia para comprobar cada cubo y cada fotograma. Las entidades del servidor usan la IA de Bedrock para perseguir y pegar. Lo que la IA no cubre (corazón perdido, daño mágico, armadura, vuelo de la gárgola, invocación) va en TypeScript, con las reglas en módulos puros probados con vitest.

**Tech Stack:** el de los planes 1 y 2 (TypeScript, esbuild, vitest, `@minecraft/server` 2.11.0, Python 3 con biblioteca estándar).

**Spec:** `docs/superpowers/specs/2026-12-01-port-bedrock-design.md` (sección "Mobs"). Base: planes 1 y 2, ya implementados en `bedrock/`.

## Global Constraints

- Nada en `src/` ni en `blockbench/`: solo lectura. Todo lo nuevo va en `bedrock/`. Solo APIs estables. **Sin commits salvo que el usuario lo pida.** Sin capturas del juego mientras el usuario usa el PC. Textos en español.
- Identificadores: `ancestralcraft:{fantasma_negro, fantasma_blanco, fantasma_rojo, fantasma_amarillo, caballero_espectral, coloso, gargola, parca}`. No cambian nunca.
- Fuera de este plan: aparición en el Limbo, guardias de la atalaya, destierro real y bono de la armadura del Limbo (plan 4); Hidra (plan 5).
- `world.beforeEvents.entityHurt` **es estable** en 2.11.0 (permite `cancel` y cambiar `damage`). El spec decía lo contrario: se corrige en la Task 4.
- Estadísticas (de `createAttributes`, `registerGoals` y `ModEntityTypes`):

| Mob | Vida | Daño | Velocidad × persecución | Alcance de visión | Caja | Entre golpes | Resist. empuje | Armadura / dureza |
|-|-|-|-|-|-|-|-|-|
| fantasma_negro | 40 | 12 | 0,22 × 1,8 | 24 | 0,8 × 2,0 | 1 s | 0 | 0 |
| fantasma_blanco | 40 | 12 | 0,22 × 1,2 | 32 | 0,8 × 2,0 | 1 s | 0 | 0 |
| fantasma_rojo | 40 | 12 | 0,25 × 1,5 | 40 | 0,8 × 2,0 | 0,1 s | 0 | 0 |
| fantasma_amarillo | 40 | 28 mágico | 0,22 × 1,5 | 36 | 0,8 × 2,0 | 1 s | 0 | 0 |
| caballero_espectral | 80 | 15 | 0,20 × 1,1 | 32 | 0,9 × 2,4 | 1 s | 0,8 | 12 / 4 |
| coloso | 160 | 20 | 0,17 × 1,1 | 32 | 0,9 × 2,4 con escala 2 | 1 s | 1,0 | 16 / 4 |
| gargola | 30 | 10 | vuelo por script | 28 | 0,9 × 1,4 | 1,5 s | 0 | 8 / 0 |
| parca | 40 | 8 | 0,25 × 1,2 | 32 | 0,8 × 2,4 | 1 s | 0,5 | 0 |

- Efectos al golpear a un jugador (solo si el golpe hizo daño): negro quita un corazón de vida máxima; blanco da Lentitud I 60 ticks; coloso da al azar Hambre, Lentitud o Debilidad, nivel II (amplificador 1), 160 ticks, a cualquier ser vivo, con sonido `mob.irongolem.throw` (volumen 1,2, tono 0,6).
- Botín: cada fantasma suelta 1 esencia de su color con probabilidad 0,25. Los demás no sueltan objetos. Experiencia de monstruo normal: 5 (`Monster`).
- Aparición natural: los 4 fantasmas, en los biomas con etiqueta `soulsand_valley` y `deep_dark`, peso 15, de uno en uno, sin límite de luz (Java no registra condición de aparición), nunca en Pacífico. Caballero, coloso, gárgola y Parca no aparecen solos.
- Los 8 llevan huevo de aparición en creativo (Java no los tiene; hacen falta para probar).
- Sonidos: los `.ogg` de `src/main/resources/assets/ancestralcraft/sounds/{fantasma,caballero,coloso,gargola,parca}`. El fantasma negro no tiene sonidos propios en Java (parece un olvido): en Bedrock usa los de los demás fantasmas.
- Versión al terminar: **0.3.0** (manifests, `package.json`, `VERSION` de `main.ts`).

## Review Focus

1. **Armadura Ancestral o del Limbo contra el fantasma amarillo:** sus 28 de daño son mágicos y no los frena la armadura → test `golpe del amarillo` (Task 4) y prueba M4.
2. **El fantasma negro golpea a alguien con un escudo, en creativo o con Totem:** solo pierde corazón si el golpe hizo daño → test `efectoDeGolpe sin daño` (Task 4).
3. **La gárgola pierde a su presa, se descarga el chunk o se cierra el mundo volando:** vuelve a su posadero, no se queda flotando ni olvida dónde duerme → test `siguiente estado` (Task 6) y prueba G3.
4. **Romper una cama en un sitio sin hueco, en Pacífico o en modo espectador:** no aparece la Parca dentro de una pared ni da error → test `buscarLugar` (Task 7).
5. **Romper una cama con los dos bloques a la vez, o varias seguidas:** una Parca por cama rota, no dos → test `una por cama` (Task 7).

---

### Task 1: Convertir modelos y animaciones

**Files:**
- Create: `bedrock/tools/bbmodel.py` (lectura y conversión), `bedrock/tools/referencia_java.py` (lee los números del código Java, solo para pruebas), `bedrock/tools/test_bbmodel.py`

**Interfaces:**
- Produces (`bbmodel.py`):
  - `cargar(ruta: str) -> dict`
  - `geometria(bb: dict, identificador: str) -> dict` → archivo de geometría `format_version` `1.12.0`. Añade un hueso `raiz` con pivote `[0, 0, 0]` del que cuelgan los huesos de primer nivel.
  - `animaciones(bb: dict, prefijo: str) -> dict` → archivo `format_version` `1.8.0` con `animation.<prefijo>.<nombre>` por animación (`loop: true` si es `loop`, sin `loop` si es `once`).
- Conversión (el eje X de Blockbench va invertido respecto a Java y Bedrock, que usan los mismos números):
  - pivote: `[-x, y, z]`; rotación de hueso: `[-x, -y, z]`; cubo: `origin = [-to.x, from.y, from.z]`, `size = to - from`.
  - UV **por cara**, con los tamaños sin redondear, porque Java no redondea y el UV de caja de Bedrock sí. Con `[u, v]` = `uv_offset` (ausente = `[0, 0]`) y `[w, h, d]` = `size`: `north` `uv [u+d, v+d]` `uv_size [w, h]`; `south` `[u+2d+w, v+d]` `[w, h]`; `east` `[u, v+d]` `[d, h]`; `west` `[u+d+w, v+d]` `[d, h]`; `up` `[u+d, v]` `[w, d]`; `down` `[u+d+w, v+d]` `[w, -d]`.
  - fotogramas: `"lerp_mode": "catmullrom"` cuando la interpolación lo sea; tiempos con 4 decimales. Los signos de cada canal son los que hagan coincidir el resultado con Java (Step 1).
- Produces (`referencia_java.py`): `modelo(ruta_java) -> {hueso: {"padre", "pivote_abs", "rotacion_grados", "cubos": [{"texoffs", "origen_abs", "tam"}]}}` leyendo `addOrReplaceChild`, `texOffs`, `addBox`, `PartPose.offset/offsetAndRotation`, con Y convertida a "arriba" (`24 − y`); `animacion(ruta_java) -> {nombre: {"duracion", "canales": {(hueso, "rotation"|"position"): [(t, [x, y, z], interpolacion)]}}}`.

- [ ] **Step 1: Tests que fallan** (`test_bbmodel.py`), para los 7 modelos (`fantasma_negro`, `fantasma_blanco`, `fantasma_rojo`, `fantasma_amarillo`, `caballero_espectral`, `gargola`, `parca`):
  - `test_huesos_como_en_java`: mismos huesos y padres que Java (los de primer nivel cuelgan de `raiz`), pivotes iguales con tolerancia 0,01 y rotaciones con 0,05°.
  - `test_cubos_como_en_java`: por hueso, el mismo conjunto de cubos (origen, tamaño) con tolerancia 0,01 y, para cada uno, `north.uv` = `texoffs + [d, d]`.
  - `test_fotogramas_como_en_java`: mismas animaciones y duraciones (tolerancia 0,01), y cada fotograma con el mismo tiempo (0,001) y valores (0,01).
  - `test_cara_fraccionaria`: el cubo de garra de 0,5 × 2,5 × 0,5 del fantasma rojo tiene `north.uv_size` = `[0.5, 2.5]`.
- [ ] **Step 2:** `python -m unittest tools/test_bbmodel.py` (desde `bedrock/`) → FAIL (`No module named 'bbmodel'`).
- [ ] **Step 3:** Implementar los dos módulos. En bbmodel 5.0 los datos de los huesos están en `groups` (por `uuid`) y la jerarquía en `outliner`. Si un `.bbmodel` no coincide con Java, manda Java: apuntar la diferencia en el registro y corregir el dato en el conversor, nunca en `blockbench/`.
- [ ] **Step 4:** Test → PASS. Cambio listo; commit solo si el usuario lo pide.

### Task 2: Archivos de cliente: movimiento, texturas, sonidos y nombres

**Files:**
- Create: `bedrock/datos/mobs.json`, `bedrock/tools/movimiento_mobs.py`, `bedrock/tools/generar_mobs.py`, `bedrock/tools/test_generar_mobs.py`
- Generated: `bedrock/resource_pack/{entity,models/entity,animations,animation_controllers,textures/entity,sounds}/…`, `bedrock/resource_pack/sounds.json`, `bedrock/resource_pack/sounds/sound_definitions.json`
- Modify: `bedrock/tools/generar_objetos.py` (nombres en los `.lang`), `bedrock/package.json` (`generar:mobs`, incluido en `generar`)

**Interfaces:**
- Consumes: `bbmodel.geometria`, `bbmodel.animaciones`.
- Produces: `datos/mobs.json`: lista de mobs con todos los valores de la tabla de Global Constraints más `modelo`, `textura`, `material`, `sonidos`, `animaciones` (`reposo`, `mover`, `ataque`), `huevo` (dos colores hexadecimales sacados de su textura). El coloso usa el modelo y las animaciones del caballero con la textura `coloso`.
- Produces (`movimiento_mobs.py`): `flotar(huesos: list[str]) -> dict`, `caballero() -> dict`, `parca() -> dict`, `gargola() -> dict`: animaciones en bucle `animation.ancestralcraft.<mob>.vida` con el movimiento que Java añade por código (`FantasmaModelo.flotar`, `CaballeroEspectralModel.vida`, el final de `ParcaModel.setupAnim`, `GargolaModel.vuelo`). Solo incluyen los huesos que el modelo tiene.
  - Traducción a Molang: `t` = `q.life_time * 20`; `Mth.sin(t * k + f)` = `math.sin((q.life_time * 20 * k + f) * 57.2958)`; los radianes se pasan a grados; `walkAnimationSpeed` = `math.min(1, q.modified_move_speed)`; `walkAnimationPos` = `q.modified_distance_moved`; `cuerpo.y += v` (hacia abajo en Java) = posición Y `-v`.
  - Los fantasmas flotan: `raiz` sube `(0.65 + sin(t · 0.09) · 0.15) · 16` (de `scale` en sus renderers).
- Produces: en cada entidad de cliente, la cabeza sigue la mirada (`q.target_y_rotation`, `q.target_x_rotation`; en la gárgola solo Y y a la mitad) y un controlador con estados `normal` y `ataque`, que entra en `ataque` con `v.attack_time > 0` y sale con `q.any_animation_finished`. La gárgola y la Parca no usan `v.attack_time`: su ataque lo lanza el servidor con `playAnimation` (gárgola) o se ve con `q.is_delayed_attacking` (Parca). `mover`/`caminar` se reproduce con `anim_time_update: q.modified_distance_moved` y peso `math.min(1, q.modified_move_speed * 2.5)`.
- Produces: material `entity_alphablend` en los fantasmas (cola translúcida) y `entity_alphatest` en el resto.
- Produces: sonidos `ancestralcraft.<familia>.<evento>` (`reposo`, `dano`, `muerte`, y según familia `golpe`, `pasos`, `despertar`, `tajo`), categoría `hostile`; en `sounds.json`, `entity_sounds` por mob con `ambient`, `hurt`, `death` y `step`. Tono 0,9–1,1 (coloso 0,9–1,05). Pasos: caballero volumen 0,5, coloso 0,9, los demás sin pasos.

- [ ] **Step 1: Tests que fallan** (`test_generar_mobs.py`, generando en una carpeta temporal):
  - hay 8 entidades de cliente y cada geometría, animación, textura y sonido que nombran existe en la carpeta generada.
  - `animation.ancestralcraft.fantasma_blanco.vida` incluye `halo` y `animation.ancestralcraft.fantasma_rojo.vida` no; toda animación `vida` solo nombra huesos de su geometría.
  - el material del fantasma negro es `entity_alphablend` y el de la gárgola `entity_alphatest`.
  - el coloso usa `geometry.ancestralcraft.caballero_espectral` y `textures/entity/coloso`.
  - `sound_definitions.json` tiene `ancestralcraft.fantasma.golpe` con 2 sonidos, y ninguna familia `hidra` ni `musica`.
  - `es_ES.lang` tiene `entity.ancestralcraft:gargola.name=Gárgola` y `item.spawn_egg.entity.ancestralcraft:gargola.name=Huevo de Gárgola`.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar. **Step 4:** → PASS; `npm run generar` y `npm test` sin errores.
- [ ] **Step 5:** Cambio listo.

### Task 3: Los cuatro fantasmas en el servidor

**Files:**
- Modify: `bedrock/tools/generar_mobs.py`, `bedrock/tools/test_generar_mobs.py`
- Generated: `bedrock/behavior_pack/entities/<mob>.json`, `bedrock/behavior_pack/loot_tables/entities/<mob>.json`, `bedrock/behavior_pack/spawn_rules/<fantasma>.json`
- Modify: `bedrock/PRUEBAS.md`

**Interfaces:**
- Produces: `entidad(mob: dict) -> dict` (la reutilizan las Tasks 5 a 7). Componentes comunes: `minecraft:type_family` (`monster`, `mob`, `ancestralcraft`, y `fantasma` en los cuatro), `health`, `attack`, `movement`, `movement.basic`, `jump.static`, `navigation.walk` (`can_path_over_water: true`, `avoid_water: true`), `collision_box`, `knockback_resistance`, `physics`, `pushable`, `despawn` (por distancia), `experience_reward` 5, `loot`, `ambient_sound_interval` (fantasmas 8 s, Parca 6 s, resto 4 s), `nameable`; IA: `behavior.melee_box_attack` (prioridad 1, `speed_multiplier` y `cooldown_time` de la tabla), `behavior.random_stroll` (2), `behavior.look_at_player` (3, 16 bloques), `behavior.random_look_around` (4), `behavior.hurt_by_target` (1), `behavior.nearest_attackable_target` (2, jugadores, `must_see`, `max_dist` de la tabla).
- Los fantasmas además: `damage_sensor` que anula `fall`.

- [ ] **Step 1: Tests que fallan:**
  - `fantasma_rojo`: `health` 40, `attack` 12, `movement` 0.25, `melee_box_attack` con `speed_multiplier` 1.5 y `cooldown_time` 0.1, `max_dist` 40.
  - los cuatro anulan el daño de caída; su botín tiene una piscina con `random_chance` 0.25 y la esencia de su color (`esencia_negra`, `esencia_blanca`, `esencia_roja`, `esencia_amarilla`).
  - las 4 reglas de aparición tienen 2 condiciones (etiquetas `soulsand_valley` y `deep_dark`), `weight` 15, `herd` 1–1, `difficulty_filter` de `easy` a `hard`, sin `brightness_filter`; no hay reglas para los otros 4 mobs.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar. **Step 4:** → PASS; `npm run instalar`.
- [ ] **Step 5:** `PRUEBAS.md`, sección **Mobs**: **M1** (los 4 huevos: se ven con su textura, flotan, mueven la cola, miran al jugador, atacan con animación y suenan), **M2** (persiguen en supervivencia y no en creativo; no reciben daño de caída), **M3** (`/loot spawn ~ ~ ~ loot "entities/fantasma_rojo"` unas 20 veces → cerca de 5 esencias; en el Valle de Almas aparecen de uno en uno).
- [ ] **Step 6:** Cambio listo.

### Task 4: Golpes especiales y armadura

**Files:**
- Create: `bedrock/scripts/mobs/reglasGolpe.ts` (puro), `bedrock/scripts/mobs/golpes.ts` (juego)
- Modify: `bedrock/scripts/main.ts`, `docs/superpowers/specs/2026-12-01-port-bedrock-design.md` (restricción 8: `beforeEvents.entityHurt` sí es estable)
- Test: `bedrock/tests/reglasGolpe.test.ts`

**Interfaces:**
- Consumes: `perderCorazonJugador(p: Player): boolean` de `scripts/salud/salud.ts`.
- Produces (`reglasGolpe.ts`):
  - `export type EfectoGolpe = { tipo: "perder_corazon" } | { tipo: "efecto"; id: string; ticks: number; amplificador: number } | undefined;`
  - `export function efectoDeGolpe(atacante: string, dano: number, esJugador: boolean, aleatorio: () => number): EfectoGolpe`
  - `export const DANO_MAGICO_AMARILLO = 28;` y `export function esGolpeMagico(atacante: string | undefined, causa: string): boolean` (amarillo con causa `entityAttack`).
  - `export const ARMADURA: Record<string, { armadura: number; dureza: number }>` (caballero 12/4, coloso 16/4, gárgola 8/0).
  - `export function danoTrasArmadura(dano: number, armadura: number, dureza: number): number` → fórmula de Java: `dano · (1 − min(20, max(armadura / 5, armadura − dano / (2 + dureza / 4))) / 25)`.
  - `export function frenaArmadura(causa: string): boolean` → verdadero en `entityAttack`, `projectile`, `maceSmash`, `entityExplosion`, `blockExplosion`, `contact`, `fallingBlock`, `anvil`, `ramAttack`.
- Produces (`golpes.ts`): `beforeEvents.entityHurt` reduce el daño de los mobs con armadura, y en el golpe del amarillo a un jugador cancela y aplica 28 con causa `magic` en `system.run`. `afterEvents.entityHurt` aplica `efectoDeGolpe` y, en los fantasmas, el sonido `ancestralcraft.fantasma.golpe`.

- [ ] **Step 1: Tests que fallan:**
  - `efectoDeGolpe("ancestralcraft:fantasma_negro", 5, true, …)` = `{tipo: "perder_corazon"}`; `sin daño` (0) = `undefined`; contra un no jugador = `undefined`.
  - blanco = `{tipo: "efecto", id: "slowness", ticks: 60, amplificador: 0}`; rojo = `undefined`.
  - coloso con aleatorio 0 / 0,5 / 0,99 = `hunger` / `slowness` / `weakness`, 160 ticks, amplificador 1, también contra un no jugador.
  - `golpe del amarillo`: `esGolpeMagico` es verdadero con `entityAttack` y falso con `magic` (para no repetirse) y con otro mob.
  - `danoTrasArmadura(10, 12, 4)` ≈ 6,533; `(10, 16, 4)` ≈ 4,933; `(10, 8, 0)` = 8,8; `(10, 0, 0)` = 10.
  - `frenaArmadura("magic")`, `("fall")`, `("fire")`, `("void")` falsos; `("projectile")` verdadero.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar. **Step 4:** → PASS; `npm run instalar`.
- [ ] **Step 5:** **M4** (en supervivencia con la armadura del Limbo, el amarillo quita casi lo mismo que sin ella), **M5** (el negro quita un corazón de vida máxima por golpe; el blanco ralentiza 3 s).
- [ ] **Step 6:** Cambio listo.

### Task 5: Caballero espectral y coloso

**Files:**
- Modify: `bedrock/tools/generar_mobs.py`, `bedrock/tools/test_generar_mobs.py`, `bedrock/PRUEBAS.md`

**Interfaces:**
- Consumes: `entidad(mob)` (Task 3), `ARMADURA` y `efectoDeGolpe` (Task 4).
- Produces: las dos entidades, con `behavior.float` (0), paseo a velocidad 0,7 y mirada a 12 bloques. No desaparecen por distancia: `minecraft:persistent`. El coloso lleva `minecraft:scale` 2 y `minecraft:variable_max_auto_step` con `base_value` y `controlled_value` 1.

- [ ] **Step 1: Tests que fallan:** `coloso` tiene `health` 160, `attack` 20, `scale` 2, `knockback_resistance` 1 y `persistent`; `caballero_espectral` tiene `health` 80, `knockback_resistance` 0.8 y no tiene `scale`; ninguno tiene `despawn` ni reglas de aparición.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar. **Step 4:** → PASS; `npm run instalar`.
- [ ] **Step 5:** **K1** (caballero: capa y alabarda se mueven, anda con pasos, golpe con animación), **K2** (coloso: el doble de grande, su caja de golpe llega hasta la cabeza, sube bloques sin saltar, da hambre, lentitud o debilidad), **K3** (a igual espada, el coloso recibe menos daño que el caballero y este menos que un fantasma).
- [ ] **Step 6:** Cambio listo.

### Task 6: Gárgola

**Files:**
- Create: `bedrock/scripts/mobs/vueloGargola.ts` (puro), `bedrock/scripts/mobs/gargola.ts` (juego)
- Modify: `bedrock/tools/generar_mobs.py`, `bedrock/tools/test_generar_mobs.py`, `bedrock/scripts/mobs/golpes.ts`, `bedrock/scripts/main.ts`, `bedrock/PRUEBAS.md`
- Test: `bedrock/tests/vueloGargola.test.ts`

**Interfaces:**
- Consumes: `danoTrasArmadura`, `ARMADURA` (Task 4).
- Produces: entidad sin IA de Bedrock, sin gravedad, persistente, con la propiedad `ancestralcraft:dormida` (booleana, `client_sync: true`, por defecto `true`). En el cliente, `vida` y `volar` solo se reproducen con `!q.property('ancestralcraft:dormida')`.
- Produces (`vueloGargola.ts`):
  - `export interface EstadoGargola { dormida: boolean; espera: number; sinObjetivo: number }`
  - `export interface Entorno { distObjetivo?: number; hayCerca: boolean; distPosadero: number }` (`hayCerca`: hay un jugador atacable a ≤ 9 bloques si duerme, o ≤ 16,8 si está despierta y sin presa).
  - `export type OrdenGargola = "dormir" | "seguir_dormida" | "despertar" | "perseguir" | "elevarse" | "golpear" | "volver";`
  - `export function siguiente(e: EstadoGargola, n: Entorno): { estado: EstadoGargola; orden: OrdenGargola }`: presa válida a ≤ 28 bloques; golpea a < 2,3 con `espera` 0 y entonces `espera` = 30; con `espera` > 0 se eleva; sin presa vuelve, y duerme a < 0,8 del posadero tras más de 60 ticks.
  - `export function velocidad(actual: Punto, pos: Punto, destino: Punto, max: number): Punto` → `actual · 0.6 + dirección · min(max, dist · 0.25) · 0.4` (si `dist` < 0,001, `actual`).
- Produces (`gargola.ts`): `export function ponerPosadero(g: Entity, pos: Vector3): void` (lo usa el plan 4) sobre la dynamic property `ancestralcraft:posadero`; si falta, se usa donde está al aparecer. Cada tick, para las gárgolas cargadas: calcula la orden, fija la velocidad con `clearVelocity` + `applyImpulse`, gira con `setRotation`; destino al perseguir = ojos del jugador − 0,4 (+3 al elevarse), máximo 0,42; al volver, 0,3. Al golpear: `applyDamage(10, {cause: entityAttack, damagingEntity})` y `playAnimation("animation.ancestralcraft.gargola.ataque")`. Al despertar: sonido `ancestralcraft.gargola.despertar`, volumen 1,4. Dormida, el daño se reduce a la mitad **antes** de la armadura, y si la golpea alguien, despierta y va a por él.

- [ ] **Step 1: Tests que fallan:**
  - `siguiente estado`: dormida sin nadie → `seguir_dormida`; con alguien cerca → `despertar` y `dormida: false`; presa a 10 y `espera` 0 → `perseguir`; a 2 → `golpear` y `espera` 30; a 2 con `espera` 5 → `elevarse` y `espera` 4; presa a 29 → `volver`; a 0,5 del posadero con `sinObjetivo` 61 → `dormir` y `dormida: true`; con `sinObjetivo` 10 → `volver`.
  - `velocidad({0,0,0}, {0,0,0}, {10,0,0}, 0.42)` = `{x: 0.168, y: 0, z: 0}`; destino igual a la posición → la actual.
  - la entidad tiene la propiedad `ancestralcraft:dormida`, `has_gravity: false` y ningún `behavior.*`.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar. **Step 4:** → PASS; `npm run instalar`.
- [ ] **Step 5:** **G1** (duerme como estatua; a 9 bloques despierta, vuela y pica), **G2** (dormida recibe la mitad de daño y despierta al golpearla), **G3** (aléjate volando: vuelve a su sitio y se duerme; sal del mundo mientras vuela y entra: sigue y acaba volviendo).
- [ ] **Step 6:** Cambio listo.

### Task 7: Parca e invocación al romper una cama

**Files:**
- Create: `bedrock/scripts/mobs/reglasParca.ts` (puro), `bedrock/scripts/mobs/parca.ts` (juego)
- Modify: `bedrock/tools/generar_mobs.py`, `bedrock/tools/test_generar_mobs.py`, `bedrock/scripts/main.ts`, `bedrock/PRUEBAS.md`
- Test: `bedrock/tests/reglasParca.test.ts`

**Interfaces:**
- Produces: entidad persistente; en vez de `melee_box_attack`, `behavior.delayed_attack` (`attack_duration` 0.95, `hit_delay_pct` 0.47, `cooldown_time` 1, `speed_multiplier` 1.2, `reach_multiplier` que dé 3,5 bloques), para que el daño llegue con la hoja.
- Produces (`reglasParca.ts`):
  - `export interface Hueco { sueloFirme: boolean; libre: [boolean, boolean, boolean]; liquido: boolean }`
  - `export function buscarLugar(cama: Punto, aleatorio: () => number, mirar: (pies: Punto) => Hueco | undefined): Punto | undefined` → 24 intentos, 3–6 bloques, de +3 a −4 de altura, suelo firme, 3 bloques libres y sin líquido (como `ParcaInvocacion`); `mirar` devuelve `undefined` fuera de lo cargado.
  - `export function esCama(id: string): boolean` (`minecraft:bed` o terminado en `_bed`).
- Produces (`parca.ts`): `afterEvents.playerBreakBlock` sobre una cama, fuera del Limbo, con dificultad distinta de Pacífico y jugador no espectador → invoca una Parca mirando al jugador, con partículas `minecraft:soul_particle` y `minecraft:large_explosion`, sonido `mob.wither.spawn` (volumen 0,6, tono 0,6) y el mensaje `Has profanado un lecho de descanso... La Parca viene por ti.`
- Produces: `export function alDesterrar(f: (p: Player) => boolean): void`: el plan 4 registra aquí el destierro. Cuando la Parca daña a un jugador, llama a esa función; si no hay ninguna o devuelve `false`, envía `§7El Limbo aún no está abierto. La Parca se marcha... por ahora.` En los dos casos la Parca desaparece.
- Produces: `export function estaEnLimbo(p: Player): boolean` lee la dynamic property `ancestralcraft:en_limbo` (la pone el plan 4).

- [ ] **Step 1: Tests que fallan:**
  - `buscarLugar` con todo libre y suelo en el `y` de la cama → un punto a 2–7 bloques en horizontal (por el redondeo); sin suelo, con líquido o con solo 2 bloques libres → `undefined`; fuera de lo cargado → `undefined` y como mucho 24 × 8 consultas.
  - `esCama("minecraft:bed")` y `("minecraft:red_bed")` verdaderos; `("minecraft:bedrock")` falso.
  - `una por cama`: la lógica que decide la invocación se llama una vez por rotura; la otra mitad, que rompe el juego, no cuenta (`debeInvocar(id, dificultad, modo, enLimbo)` pura, con sus 4 casos de rechazo).
  - la entidad `parca` tiene `delayed_attack`, `attack` 8 y no tiene `melee_box_attack`.
- [ ] **Step 2:** → FAIL. **Step 3:** implementar (añadir `debeInvocar(idBloque: string, dificultad: string, modo: string, enLimbo: boolean): boolean` a `reglasParca.ts`). **Step 4:** → PASS; `npm run instalar`.
- [ ] **Step 5:** **X1** (en supervivencia, rompe una cama → aparece una sola Parca a pocos bloques, con almas, sonido y mensaje), **X2** (su tajo se ve antes del daño y se puede esquivar apartándose; si acierta, sale el mensaje y desaparece), **X3** (en Pacífico y en un hueco de 1×1 no aparece nada ni hay errores).
- [ ] **Step 6:** Cambio listo.

### Task 8: Prueba automática en el juego, versión 0.3.0 y repaso

**Files:**
- Create: `bedrock/scripts/pruebas/pruebaMobs.ts`
- Modify: `bedrock/scripts/main.ts`, los dos `manifest.json`, `bedrock/package.json`, `bedrock/README.md`, `bedrock/PRUEBAS.md`

**Interfaces:**
- Consumes: `datos/mobs.json` (se importa en el script), `ponerPosadero`.
- Produces: `/scriptevent ancestralcraft:prueba_mobs` (operadores): para cada mob, lo invoca 4 bloques delante, comprueba que existe, su vida máxima y su daño recibido (`applyDamage(10, entityAttack)` → el esperado tras armadura, tolerancia 0,1; en la gárgola, dormida), y lo quita. Escribe `BIEN`/`MAL` en el chat y en el registro, con el relleno final que ya usa `pruebaBolsa.ts`.

- [ ] **Step 1:** Implementar `pruebaMobs.ts` y registrarlo. `npm test` → PASS.
- [ ] **Step 2:** Subir a 0.3.0. `npm run empaquetar` sin errores; anotar el tamaño en el README.
- [ ] **Step 3:** `PRUEBAS.md`: **MA** (`prueba_mobs` → todo `BIEN`) va la primera de la sección Mobs, para detectar pronto una entidad que no carga.
- [ ] **Step 4:** `npm run instalar`. Cambio listo; commit solo si el usuario lo pide.
