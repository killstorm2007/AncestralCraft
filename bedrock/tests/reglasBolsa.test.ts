import { expect, test } from "vitest";
import {
  casillasGuardables, moverPilas, nombreEstructura, nuevoIdBolsa, primerHueco, sigueIgual,
} from "../scripts/objetos/reglasBolsa";

const pila = (typeId: string, amount = 1) => ({ typeId, amount });

test("cada versión del contenido tiene su propia estructura", () => {
  expect(nombreEstructura("a1b2", 3)).toBe("ancestralcraft:bolsa_a1b2_3");
  expect(nombreEstructura("a1b2", 4)).not.toBe(nombreEstructura("a1b2", 3));
});

test("nuevoIdBolsa: 16 caracteres hexadecimales", () => {
  expect(nuevoIdBolsa(() => 0.5)).toBe("8888888888888888");
  expect(nuevoIdBolsa(Math.random)).toMatch(/^[0-9a-f]{16}$/);
});

test("se puede guardar todo menos huecos y otras bolsas (como en Java)", () => {
  const inv = [pila("minecraft:stone", 64), undefined, pila("ancestralcraft:bolsa_ancestral"), pila("minecraft:bow")];
  expect(casillasGuardables(inv, 0)).toEqual([0, 3]);
});

test("guardar todo respeta la barra rápida", () => {
  const inv = Array.from({ length: 11 }, () => pila("minecraft:stone"));
  expect(casillasGuardables(inv, 9)).toEqual([9, 10]);
});

test("sigueIgual detecta que la casilla cambió mientras el menú estaba abierto", () => {
  expect(sigueIgual(pila("minecraft:stone", 5), pila("minecraft:stone", 5))).toBe(true);
  expect(sigueIgual(pila("minecraft:stone", 5), pila("minecraft:stone", 4))).toBe(false);
  expect(sigueIgual(pila("minecraft:stone", 5), pila("minecraft:dirt", 5))).toBe(false);
  expect(sigueIgual(pila("minecraft:stone", 5), undefined)).toBe(false);
});

test("primerHueco: el aire más alto de la columna, o undefined si no hay", () => {
  expect(primerHueco(318, 60, (y) => y <= 100)).toBe(100);
  expect(primerHueco(126, 0, (y) => y === 40 || y === 41)).toBe(41);
  expect(primerHueco(10, 0, () => false)).toBeUndefined();
});

/** Almacén de mentira: `falla` es la casilla que da error al sacar de ella. */
function almacen(contenido: (string | undefined)[], falla?: number) {
  const a = {
    contenido,
    firstEmptySlot: () => {
      const i = contenido.indexOf(undefined);
      return i < 0 ? undefined : i;
    },
    moveItem: (de: number, a2: number, otro: { contenido: (string | undefined)[] }) => {
      if (de === falla) throw new Error("no se puede mover");
      otro.contenido[a2] = contenido[de];
      contenido[de] = undefined;
    },
  };
  return a;
}

test("moverPilas mueve a casillas vacías y se puede deshacer", () => {
  const inv = almacen(["a", "b", "c"]);
  const bolsa = almacen([undefined, "x", undefined]);
  const r = moverPilas(inv, bolsa, [0, 1, 2]);
  expect(r.movidas).toBe(2); // no cabe la tercera
  expect(bolsa.contenido).toEqual(["a", "x", "b"]);
  expect(inv.contenido).toEqual([undefined, undefined, "c"]);
  r.deshacer();
  expect([inv.contenido, bolsa.contenido]).toEqual([["a", "b", "c"], [undefined, "x", undefined]]);
});

test("si una pila falla a medias, las anteriores vuelven a su sitio", () => {
  const inv = almacen(["a", "b", "c"], 2);
  const bolsa = almacen([undefined, undefined, undefined]);
  expect(() => moverPilas(inv, bolsa, [0, 1, 2])).toThrow("no se puede mover");
  expect(inv.contenido).toEqual(["a", "b", "c"]);
  expect(bolsa.contenido).toEqual([undefined, undefined, undefined]);
});
