/** Reglas de las espadas (puro; port de entity/espada). */
export interface Punto { x: number; y: number; z: number }

export const ESPADAS = {
  "ancestralcraft:espada_ancestral": { dano: 10, alcance: 12, ancho: 3, tono: 0.7, limbo: false },
  "ancestralcraft:espada_limbo": { dano: 14, alcance: 16, ancho: 4, tono: 0.5, limbo: true },
} as const;

export const ESPERA_TAJO = 120;
export const ESPERA_CABEZAS = 600;
export const VELOCIDAD_TAJO = 1.2;

export interface Blanco {
  typeId: string;
  familias: string[];
  domado: boolean;
  apuntaJugador: boolean;
  dormida: boolean;
}

const AMIGOS = ["villager", "wandering_trader", "irongolem", "snowgolem"];
/** Hostiles de familia que en Java son neutrales: no se les provoca. */
const NEUTRALES = ["enderman", "zombie_pigman", "piglin", "spider"];

export function cortable(e: Blanco): boolean {
  if (!e.familias.includes("mob") || e.familias.includes("player") || e.familias.includes("inanimate")) return false;
  if (e.apuntaJugador) return true;
  return !e.domado && !e.familias.some((f) => AMIGOS.includes(f));
}

export function enPelea(e: Blanco): boolean {
  if (!cortable(e)) return false;
  if (e.apuntaJugador) return true;
  return e.familias.includes("monster") && !e.dormida && !e.familias.some((f) => NEUTRALES.includes(f));
}

/** Cinco puntos a lo ancho de la media luna. `mira` es la dirección de avance. */
export function puntosDelTajo(centro: Punto, mira: Punto, ancho: number): Punto[] {
  const largo = Math.hypot(mira.x, mira.z) || 1;
  const lado = { x: mira.z / largo, z: -mira.x / largo };
  const medio = ancho / 2 - 0.5;
  return [-2, -1, 0, 1, 2].map((i) => ({
    x: centro.x + (lado.x * medio * i) / 2, y: centro.y, z: centro.z + (lado.z * medio * i) / 2,
  }));
}

/** `pies` es la posición de la víctima; se le supone la talla de una persona. */
export function tocaTajo(puntos: Punto[], pies: Punto): boolean {
  return puntos.some((p) => Math.abs(p.x - pies.x) <= 1 && Math.abs(p.z - pies.z) <= 1
    && p.y >= pies.y - 0.7 && p.y <= pies.y + 2.6);
}

export function danoACabeza(dano: number, arma: string): { dano: number; quema: boolean } {
  const espada = ESPADAS[arma as keyof typeof ESPADAS];
  return espada ? { dano: dano * 2, quema: espada.limbo } : { dano, quema: false };
}
