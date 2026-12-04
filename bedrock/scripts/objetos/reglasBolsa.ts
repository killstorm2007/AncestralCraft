/** Reglas de la Bolsa Ancestral (puro, sin el juego). */
export const BOLSA = "ancestralcraft:bolsa_ancestral";
export const BARRA_RAPIDA = 9;

export interface Pila {
  typeId: string;
  amount: number;
}

/** Cada cambio se guarda con un número de versión nuevo: la anterior no se borra hasta tener la siguiente. */
export function nombreEstructura(id: string, version: number): string {
  return `ancestralcraft:bolsa_${id}_${version}`;
}

export function nuevoIdBolsa(aleatorio: () => number): string {
  let id = "";
  for (let i = 0; i < 16; i++) id += Math.floor(aleatorio() * 16).toString(16);
  return id;
}

/** Casillas del inventario que se pueden guardar, desde `desde`. Una bolsa no entra en otra, como en Java. */
export function casillasGuardables(inventario: (Pila | undefined)[], desde: number): number[] {
  const r: number[] = [];
  inventario.forEach((p, i) => {
    if (i >= desde && p && p.typeId !== BOLSA) r.push(i);
  });
  return r;
}

/** ¿Sigue en la casilla lo mismo que se vio al abrir el menú? */
export function sigueIgual(visto: Pila, ahora: Pila | undefined): boolean {
  return !!ahora && ahora.typeId === visto.typeId && ahora.amount === visto.amount;
}

/** Altura del hueco de aire más alto entre `arriba` y `abajo`. */
export function primerHueco(arriba: number, abajo: number, esAire: (y: number) => boolean): number | undefined {
  for (let y = arriba; y >= abajo; y--) if (esAire(y)) return y;
  return undefined;
}

interface Casillas<T> {
  firstEmptySlot(): number | undefined;
  moveItem(origen: number, destino: number, otro: T): void;
}

/**
 * Mueve pilas enteras a casillas vacías hasta que no quepan más. Devuelve cuántas ha movido y cómo deshacerlo.
 * Si una falla a medias, devuelve las anteriores a su sitio antes de dar el error: no se pierde ninguna.
 */
export function moverPilas<T extends Casillas<T>>(
  de: T, a: T, casillas: number[],
): { movidas: number; deshacer: () => void } {
  const hechas: [number, number][] = [];
  const deshacer = () => hechas.splice(0).reverse().forEach(([o, d]) => a.moveItem(d, o, de));
  try {
    for (const origen of casillas) {
      const destino = a.firstEmptySlot();
      if (destino === undefined) break;
      de.moveItem(origen, destino, a);
      hechas.push([origen, destino]);
    }
  } catch (e) {
    deshacer();
    throw e;
  }
  return { movidas: hechas.length, deshacer };
}
