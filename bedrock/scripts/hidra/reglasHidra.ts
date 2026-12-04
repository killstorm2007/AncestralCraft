/** La Hidra (puro; port de EstadoCabezas, EscaladoHidra, FaseHidra y GeometriaHidra). */
import { danoACabeza } from "../espadas/reglasEspadas";

export type Estado = "viva" | "munon" | "quemada";
export interface Cabeza { vida: number; estado: Estado; espera: number }
export interface Hidra { vida: number; cabezas: Cabeza[]; jugadores: number }

export const CABEZAS = 8;
export const VIDA = 500;
export const VIDA_CABEZA = 60;
export const CURACION = 40;
const MAX_JUGADORES = 6;

export const nueva = (): Hidra => ({
  vida: VIDA,
  cabezas: Array.from({ length: CABEZAS }, () => ({ vida: VIDA_CABEZA, estado: "viva" as Estado, espera: 0 })),
  jugadores: 1,
});

export const leer = (texto: string | undefined): Hidra => (texto ? (JSON.parse(texto) as Hidra) : nueva());

const limitar = (n: number) => Math.max(1, Math.min(MAX_JUGADORES, n));
export const escalaCuerpo = (n: number) => 1 + 0.6 * (limitar(n) - 1);
export const escalaCabeza = (n: number) => 1 + 0.3 * (limitar(n) - 1);
export const fase = (vida: number): 1 | 2 | 3 => (vida > VIDA * 0.6 ? 1 : vida > VIDA * 0.25 ? 2 : 3);
/** Cuánto queda (0 a 1) del tramo de vida de una fase (FaseHidra.restante). */
export function restante(f: 1 | 2 | 3, vida: number): number {
  const [desde, hasta] = f === 1 ? [0.6, 1] : f === 2 ? [0.25, 0.6] : [0, 0.25];
  return Math.max(0, Math.min(1, (vida / VIDA - desde) / (hasta - desde)));
}

/**
 * Estado de la barra: «n0»..«n96» (32 niveles por tramo), «p» cuando la furia late
 * y «f1»/«f2» para el destello del tramo de la fase que acaba de terminar.
 */
export function codigoBarra(vida: number, latido: boolean, rota: 0 | 1 | 2): string {
  if (rota) return "f" + rota;
  const n = ([1, 2, 3] as const).reduce((s, f) => s + Math.ceil(restante(f, vida) * 32 - 1e-9), 0);
  return (latido && fase(vida) === 3 ? "p" : "n") + n;
}

export const vivas = (h: Hidra) => h.cabezas.flatMap((c, i) => (c.estado === "viva" ? [i] : []));

export function danarCuerpo(h: Hidra, dano: number): void {
  h.vida = Math.max(0, h.vida - (dano * (1 - 0.1 * vivas(h).length)) / escalaCuerpo(h.jugadores));
}

export function quemar(h: Hidra, i: number): boolean {
  const c = h.cabezas[i];
  if (c.estado !== "munon") return false;
  c.estado = "quemada";
  c.espera = 0;
  // Pedido por el usuario (Java no lo hace): con las ocho cabezas quemadas, la Hidra muere.
  if (h.cabezas.every((x) => x.estado === "quemada")) h.vida = 0;
  return true;
}

export type Golpe = "nada" | "herida" | "cortada" | "quemada";

export function danarCabeza(h: Hidra, i: number, dano: number, arma: string | undefined): Golpe {
  const c = h.cabezas[i];
  if (c.estado !== "viva" || dano <= 0) return "nada";
  const d = danoACabeza(dano, arma ?? "");
  c.vida -= d.dano / escalaCabeza(h.jugadores);
  if (c.vida > 0) return "herida";
  c.vida = 0;
  c.estado = "munon";
  c.espera = fase(h.vida) === 3 ? 120 : 200;
  if (!d.quema) return "cortada";
  quemar(h, i);
  return "quemada";
}

/** Avanza los muñones; devuelve las cabezas que han renacido (y han curado al cuerpo). */
export function pasar(h: Hidra, ticks: number): number[] {
  const renacidas: number[] = [];
  h.cabezas.forEach((c, i) => {
    if (c.estado !== "munon" || (c.espera -= ticks) > 0) return;
    h.cabezas[i] = { vida: VIDA_CABEZA, estado: "viva", espera: 0 };
    h.vida = Math.min(VIDA, h.vida + CURACION);
    renacidas.push(i);
  });
  return renacidas;
}

export function contar(h: Hidra, presentes: number): void {
  h.jugadores = Math.max(h.jugadores, limitar(presentes));
}

/** Por cabeza: centro del cráneo y extremo del cuello cortado (x izquierda, y arriba, z delante). */
const REPOSO = [
  [-4.77, 4.95, 1.54, -3.87, 5.26, 1.70], [-5.31, 4.80, 5.38, -4.45, 5.09, 5.07],
  [-3.97, 4.85, 8.38, -3.37, 5.20, 7.71], [-1.61, 4.61, 9.63, -1.37, 5.02, 8.79],
  [1.61, 4.61, 9.63, 1.37, 5.02, 8.79], [3.97, 4.85, 8.38, 3.37, 5.20, 7.71],
  [5.31, 4.80, 5.38, 4.45, 5.09, 5.07], [4.77, 4.95, 1.54, 3.87, 5.26, 1.70],
];

export function posCabeza(
  cuerpo: { x: number; y: number; z: number }, giro: number, i: number, viva: boolean,
): { x: number; y: number; z: number } {
  const [x, y, z] = REPOSO[i].slice(viva ? 0 : 3);
  const a = (giro * Math.PI) / 180;
  return {
    x: cuerpo.x + x * Math.cos(a) - z * Math.sin(a),
    y: cuerpo.y + y,
    z: cuerpo.z + z * Math.cos(a) + x * Math.sin(a),
  };
}
