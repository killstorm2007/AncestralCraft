import { Dimension, MolangVariableMap, Vector3 } from "@minecraft/server";

/** La partícula de almas vanilla necesita una dirección; sin ella llena el registro de errores. */
export function alma(dim: Dimension, pos: Vector3): void {
  const m = new MolangVariableMap();
  m.setVector3("variable.direction", { x: 0, y: 1, z: 0 });
  dim.spawnParticle("minecraft:soul_particle", pos, m);
}
