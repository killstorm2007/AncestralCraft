/** Los altares de la fortaleza y el pasadizo tras el trono. */
import {
  BlockPermutation, BlockVolume, Dimension, EntityComponentTypes, EquipmentSlot, GameMode, Player, RawMessage, system, world,
} from "@minecraft/server";
import { registrar } from "../registro";
import { msg } from "../textos";
import { conChunksCargados } from "../zonas/cargaChunks";
import { alTerminarColocacion, limboListo } from "./colocacion";
import { hastaConseguirlo } from "./seguridad";
import { aEnd, aJava, DIMENSION, enCaja, Punto } from "./constantes";
import { ALTARES, COLORES, indiceAltar, PUERTA, resolver, sello, TODOS, VELAS_PUERTA } from "./reglasAltares";

const CLAVE = "ancestralcraft:altares";
const mascara = (): number => (world.getDynamicProperty(CLAVE) as number | undefined) ?? 0;

function poner(d: Dimension, p: Punto, tipo: string, estados: Record<string, string | number | boolean> = {}): void {
  d.getBlock(aEnd(p))?.setPermutation(BlockPermutation.resolve(tipo, estados));
}

function encender(d: Dimension, p: Punto): void {
  const b = d.getBlock(aEnd(p));
  if (b?.typeId.endsWith("candle")) b.setPermutation(b.permutation.withState("lit", true));
}

function pintarAltar(d: Dimension, i: number): void {
  const a = ALTARES[i];
  poner(d, { ...a, y: a.y + 1 }, `minecraft:${COLORES[i]}_stained_glass`);
  poner(d, { ...a, y: a.y + 2 }, `minecraft:${COLORES[i]}_candle`, { candles: 3, lit: true });
  for (const [dx, dz] of [[1, 1], [-1, 1], [1, -1], [-1, -1]]) encender(d, { x: a.x + dx, y: a.y - 1, z: a.z + dz });
  encender(d, VELAS_PUERTA[i]);
}

function abrirPasadizo(d: Dimension): void {
  d.fillBlocks(new BlockVolume(aEnd(PUERTA.desde), aEnd(PUERTA.hasta)), "minecraft:air");
}

/** Tras colocar el Limbo (o una actualización) devuelve los altares a como estaban. */
async function reaplicar(): Promise<void> {
  const m = mascara();
  if (!m) return;
  const d = world.getDimension(DIMENSION);
  await conChunksCargados(d, "altares", aEnd({ x: -24, y: 0, z: 298 }), aEnd({ x: 24, y: 0, z: 340 }), () => {
    ALTARES.forEach((_, i) => {
      if (m & (1 << i)) pintarAltar(d, i);
    });
    if (m === TODOS) abrirPasadizo(d);
  });
}

function avisar(punto: Punto, texto: RawMessage): void {
  const c = aEnd(punto);
  for (const p of world.getAllPlayers()) {
    const l = p.location;
    if (p.dimension.id === DIMENSION && Math.hypot(l.x - c.x, l.y - c.y, l.z - c.z) < 96) p.sendMessage(texto);
  }
}

function usar(p: Player, i: number): void {
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  const mano = eq?.getEquipment(EquipmentSlot.Mainhand);
  const r = resolver(mascara(), i, mano?.typeId);
  if (r.aviso) p.onScreenDisplay.setActionBar(r.aviso);
  if (!r.gasta || !mano) return;
  if (p.getGameMode() !== GameMode.Creative) {
    if (mano.amount > 1) {
      mano.amount -= 1;
      eq!.setEquipment(EquipmentSlot.Mainhand, mano);
    } else eq!.setEquipment(EquipmentSlot.Mainhand, undefined);
  }
  world.setDynamicProperty(CLAVE, r.mascara);
  const d = p.dimension;
  pintarAltar(d, i);
  const centro = aEnd(ALTARES[i]);
  d.playSound("respawn_anchor.charge", centro, { volume: 1.2, pitch: 0.7 });
  for (let k = 0; k < 30; k++) {
    d.spawnParticle("minecraft:blue_flame_particle",
      { x: centro.x + Math.random(), y: centro.y + 1 + Math.random(), z: centro.z + Math.random() });
  }
  const puestos = ALTARES.filter((_, k) => r.mascara & (1 << k)).length;
  avisar(ALTARES[i], msg("altar_arde", sello(i), String(puestos)));
  if (!r.abre) return;
  abrirPasadizo(d);
  const puerta = { x: 10, y: 67, z: PUERTA.desde.z };
  d.playSound("mob.warden.emerge", aEnd(puerta), { volume: 2, pitch: 0.6 });
  avisar(puerta, msg("pasadizo"));
}

registrar("limbo_altares", () => {
  // Al acabar una tanda y en cada arranque: el mundo pudo cerrarse antes de reaplicarlos.
  const restaurar = () => {
    hastaConseguirlo(reaplicar, () => system.waitTicks(200), (e) => console.warn(`[AncestralCraft] Altares: ${e}`));
  };
  alTerminarColocacion(restaurar);
  system.runTimeout(() => {
    if (limboListo()) restaurar();
  }, 120);
  world.beforeEvents.playerInteractWithBlock.subscribe((ev) => {
    if (!enCaja(ev.player.dimension.id, ev.block.location)) return;
    const i = indiceAltar(aJava(ev.block.location));
    if (i < 0 || !limboListo()) return;
    ev.cancel = true;
    if (!ev.isFirstEvent) return;
    const p = ev.player;
    system.run(() => {
      if (p.isValid) usar(p, i);
    });
  });
});
