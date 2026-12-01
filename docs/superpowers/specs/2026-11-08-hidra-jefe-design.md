# Jefe de la atalaya: la Hidra del Limbo

Fecha: 2026-11-08 · Estado: diseño aprobado por partes, pendiente de revisión del documento

## Objetivo

Un jefe final para la arena de la cima de la atalaya del Limbo (centro de obsidiana llorosa en `(0, 232, 690)`, radio 22).
Debe ser una pelea larga y reconocible como "hidra": cortar cabezas y quemar los muñones antes de que renazcan.

## Lo que pidió el usuario

- Hidra de escamas azules y negras, 8 cabezas, alas.
- Ataca cuerpo a cuerpo con garras y con aliento a distancia; puede volar; se regenera.
- Regeneración: **cabezas que renacen** si no se queman los muñones.
- Aparición: **al pisar el centro de la arena**.
- Botín: mucha XP, **Escama de Hidra** (nuevo material de mejora a la armadura del Limbo) y **una cabeza como trofeo**.
- Cabezas como **zonas de golpe individuales** (opción A).
- **3 fases**, y el daño de todos los ataques ×1,5 sobre la primera propuesta.
- Modelo más grande, con alas y cabezas imponentes (boceto 3 aprobado).

## Supuestos (corregibles)

- La Escama sustituye a la **Ceniza de Alma** en la receta de herrería (el usuario dijo "esencia del alma"; la mejora usa hoy Ceniza de Alma). La Ceniza de Alma sigue sirviendo para los sellos.
- La cabeza trofeo es un **bloque colocable** (como la cabeza de dragón), no un casco.
- Multijugador: la pelea admite varios jugadores; el combate se ajusta al más cercano.

## 1. Pelea

### Inicio y cierre de la arena
- Pisar la obsidiana llorosa central (sin hidra viva y sin enfriamiento) inicia la pelea:
  rugido, la hidra baja volando desde ~30 bloques sobre la arena, aparece la barra de jefe (azul, con niebla).
- La llegada de la escalera espiral a la arena se cierra con **barrotes de hierro** mientras dure la pelea.
- Si no queda ningún jugador vivo dentro de la arena durante 30 s seguidos, la hidra se va volando (se elimina sin botín), los barrotes se retiran y la arena queda lista de nuevo.
- Tras matarla, la arena tiene **10 minutos de enfriamiento** antes de poder invocarla otra vez.
- El estado (pelea activa, fin del enfriamiento) se guarda en los datos del mundo y sobrevive a reinicios.

### Vida y cabezas
- Cuerpo: **500** de vida (la barra de jefe muestra esta vida).
- Cada cabeza: **60** de vida propia, con su propia zona de golpe que sigue la posición de su cuello.
- Cada cabeza viva quita un **10 %** del daño que recibe el cuerpo (8 cabezas = el cuerpo recibe solo el 20 %).
- Al llegar a 0, la cabeza cae y deja un **muñón ardiente**:
  - **10 s** para quemarlo (**6 s** en fase 3).
  - Se quema golpeándolo con: arma con Aspecto Ígneo, flecha en llamas, mechero o carga de fuego (uso sobre el muñón).
  - Quemado → la cabeza queda muerta para siempre en esta pelea y suelta 1 Escama de Hidra al final.
  - No quemado a tiempo → la cabeza renace con vida completa y el cuerpo se cura **40**.
- Las cabezas no pueden morir todas antes que el cuerpo: si quedan 0 cabezas, el cuerpo recibe el 100 % del daño.

### Ataques (daño ya multiplicado ×1,5)
| Ataque | Daño | Notas |
|---|---|---|
| Garras | 27 | Cuerpo a cuerpo, empuje fuerte |
| Mordida | 15 | Cabezas vivas cercanas al objetivo |
| Aliento en cono | 6 cada 0,5 s | Cono de ~8 bloques, llamas azules del alma, aplica Lentitud II |
| Bola de aliento | 4,5 por segundo en la nube | Proyectil; al impactar deja una nube azul ~5 s, radio 3 |
| Picado (fase 2) | 24 | Al caer volando sobre el jugador |
| Coletazo (fase 3) | 20 | Círculo de 6 bloques cada 8 s, lanza al jugador por el aire |

El aliento sale de 1 a 3 cabezas vivas (las que miran al jugador). Sin cabezas vivas no hay aliento ni mordida.

### Fases (por vida del cuerpo)
1. **100 %–60 %** — En el suelo: garras, mordidas, aliento en cono.
2. **60 %–25 %** — Alterna: vuela en círculos sobre la arena lanzando bolas de aliento (~10 s) y baja en picado; en el suelo pelea unos segundos y repite.
3. **< 25 %, furia** — Ruge, se envuelve en llamas azules, ya no vuela, +30 % velocidad, todas las cabezas vivas usan el cono a la vez, coletazo cada 8 s, muñones de 6 s.

### Botín
- 3000 de experiencia.
- 6–10 **Escamas de Hidra** + 1 por cada cabeza quemada.
- 1 **Cabeza de Hidra** (bloque trofeo).
- Todo cae en el centro de la arena.

## 2. Modelo y presentación

- Boceto aprobado: `blockbench/hidra_boceto.bbmodel` (generado por `blockbench/hidra_boceto.py`) (51 grupos, ~240 cubos). Se copia a `blockbench/hidra.bbmodel` **sin** el grupo `referencia_jugador`.
- El modelo está a 1/3 de escala: el renderer lo dibuja **×3** (cuerpo ~8 bloques de largo, ~7 de alto hasta el lomo, alas >25 bloques de envergadura).
- Grupos: `cuerpo`, 4 patas (`pata_del/tra_der/izq`), `ala_der/izq`, `cola`→`cola_b`→`cola_c`, y por cada cabeza `n` = 1..8: `cuello_n_a`→`b`→`c`→`d`→`cabeza_n`.
- Textura 256×256: escamas azul oscuro y negro, vientre y membranas más claras, ojos cian brillantes, cuernos y dientes hueso.
- Animaciones (Blockbench → `HidraAnimations`): reposo (cuellos ondulando), caminar, volar, garrazo, mordida, aliento, coletazo, rugido, muerte.
- Estado visual por cabeza: viva (visible), muñón (cuello hasta el segmento `d`, cabeza oculta, partículas de fuego azul), quemada (muñón oscuro, sin fuego). Se controla con `visible` de las partes en `setupAnim`.
- Fase 3: partículas de llamas del alma alrededor del cuerpo.

## 3. Construcción

| Unidad | Responsabilidad |
|---|---|
| `HidraEntity` | Vida del cuerpo, fases, selección y ejecución de ataques, vuelo, barra de jefe, estado de las 8 cabezas, botín. |
| `HidraCabeza` (parte, como `EnderDragonPart`) | Zona de golpe de cada cabeza; enruta el daño a su cabeza y detecta fuego para quemar muñones. |
| `EstadoCabezas` | Estado y temporizadores de las 8 cabezas (viva/vida, muñón/tiempo, quemada). Sincronizado al cliente con un entero de bits por estado. |
| `BolaAlientoHidra` | Proyectil del aliento a distancia; crea la nube al impactar. |
| `LimboArenaJefe` | Detección del centro, barrotes, enfriamiento y retirada; datos guardados en el mundo. Se llama desde `LimboEvents` cada tick como los guardias. Incluye el comando de depuración `/ancestralcraft hidra iniciar|reiniciar` (solo operadores). |
| Cliente | `HidraModel`, `HidraAnimations`, `HidraRenderState`, `HidraRenderer` (escala ×3), capa en `ModEntityModelLayers`. |
| Objetos | `ESCAMA_HIDRA` (objeto), `CABEZA_HIDRA` (bloque + objeto, modelo propio), texturas, nombres, `Descripciones`, pestaña creativa. |
| Recetas | `smithingLimbo` usa `ESCAMA_HIDRA` en vez de `CENIZA_ALMA`; actualizar descripciones de la armadura, la plantilla y la Ceniza de Alma. |

Reglas existentes a respetar:
- `LimboEvents.esFantasmaPermitido` debe permitir la hidra (si no, la limpieza de mobs la borra).
- Los fantasmas y guardias no deben aparecer dentro de la arena durante la pelea.

## 4. Pruebas

En el servidor de prueba (RCON):
- Iniciar la pelea con un comando de depuración `/ancestralcraft hidra iniciar` (no hay jugador real en el servidor de prueba que pise el centro) y con `summon`.
- Comprobar: barra de jefe, cambio de fase al bajar la vida con `/damage`, caída de una cabeza al dañar su parte, renacimiento a los 10 s con curación de 40, muñón quemado con daño de fuego, botín al morir, barrotes y enfriamiento, retirada si no hay jugadores.

En el cliente: carga del modelo y la textura sin errores.

Sin verificar sin jugar: sensación del combate, dificultad, legibilidad de las cabezas en movimiento.

## Fuera de alcance

- Música propia del jefe.
- Equipo crafteado con escamas más allá de la mejora de armadura.
- Logros/avances.
