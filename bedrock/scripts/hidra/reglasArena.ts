/** La arena de la cima (puro; port de LimboArenaJefe). Coordenadas Java. */
import { ISLA, Punto } from "../limbo/constantes";

export const CIMA = 233;
export const CENTRO: Punto = { x: ISLA.x + 0.5, y: CIMA, z: ISLA.z + 0.5 };
export const RADIO = 92;
export const ENFRIAMIENTO = 12000;
export const RETIRADA = 600;
/** Java la suelta 30 bloques arriba; el End de Bedrock acaba en Y=256. */
export const APARICION = CIMA + 16;

export function enArena(p: Punto): boolean {
  return Math.hypot(p.x - CENTRO.x, p.z - CENTRO.z) <= RADIO && p.y >= CIMA - 12 && p.y <= CIMA + 60;
}

export function pisaSello(p: Punto): boolean {
  return Math.hypot(p.x - CENTRO.x, p.z - CENTRO.z) <= 1.5 && Math.floor(p.y) === CIMA;
}

/** Hueco por donde llega la escalera, relativo al centro de la isla. */
export function enLlegada(dx: number, dz: number): boolean {
  const d = Math.hypot(dx, dz);
  let a = Math.atan2(dx, -dz);
  if (a < 0) a += 2 * Math.PI;
  return d > 15.5 && d <= 21.5 && a > 2 * Math.PI - 1.4;
}
