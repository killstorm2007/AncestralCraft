import { expect, test } from "vitest";
import { decidir, Ahora } from "../scripts/objetos/estadoTotem";

const base: Ahora = { manoSecundaria: "vacia", marcadosEnInventario: 0, efectosTotem: false };

test("Tótem del Alma en la mano secundaria se convierte en tótem vanilla marcado", () => {
  expect(decidir({ manoSecundariaMarcada: false }, { ...base, manoSecundaria: "alma" })).toEqual(["convertir_a_vanilla"]);
});

test("tótem marcado movido a la mochila vuelve a ser del alma y no cuenta como salto", () => {
  expect(decidir({ manoSecundariaMarcada: true }, { ...base, marcadosEnInventario: 1 })).toEqual(["devolver_a_alma"]);
});

test("tótem marcado que desaparece con los efectos del tótem cuenta como salto", () => {
  expect(decidir({ manoSecundariaMarcada: true }, { ...base, efectosTotem: true })).toEqual(["salto"]);
});

test("tótem marcado soltado al suelo (sin efectos del tótem) no cuenta como salto", () => {
  expect(decidir({ manoSecundariaMarcada: true }, base)).toEqual(["nada"]);
});

test("si sigue en la mano secundaria no pasa nada", () => {
  expect(decidir({ manoSecundariaMarcada: true }, { ...base, manoSecundaria: "marcado", efectosTotem: true }))
    .toEqual(["nada"]);
});

test("un tótem normal salta sin castigo", () => {
  expect(decidir({ manoSecundariaMarcada: false }, { ...base, efectosTotem: true })).toEqual(["nada"]);
});

import { esEfectoDeTotem } from "../scripts/objetos/estadoTotem";

test("efectos del tótem de Bedrock: Regeneración II de 40 s", () => {
  expect(esEfectoDeTotem(1, 800)).toBe(true);
  expect(esEfectoDeTotem(1, 780)).toBe(true);
  expect(esEfectoDeTotem(1, 450)).toBe(false);
  expect(esEfectoDeTotem(0, 800)).toBe(false);
});
