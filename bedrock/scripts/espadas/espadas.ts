/** Las espadas: Tajo al usarlas y, la del Limbo agachado, tres cabezas espectrales. */
import {
  Entity, EntityComponentTypes, EntityDamageCause, EquipmentSlot, GameMode, ItemStack, Player, system, Vector3, world,
} from "@minecraft/server";
import { esParteDeHidra, golpearCabeza, golpearCuerpo, HIDRA } from "../hidra/hidra";
import { registrar } from "../registro";
import {
  Blanco, cortable, enPelea, ESPADAS, ESPERA_CABEZAS, ESPERA_TAJO, puntosDelTajo, tocaTajo, VELOCIDAD_TAJO,
} from "./reglasEspadas";

const TAJO = "ancestralcraft:tajo";
const CABEZA = "ancestralcraft:cabeza_espectral";
type Espada = (typeof ESPADAS)[keyof typeof ESPADAS];

/** Mobs que han atacado a un jugador o han recibido un golpe suyo hace poco: la API no dice a quién apuntan. */
const peleando = new Map<string, number>();
const listoTajo = new Map<string, number>();
const listoCabezas = new Map<string, number>();

const suma = (a: Vector3, b: Vector3, k = 1): Vector3 => ({ x: a.x + b.x * k, y: a.y + b.y * k, z: a.z + b.z * k });
const distancia = (a: Vector3, b: Vector3) => Math.hypot(a.x - b.x, a.y - b.y, a.z - b.z);

function blanco(e: Entity): Blanco {
  return {
    typeId: e.typeId,
    familias: e.getComponent("minecraft:type_family")?.getTypeFamilies() ?? [],
    domado: e.getComponent("minecraft:is_tamed") !== undefined,
    apuntaJugador: (peleando.get(e.id) ?? 0) > system.currentTick,
    dormida: e.typeId === "ancestralcraft:gargola" && e.getProperty("ancestralcraft:dormida") === true,
  };
}

/**
 * Daña saltándose la inmunidad breve que deja un golpe: si el juego ignora el daño, se resta la vida a mano.
 * Sin esto la habilidad no hace nada justo después de pegar.
 */
function danar(dueno: Player, objetivo: Entity, dano: number, arma: string): void {
  if (esParteDeHidra(objetivo.typeId)) {
    if (objetivo.typeId === HIDRA) golpearCuerpo(objetivo, dano);
    else golpearCabeza(objetivo, dano, arma);
    return;
  }
  const vida = objetivo.getComponent(EntityComponentTypes.Health);
  const antes = vida?.currentValue;
  objetivo.applyDamage(dano, { cause: EntityDamageCause.entityAttack, damagingEntity: dueno });
  if (vida && antes !== undefined && objetivo.isValid && vida.currentValue === antes && antes > 0) {
    vida.setCurrentValue(Math.max(0, antes - dano));
  }
}

function gastar(p: Player, cuanto: number): void {
  if (p.getGameMode() === GameMode.Creative) return;
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  const mano = eq?.getEquipment(EquipmentSlot.Mainhand);
  const d = mano?.getComponent("minecraft:durability");
  if (!eq || !mano || !d) return;
  if (d.damage + cuanto >= d.maxDurability) {
    eq.setEquipment(EquipmentSlot.Mainhand, undefined);
    p.dimension.playSound("random.break", p.location);
    return;
  }
  d.damage += cuanto;
  eq.setEquipment(EquipmentSlot.Mainhand, mano);
}

function espera(p: Player, listo: Map<string, number>, ticks: number, nombre: string): boolean {
  const falta = (listo.get(p.id) ?? 0) - system.currentTick;
  if (falta > 0) {
    p.onScreenDisplay.setActionBar(`§7${nombre}: ${Math.ceil(falta / 20)} s`);
    return true;
  }
  listo.set(p.id, system.currentTick + ticks);
  return false;
}

function tajo(p: Player, espada: Espada): void {
  const d = p.dimension;
  const mira = p.getViewDirection();
  const giro = p.getRotation();
  let pos = suma(p.getHeadLocation(), { x: 0, y: -0.35, z: 0 });
  let resta: number = espada.alcance;
  let visible: Entity | undefined;
  try {
    visible = d.spawnEntity(TAJO, pos);
    visible.setProperty("ancestralcraft:limbo", espada.limbo);
  } catch (e) {
    console.warn(`[AncestralCraft] Tajo sin imagen: ${e}`);
  }
  d.playSound("mob.enderdragon.flap", p.location, { volume: 1.2, pitch: espada.tono * 2 });
  const golpeados = new Set<string>();
  const acabar = (id: number) => {
    system.clearRun(id);
    if (visible?.isValid) visible.remove();
  };
  const id = system.runInterval(() => {
    try {
      if (!p.isValid || resta <= 0) return acabar(id);
      const paso = Math.min(VELOCIDAD_TAJO, resta);
      const muro = d.getBlockFromRay(pos, mira, { maxDistance: paso, includeLiquidBlocks: false, includePassableBlocks: false });
      pos = suma(pos, mira, muro ? distancia(pos, suma(muro.block.location, muro.faceLocation)) : paso);
      resta -= VELOCIDAD_TAJO;
      if (visible?.isValid) visible.teleport(pos, { rotation: giro });
      const puntos = puntosDelTajo(pos, mira, espada.ancho);
      for (const e of d.getEntities({ location: pos, maxDistance: espada.ancho + 2 })) {
        if (e.id === p.id || golpeados.has(e.id) || !tocaTajo(puntos, e.location) || !cortable(blanco(e))) continue;
        golpeados.add(e.id);
        danar(p, e, espada.dano, espada.limbo ? "ancestralcraft:espada_limbo" : "ancestralcraft:espada_ancestral");
      }
      d.spawnParticle(espada.limbo ? "minecraft:blue_flame_particle" : "minecraft:witchspell_emitter", pos);
      if (muro) acabar(id);
    } catch {
      acabar(id); // chunk sin cargar
    }
  }, 1);
}

interface Cabeza {
  entidad: Entity;
  indice: number;
  espera: number;
  presa?: Entity;
  embestida: number;
}

function ve(desde: Entity, a: Entity): boolean {
  const o = desde.getHeadLocation();
  const t = a.getHeadLocation();
  const largo = distancia(o, t);
  const dir = { x: (t.x - o.x) / largo, y: (t.y - o.y) / largo, z: (t.z - o.z) / largo };
  return !desde.dimension.getBlockFromRay(o, dir, { maxDistance: largo, includePassableBlocks: false });
}

function cabezas(p: Player): void {
  const d = p.dimension;
  let edad = 0;
  const sitio = (i: number) => {
    const a = ((i * 120 + edad * 3) * Math.PI) / 180;
    return suma(p.location, { x: Math.cos(a) * 1.5, y: 1.7 + Math.sin(edad * 0.15 + i) * 0.15, z: Math.sin(a) * 1.5 });
  };
  const lista: Cabeza[] = [0, 1, 2].map((i) => ({
    entidad: d.spawnEntity(CABEZA, sitio(i)), indice: i, espera: 10 + i * 7, embestida: 0,
  }));
  d.playSound("mob.enderdragon.growl", p.location, { volume: 0.8, pitch: 1.5 });
  const acabar = (id: number) => {
    system.clearRun(id);
    for (const c of lista) if (c.entidad.isValid) c.entidad.remove();
  };
  const id = system.runInterval(() => {
    try {
      edad++;
      const vivo = p.isValid && (p.getComponent("minecraft:health")?.currentValue ?? 0) > 0;
      if (!vivo || p.dimension.id !== d.id || edad > 200) return acabar(id);
      for (const c of lista) {
        if (!c.entidad.isValid) continue;
        const aqui = c.entidad.location;
        if (c.presa) {
          if (!c.presa.isValid || ++c.embestida > 20) {
            c.presa = undefined;
            continue;
          }
          const hacia = suma(c.presa.location, { x: 0, y: 1, z: 0 });
          const lejos = distancia(aqui, hacia);
          if (lejos <= 1) {
            danar(p, c.presa, 5, "ancestralcraft:espada_limbo");
            d.playSound("mob.enderdragon.hit", aqui, { volume: 0.5, pitch: 1.5 });
            c.presa = undefined;
            continue;
          }
          const paso = Math.min(0.9, lejos) / lejos;
          c.entidad.teleport(suma(aqui, { x: hacia.x - aqui.x, y: hacia.y - aqui.y, z: hacia.z - aqui.z }, paso), { facingLocation: hacia });
          continue;
        }
        const s = sitio(c.indice);
        c.entidad.teleport(suma(aqui, { x: s.x - aqui.x, y: s.y - aqui.y, z: s.z - aqui.z }, 0.4), { rotation: p.getRotation() });
        if (--c.espera > 0) continue;
        c.presa = d.getEntities({ location: p.location, maxDistance: 8 })
          .filter((e) => e.id !== p.id && enPelea(blanco(e)) && ve(p, e))
          .sort((a, b) => distancia(a.location, aqui) - distancia(b.location, aqui))[0];
        c.embestida = 0;
        c.espera = c.presa ? 20 : 5;
      }
    } catch (e) {
      console.warn(`[AncestralCraft] Cabezas espectrales: ${e}`);
      acabar(id);
    }
  }, 1);
}

function usar(p: Player, item: ItemStack): void {
  const espada = ESPADAS[item.typeId as keyof typeof ESPADAS];
  if (!espada) return;
  if (espada.limbo && p.isSneaking) {
    if (espera(p, listoCabezas, ESPERA_CABEZAS, "Cabezas de la Hidra")) return;
    cabezas(p);
    gastar(p, 3);
  } else {
    if (espera(p, listoTajo, ESPERA_TAJO, "Tajo")) return;
    tajo(p, espada);
    gastar(p, 1);
  }
}

registrar("espadas", () => {
  // Restos de una sesión cerrada a media habilidad.
  const limpiar = (e: Entity) => {
    if (e.isValid && (e.typeId === TAJO || e.typeId === CABEZA)) e.remove();
  };
  world.afterEvents.entityLoad.subscribe((ev) => limpiar(ev.entity));
  world.afterEvents.itemUse.subscribe((ev) => usar(ev.source, ev.itemStack));
  world.afterEvents.entityHurt.subscribe((ev) => {
    const a = ev.damageSource.damagingEntity;
    const v = ev.hurtEntity;
    const hasta = system.currentTick + 200;
    if (a && v.typeId === "minecraft:player") peleando.set(a.id, hasta);
    else if (a?.typeId === "minecraft:player" && ev.damageSource.cause === "entityAttack") peleando.set(v.id, hasta);
  });
});
