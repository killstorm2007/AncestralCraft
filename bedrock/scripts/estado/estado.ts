import { CommandPermissionLevel, Player, system, world } from "@minecraft/server";
import { registrar } from "../registro";
import { Almacen, CLAVE_ESQUEMA, leerEntero, migrar } from "./esquema";

/** Claves de jugador fijadas por el spec. */
export const CLAVES_JUGADOR = {
  corazonesPerdidos: "ancestralcraft:corazones_perdidos",
  corazonesGanados: "ancestralcraft:corazones_ganados",
  esperaAgua: "ancestralcraft:espera_agua",
  enLimbo: "ancestralcraft:en_limbo",
  puntoRegreso: "ancestralcraft:punto_regreso",
} as const;

export function almacenMundo(): Almacen {
  return {
    get: (k) => world.getDynamicProperty(k) as string | number | boolean | undefined,
    set: (k, v) => world.setDynamicProperty(k, v),
  };
}

export function almacenJugador(p: Player): Almacen {
  return {
    get: (k) => p.getDynamicProperty(k) as string | number | boolean | undefined,
    set: (k, v) => p.setDynamicProperty(k, v),
  };
}

registrar("estado", () => {
  migrar(almacenMundo());
  // Por si algún jugador entró antes de que arrancara el módulo.
  for (const p of world.getAllPlayers()) migrar(almacenJugador(p));

  world.afterEvents.playerSpawn.subscribe((ev) => {
    if (ev.initialSpawn) migrar(almacenJugador(ev.player));
  });

  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:estado") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    const m = leerEntero(almacenMundo(), CLAVE_ESQUEMA);
    const j = leerEntero(almacenJugador(p), CLAVE_ESQUEMA);
    p.sendMessage(`esquema mundo ${m}, jugador ${j}`);
  });
});
