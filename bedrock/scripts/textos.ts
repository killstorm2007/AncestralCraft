/** Mensajes traducibles: el idioma lo pone el cliente de cada jugador. */
import type { RawMessage } from "@minecraft/server";
import datos from "../datos/textos.json";

const RENGLONES = datos.renglones as Record<string, boolean[]>;

export function t(clave: string, ...con: (string | RawMessage)[]): RawMessage {
  const renglones = RENGLONES[clave];
  if (renglones) {
    const partes: RawMessage[] = [];
    renglones.forEach((hay, i) => {
      if (i) partes.push({ text: "\n" });
      if (hay) partes.push({ translate: `${clave}.l${i}` });
    });
    return { rawtext: partes };
  }
  if (!con.length) return { translate: clave };
  return { translate: clave, with: { rawtext: con.map((c) => (typeof c === "string" ? { text: c } : c)) } };
}

export const msg = (id: string, ...con: (string | RawMessage)[]): RawMessage => t("msg.ancestralcraft." + id, ...con);
