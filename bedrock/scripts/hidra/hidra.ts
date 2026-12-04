/** El cuerpo y las ocho cabezas: golpes, fuego, muñones, muerte y botín. La vida la lleva el script. */
import {
  Entity, EntityComponentTypes, EntityDamageCause, EquipmentSlot, GameMode, ItemStack, Player, system, Vector3, world,
} from "@minecraft/server";
import { aEnd, aJava, DIMENSION, enCaja } from "../limbo/constantes";
import { danoTrasArmadura } from "../mobs/reglasGolpe";
import { alma } from "../particulas";
import { registrar } from "../registro";
import { CENTRO, enArena } from "./reglasArena";
import {
  CABEZAS, codigoBarra, fase, danarCabeza, danarCuerpo, Hidra, leer, pasar, posCabeza, quemar, VIDA,
} from "./reglasHidra";

export const HIDRA = "ancestralcraft:hidra";
export const CABEZA = "ancestralcraft:hidra_cabeza";
const BARRA = "ancestralcraft:hidra_barra";
const ESTADO = "ancestralcraft:hidra_estado";
const SIEMPRE = ["selfDestruct", "override", "void"];
/** Como en Java: ni el fuego ni las caídas dañan a la Hidra. */
const INMUNE = ["fall", "fire", "fireTick", "lava", "suffocation", "drowning"];
/** El cuerpo, como cualquier mob, queda medio segundo sin recibir más daño tras un golpe. */
const ultimoGolpe = new Map<string, number>();

export interface Viva {
  cuerpo: Entity;
  estado: Hidra;
  cabezas: (Entity | undefined)[];
  giro: number;
  barra?: Entity;
  barraId?: string;
  codigo?: string;
  fase?: number;
  rota?: { cual: 1 | 2; hasta: number };
}

const vivas = new Map<string, Viva>();
/** id de la entidad cabeza → su hidra y su número. */
const dueno = new Map<string, { h: Viva; i: number }>();
const alMorirHidra: ((cuerpo: Entity) => void)[] = [];
export const alMorir = (f: (cuerpo: Entity) => void) => alMorirHidra.push(f);

export const hidras = () => [...vivas.values()].filter((h) => h.cuerpo.isValid);
export const esParteDeHidra = (typeId: string) => typeId === HIDRA || typeId === CABEZA;

function registrarHidra(cuerpo: Entity): Viva {
  let h = vivas.get(cuerpo.id);
  if (!h) {
    h = {
      cuerpo, estado: leer(cuerpo.getDynamicProperty(ESTADO) as string | undefined), cabezas: [],
      giro: cuerpo.getRotation().y,
    };
    vivas.set(cuerpo.id, h);
  }
  return h;
}

export function invocar(pos: Vector3): Entity {
  const cuerpo = world.getDimension(DIMENSION).spawnEntity(HIDRA, pos);
  registrarHidra(cuerpo).giro = 180;
  return cuerpo;
}

export function retirar(cuerpo: Entity): void {
  const h = vivas.get(cuerpo.id);
  if (h) quitarBarra(h);
  for (const c of h?.cabezas ?? []) {
    if (c?.isValid) {
      dueno.delete(c.id);
      c.remove();
    }
  }
  vivas.delete(cuerpo.id);
  if (cuerpo.isValid) cuerpo.remove();
}

/** Guarda, refleja la barra de vida y oculta las cabezas cortadas. */
function reflejar(h: Viva): void {
  if (!h.cuerpo.isValid) return;
  h.cuerpo.setDynamicProperty(ESTADO, JSON.stringify(h.estado));
  const bits = h.estado.cabezas.reduce((n, c, i) => n | (c.estado === "viva" ? 0 : 1 << i), 0);
  h.cuerpo.setProperty("ancestralcraft:cortadas_a", bits & 15);
  h.cuerpo.setProperty("ancestralcraft:cortadas_b", bits >> 4);
  const vida = h.cuerpo.getComponent(EntityComponentTypes.Health);
  if (h.estado.vida > 0) vida?.setCurrentValue(Math.max(1, h.estado.vida));
  else morir(h);
}

function morir(h: Viva): void {
  const { cuerpo } = h;
  if (!vivas.delete(cuerpo.id)) return;
  const d = cuerpo.dimension;
  const centro = aEnd(CENTRO);
  const aqui = cuerpo.location;
  const donde = Math.hypot(aqui.x - centro.x, aqui.z - centro.z) < 92 ? { ...centro, y: centro.y + 0.5 } : aqui;
  const escamas = 6 + Math.floor(Math.random() * 5) + h.estado.cabezas.filter((c) => c.estado === "quemada").length;
  for (const c of h.cabezas) {
    if (c?.isValid) {
      dueno.delete(c.id);
      c.remove();
    }
  }
  quitarBarra(h);
  d.playSound("ancestralcraft.hidra.muerte", aqui, { volume: 4 });
  for (const f of alMorirHidra) f(cuerpo);
  try {
    d.spawnItem(new ItemStack("ancestralcraft:escama_hidra", escamas), donde);
    d.spawnItem(new ItemStack("ancestralcraft:cabeza_hidra", 1), donde);
    for (let i = 0; i < 100; i++) d.spawnEntity("minecraft:xp_orb", donde);
  } catch (e) {
    console.warn(`[AncestralCraft] Botín de la Hidra: ${e}`);
  }
  cuerpo.kill();
}

function efectoQuemado(h: Viva, i: number): void {
  const p = posCabeza(h.cuerpo.location, h.giro, i, false);
  h.cuerpo.dimension.playSound("mob.ghast.fireball", p, { volume: 1.5, pitch: 0.7 });
  for (let k = 0; k < 20; k++) alma(h.cuerpo.dimension, { x: p.x, y: p.y + Math.random(), z: p.z });
}

export function quemarMunon(h: Viva, i: number): boolean {
  if (!quemar(h.estado, i)) return false;
  efectoQuemado(h, i);
  reflejar(h);
  return true;
}

/** Un golpe a una cabeza (también lo usan el Tajo y las cabezas espectrales). */
export function golpearCabeza(entidad: Entity, dano: number, arma: string | undefined): void {
  const d = dueno.get(entidad.id);
  if (!d || !d.h.cuerpo.isValid) return;
  const r = danarCabeza(d.h.estado, d.i, dano, arma);
  if (r === "nada") return;
  d.h.cuerpo.dimension.playSound("ancestralcraft.hidra.dano", entidad.location,
    { volume: 2, pitch: r === "herida" ? 1.1 : 0.8 });
  if (r === "quemada") efectoQuemado(d.h, d.i);
  reflejar(d.h);
}

export function golpearCuerpo(cuerpo: Entity, dano: number): void {
  const h = vivas.get(cuerpo.id);
  if (!h || system.currentTick - (ultimoGolpe.get(cuerpo.id) ?? -10) < 10) return;
  ultimoGolpe.set(cuerpo.id, system.currentTick);
  danarCuerpo(h.estado, danoTrasArmadura(dano, 10, 0));
  cuerpo.dimension.playSound("ancestralcraft.hidra.dano", cuerpo.location, { volume: 2 });
  reflejar(h);
}

/** Con las cabezas vivas la barra baja muy despacio: los números dejan ver que el golpe cuenta. */
function marcador(quien: Entity | undefined, h: Viva): void {
  if (!(quien instanceof Player) || !quien.isValid) return;
  const enPie = h.estado.cabezas.filter((c) => c.estado === "viva").length;
  quien.onScreenDisplay.setActionBar({
    rawtext: [{ translate: "entity.ancestralcraft:hidra.name" },
      { text: ` §c❤ ${h.estado.vida.toFixed(1)}/${VIDA}§r · §b☠ ${enPie}/${CABEZAS}` }],
  });
}

/** La barra va en una entidad aparte, invisible; su nombre le dice a la interfaz qué dibujar. */
function actualizarBarra(h: Viva): void {
  const l = h.cuerpo.location;
  const donde = { x: l.x, y: l.y - 3, z: l.z };
  if (!h.barra?.isValid) h.barra = h.cuerpo.dimension.spawnEntity(BARRA, donde);
  else h.barra.teleport(donde);
  const f = fase(h.estado.vida);
  if (h.fase !== undefined && f !== h.fase) {
    h.rota = f > h.fase ? { cual: f === 2 ? 1 : 2, hasta: system.currentTick + 10 } : undefined;
  }
  h.fase = f;
  const rota = h.rota && system.currentTick < h.rota.hasta ? h.rota.cual : 0;
  const codigo = codigoBarra(h.estado.vida, system.currentTick % 20 < 10, rota);
  if (h.codigo !== codigo || h.barra.id !== h.barraId) {
    h.barra.triggerEvent("ancestralcraft:barra_" + codigo);
    h.codigo = codigo;
    h.barraId = h.barra.id;
  }
}

function quitarBarra(h: Viva): void {
  if (h.barra?.isValid) h.barra.remove();
}

const armaDe = (e: Entity | undefined) =>
  e instanceof Player ? e.getComponent(EntityComponentTypes.Equippable)?.getEquipment(EquipmentSlot.Mainhand) : undefined;

/** Muñones renacidos y curación; cabezas en su sitio. Lo llama el bucle de ataques cada tick. */
export function avanzar(h: Viva): void {
  const antes = h.estado.cabezas.map((c) => c.estado);
  const renacidas = pasar(h.estado, 1);
  const d = h.cuerpo.dimension;
  if (renacidas.length) {
    d.playSound("ancestralcraft.hidra.rugido", h.cuerpo.location, { volume: 2, pitch: 1.2 });
    reflejar(h);
  } else if (system.currentTick % 20 === 0) {
    h.cuerpo.setDynamicProperty(ESTADO, JSON.stringify(h.estado));
  }
  actualizarBarra(h);
  for (let i = 0; i < CABEZAS; i++) {
    const viva = h.estado.cabezas[i].estado === "viva";
    const p = posCabeza(h.cuerpo.location, h.giro, i, viva);
    const abajo = { x: p.x, y: p.y - 1.2, z: p.z };
    let c = h.cabezas[i];
    // Una cabeza quemada deja de poder golpearse.
    if (antes[i] === "quemada") {
      if (c?.isValid) {
        dueno.delete(c.id);
        c.remove();
      }
      continue;
    }
    if (!c?.isValid) {
      c = d.spawnEntity(CABEZA, abajo);
      h.cabezas[i] = c;
      dueno.set(c.id, { h, i });
    }
    c.teleport(abajo);
    if (h.estado.cabezas[i].estado === "munon" && system.currentTick % 5 === 0) {
      d.spawnParticle("minecraft:blue_flame_particle", p);
    }
  }
}

registrar("hidra", () => {
  world.beforeEvents.entityHurt.subscribe((ev) => {
    const v = ev.hurtEntity;
    if (!esParteDeHidra(v.typeId) || SIEMPRE.includes(ev.damageSource.cause)) return;
    ev.cancel = true;
    if (INMUNE.includes(ev.damageSource.cause)) return;
    const { damagingEntity: atacante, damagingProjectile: proyectil, cause } = ev.damageSource;
    const dano = ev.damage;
    const flecha = proyectil?.isValid === true && proyectil.getComponent("minecraft:onfire") !== undefined;
    system.run(() => {
      if (!v.isValid) return;
      if (v.typeId === HIDRA) {
        golpearCuerpo(v, dano);
        const h = vivas.get(v.id);
        if (h) marcador(atacante, h);
        return;
      }
      const d = dueno.get(v.id);
      if (!d) return;
      const arma = cause === EntityDamageCause.entityAttack ? armaDe(atacante) : undefined;
      const igneo = arma?.getComponent("minecraft:enchantable")?.getEnchantment("fire_aspect") !== undefined;
      if (d.h.estado.cabezas[d.i].estado === "munon") {
        if (flecha || igneo) quemarMunon(d.h, d.i);
        return;
      }
      golpearCabeza(v, dano, arma?.typeId);
      marcador(atacante, d.h);
      if (igneo) quemarMunon(d.h, d.i);
    });
  });

  // Mechero o carga ígnea sobre un muñón.
  world.beforeEvents.playerInteractWithEntity.subscribe((ev) => {
    const item = ev.itemStack?.typeId;
    if (ev.target.typeId !== CABEZA || (item !== "minecraft:flint_and_steel" && item !== "minecraft:fire_charge")) return;
    const d = dueno.get(ev.target.id);
    if (!d || d.h.estado.cabezas[d.i].estado !== "munon") return;
    ev.cancel = true;
    const p = ev.player;
    system.run(() => {
      if (!quemarMunon(d.h, d.i) || !p.isValid || p.getGameMode() === GameMode.Creative) return;
      const eq = p.getComponent(EntityComponentTypes.Equippable);
      const mano = eq?.getEquipment(EquipmentSlot.Mainhand);
      if (!eq || !mano) return;
      const dur = mano.getComponent("minecraft:durability");
      if (dur) {
        if (dur.damage + 1 >= dur.maxDurability) eq.setEquipment(EquipmentSlot.Mainhand, undefined);
        else {
          dur.damage += 1;
          eq.setEquipment(EquipmentSlot.Mainhand, mano);
        }
      } else if (mano.amount > 1) {
        mano.amount -= 1;
        eq.setEquipment(EquipmentSlot.Mainhand, mano);
      } else eq.setEquipment(EquipmentSlot.Mainhand, undefined);
    });
  });

  // Las cabezas no se guardan: al cargar sobran y se crean de nuevo. El cuerpo se vuelve a registrar.
  const cargada = (e: Entity) => {
    if (!e.isValid) return;
    if ((e.typeId === CABEZA && !dueno.has(e.id)) || e.typeId === "ancestralcraft:bola_hidra"
      || (e.typeId === BARRA && ![...vivas.values()].some((h) => h.barra?.id === e.id))) e.remove();
    else if (e.typeId === HIDRA && enCaja(e.dimension.id, e.location)) registrarHidra(e);
  };
  // Si el cuerpo desaparece (o se descarga) sus cabezas se van con él; al volver se crean otra vez.
  world.afterEvents.entityRemove.subscribe((ev) => {
    if (ev.typeId !== HIDRA) return;
    const h = vivas.get(ev.removedEntityId);
    if (!h) return;
    vivas.delete(ev.removedEntityId);
    quitarBarra(h);
    for (const c of h.cabezas) {
      if (c?.isValid) {
        dueno.delete(c.id);
        c.remove();
      }
    }
  });
  world.afterEvents.entityLoad.subscribe((ev) => cargada(ev.entity));
  system.runTimeout(() => {
    for (const e of world.getDimension(DIMENSION).getEntities({ type: HIDRA })) cargada(e);
    for (const e of world.getDimension(DIMENSION).getEntities({ type: CABEZA })) cargada(e);
    for (const e of world.getDimension(DIMENSION).getEntities({ type: BARRA })) cargada(e);
  }, 40);
});

export const enLaArena = (p: Player) => enCaja(p.dimension.id, p.location) && enArena(aJava(p.location));
