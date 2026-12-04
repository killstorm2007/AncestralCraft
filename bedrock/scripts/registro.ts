/** Registro de módulos del add-on: cada parte se engancha aquí y arranca en orden. */
type Modulo = { nombre: string; iniciar: () => void };

const modulos: Modulo[] = [];

export function registrar(nombre: string, iniciar: () => void): void {
  modulos.push({ nombre, iniciar });
}

/** Arranca todos los módulos; un fallo en uno no impide los demás. Devuelve los que arrancaron bien. */
export function iniciarTodo(): string[] {
  const iniciados: string[] = [];
  for (const m of modulos) {
    try {
      m.iniciar();
      iniciados.push(m.nombre);
    } catch (e) {
      console.error(`[AncestralCraft] El módulo "${m.nombre}" no pudo arrancar: ${e}`);
    }
  }
  return iniciados;
}

/** Solo para pruebas. */
export function _reiniciarRegistro(): void {
  modulos.length = 0;
}
