import { expect, test } from "vitest";
import { elegir, Situacion } from "../scripts/hidra/reglasAtaques";
import { APARICION, enArena, enLlegada, pisaSello } from "../scripts/hidra/reglasArena";
import {
  codigoBarra, contar, danarCabeza, danarCuerpo, escalaCabeza, escalaCuerpo, fase, leer, nueva, pasar, posCabeza, quemar,
} from "../scripts/hidra/reglasHidra";

test("escalado como en Java", () => {
  expect([escalaCuerpo(1), escalaCuerpo(6), escalaCuerpo(9)]).toEqual([1, 4, 4]);
  expect(escalaCabeza(6)).toBeCloseTo(2.5);
});

test("cada cabeza viva protege un 10 %", () => {
  const h = nueva();
  danarCuerpo(h, 100);
  expect(h.vida).toBeCloseTo(480);
});

test("cortar, renacer y quemar", () => {
  const h = nueva();
  expect(danarCabeza(h, 0, 30, "ancestralcraft:espada_ancestral")).toBe("cortada");
  expect(danarCabeza(h, 0, 99, undefined)).toBe("nada");
  h.vida = 100;
  expect(pasar(h, 199)).toEqual([]);
  expect(pasar(h, 1)).toEqual([0]);
  expect(h.vida).toBe(140);
  expect(quemar(h, 0)).toBe(false);
  expect(danarCabeza(h, 1, 30, "ancestralcraft:espada_limbo")).toBe("quemada");
  expect(danarCabeza(h, 1, 30, undefined)).toBe("nada");
});

test("fases, jugadores que no bajan y estado guardado", () => {
  expect([fase(301), fase(300), fase(125)]).toEqual([1, 2, 3]);
  const h = nueva();
  contar(h, 4);
  contar(h, 1);
  expect(h.jugadores).toBe(4);
  expect(leer(JSON.stringify(h))).toEqual(h);
  expect(leer(undefined)).toEqual(nueva());
});

test("las cabezas giran con el cuerpo", () => {
  const sur = posCabeza({ x: 0, y: 0, z: 0 }, 0, 0, true);
  expect([sur.x, sur.y, sur.z]).toEqual([-4.77, 4.95, 1.54]);
  const norte = posCabeza({ x: 0, y: 0, z: 0 }, 180, 0, true);
  expect(norte.x).toBeCloseTo(4.77);
  expect(norte.z).toBeCloseTo(-1.54);
});

const s = (extra: Partial<Situacion>): Situacion =>
  ({ fase: 1, borde: 3, cabezaCerca: 6, esperas: { garra: 0, mordida: 9, cono: 0, coletazo: 0 }, ...extra });

test("qué ataque toca", () => {
  expect(elegir(s({}))).toEqual(["garra"]);
  expect(elegir(s({ borde: 8 }))).toEqual(["cono"]);
  expect(elegir(s({ borde: 8, cabezaCerca: 9 }))).toEqual([]);
  expect(elegir(s({ fase: 3, borde: 20 }))).toEqual(["coletazo"]);
  expect(elegir(s({ esperas: { garra: 1, mordida: 1, cono: 1, coletazo: 1 } }))).toEqual([]);
});

test("sello, arena y llegada de la escalera", () => {
  expect(pisaSello({ x: 1.5, y: 233, z: 690.5 })).toBe(true);
  expect(pisaSello({ x: 2.5, y: 233, z: 690.5 })).toBe(false);
  expect(pisaSello({ x: 0.5, y: 235, z: 690.5 })).toBe(false);
  expect(enArena({ x: 92, y: 233, z: 690.5 })).toBe(true);
  expect(enArena({ x: 94, y: 233, z: 690.5 })).toBe(false);
  expect(enArena({ x: 0, y: 220, z: 690 })).toBe(false);
  expect(enLlegada(-10, -16)).toBe(true);
  expect(enLlegada(10, -16)).toBe(false);
  expect(enLlegada(-5, -5)).toBe(false);
});

test("aparece dentro de la altura del End, con sitio para las cabezas", () => {
  expect(APARICION + 6).toBeLessThan(256);
});

test("la barra tiene un tramo por fase", () => {
  expect(codigoBarra(500, false, 0)).toBe("n96");
  expect(codigoBarra(300, false, 0)).toBe("n64");
  expect(codigoBarra(400, false, 0)).toBe("n80");
  expect(codigoBarra(125, true, 0)).toBe("p32");
  expect(codigoBarra(300, true, 0)).toBe("n64");
  expect(codigoBarra(0, false, 0)).toBe("n0");
  expect(codigoBarra(290, false, 1)).toBe("f1");
});

test("muere al instante solo con las ocho cabezas quemadas", () => {
  const h = nueva();
  for (let i = 0; i < 8; i++) danarCabeza(h, i, 999, undefined);
  expect(h.vida).toBe(500);                       // cortadas sin quemar: pueden renacer
  for (let i = 0; i < 7; i++) quemar(h, i);
  expect(h.vida).toBe(500);
  quemar(h, 7);
  expect(h.vida).toBe(0);
});
