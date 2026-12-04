/** Descripciones (lore) de los objetos, sacadas de item/Descripciones.java (datos/lore.json). */
import type { RawMessage } from "@minecraft/server";
import datos from "../../datos/lore.json";

const LORE = datos as unknown as Record<string, RawMessage[]>;

export function loreDe(id: string): RawMessage[] | undefined {
  if (!id.startsWith("ancestralcraft:")) return undefined;
  return LORE[id.slice("ancestralcraft:".length)];
}
