/** Geografía del Limbo (puro). Las coordenadas "Java" son las del mod; en Bedrock se desplazan al End lejano. */
export interface Punto { x: number; y: number; z: number }

export const DIMENSION = "minecraft:the_end";
export const ORIGEN = { x: 150000, z: 150000 };
export const CAJA = { x0: -160, x1: 160, z0: -64, z1: 832 };
export const PIEZA = 32;
export const SUELO_Y = 64;
export const LLEGADA: Punto = { x: 0, y: 65, z: -14 };
export const ABISMO = { x: 0, z: 120, radio: 7 };
export const FORTALEZA = { x: 0, z: 306 };
export const ISLA = { x: 0, z: 690 };
export const ATALAYA = { base: 101, radio: 24, nucleo: 5.5, subida: 22, vueltas: 6, ventana: 1.4 };

export const aEnd = (p: Punto): Punto => ({ x: p.x + ORIGEN.x, y: p.y, z: p.z + ORIGEN.z });
export const aJava = (p: Punto): Punto => ({ x: p.x - ORIGEN.x, y: p.y, z: p.z - ORIGEN.z });

export function enCaja(dimension: string, p: Punto): boolean {
  if (dimension !== DIMENSION) return false;
  const j = aJava(p);
  return j.x >= CAJA.x0 && j.x < CAJA.x1 && j.z >= CAJA.z0 && j.z < CAJA.z1;
}
