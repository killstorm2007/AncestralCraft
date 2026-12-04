import { expect, test } from "vitest";
import { comandoAñadir, comandoQuitar, nombreArea } from "../scripts/zonas/comandosArea";

test("nombre de área con prefijo propio", () => {
  expect(nombreArea("t")).toBe("ac_t");
});

test("comando para añadir una ticking area redondea hacia abajo", () => {
  expect(comandoAñadir("t", { x: 1.7, y: 2, z: -3.2 }, { x: 20, y: 5, z: 9 }))
    .toBe("tickingarea add 1 2 -4 20 5 9 ac_t");
});

test("comando para quitar una ticking area", () => {
  expect(comandoQuitar("t")).toBe("tickingarea remove ac_t");
});
