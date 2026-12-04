/** Comportamiento de la gárgola (port de GargolaEntity.aiStep; puro, sin el juego). */
export interface Punto { x: number; y: number; z: number }

export const DISTANCIA_DESPERTAR = 9;
export const RANGO_CAZA = 28;
export const RANGO_BUSCAR = RANGO_CAZA * 0.6;
const ALCANCE = 2.3;
const ESPERA_ATAQUE = 30;
const TICKS_PARA_DORMIR = 60;
const LLEGADA = 0.8;

export interface EstadoGargola {
  dormida: boolean;
  /** Ticks hasta poder golpear otra vez. */
  espera: number;
  sinObjetivo: number;
}

export interface Entorno {
  /** Distancia a su presa, si la tiene y se le puede atacar. */
  distObjetivo?: number;
  /** Hay un jugador atacable al alcance de despertarla (dormida) o de fijarse en él (despierta). */
  hayCerca: boolean;
  distPosadero: number;
}

export type OrdenGargola =
  | "seguir_dormida" | "despertar" | "perseguir" | "elevarse" | "golpear" | "buscar" | "volver" | "dormir";

export function siguiente(e: EstadoGargola, n: Entorno): { estado: EstadoGargola; orden: OrdenGargola } {
  if (e.dormida) {
    return n.hayCerca
      ? { estado: { dormida: false, espera: 0, sinObjetivo: 0 }, orden: "despertar" }
      : { estado: e, orden: "seguir_dormida" };
  }
  if (n.distObjetivo === undefined || n.distObjetivo > RANGO_CAZA) {
    if (n.hayCerca) return { estado: e, orden: "buscar" };
    const sinObjetivo = e.sinObjetivo + 1;
    return n.distPosadero < LLEGADA && sinObjetivo > TICKS_PARA_DORMIR
      ? { estado: { dormida: true, espera: 0, sinObjetivo: 0 }, orden: "dormir" }
      : { estado: { ...e, sinObjetivo }, orden: "volver" };
  }
  if (e.espera > 0) return { estado: { ...e, espera: e.espera - 1, sinObjetivo: 0 }, orden: "elevarse" };
  return n.distObjetivo < ALCANCE
    ? { estado: { ...e, espera: ESPERA_ATAQUE, sinObjetivo: 0 }, orden: "golpear" }
    : { estado: { ...e, sinObjetivo: 0 }, orden: "perseguir" };
}

export function velocidad(actual: Punto, pos: Punto, destino: Punto, max: number): Punto {
  const d = { x: destino.x - pos.x, y: destino.y - pos.y, z: destino.z - pos.z };
  const dist = Math.hypot(d.x, d.y, d.z);
  if (dist < 0.001) return actual;
  const k = (Math.min(max, dist * 0.25) / dist) * 0.4;
  return { x: actual.x * 0.6 + d.x * k, y: actual.y * 0.6 + d.y * k, z: actual.z * 0.6 + d.z * k };
}
