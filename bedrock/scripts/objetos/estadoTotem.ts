/** Decide qué hacer con el Tótem del Alma en cada revisión (puro, sin el juego). */
export type Accion = "convertir_a_vanilla" | "devolver_a_alma" | "salto" | "nada";

export interface Antes {
  /** En la revisión anterior había un tótem vanilla marcado en la mano secundaria. */
  manoSecundariaMarcada: boolean;
}

export interface Ahora {
  manoSecundaria: "alma" | "marcado" | "otro" | "vacia";
  /** Tótems marcados en la mochila o en el cursor. */
  marcadosEnInventario: number;
  /** El jugador acaba de recibir los efectos de un tótem (Regeneración II recién puesta). */
  efectosTotem: boolean;
}

/** En Bedrock el tótem da Regeneración II durante 40 s (800 ticks); las pociones duran mucho menos. */
export function esEfectoDeTotem(amplificador: number, duracion: number): boolean {
  return amplificador === 1 && duracion >= 760;
}

export function decidir(antes: Antes, ahora: Ahora): Accion[] {
  const acciones: Accion[] = [];
  if (ahora.manoSecundaria === "alma") acciones.push("convertir_a_vanilla");
  if (ahora.marcadosEnInventario > 0) acciones.push("devolver_a_alma");
  const desaparecio = antes.manoSecundariaMarcada && ahora.manoSecundaria !== "marcado";
  if (desaparecio && ahora.marcadosEnInventario === 0 && ahora.efectosTotem) acciones.push("salto");
  return acciones.length ? acciones : ["nada"];
}
