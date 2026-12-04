/** El rompecabezas de los cuatro altares (puro; port de LimboAltares). */
import type { RawMessage } from "@minecraft/server";
import { msg, t } from "../textos";
import { Punto } from "./constantes";

export const ALTARES: readonly Punto[] = [
  { x: -21, y: 67, z: 302 }, { x: -21, y: 67, z: 328 }, { x: 21, y: 67, z: 302 }, { x: 21, y: 67, z: 328 },
];
const NOMBRES = ["negro", "blanco", "rojo", "amarillo"];
export const sello = (i: number) => t("item.ancestralcraft.sello_" + NOMBRES[i]);
export const COLORES = ["black", "white", "red", "yellow"];
export const PUERTA = { desde: { x: 9, y: 65, z: 335 }, hasta: { x: 11, y: 69, z: 336 } };
export const VELAS_PUERTA: readonly Punto[] = [8, 9, 11, 12].map((x) => ({ x, y: 71, z: 334 }));
export const TODOS = 15;

const SELLOS = NOMBRES.map((c) => "ancestralcraft:sello_" + c);

export function indiceAltar(p: Punto): number {
  return ALTARES.findIndex((a) => p.x === a.x && p.z === a.z && Math.abs(p.y - a.y) <= 2);
}

export interface Resultado {
  mascara: number;
  aviso?: RawMessage;
  gasta: boolean;
  abre: boolean;
}

export function resolver(mascara: number, altar: number, item: string | undefined): Resultado {
  const no = (aviso: RawMessage): Resultado => ({ mascara, aviso, gasta: false, abre: false });
  if (mascara & (1 << altar)) return no(msg("altar_lleno"));
  if (item !== SELLOS[altar]) {
    return no(item && SELLOS.includes(item)
      ? msg("altar_rechaza", sello(altar))
      : msg("altar_vacio", t("color.ancestralcraft." + NOMBRES[altar])));
  }
  const nueva = mascara | (1 << altar);
  return { mascara: nueva, gasta: true, abre: nueva === TODOS };
}
