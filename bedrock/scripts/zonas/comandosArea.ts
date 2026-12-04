/** Textos de los comandos de ticking area (puro, sin el juego, para poder probarlo). */
export interface Punto { x: number; y: number; z: number }

export const PREFIJO_AREA = "ac_";

export function nombreArea(id: string): string {
  return PREFIJO_AREA + id;
}

const coords = (p: Punto) => `${Math.floor(p.x)} ${Math.floor(p.y)} ${Math.floor(p.z)}`;

export function comandoAñadir(id: string, desde: Punto, hasta: Punto): string {
  return `tickingarea add ${coords(desde)} ${coords(hasta)} ${nombreArea(id)}`;
}

export function comandoQuitar(id: string): string {
  return `tickingarea remove ${nombreArea(id)}`;
}
