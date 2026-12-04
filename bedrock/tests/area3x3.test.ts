import { describe, expect, test } from "vitest";
import { debeRomper, ejeDeMirada, vecinos3x3 } from "../scripts/objetos/area3x3";

describe("ejeDeMirada", () => {
  test("el de mayor valor absoluto", () => {
    expect(ejeDeMirada({ x: 0.1, y: -0.9, z: 0.2 })).toBe("y");
    expect(ejeDeMirada({ x: -0.8, y: 0.1, z: 0.5 })).toBe("x");
    expect(ejeDeMirada({ x: 0.1, y: 0.2, z: -0.95 })).toBe("z");
  });
  test("empates: x antes que y, y antes que z", () => {
    expect(ejeDeMirada({ x: 0.5, y: 0.5, z: 0.5 })).toBe("x");
    expect(ejeDeMirada({ x: 0, y: 0.7, z: 0.7 })).toBe("y");
  });
});

describe("vecinos3x3", () => {
  test("mirando al suelo: los 8 del mismo y", () => {
    const v = vecinos3x3({ x: 0, y: 64, z: 0 }, "y");
    expect(v).toHaveLength(8);
    expect(v.every((p) => p.y === 64)).toBe(true);
    expect(v.some((p) => p.x === 0 && p.z === 0)).toBe(false);
  });
  test("mirando a lo largo de z: todos con el mismo z", () => {
    const v = vecinos3x3({ x: 5, y: 10, z: 7 }, "z");
    expect(v).toHaveLength(8);
    expect(v.every((p) => p.z === 7)).toBe(true);
  });
});

describe("debeRomper", () => {
  const picable = { pico: true, contenedor: false };
  test("noRompeContenedores", () => {
    expect(debeRomper("minecraft:stone", "minecraft:chest", { pico: true, contenedor: true })).toBe(false);
  });
  test("no rompe bloques mucho más duros que el del centro", () => {
    expect(debeRomper("minecraft:stone", "minecraft:obsidian", picable)).toBe(false);
    expect(debeRomper("minecraft:obsidian", "minecraft:stone", picable)).toBe(true);
    expect(debeRomper("minecraft:obsidian", "minecraft:crying_obsidian", picable)).toBe(true);
  });
  test("no rompe irrompibles, aire ni lo que no se pica", () => {
    expect(debeRomper("minecraft:stone", "minecraft:bedrock", picable)).toBe(false);
    expect(debeRomper("minecraft:stone", "minecraft:air", picable)).toBe(false);
    expect(debeRomper("minecraft:stone", "minecraft:dirt", { pico: false, contenedor: false })).toBe(false);
  });
  test("bloques con datos aunque no sean contenedores", () => {
    expect(debeRomper("minecraft:stone", "minecraft:mob_spawner", picable)).toBe(false);
    expect(debeRomper("minecraft:stone", "minecraft:oak_sign", picable)).toBe(false);
  });
  test("piedra junto a piedra", () => {
    expect(debeRomper("minecraft:stone", "minecraft:deepslate", picable)).toBe(true);
  });
});
