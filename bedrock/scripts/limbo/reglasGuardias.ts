/** Dónde van los guardias de la atalaya (puro; port de LimboAtalayaGenerator y LimboEvents). */
import { ATALAYA, ISLA, Punto } from "./constantes";

const enCirculo = (angulo: number, radio: number, y: number): Punto => ({
  x: ISLA.x + Math.round(Math.sin(angulo) * radio),
  y,
  z: ISLA.z - Math.round(Math.cos(angulo) * radio),
});

export function posaderos(): Punto[] {
  const r: Punto[] = [];
  for (let n = 1; n < ATALAYA.vueltas; n++) {
    const y = ATALAYA.base + n * ATALAYA.subida + 1;
    for (let q = 0; q < 8; q++) r.push(enCirculo((q * Math.PI) / 4 + Math.PI / 8, ATALAYA.radio + 1, y));
    for (let q = 0; q < 3; q++) r.push(enCirculo((q * Math.PI) / 2 + Math.PI / 4, 9, y - 1));
  }
  return r;
}

export function puntoDescansillo(n: number, aleatorio: () => number): Punto {
  const angulo = 0.6 + aleatorio() * (2 * Math.PI - 0.6 - ATALAYA.ventana - 0.2);
  return enCirculo(angulo, ATALAYA.nucleo + 2 + aleatorio() * 6, ATALAYA.base + n * ATALAYA.subida);
}

export function puntoPlaza(aleatorio: () => number): Punto {
  return {
    x: ISLA.x + Math.floor(aleatorio() * 9) - 4,
    y: ATALAYA.base,
    z: ISLA.z - ATALAYA.radio - 3 - Math.floor(aleatorio() * 9),
  };
}

/** Descansillo en el que está el jugador, o "plaza" si está fuera de la torre. */
export function nivelDe(p: Punto): number | "plaza" {
  const y = p.y - ATALAYA.base;
  if ((p.x - ISLA.x) ** 2 + (p.z - ISLA.z) ** 2 >= ATALAYA.radio * ATALAYA.radio || y <= -2) return "plaza";
  return Math.max(0, Math.min(ATALAYA.vueltas - 1, Math.round(y / ATALAYA.subida)));
}
