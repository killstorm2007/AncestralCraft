/** Cuándo y dónde aparece la Parca (port de ParcaInvocacion; puro, sin el juego). */
export interface Punto { x: number; y: number; z: number }

export interface Hueco {
  sueloFirme: boolean;
  /** Pies, cuerpo y cabeza: mide 2,4 bloques. */
  libre: [boolean, boolean, boolean];
  liquido: boolean;
}

export function esCama(id: string): boolean {
  return id === "minecraft:bed" || id.endsWith("_bed");
}

/** `dificultad` y `modo` son los valores de Difficulty y GameMode. */
export function debeInvocar(idBloque: string, dificultad: string, modo: string, enLimbo: boolean): boolean {
  return esCama(idBloque) && dificultad !== "Peaceful" && modo !== "Spectator" && !enLimbo;
}

const INTENTOS = 24;

/** Un sitio a 3–6 bloques de la cama donde quepa de pie. `mirar` devuelve undefined fuera de lo cargado. */
export function buscarLugar(
  cama: Punto,
  aleatorio: () => number,
  mirar: (pies: Punto) => Hueco | undefined,
): Punto | undefined {
  for (let i = 0; i < INTENTOS; i++) {
    const angulo = aleatorio() * Math.PI * 2;
    const dist = 3 + aleatorio() * 3;
    const x = cama.x + Math.round(Math.cos(angulo) * dist);
    const z = cama.z + Math.round(Math.sin(angulo) * dist);
    for (let dy = 3; dy >= -4; dy--) {
      const pies = { x, y: cama.y + dy, z };
      const h = mirar(pies);
      if (h && h.sueloFirme && !h.liquido && h.libre.every(Boolean)) return pies;
    }
  }
  return undefined;
}

/** Bloques que se atraviesan: la API estable no dice si un bloque es sólido. */
const PASABLES = [
  /(_|:)(air|short_grass|tall_grass|fern|large_fern|deadbush|vine|torch|button|carpet|rail|sapling|snow_layer|web)$/,
  /((sun|torch|_eye|closed_eye|wild|cactus_)flower|tulip|orchid|dandelion|poppy|allium|daisy|bluet|cornflower|lily_of_the_valley|wither_rose|petals|eyeblossom)$/,
  /(mushroom|crimson_roots|warped_roots|hanging_roots|sprouts|vines|vines_.*|wire|tripwire.*|pressure_plate|_sign|banner|propagule|lichen|sculk_vein)$/,
  /^minecraft:(structure_void|light_block.*|fire|soul_fire|wheat|carrots|potatoes|beetroot|nether_wart|leaf_litter|bush)$/,
];

export function esPasable(id: string): boolean {
  return PASABLES.some((r) => r.test(id));
}
