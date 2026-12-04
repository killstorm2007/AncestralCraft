/** Cálculo de la vida máxima (port de LimboHealthData; puro, sin el juego). */
export const SALUD_BASE = 20;
export const SALUD_MINIMA = 2;
export const SALUD_POR_CORAZON = 2;
export const SALUD_MAXIMA = 100;
export const MAX_CORAZONES_GANADOS = (SALUD_MAXIMA - SALUD_BASE) / SALUD_POR_CORAZON;

/** Límites de los grupos de vida de player.json. */
export const VIDA_GRUPO_MIN = 1;
export const VIDA_GRUPO_MAX = 110;

const BONUS: Record<string, number> = {
  "ancestralcraft:casco_ancestral": 1,
  "ancestralcraft:pechera_ancestral": 1,
  "ancestralcraft:pantalones_ancestrales": 1,
  "ancestralcraft:botas_ancestrales": 1,
  "ancestralcraft:casco_limbo": 2,
  "ancestralcraft:pechera_limbo": 2,
  "ancestralcraft:pantalones_limbo": 2,
  "ancestralcraft:botas_limbo": 2,
};

const limitar = (v: number, min: number, max: number) => Math.max(min, Math.min(max, v));

export function saludObjetivo(ganados: number, perdidos: number): number {
  return limitar(SALUD_BASE + ganados * SALUD_POR_CORAZON - perdidos * SALUD_POR_CORAZON, SALUD_MINIMA, SALUD_MAXIMA);
}

export function bonusArmadura(piezas: string[]): number {
  return piezas.reduce((total, id) => total + (BONUS[id] ?? 0), 0);
}

export function saludMaximaTotal(ganados: number, perdidos: number, piezas: string[]): number {
  return limitar(saludObjetivo(ganados, perdidos) + bonusArmadura(piezas), VIDA_GRUPO_MIN, VIDA_GRUPO_MAX);
}

export function vidaTrasCambio(vidaActual: number, nuevaMaxima: number): number {
  return Math.min(vidaActual, nuevaMaxima);
}

export function ganarCorazon(ganados: number, _perdidos: number): { ganados: number; cambiado: boolean } {
  if (ganados >= MAX_CORAZONES_GANADOS) return { ganados, cambiado: false };
  return { ganados: ganados + 1, cambiado: true };
}

export function perderCorazon(ganados: number, perdidos: number): { perdidos: number; cambiado: boolean } {
  if (saludObjetivo(ganados, perdidos) <= SALUD_MINIMA) return { perdidos, cambiado: false };
  return { perdidos: perdidos + 1, cambiado: true };
}

/** Como en Java: quita los corazones perdidos y también los ganados, y deja la vida en la base. */
export function restaurarCorazones(): { ganados: 0; perdidos: 0; vida: number } {
  return { ganados: 0, perdidos: 0, vida: SALUD_BASE };
}

/** Por qué cambia la vida máxima; decide qué pasa con la vida actual. */
export type MotivoCambio = "cambio" | "reaparicion" | "ganar" | "restaurar";

/** Vida actual tras aplicar una nueva vida máxima, como en Java según el motivo. */
export function vidaActualTras(motivo: MotivoCambio, anterior: number, maxima: number): number {
  switch (motivo) {
    case "reaparicion":
    case "ganar":
      return maxima;
    case "restaurar":
      return Math.min(SALUD_BASE, maxima);
    case "cambio":
      return vidaTrasCambio(anterior, maxima);
  }
}

export function textoVida(ganados: number, perdidos: number, calculada: number, real: number): string {
  return `ganados ${ganados}, perdidos ${perdidos}, vida máxima ${calculada} (real ${real})`;
}

const EMPUJE: Record<string, number> = {
  "ancestralcraft:casco_ancestral": 25,
  "ancestralcraft:pechera_ancestral": 25,
  "ancestralcraft:pantalones_ancestrales": 25,
  "ancestralcraft:botas_ancestrales": 25,
  "ancestralcraft:casco_limbo": 35,
  "ancestralcraft:pechera_limbo": 35,
  "ancestralcraft:pantalones_limbo": 35,
  "ancestralcraft:botas_limbo": 35,
};

/** Resistencia al empuje de la armadura puesta (0–1, en pasos de 0,05 hacia abajo), como los atributos de Java. */
export function empujeArmadura(piezas: string[]): number {
  const centesimas = Math.min(100, piezas.reduce((t, id) => t + (EMPUJE[id] ?? 0), 0));
  return (Math.floor(centesimas / 5) * 5) / 100;
}

/** ¿Hay que cambiar ahora la vida máxima? A un muerto se le aplica al reaparecer (forzar), no antes. */
export function debeAplicar(s: { vida: number; aplicada: unknown; maxima: number; forzar: boolean }): boolean {
  return s.forzar || (s.vida > 0 && s.aplicada !== s.maxima);
}
