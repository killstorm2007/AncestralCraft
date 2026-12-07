import { Dimension, Player, world } from "@minecraft/server";
import { msg } from "../textos";
import { almacenJugador, CLAVES_JUGADOR } from "../estado/estado";
import { alma } from "../particulas";
import { registrar } from "../registro";
import { debeInvocar, esCama, Punto } from "./reglasParca";

const ID = "ancestralcraft:parca";

/** El Limbo registra aquí el destierro. */
let desterrar: ((p: Player) => void) | undefined;
export function alDesterrar(f: (p: Player) => void): void {
  desterrar = f;
}

export function estaEnLimbo(p: Player): boolean {
  return almacenJugador(p).get(CLAVES_JUGADOR.enLimbo) === true;
}

function invocar(jugador: Player, dim: Dimension, cama: Punto): void {
  const lugar = cama; // aparece donde estaba la cama
  const pos = { x: lugar.x + 0.5, y: lugar.y, z: lugar.z + 0.5 };
  const parca = dim.spawnEntity(ID, pos);
  const giro = Math.atan2(jugador.location.z - pos.z, jugador.location.x - pos.x);
  parca.setRotation({ x: 0, y: (giro * 180) / Math.PI - 90 });

  const cerca = (radio: number, alto: number) => ({
    x: pos.x + (Math.random() - 0.5) * 2 * radio,
    y: pos.y + Math.random() * alto,
    z: pos.z + (Math.random() - 0.5) * 2 * radio,
  });
  for (let i = 0; i < 40; i++) alma(dim, cerca(0.6, 2.4));
  for (let i = 0; i < 20; i++) dim.spawnParticle("minecraft:basic_smoke_particle", cerca(0.7, 1.4));
  dim.playSound("mob.wither.spawn", pos, { volume: 0.6, pitch: 0.6 });
  console.info(`[AncestralCraft] Parca invocada en ${lugar.x} ${lugar.y} ${lugar.z}`);
  jugador.sendMessage(msg("profanado"));
}

registrar("parca", () => {
  world.afterEvents.playerBreakBlock.subscribe((ev) => {
    const p = ev.player;
    const id = ev.brokenBlockPermutation.type.id;
    if (esCama(id)) {
      // Diagnóstico: deja en el registro por qué la Parca viene o no.
      console.info(`[AncestralCraft] Cama rota (${id}): dificultad ${world.getDifficulty()}, modo ${p.getGameMode()}, en Limbo ${estaEnLimbo(p)}`);
    }
    if (debeInvocar(id, world.getDifficulty(), p.getGameMode(), estaEnLimbo(p))) {
      invocar(p, ev.dimension, ev.block.location);
    }
  });

  // Cuando su tajo acierta, destierra y se va.
  world.afterEvents.entityHurt.subscribe((ev) => {
    const parca = ev.damageSource.damagingEntity;
    const p = ev.hurtEntity;
    if (ev.damage <= 0 || !parca?.isValid || parca.typeId !== ID || !(p instanceof Player) || !p.isValid) return;
    if ((p.getComponent("minecraft:health")?.currentValue ?? 0) <= 0) return; // ha muerto: no hay a quién desterrar
    desterrar?.(p);
    parca.remove();
  });
});
