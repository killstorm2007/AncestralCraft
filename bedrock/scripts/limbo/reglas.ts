/** Reglas del Limbo (puro). Coordenadas Java. */
import { ABISMO, CAJA, Punto, SUELO_Y } from "./constantes";

const COLOCAN = /(bucket|flint_and_steel|fire_charge|:redstone|:string|_skull|_head|_door|_sign)$/;

/** ¿Usar este objeto sobre un bloque pondría o cambiaría algo? */
export function colocable(item: string, esBloque: boolean): boolean {
  return esBloque || COLOCAN.test(item);
}

export function enAbismo(p: Punto): "no" | "cayendo" | "escapa" {
  const dx = p.x - (ABISMO.x + 0.5);
  const dz = p.z - (ABISMO.z + 0.5);
  const radio = ABISMO.radio + 1.5;
  if (dx * dx + dz * dz > radio * radio || p.y > SUELO_Y + 2) return "no";
  return p.y > SUELO_Y - 28 ? "cayendo" : "escapa";
}

/** Punto dentro de la caja al que devolver a quien se sale, o undefined si está dentro. */
export function limitar(p: Punto): Punto | undefined {
  const x = Math.max(CAJA.x0 + 2, Math.min(CAJA.x1 - 2, p.x));
  const z = Math.max(CAJA.z0 + 2, Math.min(CAJA.z1 - 2, p.z));
  return x === p.x && z === p.z ? undefined : { x, y: p.y, z };
}

/** ¿Sigue la espera tras la última penalización por agua? */
export function toleraAgua(ultima: number | undefined, ahora: number): boolean {
  return ultima !== undefined && ahora - ultima < 40;
}

/** Restos de las plantas de coro del End, rotas al colocar el Limbo encima. */
export function esResto(item: string): boolean {
  return item === "minecraft:chorus_fruit" || item === "minecraft:chorus_flower";
}

export function debeEliminarse(tipo: string, familias: string[]): boolean {
  if (tipo.startsWith("ancestralcraft:")) return false;
  return familias.includes("mob") && !familias.includes("player") && !familias.includes("inanimate");
}
