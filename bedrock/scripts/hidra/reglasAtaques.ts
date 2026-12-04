/** Qué ataques en el suelo tocan este tick (puro; port de AtaquesHidra.pelearEnSuelo). */
export type Ataque = "garra" | "mordida" | "cono" | "coletazo";

export interface Situacion {
  fase: 1 | 2 | 3;
  /** Distancia horizontal del objetivo al borde del cuerpo. */
  borde: number;
  /** Distancia del objetivo a la cabeza viva más cercana. */
  cabezaCerca: number;
  /** Ticks que faltan para cada ataque. La mordida además exige tener una cabeza encima. */
  esperas: Record<Ataque, number>;
}

export const ESPERAS: Record<Ataque, number> = { garra: 40, mordida: 30, cono: 120, coletazo: 160 };

export function elegir(s: Situacion): Ataque[] {
  const listo = (a: Ataque) => s.esperas[a] <= 0;
  const r: Ataque[] = [];
  if (listo("garra") && s.borde < 4) r.push("garra");
  if (listo("mordida")) r.push("mordida");
  if (listo("cono") && s.borde > 5 && s.borde < 16 && s.cabezaCerca <= 8) r.push("cono");
  if (s.fase === 3 && listo("coletazo")) r.push("coletazo");
  return r;
}
