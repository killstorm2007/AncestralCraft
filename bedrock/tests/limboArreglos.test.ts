import { expect, test } from "vitest";
import { afectado, conservarContenido, hastaConseguirlo, conAlternativa, Casillas } from "../scripts/limbo/seguridad";

const pieza = { x: 0, y: 64, z: 288 };

test("se aparta a quien está dentro de la pieza o de pie justo encima", () => {
  expect(afectado({ x: 5, y: 70, z: 300 }, pieza)).toBe(true);
  expect(afectado({ x: 5, y: 96, z: 300 }, pieza)).toBe(true);   // suelo = capa de arriba
  expect(afectado({ x: 5, y: 62.5, z: 300 }, pieza)).toBe(true); // la cabeza entra
  expect(afectado({ x: 5, y: 98, z: 300 }, pieza)).toBe(false);
  expect(afectado({ x: 32, y: 70, z: 300 }, pieza)).toBe(false);
});

function cofre(...items: (string | undefined)[]): Casillas<string> & { items: (string | undefined)[] } {
  return { items, size: items.length, getItem: (i) => items[i], setItem: (i, v) => void (items[i] = v) };
}

test("lo guardado en un cofre vuelve tras sustituir la pieza; un cofre vacío estrena botín", () => {
  const lleno = cofre("espada", undefined);
  const vacio = cofre(undefined, undefined);
  let actuales = [lleno, vacio];
  const devolver = conservarContenido(() => actuales);
  actuales = [cofre("botin", "botin"), cofre("botin", undefined)];
  devolver();
  expect(actuales[0].items).toEqual(["espada", undefined]);
  expect(actuales[1].items).toEqual(["botin", undefined]);
});

test("reaplicar se reintenta hasta que sale bien", async () => {
  let veces = 0;
  let esperas = 0;
  await hastaConseguirlo(async () => {
    if (++veces < 3) throw new Error("sin chunks");
  }, async () => void esperas++, () => {});
  expect([veces, esperas]).toEqual([3, 2]);
});

test("si no se puede salir por la vía normal, se usa la otra", async () => {
  const pasos: string[] = [];
  await conAlternativa(async () => { throw new Error("sin ticking areas"); }, () => pasos.push("respaldo"));
  await conAlternativa(async () => {}, () => pasos.push("no"));
  expect(pasos).toEqual(["respaldo"]);
});
