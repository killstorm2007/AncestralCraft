/** Reglas de los corazones (puro, sin el juego). */
export function usarCorazonRojo(sumado: boolean): { gastar: boolean; sonido?: { id: "random.burp"; tono: 1.2 } } {
  if (!sumado) return { gastar: false };
  return { gastar: true, sonido: { id: "random.burp", tono: 1.2 } };
}

/** Corazón Amarillo: Absorción V (amplificador 4) durante 2 minutos, como CorazonAmarilloItem. */
export const ABSORCION = { efecto: "absorption", amplificador: 4, ticks: 2400 } as const;
