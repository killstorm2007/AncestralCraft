import { expect, test } from "vitest";
import { Almacen, leerEntero, migrar, MIGRACIONES } from "../scripts/estado/esquema";

function almacenEnMemoria(inicial: Record<string, string | number | boolean> = {}): Almacen & { datos: Map<string, unknown> } {
  const datos = new Map<string, string | number | boolean>(Object.entries(inicial));
  return {
    datos,
    get: (k) => datos.get(k),
    set: (k, v) => (v === undefined ? datos.delete(k) : datos.set(k, v)),
  };
}

test("un almacén vacío se migra a la versión 1", () => {
  const a = almacenEnMemoria();
  expect(migrar(a)).toBe(1);
  expect(a.get("ancestralcraft:esquema")).toBe(1);
});

test("solo se aplican las migraciones pendientes", () => {
  MIGRACIONES[2] = (a) => a.set("x", "ok");
  try {
    const desde1 = almacenEnMemoria({ "ancestralcraft:esquema": 1 });
    expect(migrar(desde1, 2)).toBe(2);
    expect(desde1.get("x")).toBe("ok");

    const desde2 = almacenEnMemoria({ "ancestralcraft:esquema": 2 });
    expect(migrar(desde2, 2)).toBe(2);
    expect(desde2.get("x")).toBeUndefined();
  } finally {
    delete MIGRACIONES[2];
  }
});

test("leerEntero tolera valores ausentes o raros", () => {
  const a = almacenEnMemoria({ texto: "abc", dec: 3.9 });
  expect(leerEntero(a, "nada")).toBe(0);
  expect(leerEntero(a, "texto")).toBe(0);
  expect(leerEntero(a, "dec")).toBe(3);
  expect(leerEntero(a, "nada", 5)).toBe(5);
});
