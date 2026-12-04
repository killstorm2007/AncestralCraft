import { expect, test } from "vitest";
import { aEnd, aJava, enCaja, LLEGADA } from "../scripts/limbo/constantes";
import { marcar, pendientes, progreso, teselas } from "../scripts/limbo/reglasColocacion";
import { colocable, debeEliminarse, enAbismo, limitar, toleraAgua } from "../scripts/limbo/reglas";
import { elegirLlegada } from "../scripts/limbo/reglasDestierro";
import { elegirTipo, enCavernaFortaleza, tamanoGrupo, zonaSegura } from "../scripts/limbo/reglasAparicion";
import { nivelDe, posaderos, puntoDescansillo, puntoPlaza } from "../scripts/limbo/reglasGuardias";
import { indiceAltar, resolver } from "../scripts/limbo/reglasAltares";
import { danoEnLimbo } from "../scripts/mobs/reglasGolpe";

const END = "minecraft:the_end";

test("de Java al End y vuelta", () => {
  expect(aEnd({ x: 0, y: 65, z: -14 })).toEqual({ x: 150000, y: 65, z: 149986 });
  expect(aJava(aEnd(LLEGADA))).toEqual(LLEGADA);
});

test("la caja del Limbo en sus bordes", () => {
  const p = (x: number, z: number) => aEnd({ x, y: 70, z });
  expect(enCaja(END, p(-160, -64))).toBe(true);
  expect(enCaja(END, p(159.9, 831.9))).toBe(true);
  expect(enCaja(END, p(160, 0))).toBe(false);
  expect(enCaja(END, p(0, -64.1))).toBe(false);
  expect(enCaja("minecraft:overworld", p(0, 0))).toBe(false);
});

const piezas = (...h: string[]) => h.map((hash, i) => ({ x: -160 + 160 * (i % 2), y: 0, z: -64, hash }));

test("colocación: todo pendiente, reanudación y cambio de una pieza", () => {
  const p = piezas("aaaaaaaa", "bbbbbbbb", "cccccccc");
  expect(pendientes(p, "")).toEqual([0, 1, 2]);
  expect(progreso(p, "")).toBe(0);
  const h = marcar("", 1, "bbbbbbbb");
  expect(pendientes(p, h)).toEqual([0, 2]);
  const todo = marcar(marcar(h, 0, "aaaaaaaa"), 2, "cccccccc");
  expect(pendientes(p, todo)).toEqual([]);
  expect(progreso(p, todo)).toBe(100);
  expect(pendientes(piezas("aaaaaaaa", "xxxxxxxx", "cccccccc"), todo)).toEqual([1]);
  expect(pendientes(piezas("aaaaaaaa", "bbbbbbbb", "cccccccc", "dddddddd"), todo)).toEqual([3]);
});

test("las piezas pendientes se agrupan por tesela de 160", () => {
  const t = teselas(piezas("a", "b", "c"), [0, 1, 2]);
  expect(t.map((g) => g.indices)).toEqual([[0, 2], [1]]);
  expect(t[1].desde).toEqual({ x: 0, y: 0, z: -64 });
});

test("qué no se puede usar dentro del Limbo", () => {
  for (const id of ["minecraft:water_bucket", "minecraft:bucket", "minecraft:flint_and_steel", "minecraft:fire_charge",
    "minecraft:redstone", "minecraft:string", "minecraft:skeleton_skull"]) {
    expect(colocable(id, false), id).toBe(true);
  }
  expect(colocable("minecraft:stone", true)).toBe(true);
  for (const id of ["minecraft:bread", "ancestralcraft:sello_negro", "minecraft:diamond_sword"]) {
    expect(colocable(id, false), id).toBe(false);
  }
});

test("el pozo del abismo", () => {
  expect(enAbismo({ x: 0.5, y: 66, z: 120.5 })).toBe("cayendo");
  expect(enAbismo({ x: 0.5, y: 36, z: 120.5 })).toBe("escapa");
  expect(enAbismo({ x: 0.5, y: 66.5, z: 120.5 })).toBe("no");
  expect(enAbismo({ x: 9.1, y: 20, z: 120.5 })).toBe("no");
});

test("límites, agua y limpieza de mobs", () => {
  expect(limitar({ x: 300, y: 70, z: -200 })).toEqual({ x: 158, y: 70, z: -62 });
  expect(limitar({ x: 0, y: 70, z: 0 })).toBeUndefined();
  expect(toleraAgua(undefined, 100)).toBe(false);
  expect(toleraAgua(100, 139)).toBe(true);
  expect(toleraAgua(100, 140)).toBe(false);
  expect(debeEliminarse("minecraft:zombie", ["zombie", "monster", "mob"])).toBe(true);
  expect(debeEliminarse("ancestralcraft:gargola", ["mob"])).toBe(false);
  expect(debeEliminarse("minecraft:player", ["player"])).toBe(false);
  expect(debeEliminarse("minecraft:armor_stand", ["armor_stand", "inanimate", "mob"])).toBe(false);
  for (const id of ["minecraft:item", "minecraft:xp_orb", "minecraft:arrow"]) expect(debeEliminarse(id, [])).toBe(false);
});

test("llegada del destierro", () => {
  expect(elegirLlegada([[1, 2, 3], [4, 5, 6]], () => 0.99)).toEqual({ x: 4, y: 5, z: 6 });
  expect(elegirLlegada([], () => 0)).toEqual(LLEGADA);
});

test("aparición de fantasmas", () => {
  expect(zonaSegura(33, 147)).toBe(true);
  expect(zonaSegura(34, 0)).toBe(false);
  expect(zonaSegura(0, 148)).toBe(false);
  expect(enCavernaFortaleza(134, 306)).toBe(true);
  expect(enCavernaFortaleza(135, 306)).toBe(false);
  const t = (r: number, f: boolean) => elegirTipo(r, f).replace("ancestralcraft:fantasma_", "");
  expect([44, 45, 71, 72, 89, 90].map((r) => t(r, false)))
    .toEqual(["negro", "blanco", "blanco", "rojo", "rojo", "amarillo"]);
  expect([24, 25, 44, 45, 74, 75].map((r) => t(r, true)))
    .toEqual(["negro", "blanco", "blanco", "rojo", "rojo", "amarillo"]);
  expect(tamanoGrupo(0.5, 0, 0)).toBe(1);
  expect(tamanoGrupo(0.1, 0.9, 0)).toBe(3);
  expect(tamanoGrupo(0.1, 0.1, 0)).toBe(2);
  expect(tamanoGrupo(0.1, 0.9, 7)).toBe(1);
});

test("guardias de la atalaya", () => {
  expect(posaderos()).toHaveLength(55);
  expect(posaderos()[0]).toEqual({ x: 10, y: 124, z: 667 });
  expect(puntoDescansillo(2, () => 0.5).y).toBe(145);
  expect(puntoPlaza(() => 0).z).toBe(663);
  expect(puntoPlaza(() => 0.999).z).toBe(655);
  expect(nivelDe({ x: 0, y: 145, z: 690 })).toBe(2);
  expect(nivelDe({ x: 0, y: 101, z: 660 })).toBe("plaza");
});

test("altares", () => {
  expect(indiceAltar({ x: -21, y: 69, z: 302 })).toBe(0);
  expect(indiceAltar({ x: 21, y: 65, z: 328 })).toBe(3);
  expect(indiceAltar({ x: -21, y: 70, z: 302 })).toBe(-1);
  const bien = resolver(0, 0, "ancestralcraft:sello_negro");
  expect(bien).toMatchObject({ mascara: 1, gasta: true, abre: false });
  expect(resolver(1, 0, "ancestralcraft:sello_negro").aviso).toEqual({ translate: "msg.ancestralcraft.altar_lleno" });
  expect(resolver(0, 0, "ancestralcraft:sello_rojo").aviso).toEqual({ translate: "msg.ancestralcraft.altar_rechaza",
    with: { rawtext: [{ translate: "item.ancestralcraft.sello_negro" }] } });
  expect(resolver(0, 2, undefined).aviso).toMatchObject({ translate: "msg.ancestralcraft.altar_vacio" });
  expect(resolver(7, 3, "ancestralcraft:sello_amarillo")).toMatchObject({ mascara: 15, abre: true });
});

test("armadura del Limbo: -30 % solo con las cuatro piezas y atacante en el Limbo", () => {
  const set = ["casco", "pechera", "pantalones", "botas"].map((p) => `ancestralcraft:${p}_limbo`);
  expect(danoEnLimbo(10, set, true)).toBeCloseTo(7);
  expect(danoEnLimbo(10, set.slice(1), true)).toBe(10);
  expect(danoEnLimbo(10, set, false)).toBe(10);
});
