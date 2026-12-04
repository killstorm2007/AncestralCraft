import { describe, expect, test } from "vitest";
import { buscarLugar, debeInvocar, esCama, esPasable, Hueco } from "../scripts/mobs/reglasParca";

const cama = { x: 100, y: 64, z: -30 };
const bueno: Hueco = { sueloFirme: true, libre: [true, true, true], liquido: false };
const malo: Hueco = { ...bueno, sueloFirme: false };
/** Aleatorio repetible. */
const dado = () => {
  let n = 7;
  return () => ((n = (n * 16807) % 2147483647) / 2147483647);
};

describe("buscarLugar", () => {
  test("con suelo a la altura de la cama, aparece allí a pocos bloques", () => {
    for (let i = 0; i < 20; i++) {
      const azar = dado();
      for (let j = 0; j < i; j++) azar();
      const p = buscarLugar(cama, azar, (q) => (q.y === cama.y ? bueno : malo))!;
      const d = Math.hypot(p.x - cama.x, p.z - cama.z);
      expect(p.y).toBe(64);
      expect(d).toBeGreaterThan(2);
      expect(d).toBeLessThan(7);
    }
  });
  test("nunca dentro de una pared, en líquido, sin suelo ni en un hueco bajo", () => {
    for (const h of [malo, { ...bueno, liquido: true }, { ...bueno, libre: [true, true, false] as Hueco["libre"] }]) {
      expect(buscarLugar(cama, dado(), () => h)).toBeUndefined();
    }
  });
  test("fuera de lo cargado se rinde sin error", () => {
    let consultas = 0;
    expect(buscarLugar(cama, dado(), () => { consultas++; return undefined; })).toBeUndefined();
    expect(consultas).toBeLessThanOrEqual(24 * 8);
  });
});

test("esCama", () => {
  expect(esCama("minecraft:bed")).toBe(true);
  expect(esCama("minecraft:red_bed")).toBe(true);
  expect(esCama("minecraft:bedrock")).toBe(false);
});

test("debeInvocar: solo al romper una cama, fuera del Limbo, sin Pacífico ni espectador", () => {
  expect(debeInvocar("minecraft:bed", "Normal", "Survival", false)).toBe(true);
  expect(debeInvocar("minecraft:bed", "Easy", "Creative", false)).toBe(true);
  expect(debeInvocar("minecraft:stone", "Normal", "Survival", false)).toBe(false);
  expect(debeInvocar("minecraft:bed", "Peaceful", "Survival", false)).toBe(false);
  expect(debeInvocar("minecraft:bed", "Normal", "Spectator", false)).toBe(false);
  expect(debeInvocar("minecraft:bed", "Normal", "Survival", true)).toBe(false);
});

test("esPasable: plantas y adornos sí; bloques normales no", () => {
  for (const id of ["short_grass", "red_carpet", "torch", "soul_torch", "poppy", "snow_layer", "oak_button", "crimson_roots", "hanging_roots"]) {
    expect(esPasable("minecraft:" + id), id).toBe(true);
  }
  for (const id of ["stone", "grass_block", "oak_planks", "bedrock", "mushroom_stem", "glass", "snow", "water", "mangrove_roots",
    "muddy_mangrove_roots", "dirt_with_roots", "chorus_flower"]) {
    expect(esPasable("minecraft:" + id), id).toBe(false);
  }
});
