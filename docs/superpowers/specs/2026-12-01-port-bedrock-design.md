# AncestralCraft para Minecraft Bedrock (add-on)

Fecha: 2026-12-01 · Estado: borrador, pendiente de aprobación del usuario

## Intención

El usuario quiere jugar AncestralCraft con sus amigos en Bedrock (móvil y consola), en un mundo compartido:
un Realm o el mundo de uno de ellos. Bedrock no carga mods de Fabric, así que hay que **reescribir el mod como add-on**
(behavior pack + resource pack + Script API). Requisito fuerte: **las actualizaciones del add-on no deben obligar a
empezar un mundo nuevo**. Hay que poder subir una versión nueva y seguir jugando en el mismo mundo.

La versión Java (este repo, Fabric, MC 26.3) es la **referencia de comportamiento**: valores, probabilidades, textos y
reglas se copian de `src/main/java/com/ancestralcraft/` salvo donde este documento diga lo contrario.

## Objetivos

- Todo el contenido del mod jugable en Bedrock: 28 objetos, 2 bloques, recetas, botín, tradeo de aldeano, los mobs
  (4 fantasmas, Parca, caballero espectral, coloso, gárgola, Hidra) y el Limbo con sus reglas.
- **Recorrido completo del Limbo** (decisión del usuario): santuario de llegada, corredor, cámara del abismo (salida),
  cavernas naturales de alrededor (donde destierra la Parca), caverna y fortaleza gótica con los altares, túnel,
  gran lago, isla con la atalaya, arena del jefe y sus islas aéreas. El Limbo se ve y se juega como en Java.
- Funciona en un **Realm sin experimentos**: solo APIs estables de `@minecraft/server` y `@minecraft/server-ui`.
- Instalable como un solo `.mcaddon`.

## No objetivos

- Generar en Bedrock el Limbo infinito (±5000) de Java. Fuera del recorrido, el Limbo es roca.
- Paridad exacta de IA y físicas con Java. Se busca la misma sensación de juego, no las mismas cifras al tick.
- Los logros del mod (`advancement/`): el usuario los deja fuera de Bedrock.
- Tocar el mod Java: no se modifica nada en `src/` ni en `build.gradle`.

## Anti-objetivos (fallaría aunque "funcione")

- Que al actualizar el add-on haya que crear un mundo nuevo, o que se pierdan objetos o progreso de los jugadores.
- Que el primer destierro deje a un jugador minutos en un sitio a medio construir, o que caiga al vacío del End.
- Que el add-on rompa el mundo normal de los amigos: nada de reemplazar mobs vanilla ni dejar ticking areas olvidadas.
- Que pese tanto que no se pueda instalar en un móvil o subir a un Realm.

## Restricciones de Bedrock que dan forma al diseño

1. **No hay dimensiones propias.** El Limbo se coloca en el **End**, en coordenadas lejanas (propuesta: origen del Limbo
   en x = 150 000, z = 150 000: lo bastante lejos para que nadie llegue jugando y lo bastante cerca para evitar
   los temblores de precisión de Bedrock a 1 000 000), donde nadie llega jugando. El End no tiene día, tiempo ni aldeas.
2. **Altura:** el End de Bedrock va de Y 0 a 255. El Limbo de Java usa de Y ~0 a ~255 (techo del lago Y 252,
   cima de la atalaya Y 233; la Hidra aparece 30 bloques sobre la arena → se baja esa altura de aparición).
   Hay que **medir el Y mínimo y máximo reales** del recorrido en el mundo de prueba y desplazar todo para que quepa.
   Si no cabe ni recortando roca maciza de suelo y techo, se usa el plan B: **Overworld lejano** (Y −64 a 319),
   tapado por arriba con roca y con limpieza de mobs vanilla (como ya hace `LimboEvents.eliminarMobsNoPermitidos`).
3. **Vida máxima:** el Script API estable no cambia la vida máxima. Se **sobrescribe `player.json`** con un grupo de
   componentes `minecraft:health` por cada valor posible (1–110) y un evento por grupo; el script dispara el evento
   que toca. Esto choca con otros add-ons que también sobrescriban `player.json`; se acepta y se avisa en el README.
4. **Sin menús de inventario propios** (afecta a la Bolsa, ver abajo).
5. **Armaduras:** Bedrock no tiene dureza ni resistencia al empuje en armaduras. Se conserva la protección; la dureza
   se pierde y la resistencia al empuje se compensa por script (ver Objetos).
6. **Tamaño de `.mcstructure`:** guarda cada bloque de la caja, también la roca. El recorrido completo pesaría
   ~500 MB sin comprimir. Se reduce sin quitar nada del Limbo (ver Limbo › Conversión).
7. **Colocar estructuras requiere chunks cargados.** En el End lejano no hay nadie, así que se usan ticking areas
   temporales (máximo 10 a la vez en el mundo, hasta 100 chunks cada una), creadas y borradas por el script con
   `/tickingarea` vía `runCommand` (el gestor de ticking areas del script es beta).
8. **APIs estables (decisión mía):** la última versión estable de `@minecraft/server` y `@minecraft/server-ui`
   en el momento de construir, con `min_engine_version` de la versión de Bedrock actual. `beforeEvents.entityHurt` **sí** es estable (permite
   cancelar o cambiar el daño; comprobado en los tipos de 2.11.0). No lo son `beforeEvents.playerPlaceBlock` ni
   `getLootTableManager`: donde hagan falta se usan rodeos (ver cada caso).

## Enfoques considerados para el Limbo

| | Enfoque | Qué ofrece | Qué cuesta | Decisión |
|-|-|-|-|-|
| A | Generarlo en Java, convertir el recorrido a `.mcstructure` y que el add-on lo coloque por piezas en el End | El mismo Limbo que en Java, en cualquier mundo existente; se puede actualizar pieza a pieza | Paquete pesado; colocación inicial lenta; una herramienta de conversión | **Elegido** |
| B | Generarlo por script en Bedrock (reescribir `LimboSantuarioGenerator` y `LimboAtalayaGenerator` en JS) | Paquete ligero | Muy lento en Bedrock (millones de `setBlock`), y saldría distinto: el terreno con ruido de Java no se puede reproducir igual | Descartado |
| C | Plantilla de mundo con el Limbo ya hecho | Lo más simple de construir | Obliga a crear un mundo nuevo y no se puede actualizar sin rehacerlo: va contra el requisito principal | Descartado |

Para el resto del mod solo hay un camino razonable: behavior pack + resource pack + Script API en TypeScript.

## Dónde vive

`bedrock/` dentro de este repo (fuera de `src/`):

```
bedrock/
  package.json, tsconfig.json         # TypeScript → JS (esbuild), @minecraft/server estable
  scripts/                            # código TS del behavior pack
  behavior_pack/                      # manifest, entities/, items/, blocks/, recipes/, loot_tables/,
                                      # trading/, spawn_rules/, structures/limbo/, functions/
  resource_pack/                      # manifest, entity/, models/entity/, animations/,
                                      # animation_controllers/, render_controllers/, textures/, texts/, sounds/
  tools/
    convertir_limbo.py                # mundo Java → piezas .mcstructure (Amulet)
    generar_salud.py                  # genera los 110 grupos de vida de player.json
    empaquetar.(ps1|js)               # crea AncestralCraft.mcaddon
  README.md                           # instalación, Realm, conflicto con player.json
```

Identificador de espacio de nombres: `ancestralcraft:` (igual que en Java). Los nombres de objeto en español
se mantienen (`ancestralcraft:corazon_rojo`, …) para que coincidan con texturas y lore.

## Estado guardado y actualizaciones sin mundo nuevo

- Todo el estado va en **dynamic properties** (del mundo o del jugador), con un número de versión de esquema:
  - Jugador: `corazones_perdidos`, `corazones_ganados`, `espera_agua`, `en_limbo`, `punto_regreso` (dimensión + pos).
  - Mundo: `limbo_version`, `limbo_piezas` (qué piezas están colocadas y con qué hash), `arena_jefe` (pelea activa,
    fin del enfriamiento), altares (el estado ya vive en los bloques en Java; se mantiene así).
- Al cargar el mundo, el script migra el esquema si la versión guardada es antigua.
- **Actualizar el Limbo:** cada pieza tiene un hash. Si una versión nueva del add-on trae una pieza distinta, se vuelve
  a colocar solo esa pieza (los jugadores no pueden modificar el Limbo, así que no se pierde nada suyo;
  sí se rellenan de nuevo los cofres de esa pieza).
- Los identificadores de objetos, bloques y entidades **no cambian nunca** entre versiones.

## El Limbo

### Conversión (herramienta, se ejecuta en el PC del usuario)

1. Generar el Limbo con la versión Java: `./gradlew runServer`, mundo `run/limbo_test`, RCON 127.0.0.1:25576
   (contraseña `limbotest`). Forzar la generación completa (santuario + atalaya terminada) y cargar todos los chunks
   del recorrido.
2. **Caja del recorrido** (medida en el código): x −160…160, z −60…800, Y según lo medido (ver Restricciones 2).
   Incluye las cavernas naturales a 60–140 bloques del abismo donde destierra la Parca
   (`LimboSantuarioGenerator.buscarPuntoAleatorio`).
3. `tools/convertir_limbo.py` usa **Amulet** (amulet-core + PyMCTranslate) para leer el mundo Java, traducir bloques a
   Bedrock y escribir piezas `.mcstructure` de **64 × alto × 64**.
4. **Reducción de peso:**
   - Una pieza que sea entera de un solo bloque (roca maciza o aire) no se guarda; se apunta en un índice y el script
     la rellena con `fillBlocks`.
   - Cada pieza se recorta en vertical a la franja que no es maciza; lo de encima y debajo se rellena por script.
   - Objetivo: paquete `.mcaddon` < 100 MB y piezas en disco < 250 MB. Si no se alcanza, se avisa al usuario antes
     de seguir (podría volver a plantearse recortar).
5. La herramienta escribe `structures/limbo/index.json`: lista de piezas con posición, tamaño, hash y relleno.
6. Bloques sin equivalente en Bedrock: la herramienta lista los que encuentre y se elige un sustituto en una tabla
   (`tools/sustitutos.json`). Cofres: se conserva su tabla de botín (`limbo_fortaleza`) si Amulet la traduce;
   si no, el script la aplica al colocar la pieza.
7. Bloques del mod dentro del Limbo (si los hay) se traducen a `ancestralcraft:*`.

### Colocación en el mundo

- Empieza **sola la primera vez que el mundo carga con el add-on**, en segundo plano, sin esperar a que alguien sea
  desterrado. Avanza por baldosas de 10×10 chunks: crea una ticking area, espera a que los chunks carguen, coloca las
  piezas de esa baldosa con `world.structureManager.place`, la borra y pasa a la siguiente. Guarda el progreso tras
  cada pieza; si el servidor se cierra, sigue donde lo dejó.
- Ritmo limitado (pocas piezas por segundo) para que nadie note tirones.
- Mientras no esté terminado, la Parca **no destierra**: avisa con un mensaje ("El Limbo aún se está formando: 42 %")
  y desaparece. Así nadie llega a un Limbo a medias.
- Los operadores tienen `/scriptevent ancestralcraft:limbo estado|reconstruir|ir` para diagnóstico.
- La caja del recorrido se rodea con una capa de roca para que nada se vea "colgando" en el vacío del End.

### Reglas (port de `limbo/`)

Se aplican a todo jugador dentro de la caja del Limbo en el End:

- **No se rompen ni se ponen bloques** (`LimboBlockProtection`): se cancela con `beforeEvents.playerBreakBlock` y
  `beforeEvents.playerInteractWithBlock` (cubre colocar, cubos, mechero y TNT), que son estables.
- **Agua:** cada 2 s en el agua quita un corazón de vida máxima (`LimboEvents.revisarAgua`, espera 40 ticks).
- **Corazones perdidos** (`LimboHealthData`): base 20, mínimo 2, máximo 100 de vida, ±2 por corazón; se aplica con
  los grupos de `player.json`.
- **Salida:** bajar por el pozo del abismo (radio 7+1,5 alrededor de `ABISMO`, por debajo de `SUELO_Y − 28`
  desplazado) devuelve al jugador al Overworld, a su cama si es segura o al spawn del mundo. Sin daño de caída.
- **Límites:** salir de la caja → se devuelve al borde (equivale a `limitarCoordenadas`).
- **Mobs:** solo se permiten los del mod dentro de la caja; el resto se elimina cada segundo.
- **Apariciones de fantasmas:** se portan `intentarAparicionNatural` y `elegirTipo` (negro común; blanco, rojo y
  amarillo raros; en la fortaleza más rojos y amarillos; grupos de 2–3; máximo 8 cerca; zona segura sin
  apariciones). Se hace por script, no con `spawn_rules`, porque en el End no sirven los biomas.
- **Guardias de la atalaya** (`guardiasAtalaya`): un coloso por descansillo (máx. 4) y gárgolas dormidas en los
  posaderos (máx. 10).
- **Faro rosa** del santuario: partículas cada 10 ticks.
- **Altares** (`LimboAltares`): usar el sello correcto en su altar; con los cuatro, el muro falso tras el trono se
  derrumba. **Decisión mía:** el estado se guarda además en dynamic properties del mundo, y tras volver a colocar
  una pieza por actualización se reaplica (altares llenos, muro derrumbado), para no perder progreso.
- **Rescate de pozos** (`LimboRescate`): se simplifica. En Java talla escalones; en Bedrock, si un jugador lleva 20 s
  sin moverse más de 14 bloques y está en un sitio sin salida, se le lleva al punto de camino más cercano de una lista
  precalculada por la herramienta de conversión (`structures/limbo/caminos.json`).
- **Niebla:** niebla propia en el resource pack (`fog/limbo.json`), aplicada con `/fog push` al entrar y retirada
  al salir.

### Parca y destierro

- `ParcaInvocacion`: romper una cama fuera del Limbo invoca a la Parca a 3–6 bloques de la cama.
- Al golpear a un jugador, este se va al Limbo, a un punto aleatorio en roca natural a 60–140 bloques del abismo
  (los candidatos válidos se precalculan en la conversión: `structures/limbo/llegadas.json`). La Parca desaparece.
- Antes de teletransportar se guarda `punto_regreso`.

## Objetos y bloques (port de `item/`, `datagen/`)

| Objeto | En Bedrock |
|-|-|
| Armadura ancestral y del Limbo (8 piezas) | Ítems con `minecraft:wearable` y protección igual que en Java; textura de armadura en el resource pack. Vida extra (+1 / +2 por pieza) sumada en el cálculo de vida de `player.json`. Resistencia al empuje: si llevas el set completo, el script reduce el retroceso al recibir golpes. Dureza: se pierde. |
| Efecto del set del Limbo (`LimboArmorMixin`) | En `entityHurt`: si el atacante está en el Limbo y llevas las 4 piezas, se devuelve vida (evento *after*: no se puede reducir el daño antes) por la diferencia de daño que quitaba el mixin (mismo porcentaje). |
| Pico ancestral 3×3 | `playerBreakBlock` *after*: rompe los 8 bloques del plano según la cara mirada, respetando `Fortuna` y `Toque de seda` (botín con `dimension.runCommand("loot spawn … mine …")`, porque `getLootTableManager` es beta) y gasta durabilidad por bloque, como `PicoAncestralItem`. No rompe nada dentro del Limbo. |
| Bolsa ancestral | **Decisión del usuario (2026-12-02):** menú con botones al usarla, sin entidad a la vista. 27 casillas; no admite otras bolsas. El contenido se guarda como estructura de un barril, que se coloca y se quita en el mismo tick. Descartados tras probarlos en el juego: la entidad con inventario (no le convence) y un saco propio con `minecraft:storage_item` (en Bedrock 1.26.65 se vacía solo; el saco vanilla no). |
| Corazón rojo | Suma un corazón (máx. según `MAX_CORAZONES_GANADOS`). |
| Corazón amarillo | Absorción V durante 2 min. |
| Corazón del Limbo | Comida: al terminar de comerlo devuelve los corazones perdidos (`restaurarCorazones`). |
| Tótem del alma (`TotemAlmaMixin`) | **Decisión del usuario:** al ponerlo en la mano secundaria, el script lo cambia por un tótem de la inmortalidad vanilla marcado (lore y etiqueta propia) y guarda que es el del alma; al sacarlo de esa mano vuelve a ser el Tótem del Alma. Si salta (se detecta porque desaparece el tótem marcado y el jugador recibe los efectos), el script quita un corazón permanente y da 2 Esencias del Alma. En la mano se ve como un tótem normal; se acepta. |
| Esencias, sellos, ceniza, escama de hidra, piedra y lingote ancestral | Ítems simples. |
| Plantilla de mejora del Limbo | Plantilla de herrería; recetas `recipe_smithing_transform` (armadura ancestral → del Limbo con Escama de Hidra). |
| Bloque ancestral | Bloque propio. |
| Cabeza de hidra | Bloque con geometría propia, colocable, como trofeo. |
| Lore (`Descripciones`) | `ItemStack.setLore` al crear el ítem (receta, botín, comando) y en `itemUse`/al entrar al inventario si falta. |

- **Recetas:** las ~100 entradas de `ModRecipeProvider` pasan a JSON de Bedrock (`recipe_shaped`, `recipe_shapeless`,
  `recipe_furnace`, `recipe_smithing_transform`).
- **Botín de cofres vanilla** (`ModLoot`: ciudad antigua, cámaras de prueba, bastiones, ciudad del End, fortaleza):
  se sobrescriben esas tablas de Bedrock copiando la vanilla de la versión actual y añadiendo las entradas del mod
  con las mismas probabilidades.
- **Botín de mobs** (`ModEntityLootTableProvider`): `loot_tables/entities/*.json` de cada mob.
- **Tradeo:** granjero nivel 5, 18 esmeraldas → 3 Corazones del Limbo. Se sobrescribe la tabla de tradeo del granjero
  copiando la vanilla y añadiendo el tradeo.
- **Logros** (`advancement/`): **decisión del usuario:** no se portan. La versión de Bedrock no tiene logros
  ni mensajes que los sustituyan.
- **Pestaña creativa:** Bedrock no permite pestañas nuevas; los ítems van en un grupo propio
  (`ancestralcraft:objetos`) dentro de las categorías vanilla (Equipamiento / Objetos).

## Mobs (port de `entity/`)

Cada mob: archivo de entidad en el behavior pack (vida, daño, velocidad, rango de seguimiento, resistencia al
empuje según `createAttributes`), modelo y animaciones exportados desde `blockbench/*.bbmodel` a formato Bedrock
(MCP de Blockbench), render controller y textura en el resource pack. El coloso usa el modelo del caballero
espectral con `minecraft:scale` 2.

- **Fantasmas** (negro, blanco, rojo, amarillo): mismas cifras. Cada tipo conserva su ataque especial de Java (se
  revisa uno a uno en `FantasmaBaseEntity` y sus subclases). Fuera del Limbo aparecen en Soul Sand Valley y Deep Dark
  con `spawn_rules` (peso 15, grupos de 1).
- **Parca:** ver Limbo.
- **Caballero espectral, coloso:** guardias de la atalaya.
- **Gárgola:** duerme en su posadero (quieta, inmune hasta que se acerca un jugador), luego vuela y ataca.
- **Hidra** (`entity/hidra/`, spec `2026-11-08-hidra-jefe-design.md`): se mantiene el diseño aprobado.
  - Cuerpo (500 de vida, barra de jefe con `minecraft:boss`) y **8 cabezas como entidades separadas**
    (`ancestralcraft:hidra_cabeza`, 60 de vida cada una). El script las coloca cada tick en la punta de su cuello
    (`GeometriaHidra`), las une a la hidra con una etiqueta de id y las elimina con ella.
  - Muñones que se queman con fuego o llama, cabezas que renacen si no se queman, 3 fases, vuelo, aliento, bolas
    (`BolaAlientoHidra` como proyectil propio) y coletazo. La lógica de `AtaquesHidra`/`EstadoCabezas` pasa a TS.
  - Arena (`LimboArenaJefe`): pisar la obsidiana llorosa central inicia la pelea; barrotes en la llegada; si no queda
    nadie vivo dentro 30 s, se va sin botín; 10 min de enfriamiento; estado en dynamic properties.
  - Cuello: en Java se anima por código; en Bedrock se usan animaciones de huesos con variables Molang que el script
    actualiza (`entity.setProperty` con propiedades de entidad estables) para orientar cada cuello. Hay un máximo de
    propiedades por entidad: si no caben dos ángulos por cuello, se reduce la geometría de `GeometriaHidra`.

## Pruebas

- **Mundo de prueba de Bedrock** en el PC del usuario (Bedrock para Windows), con el add-on cargado desde
  `development_behavior_packs`/`development_resource_packs`.
- **Lista de comprobación por partes** (`bedrock/PRUEBAS.md`): cada objeto, receta, mob y regla del Limbo con
  el paso a seguir y lo esperado. Se marca a mano.
- Partes de lógica pura en TS (cálculo de vida, elección de fantasma, geometría de la hidra, índice de piezas)
  con pruebas unitarias (vitest) que no necesitan el juego.
- Prueba del Limbo: colocación completa desde cero, cierre del mundo a medias y reanudación, y actualización de una
  pieza con un hash nuevo.
- Antes de darlo por bueno: subir el `.mcaddon` a un Realm o a un mundo compartido y entrar con un segundo jugador.

## Lo que queda para quien lo construya

- Medir el Y real del recorrido y fijar el desplazamiento (o pasar al plan B).
- Elegir los sustitutos de bloques sin equivalente.
- El detalle de los ataques especiales de cada fantasma y de la Hidra, tomado del código Java.
- Orden de trabajo y troceo en fases del plan.

## Riesgos

- **Dragón del End:** comprobado el 2026-12-01 (prueba E1, mundo nuevo sin haber entrado al End): teletransportar
  al End lejano **no** inicia la pelea del dragón. El Limbo va al End.
- **Peso del paquete** con el recorrido completo: si tras la reducción supera lo razonable, se vuelve a hablar con
  el usuario.
- **Bolsa:** si el barril temporal o la estructura fallaran en algún sitio, la bolsa avisa y no mueve nada.
- **Logros de Xbox:** Bedrock desactiva los logros de Xbox, para siempre, en cualquier mundo con un pack de
  comportamiento (y al activar trucos); solo se libran los add-ons del Marketplace. El usuario no quiere que se
  desactiven, pero no tiene arreglo: instalar el add-on en un mundo deja ese mundo sin logros de Xbox.
- **Conflicto con otros add-ons** que sobrescriban `player.json` o las tablas vanilla de botín y tradeo.
