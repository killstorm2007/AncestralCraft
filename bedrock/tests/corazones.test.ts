import { expect, test } from "vitest";
import { ABSORCION, usarCorazonRojo } from "../scripts/objetos/reglasCorazones";

test("usarCorazonRojo: se gasta y suena solo si suma un corazón", () => {
  expect(usarCorazonRojo(true)).toEqual({ gastar: true, sonido: { id: "random.burp", tono: 1.2 } });
  expect(usarCorazonRojo(false)).toEqual({ gastar: false });
});

test("Corazón Amarillo da Absorción V durante 2 minutos", () => {
  expect(ABSORCION).toEqual({ efecto: "absorption", amplificador: 4, ticks: 2400 });
});
