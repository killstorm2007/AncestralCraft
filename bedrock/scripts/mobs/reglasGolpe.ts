import datos from "../../datos/mobs.json";

/** Qué hace cada mob al golpear y cuánto frena su armadura (puro, sin el juego). */
const NS = "ancestralcraft:";

export type EfectoGolpe =
  | { tipo: "perder_corazon" }
  | { tipo: "efecto"; id: string; ticks: number; amplificador: number }
  | undefined;

const EFECTOS_COLOSO = ["hunger", "slowness", "weakness"];

export function efectoDeGolpe(atacante: string, dano: number, esJugador: boolean, aleatorio: () => number): EfectoGolpe {
  if (dano <= 0) return undefined;
  switch (atacante) {
    case NS + "fantasma_negro":
      return esJugador ? { tipo: "perder_corazon" } : undefined;
    case NS + "fantasma_blanco":
      return esJugador ? { tipo: "efecto", id: "slowness", ticks: 60, amplificador: 0 } : undefined;
    case NS + "coloso":
      return {
        tipo: "efecto", id: EFECTOS_COLOSO[Math.floor(aleatorio() * EFECTOS_COLOSO.length)], ticks: 160, amplificador: 1,
      };
    default:
      return undefined;
  }
}

/** El fantasma amarillo hace daño mágico a los jugadores: la armadura no lo frena. */
export const DANO_MAGICO_AMARILLO = 28;
/** A lo que no es un jugador le pega un golpe normal. */
export const DANO_NORMAL_AMARILLO = 12;

export function esGolpeMagico(atacante: string | undefined, causa: string): boolean {
  return atacante === NS + "fantasma_amarillo" && causa === "entityAttack";
}

/** Los mobs de Bedrock no tienen armadura: se calcula aquí con los valores de Java. */
export const ARMADURA: Record<string, { armadura: number; dureza: number }> = {};
for (const m of datos.mobs) {
  if (m.armadura !== undefined && m.dureza !== undefined) {
    ARMADURA[NS + m.id] = { armadura: m.armadura, dureza: m.dureza };
  }
}

/** Fórmula de Java (CombatRules.getDamageAfterAbsorb). */
export function danoTrasArmadura(dano: number, armadura: number, dureza: number): number {
  const efectiva = Math.min(20, Math.max(armadura / 5, armadura - dano / (2 + dureza / 4)));
  return dano * (1 - efectiva / 25);
}

const FISICAS = new Set([
  "entityAttack", "projectile", "maceSmash", "entityExplosion", "blockExplosion", "contact", "fallingBlock", "anvil",
  "ramAttack",
]);

export function frenaArmadura(causa: string): boolean {
  return FISICAS.has(causa);
}

const SET_LIMBO = ["casco", "pechera", "pantalones", "botas"].map((p) => NS + p + "_limbo");

/** Con las cuatro piezas del Limbo, lo que ataca desde el Limbo hace un 30 % menos (LimboArmorMixin). */
export function danoEnLimbo(dano: number, piezas: string[], atacanteEnLimbo: boolean): number {
  return atacanteEnLimbo && SET_LIMBO.every((p) => piezas.includes(p)) ? dano * 0.7 : dano;
}
