import { describe, expect, test } from "vitest";
import {
  bonusArmadura, debeAplicar, empujeArmadura, ganarCorazon, MAX_CORAZONES_GANADOS, perderCorazon, restaurarCorazones,
  saludMaximaTotal, saludObjetivo, textoVida, vidaActualTras, vidaTrasCambio,
} from "../scripts/salud/calculo";

const ANCESTRAL = ["casco_ancestral", "pechera_ancestral", "pantalones_ancestrales", "botas_ancestrales"]
  .map((n) => "ancestralcraft:" + n);
const LIMBO = ["casco_limbo", "pechera_limbo", "pantalones_limbo", "botas_limbo"].map((n) => "ancestralcraft:" + n);

describe("saludObjetivo", () => {
  test("base, techo y suelo", () => {
    expect(saludObjetivo(0, 0)).toBe(20);
    expect(saludObjetivo(40, 0)).toBe(100);
    expect(saludObjetivo(41, 0)).toBe(100);
    expect(saludObjetivo(0, 9)).toBe(2);
    expect(saludObjetivo(0, 50)).toBe(2);
  });
  test("máximo de corazones ganados como en Java", () => {
    expect(MAX_CORAZONES_GANADOS).toBe(40);
  });
});

test("bonusArmadura", () => {
  expect(bonusArmadura(ANCESTRAL)).toBe(4);
  expect(bonusArmadura(LIMBO)).toBe(8);
  expect(bonusArmadura([ANCESTRAL[0], ANCESTRAL[1], LIMBO[2], LIMBO[3]])).toBe(6);
  expect(bonusArmadura(["minecraft:diamond_helmet", "minecraft:air"])).toBe(0);
});

test("saludMaximaTotal", () => {
  expect(saludMaximaTotal(40, 0, LIMBO)).toBe(108);
  expect(saludMaximaTotal(0, 9, [])).toBe(2);
});

test("vidaTrasCambio no cura ni sube la vida", () => {
  expect(vidaTrasCambio(15, 10)).toBe(10);
  expect(vidaTrasCambio(8, 20)).toBe(8);
});

test("perderCorazon en el mínimo no cambia nada", () => {
  expect(perderCorazon(0, 9)).toEqual({ perdidos: 9, cambiado: false });
  expect(perderCorazon(0, 0)).toEqual({ perdidos: 1, cambiado: true });
});

test("ganarCorazon respeta el máximo", () => {
  expect(ganarCorazon(40, 0)).toEqual({ ganados: 40, cambiado: false });
  expect(ganarCorazon(3, 1)).toEqual({ ganados: 4, cambiado: true });
});

test("restaurarCorazones vuelve a la base como en Java (ganados y perdidos a 0, vida 20)", () => {
  expect(restaurarCorazones()).toEqual({ ganados: 0, perdidos: 0, vida: 20 });
});

describe("vidaActualTras", () => {
  test("un cambio normal no cura ni sube la vida", () => {
    expect(vidaActualTras("cambio", 15, 10)).toBe(10);
    expect(vidaActualTras("cambio", 8, 20)).toBe(8);
  });
  test("al reaparecer tras morir la vida queda llena, como en Java", () => {
    expect(vidaActualTras("reaparicion", 20, 26)).toBe(26);
  });
  test("ganar un corazón cura a tope, como LimboHealthData.ganarCorazon", () => {
    expect(vidaActualTras("ganar", 7, 26)).toBe(26);
  });
  test("restaurar deja la vida en 20 (o menos si la máxima con armadura es menor)", () => {
    expect(vidaActualTras("restaurar", 5, 24)).toBe(20);
    expect(vidaActualTras("restaurar", 5, 2)).toBe(2);
  });
});

test("textoVida muestra la máxima calculada y la real del juego", () => {
  expect(textoVida(3, 0, 26, 20)).toBe("ganados 3, perdidos 0, vida máxima 26 (real 20)");
});

test("empujeArmadura suma por pieza con máximo 1", () => {
  expect(empujeArmadura(ANCESTRAL)).toBe(1);
  expect(empujeArmadura([LIMBO[0], LIMBO[1]])).toBe(0.7);
  expect(empujeArmadura([ANCESTRAL[0], LIMBO[1]])).toBe(0.6);
  expect(empujeArmadura([])).toBe(0);
  expect(empujeArmadura(LIMBO)).toBe(1);
});

test("debeAplicar: a un muerto no se le toca la vida hasta que reaparece", () => {
  expect(debeAplicar({ vida: 10, aplicada: 20, maxima: 18, forzar: false })).toBe(true);
  expect(debeAplicar({ vida: 10, aplicada: 20, maxima: 20, forzar: false })).toBe(false);
  expect(debeAplicar({ vida: 0, aplicada: 20, maxima: 18, forzar: false })).toBe(false);
  expect(debeAplicar({ vida: 0, aplicada: 20, maxima: 20, forzar: true })).toBe(true);
});
