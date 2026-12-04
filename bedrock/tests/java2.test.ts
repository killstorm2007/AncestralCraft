import { expect, test } from "vitest";
import textos from "../datos/textos.json";
import { ATALAYA } from "../scripts/limbo/constantes";
import { nivelDe, posaderos, puntoDescansillo, puntoPlaza } from "../scripts/limbo/reglasGuardias";
import { atrilEn, avanzar, estados } from "../scripts/libros/reglasLibros";
import { danoACabeza, enPelea, cortable, puntosDelTajo, tocaTajo, Blanco } from "../scripts/espadas/reglasEspadas";

test("tu camino marca lo hecho, resalta el siguiente y no olvida", () => {
  const camino = textos.camino;
  const h = avanzar([], camino, { objetos: new Set(["espada_ancestral"]), limbo: { x: 0, y: 65, z: 340 } });
  expect(h).toEqual(["espada_ancestral", "limbo/desterrado", "limbo/tesoro"]);
  expect(avanzar(h, camino, { objetos: new Set() })).toEqual(h);
  expect(estados(h, camino).slice(0, 4)).toEqual(["hecho", "toca", "hecho", "pendiente"]);
});

test("el atril se reconoce por su sitio", () => {
  expect(atrilEn(textos.atriles, { x: 0, y: 65, z: 280 })).toBe(0);
  expect(atrilEn(textos.atriles, { x: 1, y: 65, z: 280 })).toBe(-1);
});

test("atalaya ancha: guardias dentro de los nuevos radios", () => {
  expect(ATALAYA).toMatchObject({ radio: 24, nucleo: 5.5, ventana: 1.4 });
  expect(posaderos()).toHaveLength(55);
  expect(posaderos()[0]).toEqual({ x: 10, y: 124, z: 667 });
  expect(posaderos()[8]).toEqual({ x: 6, y: 123, z: 684 });
  expect(puntoPlaza(() => 0)).toEqual({ x: -4, y: 101, z: 663 });
  expect(puntoPlaza(() => 0.999)).toEqual({ x: 4, y: 101, z: 655 });
  const d = puntoDescansillo(1, () => 0.999);
  expect(Math.hypot(d.x, d.z - 690)).toBeLessThanOrEqual(14);
  expect(nivelDe({ x: 22, y: 123, z: 690 })).toBe(1);
  expect(nivelDe({ x: 25, y: 123, z: 690 })).toBe("plaza");
});

const mob = (typeId: string, familias: string[], extra: Partial<Blanco> = {}): Blanco =>
  ({ typeId, familias, domado: false, apuntaJugador: false, dormida: false, ...extra });

test("el tajo corta mobs, nunca jugadores, aldeanos, gólems ni mascotas", () => {
  expect(cortable(mob("minecraft:zombie", ["monster", "mob"]))).toBe(true);
  expect(cortable(mob("minecraft:cow", ["cow", "mob"]))).toBe(true);
  expect(cortable(mob("minecraft:player", ["player"]))).toBe(false);
  expect(cortable(mob("minecraft:villager_v2", ["villager", "mob"]))).toBe(false);
  expect(cortable(mob("minecraft:iron_golem", ["irongolem", "mob"]))).toBe(false);
  expect(cortable(mob("minecraft:wolf", ["wolf", "mob"], { domado: true }))).toBe(false);
  expect(cortable(mob("minecraft:iron_golem", ["irongolem", "mob"], { apuntaJugador: true }))).toBe(true);
  expect(cortable(mob("minecraft:item", []))).toBe(false);
});

test("las cabezas solo muerden a quien pelea", () => {
  expect(enPelea(mob("minecraft:zombie", ["monster", "mob"]))).toBe(true);
  expect(enPelea(mob("minecraft:enderman", ["enderman", "monster", "mob"]))).toBe(false);
  expect(enPelea(mob("minecraft:enderman", ["enderman", "monster", "mob"], { apuntaJugador: true }))).toBe(true);
  expect(enPelea(mob("ancestralcraft:gargola", ["monster", "mob"], { dormida: true }))).toBe(false);
  expect(enPelea(mob("minecraft:cow", ["cow", "mob"]))).toBe(false);
});

test("la media luna cubre su ancho", () => {
  const puntos = puntosDelTajo({ x: 0, y: 64, z: 0 }, { x: 0, y: 0, z: 1 }, 3);
  expect(puntos).toHaveLength(5);
  expect(Math.max(...puntos.map((p) => Math.abs(p.x)))).toBeCloseTo(1);
  expect(tocaTajo(puntos, { x: 1.5, y: 63, z: 0 })).toBe(true);
  expect(tocaTajo(puntos, { x: 3, y: 63, z: 0 })).toBe(false);
  expect(tocaTajo(puntos, { x: 0, y: 67, z: 0 })).toBe(false);
});

test("cabezas de la Hidra (plan 5): doble daño y la del Limbo quema el muñón", () => {
  expect(danoACabeza(7, "minecraft:diamond_sword")).toEqual({ dano: 7, quema: false });
  expect(danoACabeza(7, "ancestralcraft:espada_ancestral")).toEqual({ dano: 14, quema: false });
  expect(danoACabeza(7, "ancestralcraft:espada_limbo")).toEqual({ dano: 14, quema: true });
});
