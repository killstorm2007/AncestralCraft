import { BlockPermutation, CommandPermissionLevel, Player, system, world } from "@minecraft/server";
import { registrar } from "../registro";
import { abrirArea, conChunksCargados, limpiarAreasHuerfanas } from "../zonas/cargaChunks";

/** Destino previsto del Limbo en el End (ver spec). */
const DESTINO = { x: 150000, y: 100, z: 150000 };

async function irAlEnd(jugador: Player): Promise<void> {
  const end = world.getDimension("minecraft:the_end");
  const r = 24; // 3×3 chunks aprox. alrededor del destino
  jugador.sendMessage("§7Cargando el End lejano...");
  await conChunksCargados(
    end,
    "prueba_end",
    { x: DESTINO.x - r, y: 0, z: DESTINO.z - r },
    { x: DESTINO.x + r, y: 0, z: DESTINO.z + r },
    () => {
      const obsidiana = BlockPermutation.resolve("minecraft:obsidian");
      for (let dx = -2; dx <= 2; dx++) {
        for (let dz = -2; dz <= 2; dz++) {
          end.getBlock({ x: DESTINO.x + dx, y: DESTINO.y - 1, z: DESTINO.z + dz })?.setPermutation(obsidiana);
        }
      }
    },
  );
  jugador.teleport({ x: DESTINO.x + 0.5, y: DESTINO.y, z: DESTINO.z + 0.5 }, { dimension: end });
  jugador.sendMessage(`§aEstás en el End en ${DESTINO.x}, ${DESTINO.y}, ${DESTINO.z}.`);
}

function volver(jugador: Player): void {
  const ow = world.getDimension("minecraft:overworld");
  const spawn = world.getDefaultSpawnLocation();
  const y = spawn.y > 320 ? 100 : spawn.y; // el spawn por defecto puede no tener Y fija
  jugador.teleport({ x: spawn.x + 0.5, y, z: spawn.z + 0.5 }, { dimension: ow });
}

registrar("prueba_end", () => {
  limpiarAreasHuerfanas();
  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:prueba_end") return;
    const jugador = ev.sourceEntity;
    if (!(jugador instanceof Player)) return;
    if (jugador.commandPermissionLevel < CommandPermissionLevel.GameDirectors) {
      jugador.sendMessage("§cSolo para operadores.");
      return;
    }
    if (ev.message.trim() === "dejar_area") {
      // Para la prueba E3: crea un área propia y no la quita.
      abrirArea(world.getDimension("minecraft:the_end"), "prueba_e3",
        { x: DESTINO.x, y: 0, z: DESTINO.z }, { x: DESTINO.x + 15, y: 0, z: DESTINO.z + 15 });
      jugador.sendMessage("§eÁrea ac_prueba_e3 creada. Sal del mundo y vuelve a entrar.");
      return;
    }
    if (ev.message.trim() === "volver") {
      volver(jugador);
      return;
    }
    irAlEnd(jugador).catch((e) => jugador.sendMessage(`§cNo se pudo: ${e}`));
  });
});
