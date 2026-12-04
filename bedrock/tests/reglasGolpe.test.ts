import { describe, expect, test } from "vitest";
import datos from "../datos/mobs.json";
import { ARMADURA, danoTrasArmadura, efectoDeGolpe, esGolpeMagico, frenaArmadura } from "../scripts/mobs/reglasGolpe";

const N = "ancestralcraft:";
const cero = () => 0;

describe("efectoDeGolpe", () => {
  test("el negro quita un corazón a los jugadores", () => {
    expect(efectoDeGolpe(N + "fantasma_negro", 5, true, cero)).toEqual({ tipo: "perder_corazon" });
    expect(efectoDeGolpe(N + "fantasma_negro", 5, false, cero)).toBeUndefined();
  });
  test("sin daño no hay efecto (escudo, creativo, tótem)", () => {
    for (const m of ["fantasma_negro", "fantasma_blanco", "coloso"]) {
      expect(efectoDeGolpe(N + m, 0, true, cero)).toBeUndefined();
    }
  });
  test("el blanco ralentiza 3 s; el rojo no hace nada más", () => {
    expect(efectoDeGolpe(N + "fantasma_blanco", 5, true, cero))
      .toEqual({ tipo: "efecto", id: "slowness", ticks: 60, amplificador: 0 });
    expect(efectoDeGolpe(N + "fantasma_rojo", 5, true, cero)).toBeUndefined();
  });
  test("el coloso da hambre, lentitud o debilidad a cualquiera", () => {
    const de = (a: number, jugador = true) => efectoDeGolpe(N + "coloso", 5, jugador, () => a);
    expect(de(0)).toEqual({ tipo: "efecto", id: "hunger", ticks: 160, amplificador: 1 });
    expect(de(0.5, false)).toEqual({ tipo: "efecto", id: "slowness", ticks: 160, amplificador: 1 });
    expect(de(0.99)).toEqual({ tipo: "efecto", id: "weakness", ticks: 160, amplificador: 1 });
  });
});

test("golpe del amarillo: mágico, y el propio daño mágico no se vuelve a convertir", () => {
  expect(esGolpeMagico(N + "fantasma_amarillo", "entityAttack")).toBe(true);
  expect(esGolpeMagico(N + "fantasma_amarillo", "magic")).toBe(false);
  expect(esGolpeMagico(N + "fantasma_rojo", "entityAttack")).toBe(false);
  expect(esGolpeMagico(undefined, "entityAttack")).toBe(false);
});

test("danoTrasArmadura usa la fórmula de Java", () => {
  expect(danoTrasArmadura(10, 12, 4)).toBeCloseTo(6.5333, 3);
  expect(danoTrasArmadura(10, 16, 4)).toBeCloseTo(4.9333, 3);
  expect(danoTrasArmadura(10, 8, 0)).toBeCloseTo(8.8, 5);
  expect(danoTrasArmadura(10, 0, 0)).toBe(10);
  expect(danoTrasArmadura(100, 16, 4)).toBeCloseTo(87.2, 5); // nunca menos de un quinto de la armadura
});

test("la armadura solo frena golpes físicos", () => {
  for (const c of ["entityAttack", "projectile", "maceSmash", "entityExplosion"]) expect(frenaArmadura(c), c).toBe(true);
  for (const c of ["magic", "fall", "fire", "void", "override"]) expect(frenaArmadura(c), c).toBe(false);
});

test("ARMADURA sale de datos/mobs.json", () => {
  expect(ARMADURA).toEqual(Object.fromEntries(
    datos.mobs.filter((m) => "armadura" in m).map((m) => [N + m.id, { armadura: m.armadura, dureza: m.dureza }])));
  expect(ARMADURA[N + "coloso"]).toEqual({ armadura: 16, dureza: 4 });
  expect(Object.keys(ARMADURA)).toHaveLength(3);
});
