import { describe, expect, test } from "vitest";
import { EstadoGargola, Entorno, siguiente, velocidad } from "../scripts/mobs/vueloGargola";

const dormida: EstadoGargola = { dormida: true, espera: 0, sinObjetivo: 0 };
const despierta: EstadoGargola = { dormida: false, espera: 0, sinObjetivo: 0 };
const nadie: Entorno = { hayCerca: false, distPosadero: 10 };

describe("siguiente estado", () => {
  test("duerme hasta que alguien se acerca", () => {
    expect(siguiente(dormida, nadie)).toEqual({ estado: dormida, orden: "seguir_dormida" });
    const r = siguiente(dormida, { ...nadie, hayCerca: true });
    expect(r.orden).toBe("despertar");
    expect(r.estado.dormida).toBe(false);
  });
  test("persigue, golpea de cerca y se eleva antes de volver a picar", () => {
    expect(siguiente(despierta, { ...nadie, distObjetivo: 10 }).orden).toBe("perseguir");
    const golpe = siguiente(despierta, { ...nadie, distObjetivo: 2 });
    expect([golpe.orden, golpe.estado.espera]).toEqual(["golpear", 30]);
    const sube = siguiente({ ...despierta, espera: 5 }, { ...nadie, distObjetivo: 2 });
    expect([sube.orden, sube.estado.espera]).toEqual(["elevarse", 4]);
  });
  test("si la presa se aleja más de 28 bloques, vuelve", () => {
    expect(siguiente(despierta, { ...nadie, distObjetivo: 29 }).orden).toBe("volver");
    expect(siguiente(despierta, { ...nadie, distObjetivo: 27 }).orden).toBe("perseguir");
  });
  test("sin presa pero con alguien cerca, busca otra", () => {
    expect(siguiente(despierta, { ...nadie, hayCerca: true }).orden).toBe("buscar");
  });
  test("solo se duerme en su posadero y tras un rato sin presa", () => {
    const r = siguiente({ ...despierta, sinObjetivo: 61 }, { hayCerca: false, distPosadero: 0.5 });
    expect([r.orden, r.estado.dormida]).toEqual(["dormir", true]);
    expect(siguiente({ ...despierta, sinObjetivo: 10 }, { hayCerca: false, distPosadero: 0.5 }).orden).toBe("volver");
    expect(siguiente({ ...despierta, sinObjetivo: 61 }, { hayCerca: false, distPosadero: 5 }).orden).toBe("volver");
  });
  test("perseguir pone a cero la cuenta sin presa", () => {
    expect(siguiente({ ...despierta, sinObjetivo: 40 }, { ...nadie, distObjetivo: 10 }).estado.sinObjetivo).toBe(0);
  });
});

test("velocidad como en Java: 60 % de la actual y 40 % hacia el destino", () => {
  const o = { x: 0, y: 0, z: 0 };
  const v = velocidad(o, o, { x: 10, y: 0, z: 0 }, 0.42);
  expect(v.x).toBeCloseTo(0.168, 6);
  expect([v.y, v.z]).toEqual([0, 0]);
  expect(velocidad(o, o, { x: 0.4, y: 0, z: 0 }, 0.42).x).toBeCloseTo(0.04, 6); // frena al llegar
  expect(velocidad({ x: 1, y: 2, z: 3 }, o, o, 0.42)).toEqual({ x: 1, y: 2, z: 3 });
});
