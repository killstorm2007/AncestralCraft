# AncestralCraft para Bedrock

Add-on (behavior pack + resource pack + scripts) que porta el mod AncestralCraft de Java a Minecraft Bedrock.
Diseño: `../docs/superpowers/specs/2026-12-01-port-bedrock-design.md`.

## Instalar para jugar

1. `npm run empaquetar` crea `dist/AncestralCraft.mcaddon`.
2. Abre ese archivo con Minecraft (doble clic en PC; en móvil, "Abrir con Minecraft").
3. En los ajustes del mundo, activa **AncestralCraft** en Paquetes de comportamiento (el de recursos se activa solo).
   No hace falta activar experimentos.

## Desarrollo

- Requisitos: Node 24 y Python 3.
- `npm install` una vez.
- `npm test`: comprueba tipos y pasa las pruebas automáticas.
- `npm run instalar`: compila y copia los packs a las carpetas de desarrollo de Bedrock
  (`%APPDATA%\Minecraft Bedrock\Users\Shared\games\com.mojang\development_*_packs`).
  Tras instalar, sal del mundo y vuelve a entrar para cargar los cambios (`/reload` solo recarga scripts y funciones, no `player.json`).
- Pruebas dentro del juego: `PRUEBAS.md`.

## Versiones

- `@minecraft/server` **2.11.0** y `@minecraft/server-ui` **2.3.0** (estables, sin beta).
- `min_engine_version` 1.26.60. Versión del add-on: 0.4.0 (`dist/AncestralCraft.mcaddon`, ~3 MB; las piezas del Limbo ocupan ~215 MB ya instaladas). Pensado para Bedrock 1.26.65 (pendiente de probar en el juego).

## Avisos

- Ningún identificador (`ancestralcraft:*`) debe cambiar entre versiones: los mundos los guardan.
- **`player.json`:** el add-on sobrescribe el archivo del jugador para poder cambiar la vida máxima (corazones
  del Limbo y armaduras). Otro add-on que también lo sobrescriba chocará con este: el que esté más arriba en la
  lista de packs gana y el otro pierde esa parte. Se genera con `npm run generar:salud` a partir de
  `tools/player_vanilla.json` (copia del oficial de Mojang, repositorio `Mojang/bedrock-samples`, rama `main`, descargado el 2026-12-01; `format_version` 1.26.30, publicación 1.26.60.5).
- **Botín y tradeo:** el add-on sustituye 4 tablas de cofres vanilla (ciudad antigua, recompensa de cámaras de prueba,
  tesoro de bastión y de ciudad del End) y la del granjero, copiadas de `Mojang/bedrock-samples` (rama `main`,
  descargadas el 2026-12-01, publicación 1.26.60.5) en `tools/vanilla/`, con lo del mod añadido. Otro add-on que
  cambie esas mismas tablas chocará con este. Al actualizar Bedrock conviene volver a copiarlas.

## El Limbo

- Está en el End, en x = 150 000, z = 150 000. La primera vez que el mundo carga con el add-on se forma solo, en
  segundo plano. Hasta que termina, la Parca no destierra. `/scriptevent ancestralcraft:limbo estado|reconstruir|ir`
  (solo operadores).
- Dentro del Limbo se elimina **cualquier mob que no sea del mod, también mascotas** (como en Java).
- Se ve más claro que en Java: la luz ambiental del End no se puede cambiar.
- Para regenerar las piezas desde el mod: `python tools/generar_limbo_java.py` (genera `run/limbo_bedrock`; no lo
  borres, guarda la semilla; para rehacer el terreno borra solo su carpeta `dimensions/ancestralcraft/limbo`) y
  `npm run convertir:limbo`.
