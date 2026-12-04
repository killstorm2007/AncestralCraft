/** Reglas que se aplican a quien está en el Limbo (port de LimboEvents, LimboBlockProtection y LimboRescate). */
import { msg } from "../textos";
import { BlockTypes, Entity, GameMode, Player, system, world } from "@minecraft/server";
import trampas from "../../datos/limbo/trampas.json";
import { almacenJugador, CLAVES_JUGADOR } from "../estado/estado";
import { registrar } from "../registro";
import { perderCorazonJugador } from "../salud/salud";
import { conChunksCargados } from "../zonas/cargaChunks";
import { llevarAlLimbo } from "./colocacion";
import { ABISMO, aEnd, aJava, DIMENSION, enCaja, Punto, SUELO_Y } from "./constantes";
import { colocable, debeEliminarse, enAbismo, esResto, limitar, toleraAgua } from "./reglas";
import { conAlternativa } from "./seguridad";

const NIEBLA = "ancestralcraft:limbo";
const CELDAS = trampas.celdas as unknown as Record<string, number[][]>;

export const jugadoresEnLimbo = (): Player[] =>
  world.getAllPlayers().filter((p) => enCaja(p.dimension.id, p.location));

const vivo = (p: Player) => (p.getComponent("minecraft:health")?.currentValue ?? 0) > 0;

const ultimaAgua = new Map<string, number>();
const anclas = new Map<string, { x: number; z: number; tick: number }>();
const dentroAntes = new Set<string>();
const saliendo = new Set<string>();

function sueloFirme(p: Player, dim: string, pos: Punto): boolean {
  const d = world.getDimension(dim);
  const [suelo, pies, cabeza] = [-1, 0, 1].map((dy) => d.getBlock({ x: pos.x, y: pos.y + dy, z: pos.z }));
  return !!suelo && !suelo.isAir && !suelo.isLiquid && !!pies?.isAir && !!cabeza?.isAir;
}

/** Sin poder comprobar el destino (p. ej. no quedan ticking areas): cae despacio sobre el punto de aparición. */
function salidaDeRespaldo(p: Player): void {
  if (!p.isValid) return;
  const s = world.getDefaultSpawnLocation();
  p.addEffect("slow_falling", 20 * 120, { showParticles: false });
  p.teleport({ x: s.x + 0.5, y: 319, z: s.z + 0.5 }, { dimension: world.getDimension("minecraft:overworld") });
  p.sendMessage(msg("escapado"));
}

/** A su cama si sigue siendo segura; si no, al punto de aparición del mundo. */
async function escapar(p: Player): Promise<void> {
  const id = "salida_" + p.id.replace(/\W/g, "n");
  const probar = async (dimId: string, x: number, z: number, y: number | undefined): Promise<boolean> => {
    const d = world.getDimension(dimId);
    return conChunksCargados(d, id, { x, y: 0, z }, { x, y: 0, z }, () => {
      const alto = y ?? (d.getTopmostBlock({ x, z })?.location.y ?? 99) + 1;
      const pos = { x, y: alto, z };
      if (y !== undefined && !sueloFirme(p, dimId, pos)) return false;
      if (p.isValid) p.teleport({ x: x + 0.5, y: alto, z: z + 0.5 }, { dimension: d });
      return true;
    });
  };
  const cama = p.getSpawnPoint();
  const hecho = cama ? await probar(cama.dimension.id, cama.x, cama.z, cama.y + 1).catch(() => false) : false;
  if (!hecho) {
    const s = world.getDefaultSpawnLocation();
    await probar("minecraft:overworld", s.x, s.z, undefined);
  }
  if (p.isValid) p.sendMessage(msg("escapado"));
}

function revisarSalida(p: Player): boolean {
  const estado = enAbismo(aJava(p.location));
  if (estado === "no") return false;
  p.addEffect("slow_falling", 100, { showParticles: false });
  if (estado === "escapa" && !saliendo.has(p.id)) {
    saliendo.add(p.id);
    conAlternativa(() => escapar(p), () => salidaDeRespaldo(p))
      .catch((e) => console.warn(`[AncestralCraft] No se pudo salir del Limbo: ${e}`))
      .finally(() => saliendo.delete(p.id));
  }
  return true;
}

function revisarAgua(p: Player): void {
  if (!p.isInWater || toleraAgua(ultimaAgua.get(p.id), system.currentTick)) return;
  ultimaAgua.set(p.id, system.currentTick);
  perderCorazonJugador(p);
}

function revisarLimites(p: Player): void {
  if (p.dimension.id !== DIMENSION) return;
  const dentro = limitar(aJava(p.location));
  if (dentro) p.teleport(aEnd(dentro));
}

function revisarPozo(p: Player): void {
  const l = p.location;
  const a = anclas.get(p.id);
  if (!a || Math.hypot(l.x - a.x, l.z - a.z) > 14) {
    anclas.set(p.id, { x: l.x, z: l.z, tick: system.currentTick });
    return;
  }
  const modo = p.getGameMode();
  if (system.currentTick - a.tick < 400 || !p.isOnGround || modo === GameMode.Creative || modo === GameMode.Spectator) return;
  a.tick = system.currentTick;
  const j = aJava(l);
  const celda = CELDAS[`${Math.floor(j.x)},${Math.floor(j.z)}`]?.find(([y]) => Math.abs(y - Math.floor(j.y)) <= 1);
  if (!celda) return;
  const s = trampas.salidas[celda[1]];
  llevarAlLimbo(p, { x: s[0], y: s[1], z: s[2] })
    .then(() => p.isValid && p.sendMessage(msg("rescate")))
    .catch((e) => console.warn(`[AncestralCraft] Rescate: ${e}`));
}

/** Niebla y marca de en_limbo según dónde está. */
function sincronizar(p: Player): void {
  const dentro = enCaja(p.dimension.id, p.location);
  const a = almacenJugador(p);
  if ((a.get(CLAVES_JUGADOR.enLimbo) === true) === dentro) return;
  a.set(CLAVES_JUGADOR.enLimbo, dentro);
  p.runCommand(dentro ? `fog @s push ${NIEBLA} limbo` : "fog @s remove limbo");
}

/** En el Limbo no hay criaturas ajenas (los endermen son propios del End) ni frutas de coro tiradas. */
function limpiar(e: Entity): void {
  if (!e.isValid || !enCaja(e.dimension.id, e.location)) return;
  if (e.typeId === "minecraft:item") {
    const item = e.getComponent("minecraft:item")?.itemStack.typeId;
    if (item && esResto(item)) e.remove();
    return;
  }
  const familias = e.getComponent("minecraft:type_family")?.getTypeFamilies() ?? [];
  if (debeEliminarse(e.typeId, familias)) e.remove();
}

function limpiarMobs(): void {
  for (const e of world.getDimension(DIMENSION).getEntities()) limpiar(e);
}

/** Faro de partículas rosas sobre la llegada, las bocas de los túneles y el abismo. */
function faro(jugadores: Player[]): void {
  const puntos: Punto[] = [];
  for (let h = 8; h <= 52; h += 6) puntos.push({ x: 0.5, y: h + SUELO_Y, z: 0.5 });
  puntos.push({ x: -62.5, y: SUELO_Y + 5, z: 0.5 }, { x: 63.5, y: SUELO_Y + 5, z: 0.5 },
    { x: ABISMO.x + 0.5, y: SUELO_Y + 3, z: ABISMO.z + 0.5 });
  const end = world.getDimension(DIMENSION);
  for (const q of puntos) {
    const d = aEnd(q);
    if (!jugadores.some((j) => Math.hypot(j.location.x - d.x, j.location.z - d.z) < 160)) continue;
    try {
      end.spawnParticle("ancestralcraft:polvo_rosa", d);
    } catch {
      // Chunk sin cargar.
    }
  }
}

function proteger(): void {
  world.beforeEvents.playerBreakBlock.subscribe((ev) => {
    if (enCaja(ev.dimension.id, ev.block.location)) ev.cancel = true;
  });
  const ponible = (id: string) => colocable(id, BlockTypes.get(id) !== undefined);
  world.beforeEvents.playerInteractWithBlock.subscribe((ev) => {
    if (ev.itemStack && enCaja(ev.player.dimension.id, ev.block.location) && ponible(ev.itemStack.typeId)) ev.cancel = true;
  });
  world.beforeEvents.itemUse.subscribe((ev) => {
    if (enCaja(ev.source.dimension.id, ev.source.location) && ponible(ev.itemStack.typeId)) ev.cancel = true;
  });
  world.beforeEvents.explosion.subscribe((ev) => {
    if (ev.dimension.id !== DIMENSION) return;
    ev.setImpactedBlocks(ev.getImpactedBlocks().filter((b) => !enCaja(DIMENSION, b.location)));
  });
}

registrar("limbo_zona", () => {
  proteger();
  // Al instante lo que aparece; cada 5 ticks lo que llega andando o teletransportándose.
  world.afterEvents.entitySpawn.subscribe((ev) => limpiar(ev.entity));
  system.runInterval(() => {
    if (jugadoresEnLimbo().length) limpiarMobs();
  }, 5);
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) {
      const dentro = enCaja(p.dimension.id, p.location);
      if (!dentro) {
        if (dentroAntes.delete(p.id) && vivo(p)) revisarLimites(p);
        continue;
      }
      dentroAntes.add(p.id);
      if (!vivo(p) || p.getGameMode() === GameMode.Spectator) continue;
      revisarLimites(p);
      // La salida se mira antes que la penalización por agua.
      if (!revisarSalida(p)) revisarAgua(p);
    }
  }, 2);
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) sincronizar(p);
    const dentro = jugadoresEnLimbo();
    if (!dentro.length) return;
    for (const p of dentro) if (vivo(p)) revisarPozo(p);
  }, 20);
  system.runInterval(() => {
    const dentro = jugadoresEnLimbo();
    if (dentro.length) faro(dentro);
  }, 10);
  // La niebla no siempre sobrevive a salir y volver a entrar.
  world.afterEvents.playerSpawn.subscribe((ev) => {
    if (!ev.initialSpawn) return;
    almacenJugador(ev.player).set(CLAVES_JUGADOR.enLimbo, false);
    ev.player.runCommand("fog @s remove limbo");
  });
});
