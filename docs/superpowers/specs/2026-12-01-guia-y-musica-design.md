# Guía de progresión y música de la Hidra

**Fecha:** 2026-12-01 · **Estado:** aprobado por el usuario (sin el archivo de configuración, descartado).

## Por qué

El usuario juega AncestralCraft con sus amigos. Gran parte del mod está oculta: romper una cama
invoca a la Parca, los sellos abren el pasadizo, la plantilla y las escamas mejoran la armadura.
Un jugador nuevo no lo descubre solo. La pelea con la Hidra, además, suena con la música normal.

## Objetivos

- Que el jugador sepa siempre cuál es el siguiente paso, con pistas y sin destripar las soluciones.
- Que la pelea con la Hidra tenga música propia.

**No objetivos:** menú o GUI propia de guía; archivo de configuración; música en otras zonas.

## Enfoques considerados

- **Guía:** (a) árbol de logros más un libro escrito vanilla (elegido); (b) libro con interfaz
  propia (más trabajo de cliente y de mantener); (c) solo logros (insuficiente para explicar mecánicas).
- **Música:** (a) API de música de ElevenLabs (descartado: el plan gratuito del usuario no la
  incluye, error 402); (b) dos bucles de 30 s con SFX v3 en modo bucle (elegido); (c) conector de
  efectos de la sesión (menos calidad y gasto en otro servicio).

## Diseño

### Logros: rama del Limbo

Cuelgan de `ancestralcraft:root`, en cadena. Cada descripción insinúa el paso siguiente:

1. **Desterrado:** entrar al Limbo (`changed_dimension` a `ancestralcraft:limbo`).
2. **Ecos del Limbo:** conseguir una esencia (roja, amarilla, blanca o negra).
3. **Los cuatro sellos:** tener los cuatro sellos en el inventario.
4. **El pasadizo:** llegar a la orilla del gran lago (`location` dentro del Limbo, zona del muelle).
5. **La atalaya:** llegar a la cima de la atalaya (zona de la arena).
6. **Cazador de hidras:** matar a la Hidra (`player_killed_entity`), tipo reto.
7. **Templado en el Limbo:** llevar las cuatro piezas de la armadura del Limbo, tipo reto.

### Códice Ancestral

Un `written_book` vanilla, «Códice Ancestral» de «Los Antiguos», que cada jugador recibe una sola
vez al entrar al mundo (marca persistente en un attachment del jugador). Tiene un capítulo por fase
(lo ancestral, la Parca y el Limbo, sobrevivir en el Limbo, los sellos, la atalaya y la Hidra, la
armadura del Limbo), con pistas y no soluciones. Si lo pierde, se puede pedir otro con
`/ancestralcraft codice`, sin permisos de operador.

### Música de la Hidra

- Dos bucles OGG estéreo de 30 s en `sounds/musica/hidra1.ogg` y `hidra2.ogg`, con el evento
  `music.hidra` (`stream: true`).
- En el cliente, mientras haya una Hidra viva a menos de 100 bloques del jugador, el gestor de
  música la pone en lugar de la música normal y la reemplaza en cuanto acaba cada bucle.
  Se corta al morir la Hidra o al alejarse.

## Lo que queda al constructor

Nombres exactos de archivos de logros, coordenadas de las zonas, texto final del libro y
volumen de la música.
