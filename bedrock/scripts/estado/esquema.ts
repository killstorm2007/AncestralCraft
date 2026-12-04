/** Estado guardado con versión de esquema (puro, sin el juego). */
export type Valor = string | number | boolean;

export interface Almacen {
  get(clave: string): Valor | undefined;
  set(clave: string, valor: Valor | undefined): void;
}

export const VERSION_ESQUEMA = 1;
export const CLAVE_ESQUEMA = "ancestralcraft:esquema";

export type Migracion = (a: Almacen) => void;

/** Clave = versión de destino. La migración N lleva un almacén de la versión N-1 a la N. */
export const MIGRACIONES: Record<number, Migracion> = {};

export function leerEntero(a: Almacen, clave: string, porDefecto = 0): number {
  const v = a.get(clave);
  if (typeof v !== "number" || !Number.isFinite(v)) return porDefecto;
  return Math.trunc(v);
}

/** Aplica en orden las migraciones pendientes y devuelve la versión final. */
export function migrar(a: Almacen, hasta = VERSION_ESQUEMA): number {
  const actual = leerEntero(a, CLAVE_ESQUEMA, 0);
  for (let v = actual + 1; v <= hasta; v++) {
    MIGRACIONES[v]?.(a);
  }
  const final = Math.max(actual, hasta);
  a.set(CLAVE_ESQUEMA, final);
  return final;
}
