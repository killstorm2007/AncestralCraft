import { expect, test } from "vitest";
import { loreDe } from "../scripts/objetos/lore";
import datos from "../datos/objetos.json";

// El Códice no lleva descripción.
const ids = datos.objetos.filter((o) => o.id !== "codice").map((o) => "ancestralcraft:" + o.id);

test("todos los objetos tienen descripción traducible", () => {
  expect(ids).toHaveLength(31);
  for (const id of ids) expect(JSON.stringify(loreDe(id)), id).toContain("desc.ancestralcraft");
});

test("no hay más de 20 líneas (límite de Bedrock)", () => {
  for (const id of ids) expect(loreDe(id)!.length, id).toBeLessThanOrEqual(20);
});

test("objetos ajenos no tienen descripción", () => {
  expect(loreDe("minecraft:stone")).toBeUndefined();
});
