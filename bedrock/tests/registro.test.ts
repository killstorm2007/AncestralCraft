import { describe, expect, test, beforeEach, vi } from "vitest";
import { registrar, iniciarTodo, _reiniciarRegistro } from "../scripts/registro";

describe("registro de módulos", () => {
  beforeEach(() => _reiniciarRegistro());

  test("inicia los módulos en orden de registro", () => {
    const orden: string[] = [];
    registrar("a", () => orden.push("a"));
    registrar("b", () => orden.push("b"));
    expect(iniciarTodo()).toEqual(["a", "b"]);
    expect(orden).toEqual(["a", "b"]);
  });

  test("un módulo que falla no impide que arranquen los demás", () => {
    const error = vi.spyOn(console, "error").mockImplementation(() => {});
    registrar("a", () => {});
    registrar("b", () => { throw new Error("roto"); });
    registrar("c", () => {});
    expect(iniciarTodo()).toEqual(["a", "c"]);
    expect(error).toHaveBeenCalled();
    error.mockRestore();
  });
});
