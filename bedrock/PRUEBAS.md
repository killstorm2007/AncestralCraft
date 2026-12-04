# Pruebas dentro del juego

Mundo de prueba: **"AncestralCraft pruebas"**, creado en Bedrock para Windows, modo creativo, **trucos activados**,
con los packs de desarrollo **AncestralCraft** activados (instalar antes con `npm run instalar`).
Marca cada prueba con [x] y anota lo que veas si algo no coincide.

## Base

- [x] **B1** · Entra al mundo.
  Esperado: en el chat sale `AncestralCraft cargado (v0.3.0)` y no aparece ningún aviso rojo de error de script.

## End lejano (decide dónde va el Limbo)

Haz estas pruebas en un **mundo nuevo** en el que nadie haya entrado nunca al End.

- [x] **E1** · Escribe `/scriptevent ancestralcraft:prueba_end`.
  Esperado: "Cargando el End lejano...", luego apareces de pie en una plataforma de obsidiana en 150000, 100, 150000.
  Anota: ¿aparece la barra de vida del dragón? ¿algún mensaje o sonido raro? ¿se ven islas alrededor?
  ¿al andar o mirar alrededor tiembla la imagen?
- [x] **E2** · Escribe `/scriptevent ancestralcraft:prueba_end volver` (vuelves al spawn) y repite E1.
  Esperado: funciona igual.
- [x] **E3** · Escribe `/scriptevent ancestralcraft:prueba_end dejar_area` y luego `/tickingarea list all-dimensions`:
  aparece `ac_prueba_e3`. Sal del mundo, vuelve a entrar y repite `/tickingarea list all-dimensions`.
  Esperado: ya no aparece ninguna área que empiece por `ac_`.

Resultado: si en E1 empieza la pelea del dragón o la imagen tiembla, el Limbo irá al Overworld lejano (plan B).

## Estado guardado

- [ ] **S1** · Escribe `/scriptevent ancestralcraft:estado`.
  Esperado: `esquema mundo 1, jugador 1`.

## Vida máxima (modo supervivencia: `/gamemode s`)

- [x] **V1** · `/scriptevent ancestralcraft:vida ver` → `vida máxima 20 (real 20)`. **Si el número de "real" no sigue
  al calculado en los pasos siguientes, Bedrock ignora la vida de `player.json`: avísame antes de seguir.** Luego `… vida ganar` tres veces → 26
  (13 corazones en la barra). Luego `… vida perder` dos veces → 22.
- [x] **V2** · Con la vida a medias (déjate caer), `… vida perder`: la vida actual no sube.
  Con la vida a medias, `… vida ganar`: la vida se llena hasta el nuevo máximo (como en Java).
- [x] **V3** · Con 26 de máximo, `/kill @s` y reaparece → sigue siendo 26 y con la vida llena (13 corazones).
- [x] **V4** · `… vida restaurar` → vida máxima 20 y vida actual 20 (como en Java: también quita los ganados).
- [x] **V5** · Sal del mundo y vuelve a entrar → la vida máxima se mantiene.

## Objetos (plan 2)

Antes de nada: abre el **registro de contenido** (Ajustes → Creador → activar "Registro de contenido") y anota cualquier error que salga al entrar.

- [x] **O1** · En creativo, busca "ancestral" y "limbo": salen los 29 objetos y el Bloque Ancestral, cada uno con su textura y su nombre en español. Ninguno sale como "item.ancestralcraft…" ni con textura de cuadros morados. Están en los grupos "Equipo ancestral" y "Objetos ancestrales".
- [ ] **O2** · Ponte las 4 piezas Ancestrales y luego las 4 del Limbo: se ven en el cuerpo (de frente y de espaldas). Anota cuánta armadura marca la barra.
- [ ] **O3** · En supervivencia con las 4 Ancestrales, deja que te golpee un zombi: casi no te empuja. `/scriptevent ancestralcraft:vida ver` → vida máxima 24 (real 24).
- [x] **O4** · Coloca el Bloque Ancestral, pícalo y recógelo. Explota TNT pegada a él → no se rompe. Empújalo con un pistón → no se mueve. — Verificado por el usuario (2026-12-03): no se rompe con explosiones ni se mueve

## Recetas (plan 2)

- [x] **R1** · En la mesa de trabajo se pueden fabricar: Lingote Ancestral, Bloque Ancestral, Bolsa Ancestral, los 4 sellos, Tótem del Alma, Corazón Amarillo, Ceniza del Alma y Plantilla del Limbo (mira las recetas en el libro de recetas).
- [x] **R2** · En la mesa de herrería: botas de netherita encantadas + plantilla de mejora de netherita + Lingote Ancestral → Botas Ancestrales **con los mismos encantamientos**. Botas Ancestrales + Plantilla del Limbo + Escama de Hidra → Botas del Limbo. Pico de **diamante** + plantilla de mejora de netherita + Lingote Ancestral → Pico Ancestral (en Bedrock la herrería no acepta el pico de netherita).

## Descripciones (plan 2)

- [x] **D1** · Coge de creativo 5 objetos distintos (una armadura, el pico, un corazón, un sello, la bolsa) y fabrica 1 Lingote Ancestral: al pasar el ratón por encima, todos muestran su descripción con colores. Anota si algún símbolo (❤, •, ⚠, ×) sale como un cuadrado.

## Corazones (plan 2) — modo supervivencia

- [x] **C1** · Con 20 de vida máxima, usa un Corazón Rojo → 22 y se gasta uno (suena un eructo). Con 40 corazones ganados (repite `… vida ganar` hasta que no suba), usar otro → no se gasta. — Verificado por el usuario (2026-12-03): los corazones suben y bajan bien
- [ ] **C2** · Come un Corazón Amarillo → Absorción V (10 corazones amarillos) durante 2 minutos.
- [x] **C3** · Con corazones perdidos (`… vida perder` ×3), come un Corazón del Limbo → vida máxima 20 y vida 20. — Verificado por el usuario (2026-12-03)

## Tótem del Alma (plan 2) — modo supervivencia

- [x] **T1** · Pon el Tótem del Alma en la mano secundaria (ahora sí se deja) → se ve como un tótem normal llamado "Tótem del Alma".
- [x] **T2** · Con él puesto, `/damage @s 100` → no mueres, ves la animación del tótem, pierdes 1 corazón de vida máxima y recibes 2 Esencias del Alma.
- [x] **T3** · Ponlo en la mano secundaria y pásalo a la mochila → vuelve a ser Tótem del Alma. Ponlo otra vez y suéltalo al suelo con Q → en el suelo es Tótem del Alma.
- [x] **T4** · Un tótem normal (sin marcar) en la mano secundaria funciona como siempre, sin quitar corazones.

## Pico Ancestral (plan 2) — modo supervivencia

- [x] **P1** · Pica piedra de frente, en el suelo y en el techo → hueco de 3×3 en el plano correcto. Agachado → solo 1 bloque. — Verificado por el usuario (2026-12-03): el pico funciona
- [ ] **P2** · Con Fortuna III sobre una pared de mena de diamante → varios diamantes por mena. Con Toque de seda → suelta las menas tal cual.
- [ ] **P3** · Pon un cofre lleno al lado del bloque que picas → el cofre sigue en su sitio y con todo dentro.
- [ ] **P4** · Mira la durabilidad: baja 9 por golpe en piedra (menos con Irrompibilidad III).

## Bolsa Ancestral (plan 2) — menú con botones

- [ ] **BO1** · Con 2 casillas libres, `/scriptevent ancestralcraft:prueba_bolsa` → todo BIEN y "La Bolsa funciona".
- [x] **BO2** · Usa la bolsa: sale un menú. "Guardar objetos..." guarda una pila o todo menos la barra rápida; pulsar un objeto lo saca. Los nombres se leen bien.
- [ ] **BO3** · Guarda una caja de shulker llena y un libro escrito, sal del mundo, vuelve a entrar y sácalos → salen igual.
- [ ] **BO4** · Usa la bolsa en el Nether, en el End y dentro de una cueva → funciona y no aparece ningún barril.
- [x] **BO5** · Dos bolsas tienen contenidos distintos, y una bolsa no sale en la lista de guardar. — Verificado por el usuario (2026-12-03): inventarios separados

## Botín y tradeo (plan 2)

- [x] **L1** · Repite unas 20 veces `/loot spawn ~ ~ ~ loot "chests/end_city_treasure"` → de vez en cuando aparecen Corazones Rojos, Amarillos y Piedras Ancestrales junto al botín normal.
- [x] **L2** · Un granjero maestro (cambia su nivel comerciando, o pon uno con `/summon villager_v2` y sube su nivel) ofrece 18 esmeraldas → 3 Corazones del Limbo.

## Actualización (plan 2)

- [ ] **B2** · En un mundo donde ya probaste la versión 0.1.0 (con corazones ganados o perdidos), entra con la 0.2.0: el mensaje dice v0.2.0 y `… vida ver` muestra los mismos corazones que antes.

## Mobs (plan 3)

Los 8 tienen huevo en el menú creativo ("Huevo generador de…"). La dificultad no puede ser Pacífica.

- [ ] **MA** · Primero esta: en un sitio llano, `/scriptevent ancestralcraft:prueba_mobs` → aparecen de uno en uno delante de ti, todo sale BIEN y termina con "Los mobs funcionan".
- [x] **M1** · Los 4 fantasmas: se ven con su textura, flotan, ondean la cola, te miran, atacan con animación y suenan. — Verificado por el usuario (2026-12-03): se ven bien, persiguen, atacan y usan sus habilidades
- [ ] **M2** · En supervivencia te persiguen y en creativo no. Tíralos desde alto: no reciben daño.
- [ ] **M3** · `/loot spawn ~ ~ ~ loot "entities/fantasma_rojo"` unas 20 veces → cerca de 5 esencias rojas. En el Valle de Almas aparecen solos, de uno en uno.
- [ ] **M4** · Con la armadura del Limbo, el golpe del fantasma amarillo quita casi lo mismo que sin ella.
- [x] **M5** · Cada golpe del fantasma negro te quita un corazón de vida máxima; el del blanco te ralentiza 3 segundos. — Verificado por el usuario (2026-12-03): se ven bien, persiguen, atacan y usan sus habilidades
- [x] **K1** · Caballero espectral: se mueven la capa y la alabarda, se oyen sus pasos y golpea con animación. — Verificado por el usuario (2026-12-03): se ven bien, persiguen, atacan y usan sus habilidades
- [x] **K2** · Coloso: el doble de grande, se le puede golpear también en la cabeza, sube bloques sin saltar y sus golpes dan hambre, lentitud o debilidad. — Verificado por el usuario (2026-12-03): se ven bien, persiguen, atacan y usan sus habilidades
- [x] **G1** · Gárgola: duerme como una estatua. En supervivencia, a unos 9 bloques despierta, vuela hacia ti y ataca en picado. — Verificado por el usuario (2026-12-03): se ven bien, persiguen, atacan y usan sus habilidades
- [ ] **G2** · Golpéala dormida (con arco, de lejos): despierta y va a por ti.
- [ ] **G3** · Aléjate más de 30 bloques: vuelve a su sitio y se duerme. Sal del mundo mientras vuela y vuelve a entrar: acaba volviendo.
- [ ] **X1** · En supervivencia, rompe una cama: aparece una sola Parca a pocos bloques, con almas, sonido y un mensaje.
- [x] **X2** · Su tajo se ve antes del daño y se puede esquivar. Si te da, sale un mensaje y desaparece. — Verificado por el usuario (2026-12-03): se ven bien, persiguen, atacan y usan sus habilidades
- [ ] **X3** · En Pacífico, o con la cama encerrada en un hueco pequeño, no aparece nada.

## Limbo (plan 4)

Usa un mundo de prueba, en dificultad distinta de Pacífico. Haz **LP** antes que nada.

- [ ] **LP** · `/scriptevent ancestralcraft:prueba_paleta` en creativo, en un sitio despejado → "La paleta es válida" y aparece delante un trozo de la arena.
- [x] **LF1** · Al entrar, el Limbo se forma solo. `/scriptevent ancestralcraft:limbo estado` sube. Apunta cuánto tarda y si hay tirones. — Verificado por el usuario (2026-12-03): se genera correctamente
- [ ] **LF2** · Sal a la mitad y vuelve a entrar → sigue donde iba. Al 100 %, `/tickingarea list all-dimensions` no muestra ninguna `ac_`.
- [ ] **LF3** · `… limbo ir` y recorre: arena, corredor, abismo, fortaleza, lago y atalaya. Sin huecos, agua colgando ni bloques raros.
- [ ] **LR1** · En supervivencia no puedes romper, poner bloques, usar cubos ni mechero.
- [ ] **LR2** · En el agua pierdes un corazón máximo cada 2 s.
- [ ] **LR3** · Salta al pozo del abismo → apareces en tu cama (o en el punto de aparición), sin daño, con "Has escapado del Limbo.". Repítelo con la cama destruida.
- [ ] **LR4** · Hay niebla oscura y faro rosa; al salir o morir la niebla desaparece. Un zombi invocado dentro se esfuma.
- [ ] **LD1** · Rompe una cama fuera: la Parca te manda al Limbo, a una caverna. Antes del 100 % solo avisa.
- [ ] **LM1** · Fuera de la zona segura aparecen fantasmas (no más de 8 cerca). En la atalaya hay caballeros, colosos y gárgolas dormidas.
- [ ] **LA1** · Cofres de la fortaleza: tienen botín. Un sello equivocado se rechaza; los cuatro correctos abren el muro tras el trono.
- [ ] **LA2** · Con la armadura del Limbo completa recibes menos daño dentro.
- [ ] **LU** · Con altares puestos, `… limbo reconstruir` → al terminar siguen puestos y el muro abierto.

## Cambios de Java del 2026-12-02 (0.5.0)

- [x] **E1** - Las dos espadas se fabrican en la mesa de herreria (Ancestral sobre espada de DIAMANTE, no netherita). — Verificado por el usuario (2026-12-03)
- [x] **E2** - Usar la espada lanza una media luna que dana en linea, se rompe en muros y no toca aldeanos, golems ni mascotas. Espera de 6 s. — Verificado por el usuario (2026-12-03)
- [x] **E3** - Agachado con la del Limbo salen 3 cabezas 10 s; muerden monstruos, no endermen ni gargolas dormidas. Golpea y usala enseguida: debe danar igual. — Verificado por el usuario (2026-12-03)
- [x] **P1** - La Parca y el caballero atacan sin que el arma cruce el cuerpo y las manos no se separan del mango. — Verificado por el usuario (2026-12-03)
- [x] **P2** - Fantasmas: se lanzan al atacar y la boca baja. Gargola: las patas no se separan al volar. — Verificado por el usuario (2026-12-03)
- [x] **C1** - Al entrar recibes el Codice (una sola vez); /ancestralcraft:codice da otro. Tiene la pagina VIII. — Verificado por el usuario (2026-12-03)
- [x] **L1** (tras reconvertir) - Fortaleza decorada, cuarto del tesoro con 6 cofres, atriles que se leen al usarlos y atalaya ancha. — Verificado por el usuario (2026-12-03)
- [x] **L2** - En el mundo que ya tenias, el Limbo se rehace solo al cargar (ver avance con /scriptevent ancestralcraft:limbo estado). Los cofres conservan lo guardado. Revisa macetas, alfombras de musgo, fuego de alma y nieve. — Verificado por el usuario (2026-12-03)

## Textos, Códice con índice y «Tu camino» (0.6.0, Java d54ae51)

- [x] **T1** - Con el juego en inglés y en español: nombres, descripciones, mensajes de la Parca y los altares, atriles y Códice salen en ese idioma, sin claves como `desc.ancestralcraft...` ni símbolos `%%`. — Verificado por el usuario (2026-12-03)
- [ ] **T2** - Los objetos que ya tenías cambian su descripción sola a los pocos segundos, sin parpadear.
- [x] **C2** - Recibes el Códice nuevo (objeto). Al usarlo: índice, 12 capítulos, «volver al índice». El libro escrito antiguo se puede tirar. — Verificado por el usuario (2026-12-03)
- [x] **C3** - «Tu camino»: marca lo que llevas encima o los sitios del Limbo que pisas, resalta el siguiente y al tocar un paso muestra su pista. — Verificado por el usuario (2026-12-03)
- [ ] **T3** - La armadura del Limbo dice «-30% de daño» con un solo símbolo, y «Tu camino» pide tocar un paso (arreglado tras la 0.6.0).
- [ ] **LR5** - En el Limbo no se ven endermen ni frutas de coro tiradas.

## La Hidra (plan 5, 0.7.0)

Con el Limbo al 100 %, en dificultad distinta de Pacífico. `/scriptevent ancestralcraft:hidra iniciar` (o `reiniciar`) estando en la cima.

- [x] **H1** - En supervivencia, pisa el sello central: baja la Hidra, se cierran los barrotes, suenan rugido y música y sale la barra de vida. — Verificado por el usuario (2026-12-04)
- [x] **H2** - El modelo se ve bien (tamaño, textura, 8 cabezas) y cada cabeza se puede golpear donde se ve. — Verificado por el usuario (2026-12-04)
- [ ] **H3** - Al cortar una cabeza desaparece; si no la quemas en 10 s renace y la Hidra se cura. Mechero, carga ígnea, flecha en llamas y Aspecto Ígneo la queman.
- [ ] **H4** - Con las cabezas vivas el cuerpo casi no recibe daño; con pocas, bastante más.
- [ ] **H5** - Fase 1: garras, mordidas y aliento. Fase 2: vuela, lanza bolas y baja en picado. Fase 3: coletazo y aliento de todas.
- [ ] **H6** - Espada Ancestral: doble daño a las cabezas. Del Limbo: además quema el muñón. Tajo y cabezas espectrales también.
- [ ] **H7** - Al morir: escamas, cabeza de trofeo, experiencia, barrotes abiertos, «Tu camino» marcado y 10 minutos sin volver a salir.
- [ ] **H8** - Si todos mueren o se van, a los 30 s se retira. Sal del mundo a media pelea y vuelve: una sola Hidra o la arena abierta.
- [ ] **H9** - La cabeza de trofeo se coloca mirando hacia ti y se puede recoger.
- [ ] **H10** - Con un amigo: aguanta más y ambos pueden golpearla.
- [ ] **H11** - La barra de la Hidra tiene tres tramos (rojo, morado, azul) que se vacían de derecha a izquierda; al acabar una fase destella y queda agrietado; el rojo late en la fase 3. No debe verse texto «hidra:...».
- [ ] **H12** - Las barras del Wither y del dragón se ven como siempre. Probar la de la Hidra también con otro jugador y en táctil.
- [x] **H13** - Al quemar la octava cabeza la Hidra muere al instante y suelta el botín; cortadas sin quemar, renacen. — Verificado por el usuario (2026-12-04)
- [x] **L3** - Escaleras de las torres y de la subida a la atalaya: se sube sin saltar al final. Tras el trono no se puede caer junto a la llegada del pozo. El Limbo se rehace solo al cargar. — Verificado por el usuario (2026-12-04)
