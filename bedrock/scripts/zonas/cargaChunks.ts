import { Dimension, system, world } from "@minecraft/server";
import { comandoAñadir, comandoQuitar, Punto } from "./comandosArea";

export { comandoAñadir, comandoQuitar, nombreArea } from "./comandosArea";

/** Ticking areas creadas por el add-on que aún no se han quitado (por si el mundo se cierra a medias). */
const CLAVE_AREAS = "ancestralcraft:areas_activas";
type AreaActiva = { dim: string; id: string };

function leerAreas(): AreaActiva[] {
  const v = world.getDynamicProperty(CLAVE_AREAS);
  if (typeof v !== "string") return [];
  try {
    return JSON.parse(v) as AreaActiva[];
  } catch {
    return [];
  }
}

function guardarAreas(areas: AreaActiva[]): void {
  world.setDynamicProperty(CLAVE_AREAS, areas.length ? JSON.stringify(areas) : undefined);
}

function quitarArea(dim: Dimension, id: string): void {
  try {
    dim.runCommand(comandoQuitar(id));
  } catch {
    // Ya no existía.
  }
  guardarAreas(leerAreas().filter((a) => !(a.dim === dim.id && a.id === id)));
}

function esquinasCargadas(dim: Dimension, desde: Punto, hasta: Punto): boolean {
  const esquinas = [
    { x: desde.x, y: desde.y, z: desde.z },
    { x: hasta.x, y: desde.y, z: desde.z },
    { x: desde.x, y: desde.y, z: hasta.z },
    { x: hasta.x, y: desde.y, z: hasta.z },
  ];
  return esquinas.every((p) => dim.isChunkLoaded(p));
}

/** Crea una ticking area propia y la apunta en el registro (para poder quitarla aunque el mundo se cierre). */
export function abrirArea(dim: Dimension, id: string, desde: Punto, hasta: Punto): void {
  dim.runCommand(comandoAñadir(id, desde, hasta));
  guardarAreas([...leerAreas().filter((a) => !(a.dim === dim.id && a.id === id)), { dim: dim.id, id }]);
}

/** Carga los chunks de la caja con una ticking area temporal, ejecuta la acción y quita el área siempre. */
export async function conChunksCargados<T>(
  dim: Dimension,
  id: string,
  desde: Punto,
  hasta: Punto,
  accion: () => T | Promise<T>,
  maxTicks = 600,
): Promise<T> {
  abrirArea(dim, id, desde, hasta);
  try {
    let esperado = 0;
    while (!esquinasCargadas(dim, desde, hasta)) {
      if (esperado >= maxTicks) throw new Error("chunks sin cargar: " + id);
      await system.waitTicks(20);
      esperado += 20;
    }
    return await accion();
  } finally {
    quitarArea(dim, id);
  }
}

/** Quita las ticking areas propias que quedaron de una sesión anterior. Se llama al arrancar. */
export function limpiarAreasHuerfanas(): void {
  for (const a of leerAreas()) {
    try {
      quitarArea(world.getDimension(a.dim), a.id);
    } catch (e) {
      console.warn(`[AncestralCraft] No se pudo quitar el área ${a.id}: ${e}`);
    }
  }
  guardarAreas([]);
}
