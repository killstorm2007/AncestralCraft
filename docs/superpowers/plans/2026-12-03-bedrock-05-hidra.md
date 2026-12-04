# Hidra del Limbo en Bedrock (plan 5): plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (o subagent-driven-development) to implement this plan task-by-task. Los pasos usan casillas (`- [ ]`).

**Goal:** la pelea contra la Hidra del Limbo en la cima de la atalaya, como en Java, jugable con amigos.

**Architecture:** el cuerpo y las 8 cabezas son entidades; toda la lógica (cabezas, fases, ataques, arena) va en Script API, con las reglas puras separadas y probadas. La vida «de verdad» (500 el cuerpo, 60 cada cabeza) la lleva el script; la barra de vida del juego solo la refleja.

**Tech Stack:** TypeScript, `@minecraft/server` 2.11.0, Vitest, generadores en Python (`tools/`).

**Spec:** `docs/superpowers/specs/2026-12-01-port-bedrock-design.md`; la referencia de comportamiento es el Java del commit `d54ae51` (`entity/hidra/*`, `limbo/LimboArenaJefe.java`).

## Global Constraints

- Todo en `bedrock/`; no se toca `src/`. Sin experimentos ni módulos beta.
- Commit solo cuando el usuario lo pida (sustituye los pasos de commit). Sin push.
- Textos traducibles con `t()`/`msg()` de `scripts/textos.ts`.
- Coordenadas Java; centro de la arena `(0.5, 233, 690.5)`; convertir con `aEnd`/`aJava`.
- `npm test` en verde al cerrar cada tarea.
- Versión final 0.7.0.

## Review Focus

1. Salir del mundo o descargarse la zona a media pelea: al volver no quedan barrotes cerrados, ni cabezas sueltas, ni dos hidras (tarea 4).
2. Un golpe enorme (espada encantada, crítico) no mata la entidad por fuera de la vida del script (tarea 2).
3. Todos los jugadores mueren: a los 30 s se retira y se abren los barrotes (tarea 4).
4. Creativo y espectador no cuentan para la dificultad ni son atacados (tareas 1 y 3).
5. Un golpe a una cabeza cortada o quemada, o fuego sobre una cabeza viva, no hace nada (tarea 1).

## Ficheros

| Fichero | Responsabilidad |
|---|---|
| `scripts/hidra/reglasHidra.ts` | puro: cabezas, escalado, fases, daño |
| `scripts/hidra/reglasAtaques.ts` | puro: qué ataque toca |
| `scripts/hidra/hidra.ts` | entidades, golpes, fuego, muerte y botín |
| `scripts/hidra/ataques.ts` | movimiento y ataques |
| `scripts/hidra/arena.ts` + `reglasArena.ts` | invocar, barrotes, retirada, enfriamiento |
| `tools/generar_hidra.py` | modelo, animaciones, textura, sonidos, trofeo |

---

### Task 1: Reglas de las cabezas

**Files:** crear `scripts/hidra/reglasHidra.ts`, `tests/hidra.test.ts`.

**Produces:**
- `type Estado = "viva" | "munon" | "quemada"`; `interface Hidra { vida: number; cabezas: { vida: number; estado: Estado; espera: number }[]; jugadores: number }`; `nueva(): Hidra`
- `escalaCuerpo(n)`, `escalaCabeza(n)`, `fase(vida): 1|2|3`
- `danarCuerpo(h, dano): void` (aplica `(1 - 0.1·vivas)/escalaCuerpo`)
- `danarCabeza(h, i, dano, espada: "ancestral"|"limbo"|undefined): "nada"|"herida"|"cortada"|"quemada"`
- `quemar(h, i): boolean`; `pasar(h, ticks): number[]` (índices renacidos, ya curados)
- `contar(h, presentes): void`

- [ ] Pruebas que fallan primero:

```ts
test("escalado como en Java", () => {
  expect([escalaCuerpo(1), escalaCuerpo(6), escalaCuerpo(9)]).toEqual([1, 4, 4]);
  expect(escalaCabeza(6)).toBeCloseTo(2.5);
});
test("cada cabeza viva protege un 10 %", () => {
  const h = nueva(); danarCuerpo(h, 100); expect(h.vida).toBeCloseTo(480);
});
test("cortar, renacer y quemar", () => {
  const h = nueva();
  expect(danarCabeza(h, 0, 30, "ancestral")).toBe("cortada");   // doble daño: 60
  expect(danarCabeza(h, 0, 99, undefined)).toBe("nada");
  h.vida = 100;
  expect(pasar(h, 200)).toEqual([0]);
  expect(h.vida).toBe(140);                                      // cura 40 fija
  expect(quemar(h, 0)).toBe(false);                              // viva: no arde
  expect(danarCabeza(h, 1, 30, "limbo")).toBe("quemada");
});
test("fases y máximo de jugadores que no baja", () => {
  expect([fase(301), fase(300), fase(125)]).toEqual([1, 2, 3]);
  const h = nueva(); contar(h, 4); contar(h, 1); expect(h.jugadores).toBe(4);
});
```

- [ ] Implementar. Valores: cuerpo 500, cabeza 60, curación 40 (nunca por encima de 500, **sin** dividir por la escala), muñón 200 ticks (120 en fase 3), escala 1+0.6·(n−1) y 1+0.3·(n−1), n entre 1 y 6.
- [ ] `npm test`.

### Task 2: Modelo, cuerpo, cabezas, golpes y botín

**Files:** crear `tools/generar_hidra.py`, `tools/test_generar_hidra.py`, `scripts/hidra/hidra.ts`; modificar `package.json` (`generar:hidra` después de `generar:mobs`), `scripts/main.ts`.

**Consumes:** tarea 1. **Produces:** entidades `ancestralcraft:hidra` (5×6), `ancestralcraft:hidra_cabeza` (1.6×1.6); propiedades `ancestralcraft:cortadas_a` y `_b` (4 bits cada una), `ancestralcraft:ataque`, `ancestralcraft:volando`; `invocar(pos): Entity`, `estadoDe(e): Hidra`, `golpearCabeza(...)`, `alMorir(f)`.

- [ ] Prueba del generador: existe geometría con las 8 cabezas como huesos, las 9 animaciones de `HidraAnimations.java`, el render controller oculta la cabeza `i` según su bit, y los `.ogg` de `sounds/hidra` y `sounds/musica` quedan en `sound_definitions.json`.
- [ ] Implementar el generador reutilizando `bbmodel` y `referencia_java` como `generar_mobs.py`; posiciones de las cabezas: tabla `REPOSO` de `GeometriaHidra.java`.
- [ ] Cuerpo y cabezas con vida de juego 10000. En `entityHurt`, restar en las reglas y **fijar** la vida del cuerpo a `vida·20` y rellenar la de la cabeza; muerte solo cuando la vida de las reglas llega a 0. Fuego y caída no dañan al cuerpo.
- [ ] Quemar muñón: mechero o carga ígnea al interactuar, flecha en llamas, arma con Aspecto Ígneo.
- [ ] Guardar `Hidra` en una propiedad dinámica; las cabezas se recrean al cargar y las huérfanas se borran. Añadir `hidra*` a lo que no limpia `zona.ts` y a la reducción del 30 % de la armadura del Limbo.
- [ ] Botín en el centro de la arena: `escama_hidra` 6–10 + cabezas quemadas, 1 `cabeza_hidra`, 3000 de experiencia.
- [ ] Barra de jefe (`minecraft:boss`, alcance 100). `npm test`.

### Task 3: Ataques y fases

**Files:** crear `scripts/hidra/reglasAtaques.ts`, `scripts/hidra/ataques.ts`; ampliar `tests/hidra.test.ts` y `generar_hidra.py` (entidad `ancestralcraft:bola_hidra`).

**Produces:** `elegir(s: { fase, borde, cabezaCerca, esperas }): "garra"|"mordida"|"cono"|"coletazo"|undefined`.

- [ ] Pruebas: en fase 1 con `borde` 3 sale garra; cono solo si 5 < `borde` < 16 y `cabezaCerca` ≤ 8; coletazo solo en fase 3; sin esperas cumplidas, nada.
- [ ] Implementar con las constantes de `AtaquesHidra.java`: daños 27/15/6/24/20; esperas 40/30/120/160 ticks; cono 60 ticks con pulso cada 10 y Lentitud II 3 s; fase 2: 200 ticks volando en círculo (radio 64, altura cima+14) con una bola cada 30 y picado final, 160 en el suelo; nube de la bola 100 ticks, radio 3, 4.5 de daño por segundo; fase 3: 30 % más rápida y todas las cabezas en el cono.
- [ ] Movimiento por `teleport` desde el script (suelo y vuelo); regresar al centro si se aleja más de 82 o baja de cima−12.
- [ ] Solo ataca a jugadores en supervivencia o aventura dentro de la arena. `npm test`.

### Task 4: Arena

**Files:** crear `scripts/hidra/arena.ts`, `reglasArena.ts`; ampliar pruebas.

**Produces:** `pisaSello(p): boolean`, `enArena(p): boolean`, `enLlegada(dx, dz): boolean`; `/scriptevent ancestralcraft:hidra iniciar|reiniciar` (operadores).

- [ ] Pruebas: sello a ≤1.5 del centro y Y=233; arena radio 92 y Y de 221 a 293; `enLlegada` igual que `LimboAtalayaGenerator.enLlegada` (radios 16 y 21.5, ventana 1.4).
- [ ] Implementar: aparece 30 bloques arriba; barrotes en cima−1..cima+1 solo sobre aire; retirada a los 600 ticks sin jugadores; 10 minutos de enfriamiento tras morir; estado en propiedad del mundo; si la hidra falta 100 ticks con la zona cargada, reiniciar.
- [ ] Contar jugadores cada 20 ticks (`contar`). Sin fantasmas ni guardias en la arena durante la pelea. Música `ancestralcraft:musica.hidra` a quien esté dentro. `npm test`.

### Task 5: Trofeo, espadas, Códice y entrega

**Files:** modificar `datos/objetos.json` (o bloque propio en `generar_hidra.py`), `scripts/espadas/espadas.ts`, `scripts/libros/*`, `PRUEBAS.md`, `README.md`, versiones.

- [ ] Bloque `ancestralcraft:cabeza_hidra` con 4 orientaciones y su descripción de `datos/lore.json`; prueba en el generador.
- [ ] Tajo y cabezas espectrales aplican doble daño a las cabezas (`danoACabeza`) y la del Limbo quema.
- [ ] «Tu camino»: `limbo/cazador_hidras` se marca a todos los que estaban en la arena al morir la Hidra (en Java solo a quien la remata). Prueba en `java2.test.ts`.
- [ ] Versión 0.7.0, `npm run instalar && npm run empaquetar && npm test`, sección de pruebas en el juego.

## Diferencias previstas con Java

- Las cabezas no giran una a una para mirarte; el balanceo es una animación fija.
- Sin oscurecer el cielo ni niebla propia de la barra de jefe.
- La armadura de 10 del cuerpo se aplica como una reducción fija en las reglas, calibrada en la tarea 2.
- El marcado de «Cazador de hidras» alcanza a todo el grupo.
