/** Qué piezas faltan por colocar (puro). El estado es una cadena con 8 caracteres de hash por pieza. */
export interface Pieza {
  x: number;
  y: number;
  z: number;
  hash: string;
  estructura?: string;
  relleno?: string;
  /** Cofres y barriles, relativos a la esquina. */
  cofres?: number[][];
  /** Capas lisas recortadas de la estructura: se rellenan aparte. */
  abajo?: { alto: number; bloque: string };
  arriba?: { alto: number; bloque: string };
}

const TESELA = 160;
const hashDe = (hashes: string, i: number) => hashes.slice(i * 8, i * 8 + 8);

export function pendientes(piezas: readonly Pieza[], hashes: string): number[] {
  const r: number[] = [];
  piezas.forEach((p, i) => {
    if (hashDe(hashes, i) !== p.hash) r.push(i);
  });
  return r;
}

export function marcar(hashes: string, i: number, hash: string): string {
  const base = hashes.padEnd((i + 1) * 8, "-");
  return base.slice(0, i * 8) + hash + base.slice((i + 1) * 8);
}

export function progreso(piezas: readonly Pieza[], hashes: string): number {
  if (!piezas.length) return 100;
  return Math.floor((100 * (piezas.length - pendientes(piezas, hashes).length)) / piezas.length);
}

export interface Tesela {
  /** Esquina en coordenadas Java. */
  desde: { x: number; y: number; z: number };
  indices: number[];
}

/** Agrupa por cuadros de 10×10 chunks: lo que cubre una ticking area. */
export function teselas(piezas: readonly Pieza[], indices: number[]): Tesela[] {
  const r = new Map<string, Tesela>();
  for (const i of indices) {
    const p = piezas[i];
    const x = Math.floor((p.x + 160) / TESELA) * TESELA - 160;
    const z = Math.floor((p.z + 64) / TESELA) * TESELA - 64;
    let t = r.get(`${x},${z}`);
    if (!t) r.set(`${x},${z}`, (t = { desde: { x, y: 0, z }, indices: [] }));
    t.indices.push(i);
  }
  return [...r.values()];
}
