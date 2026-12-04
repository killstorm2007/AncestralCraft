/** Cuidados para que nadie quede enterrado, encerrado o sin sus cosas (puro). */
import { PIEZA, Punto } from "./constantes";

/** ¿Le afecta sustituir la pieza? Dentro, con la cabeza dentro o de pie sobre su capa de arriba. */
export function afectado(p: Punto, pieza: Punto): boolean {
  return p.x >= pieza.x && p.x < pieza.x + PIEZA && p.z >= pieza.z && p.z < pieza.z + PIEZA
    && p.y > pieza.y - 2 && p.y <= pieza.y + PIEZA + 1;
}

export interface Casillas<T> {
  size: number;
  getItem(i: number): T | undefined;
  setItem(i: number, v: T | undefined): void;
}

/** Guarda lo que hay en los contenedores y devuelve cómo ponerlo en los nuevos. Los vacíos no se tocan. */
export function conservarContenido<T>(contenedores: () => (Casillas<T> | undefined)[]): () => void {
  const antes = contenedores().map((c) => c && Array.from({ length: c.size }, (_, i) => c.getItem(i)));
  return () => {
    const nuevos = contenedores();
    antes.forEach((items, n) => {
      const c = nuevos[n];
      if (!c || !items?.some((v) => v !== undefined)) return;
      items.forEach((v, i) => c.setItem(i, v));
    });
  };
}

export async function hastaConseguirlo(
  accion: () => Promise<void>, esperar: () => Promise<void>, avisar: (e: unknown) => void,
): Promise<void> {
  for (;;) {
    try {
      return await accion();
    } catch (e) {
      avisar(e);
      await esperar();
    }
  }
}

export async function conAlternativa(principal: () => Promise<unknown>, respaldo: () => unknown): Promise<void> {
  try {
    await principal();
  } catch (e) {
    console.warn(`[AncestralCraft] ${e}`);
    respaldo();
  }
}
