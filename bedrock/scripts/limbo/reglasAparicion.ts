/** Aparición de fantasmas (puro; port de LimboEvents). */
import { ABISMO, FORTALEZA } from "./constantes";

export const MAX_CERCANOS = 8;

export function zonaSegura(x: number, z: number): boolean {
  return Math.abs(x - ABISMO.x) < 34 && z > -40 && z < ABISMO.z + 28;
}

export function enCavernaFortaleza(x: number, z: number): boolean {
  return (x - FORTALEZA.x) ** 2 + (z - FORTALEZA.z) ** 2 < 135 * 135;
}

/** r de 0 a 99. */
export function elegirTipo(r: number, enFortaleza: boolean): string {
  const [a, b, c] = enFortaleza ? [25, 45, 75] : [45, 72, 90];
  const color = r < a ? "negro" : r < b ? "blanco" : r < c ? "rojo" : "amarillo";
  return "ancestralcraft:fantasma_" + color;
}

/** Una de cada cinco veces vienen 2 o 3, sin pasar del límite. */
export function tamanoGrupo(a: number, b: number, cercanos: number): number {
  const n = a < 0.2 ? 2 + Math.floor(b * 2) : 1;
  return Math.min(n, MAX_CERCANOS - cercanos);
}
