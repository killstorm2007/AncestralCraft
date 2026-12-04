/** La guardia de la atalaya: caballeros, colosos y gárgolas dormidas. */
import { Dimension, Entity, GameMode, Player, system, world } from "@minecraft/server";
import { peleaActiva } from "../hidra/arena";
import { enArena } from "../hidra/reglasArena";
import { ponerPosadero } from "../mobs/gargola";
import { alma } from "../particulas";
import { registrar } from "../registro";
import { limboListo } from "./colocacion";
import { aEnd, aJava, ATALAYA, ISLA, Punto } from "./constantes";
import { nivelDe, posaderos, puntoDescansillo, puntoPlaza } from "./reglasGuardias";
import { jugadoresEnLimbo } from "./zona";

const NS = "ancestralcraft:";
const CIMA = ATALAYA.base + ATALAYA.subida * ATALAYA.vueltas;

function enAtalaya(p: Punto, margen = 0): boolean {
  const r = 48 + margen;
  return Math.abs(p.x - ISLA.x) <= r && Math.abs(p.z - ISLA.z) <= r && p.y >= ATALAYA.base - 10 - margen
    && p.y <= CIMA + 10 + margen;
}

const contar = (d: Dimension, tipo: string, margen = 0): Entity[] =>
  d.getEntities({ type: NS + tipo }).filter((e) => enAtalaya(aJava(e.location), margen));

function libre(d: Dimension, p: Punto, alto: number): boolean {
  try {
    const suelo = d.getBlock({ x: p.x, y: p.y - 1, z: p.z });
    if (!suelo || suelo.isAir || suelo.isLiquid) return false;
    for (let k = 0; k < alto; k++) if (!d.getBlock({ x: p.x, y: p.y + k, z: p.z })?.isAir) return false;
    return true;
  } catch {
    return false;
  }
}

const centrado = (p: Punto): Punto => {
  const e = aEnd(p);
  return { x: e.x + 0.5, y: e.y, z: e.z + 0.5 };
};

const distancia = (a: Punto, b: Punto) => Math.hypot(a.x - b.x, a.y - b.y, a.z - b.z);

/** Intenta poner un guardia en el descansillo (o la plaza), lejos del jugador. */
function poner(p: Player, tipo: string, nivel: number | "plaza", minimo: number, alto: number): void {
  for (let i = 0; i < 6; i++) {
    const q = nivel === "plaza" ? puntoPlaza(Math.random) : puntoDescansillo(nivel, Math.random);
    const e = aEnd(q);
    if (distancia(centrado(q), p.location) <= minimo || !libre(p.dimension, e, alto)) continue;
    p.dimension.spawnEntity(NS + tipo, centrado(q));
    for (let k = 0; k < 16; k++) {
      alma(p.dimension, { ...centrado(q), y: q.y + Math.random() * 2 });
    }
    return;
  }
}

function guardar(p: Player, conGargolas: boolean): void {
  if (peleaActiva() && enArena(aJava(p.location))) return;
  const d = p.dimension;
  const nivel = nivelDe(aJava(p.location));
  const y = nivel === "plaza" ? ATALAYA.base : ATALAYA.base + nivel * ATALAYA.subida;
  const centro = { x: ISLA.x, y, z: nivel === "plaza" ? ISLA.z - ATALAYA.radio - 7 : ISLA.z };
  const rellano = (e: Entity) => {
    const q = aJava(e.location);
    return Math.abs(q.x - centro.x) <= ATALAYA.radio && Math.abs(q.z - centro.z) <= ATALAYA.radio && Math.abs(q.y - (centro.y + 2)) <= 5;
  };
  const caballeros = contar(d, "caballero_espectral");
  if (caballeros.length < 10) {
    if (caballeros.filter(rellano).length < 2) poner(p, "caballero_espectral", nivel, 6, 3);
    const colosos = contar(d, "coloso");
    if (colosos.length < 4 && !colosos.some(rellano)) poner(p, "coloso", nivel, 8, 4);
  }
  if (!conGargolas) return;
  let n = contar(d, "gargola", 20).length;
  for (const q of posaderos().sort(() => Math.random() - 0.5)) {
    if (n >= 14) break;
    const pos = centrado(q);
    if (distancia(pos, p.location) <= 12 || !libre(d, aEnd(q), 2)) continue;
    if (d.getEntities({ location: pos, maxDistance: 2.5 }).some((e) => e.typeId.startsWith(NS))) continue;
    const g = d.spawnEntity(NS + "gargola", pos);
    ponerPosadero(g, pos);
    // Mirando hacia fuera de la torre.
    g.setRotation({ x: 0, y: (Math.atan2(q.x - ISLA.x, -(q.z - ISLA.z)) * 180) / Math.PI + 180 });
    n++;
  }
}

registrar("limbo_guardias", () => {
  let vueltas = 0;
  system.runInterval(() => {
    vueltas++;
    if (!limboListo() || world.getDifficulty() === "Peaceful") return;
    const p = jugadoresEnLimbo().find((j) => j.getGameMode() !== GameMode.Spectator && enAtalaya(aJava(j.location)));
    if (p) guardar(p, vueltas % 10 === 0);
  }, 20);
});
