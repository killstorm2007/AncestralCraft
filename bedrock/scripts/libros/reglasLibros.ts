/** Reglas de los libros y de «Tu camino» (puro). */
export function atrilEn(atriles: { pos: number[] }[], p: { x: number; y: number; z: number }): number {
  return atriles.findIndex((a) => a.pos[0] === p.x && a.pos[1] === p.y && a.pos[2] === p.z);
}

export interface Situacion {
  /** Identificadores sin prefijo de lo que el jugador lleva encima. */
  objetos: ReadonlySet<string>;
  /** Posición Java si está en el Limbo. */
  limbo?: { x: number; y: number; z: number };
}

const todos = (s: Situacion, ids: string[]) => ids.every((i) => s.objetos.has(i));
const SELLOS = ["sello_negro", "sello_blanco", "sello_rojo", "sello_amarillo"];

/** Los mismos criterios que los logros del Java. La Hidra aún no existe en Bedrock. */
const PASOS: Record<string, (s: Situacion) => boolean> = {
  espada_ancestral: (s) => s.objetos.has("espada_ancestral"),
  armadura_ancestral: (s) =>
    todos(s, ["casco_ancestral", "pechera_ancestral", "pantalones_ancestrales", "botas_ancestrales"]),
  "limbo/desterrado": (s) => s.limbo !== undefined,
  "limbo/ecos": (s) => ["negra", "blanca", "roja", "amarilla"].some((c) => s.objetos.has("esencia_" + c)),
  // La esencia del alma solo sale de un Tótem del Alma usado.
  "limbo/alma": (s) => s.objetos.has("esencia_alma"),
  "limbo/cuatro_sellos": (s) => todos(s, SELLOS),
  "limbo/tesoro": ({ limbo: p }) =>
    !!p && p.x >= -15 && p.x <= 15 && p.y >= 63 && p.y <= 78 && p.z >= 337 && p.z <= 346,
  "limbo/atalaya": ({ limbo: p }) =>
    !!p && p.x >= -60 && p.x <= 60 && p.y >= 230 && p.y <= 260 && p.z >= 630 && p.z <= 750,
  "limbo/leyenda": (s) =>
    todos(s, ["espada_limbo", "casco_limbo", "pechera_limbo", "pantalones_limbo", "botas_limbo"]),
};

/** Añade a los pasos hechos los que la situación cumple. */
export function avanzar(hechos: readonly string[], camino: readonly string[], s: Situacion): string[] {
  return camino.filter((p) => hechos.includes(p) || PASOS[p]?.(s) === true);
}

export type Estado = "hecho" | "toca" | "pendiente";

export function estados(hechos: readonly string[], camino: readonly string[]): Estado[] {
  const toca = camino.findIndex((p) => !hechos.includes(p));
  return camino.map((p, i) => (hechos.includes(p) ? "hecho" : i === toca ? "toca" : "pendiente"));
}
