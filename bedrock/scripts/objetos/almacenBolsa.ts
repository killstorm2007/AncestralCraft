import { Block, Container, Player, StructureSaveMode, world } from "@minecraft/server";
import { nombreEstructura, primerHueco } from "./reglasBolsa";

/**
 * Contenido de cada bolsa: una estructura de un solo bloque, un barril con sus 27 casillas, guardada en el mundo.
 * Para usarlo, el barril se coloca en un hueco de aire de la columna del jugador, se toca y se quita en el mismo tick,
 * así que nadie llega a verlo. Las pilas se mueven enteras (moveItem), sin copiarlas.
 */
const claveVersion = (id: string) => `ancestralcraft:bolsa_version_${id}`;

function version(id: string): number {
  const v = world.getDynamicProperty(claveVersion(id));
  return typeof v === "number" ? v : 0;
}

function buscarHueco(p: Player): Block {
  const dim = p.dimension;
  const x = Math.floor(p.location.x);
  const z = Math.floor(p.location.z);
  const y = primerHueco(dim.heightRange.max - 1, dim.heightRange.min, (h) => {
    try {
      return dim.getBlock({ x, y: h, z })?.typeId === "minecraft:air";
    } catch {
      return false; // fuera del mundo
    }
  });
  const b = y === undefined ? undefined : dim.getBlock({ x, y, z });
  if (!b) throw new Error("no hay ningún hueco de aire en esta columna");
  return b;
}

/**
 * Abre el almacén de la bolsa, ejecuta `accion` y lo cierra. Si `accion` devuelve una función, es que ha cambiado algo:
 * se guarda, y si el guardado falla se llama a esa función para deshacerlo y no perder ni duplicar nada.
 */
export function conAlmacen(p: Player, id: string, accion: (c: Container) => (() => void) | undefined): void {
  const v = version(id);
  const actual = nombreEstructura(id, v);
  if (v > 0 && !world.structureManager.get(actual)) throw new Error(`falta el contenido guardado (${actual})`);

  const b = buscarHueco(p);
  const sitio = b.location;
  let c: Container | undefined;
  try {
    if (v > 0) world.structureManager.place(actual, p.dimension, sitio, { includeEntities: false });
    else b.setType("minecraft:barrel");
    c = b.getComponent("minecraft:inventory")?.container;
    if (!c) throw new Error("el barril no tiene almacén");
    const deshacer = accion(c);
    if (deshacer) {
      const siguiente = nombreEstructura(id, v + 1);
      try {
        world.structureManager.delete(siguiente); // por si quedó de un guardado a medias
        world.structureManager.createFromWorld(siguiente, p.dimension, sitio, sitio, {
          includeEntities: false,
          saveMode: StructureSaveMode.World,
        });
        world.setDynamicProperty(claveVersion(id), v + 1);
      } catch (e) {
        deshacer();
        throw e;
      }
      if (v > 0) world.structureManager.delete(actual);
    }
  } finally {
    c?.clearAll(); // vacío antes de quitarlo, para que no suelte nada
    b.setType("minecraft:air");
  }
}

/** Solo para la prueba dentro del juego. */
export function borrarAlmacen(id: string): void {
  world.structureManager.delete(nombreEstructura(id, version(id)));
  world.setDynamicProperty(claveVersion(id), undefined);
}
