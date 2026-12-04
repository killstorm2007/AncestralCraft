/** Geometría y filtros del Pico Ancestral 3×3 (port de PicoAncestralItem; puro, sin el juego). */
export interface Punto { x: number; y: number; z: number }
export type Eje = "x" | "y" | "z";

/** Eje con mayor componente de la mirada; en empate gana x y luego y (como obtenerEjeDeMirada). */
export function ejeDeMirada(dir: Punto): Eje {
  const x = Math.abs(dir.x), y = Math.abs(dir.y), z = Math.abs(dir.z);
  if (x >= y && x >= z) return "x";
  if (y >= x && y >= z) return "y";
  return "z";
}

/** Los 8 bloques del plano perpendicular al eje alrededor del centro (sin el centro). */
export function vecinos3x3(c: Punto, eje: Eje): Punto[] {
  const r: Punto[] = [];
  for (let a = -1; a <= 1; a++) {
    for (let b = -1; b <= 1; b++) {
      if (a === 0 && b === 0) continue;
      if (eje === "x") r.push({ x: c.x, y: c.y + a, z: c.z + b });
      else if (eje === "y") r.push({ x: c.x + a, y: c.y, z: c.z + b });
      else r.push({ x: c.x + a, y: c.y + b, z: c.z });
    }
  }
  return r;
}

const DUREZA_NORMAL = 1.5;

/** Dureza de los bloques muy duros o irrompibles (−1). El resto cuenta como piedra. */
export const DUROS: Record<string, number> = {
  "minecraft:obsidian": 50,
  "minecraft:crying_obsidian": 50,
  "minecraft:netherite_block": 50,
  "minecraft:respawn_anchor": 50,
  "minecraft:ancient_debris": 30,
  "minecraft:ender_chest": 22.5,
  "minecraft:bedrock": -1,
  "minecraft:end_portal_frame": -1,
  "minecraft:end_portal": -1,
  "minecraft:end_gateway": -1,
  "minecraft:portal": -1,
  "minecraft:reinforced_deepslate": -1,
  "minecraft:barrier": -1,
  "minecraft:light_block": -1,
  "minecraft:structure_block": -1,
  "minecraft:structure_void": -1,
  "minecraft:jigsaw": -1,
  "minecraft:command_block": -1,
  "minecraft:repeating_command_block": -1,
  "minecraft:chain_command_block": -1,
  "minecraft:allow": -1,
  "minecraft:deny": -1,
  "minecraft:border_block": -1,
};

/** Bloques con datos propios (aunque no tengan inventario): no se rompen en el 3×3. */
const CON_DATOS = [
  /_sign$/, /_hanging_sign$/, /_bed$/, /_banner$/, /^minecraft:(mob|trial)_spawner$/, /^minecraft:vault$/,
  /_head$/, /_skull$/, /^minecraft:(beacon|conduit|enchanting_table|lectern|jukebox|decorated_pot|bell)$/,
  /campfire$/, /^minecraft:(sculk_sensor|calibrated_sculk_sensor|sculk_shrieker|sculk_catalyst)$/,
  /^minecraft:(creaking_heart|bee_nest|beehive|chiseled_bookshelf|flower_pot|cauldron|frame|glow_frame)$/,
];

const dureza = (id: string) => DUROS[id] ?? DUREZA_NORMAL;

export function debeRomper(idCentro: string, id: string, t: { pico: boolean; contenedor: boolean }): boolean {
  if (id === "minecraft:air" || id === "minecraft:cave_air" || id === "minecraft:void_air") return false;
  if (!t.pico || t.contenedor) return false;
  if (CON_DATOS.some((re) => re.test(id))) return false;
  const d = dureza(id);
  return d >= 0 && d <= dureza(idCentro) * 2 + 1;
}
