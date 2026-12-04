import { system, world } from "@minecraft/server";
import { iniciarTodo } from "./registro";
import "./estado/estado";
import "./salud/salud";
import "./objetos/aplicarLore";
import "./objetos/corazones";
import "./objetos/totemAlma";
import "./objetos/picoAncestral";
import "./objetos/bolsa";
import "./mobs/golpes";
import "./mobs/gargola";
import "./mobs/parca";
import "./limbo/colocacion";
import "./limbo/zona";
import "./limbo/destierro";
import "./limbo/aparicion";
import "./limbo/guardias";
import "./limbo/altares";
import "./espadas/espadas";
import "./hidra/hidra";
import "./hidra/ataques";
import "./hidra/arena";
import "./libros/libros";
import "./pruebas/pruebaPaleta";
import "./pruebas/pruebaEnd";
import "./pruebas/pruebaBolsa";
import "./pruebas/pruebaMobs";

export const VERSION = "1.0.0";

system.run(() => {
  const iniciados = iniciarTodo();
  console.info(`[AncestralCraft] v${VERSION} cargado. Módulos: ${iniciados.join(", ") || "ninguno"}`);
});

world.afterEvents.playerSpawn.subscribe((ev) => {
  if (ev.initialSpawn) {
    ev.player.sendMessage(`§5AncestralCraft§r cargado (v${VERSION})`);
  }
});
