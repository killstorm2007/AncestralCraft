/** Coloca el Limbo en el End por piezas, en segundo plano y reanudando donde se quedó. */
import { BlockVolume, CommandPermissionLevel, Player, system, world } from "@minecraft/server";
import indice from "../../datos/limbo/index.json";
import { registrar } from "../registro";
import { conChunksCargados } from "../zonas/cargaChunks";
import { aEnd, aJava, DIMENSION, enCaja, LLEGADA, PIEZA, Punto } from "./constantes";
import { marcar, Pieza, pendientes, progreso, teselas } from "./reglasColocacion";
import { afectado, conservarContenido } from "./seguridad";

const CLAVE = "ancestralcraft:limbo_piezas";
const PIEZAS = indice.piezas as Pieza[];
const POR_TICK = 2;

const hashes = (): string => (world.getDynamicProperty(CLAVE) as string | undefined) ?? "";
export const limboListo = (): boolean => pendientes(PIEZAS, hashes()).length === 0;
export const progresoLimbo = (): number => progreso(PIEZAS, hashes());

const alAcabar: (() => void)[] = [];
/** Se llama cada vez que termina una tanda de colocación (mundo nuevo o actualización). */
export function alTerminarColocacion(f: () => void): void {
  alAcabar.push(f);
}

/** Teletransporta a un punto Java del Limbo cargando antes la zona. */
let viaje = 0;

export async function llevarAlLimbo(p: Player, punto: Punto): Promise<void> {
  const end = world.getDimension(DIMENSION);
  const d = aEnd(punto);
  await conChunksCargados(end, `viaje_${++viaje}`, { x: d.x - 8, y: 0, z: d.z - 8 },
    { x: d.x + 8, y: 0, z: d.z + 8 }, () => {
      if (p.isValid) p.teleport({ x: d.x + 0.5, y: d.y, z: d.z + 0.5 }, { dimension: end });
    });
}

/** Nadie debe quedar enterrado al sustituir una pieza. Si no se le puede apartar, la pieza espera. */
async function apartarJugadores(p: Pieza): Promise<void> {
  for (const j of world.getAllPlayers()) {
    if (enCaja(j.dimension.id, j.location) && afectado(aJava(j.location), p)) await llevarAlLimbo(j, LLEGADA);
  }
}

/** Cofres y barriles de la pieza: lo que un jugador guardó en ellos no se pierde al actualizar. */
function contenedores(pieza: Pieza) {
  const end = world.getDimension(DIMENSION);
  return (pieza.cofres ?? []).map(([x, y, z]) =>
    end.getBlock(aEnd({ x: pieza.x + x, y: pieza.y + y, z: pieza.z + z }))?.getComponent("minecraft:inventory")?.container);
}

async function colocar(i: number): Promise<void> {
  const pieza = PIEZAS[i];
  const end = world.getDimension(DIMENSION);
  const desde = aEnd(pieza);
  await apartarJugadores(pieza);
  const devolver = conservarContenido(() => contenedores(pieza));
  const rellenar = (y: number, alto: number, bloque: string) => {
    const base = { x: desde.x, y: desde.y + y, z: desde.z };
    const hasta = { x: base.x + PIEZA - 1, y: base.y + alto - 1, z: base.z + PIEZA - 1 };
    end.fillBlocks(new BlockVolume(base, hasta), bloque);
  };
  if (pieza.abajo) rellenar(0, pieza.abajo.alto, pieza.abajo.bloque);
  if (pieza.arriba) rellenar(PIEZA - pieza.arriba.alto, pieza.arriba.alto, pieza.arriba.bloque);
  if (pieza.estructura) {
    world.structureManager.place(pieza.estructura, end, { ...desde, y: desde.y + (pieza.abajo?.alto ?? 0) });
  } else rellenar(0, PIEZA, pieza.relleno!);
  devolver();
  world.setDynamicProperty(CLAVE, marcar(hashes(), i, pieza.hash));
}

let trabajando = false;

async function formar(): Promise<void> {
  if (trabajando || limboListo()) return;
  trabajando = true;
  try {
    const end = world.getDimension(DIMENSION);
    while (!limboListo()) {
      for (const t of teselas(PIEZAS, pendientes(PIEZAS, hashes()))) {
        const desde = aEnd(t.desde);
        try {
          await conChunksCargados(end, `limbo_${++viaje}`, desde, { x: desde.x + 159, y: 0, z: desde.z + 159 }, async () => {
            let n = 0;
            for (const i of t.indices) {
              await colocar(i);
              if (++n % POR_TICK === 0) await system.waitTicks(1);
            }
          });
        } catch (e) {
          // Los chunks tardan o falta una pieza: se reintenta sin dar nada por colocado.
          console.warn(`[AncestralCraft] Limbo, tesela ${t.desde.x},${t.desde.z}: ${e}`);
          await system.waitTicks(200);
        }
        // Un respiro: una ticking area creada justo al quitar la anterior no llega a cargar.
        await system.waitTicks(40);
        console.info(`[AncestralCraft] Limbo formándose: ${progresoLimbo()} %`);
      }
    }
    console.info("[AncestralCraft] El Limbo está formado.");
    for (const f of alAcabar) f();
  } finally {
    trabajando = false;
  }
}

const lanzar = () => formar().catch((e) => console.error(`[AncestralCraft] Limbo: ${e}`));

registrar("limbo_colocacion", () => {
  // Un margen para que el mundo termine de cargar.
  system.runTimeout(lanzar, 100);

  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:limbo") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    const orden = ev.message.trim();
    if (orden === "reconstruir") {
      console.info("[AncestralCraft] Limbo: reconstrucción pedida.");
      world.setDynamicProperty(CLAVE, undefined);
      lanzar();
      p.sendMessage("§7Reconstruyendo el Limbo...");
    } else if (orden === "ir") {
      llevarAlLimbo(p, LLEGADA).catch((e) => p.sendMessage(`§cNo se pudo: ${e}`));
    } else if (orden === "estado") {
      p.sendMessage(`Limbo ${indice.version}: ${progresoLimbo()} %`);
    } else p.sendMessage("§cUso: /scriptevent ancestralcraft:limbo estado|reconstruir|ir");
  });
});
