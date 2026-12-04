import { LLEGADA, Punto } from "./constantes";

export function elegirLlegada(llegadas: number[][], aleatorio: () => number): Punto {
  const l = llegadas[Math.floor(aleatorio() * llegadas.length)];
  return l ? { x: l[0], y: l[1], z: l[2] } : LLEGADA;
}
