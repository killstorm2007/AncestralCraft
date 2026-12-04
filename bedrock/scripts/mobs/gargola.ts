import { Entity, EntityDamageCause, GameMode, Player, system, Vector3, world } from "@minecraft/server";
import { registrar } from "../registro";
import { DISTANCIA_DESPERTAR, EstadoGargola, RANGO_BUSCAR, siguiente, velocidad } from "./vueloGargola";

const ID = "ancestralcraft:gargola";
const DORMIDA = "ancestralcraft:dormida";
const POSADERO = "ancestralcraft:posadero";
const DANO = 10;

interface Memoria {
  estado: EstadoGargola;
  presa?: Player;
  velocidad: Vector3;
}
const memorias = new Map<string, Memoria>();

const distancia = (a: Vector3, b: Vector3) => Math.hypot(a.x - b.x, a.y - b.y, a.z - b.z);

export const estaDormida = (g: Entity) => g.getProperty(DORMIDA) === true;

/** Fija el sitio donde duerme y al que vuelve (centro de la base). */
export function ponerPosadero(g: Entity, pos: Vector3): void {
  g.setDynamicProperty(POSADERO, pos);
}

function posadero(g: Entity): Vector3 {
  const p = g.getDynamicProperty(POSADERO);
  if (p && typeof p === "object") return p;
  const l = g.location;
  ponerPosadero(g, l);
  return l;
}

function atacable(p: Player | undefined, g: Entity): p is Player {
  if (!p?.isValid || p.dimension.id !== g.dimension.id) return false;
  const modo = p.getGameMode();
  return modo !== GameMode.Creative && modo !== GameMode.Spectator
    && (p.getComponent("minecraft:health")?.currentValue ?? 0) > 0;
}

function masCercano(g: Entity, radio: number): Player | undefined {
  return g.dimension.getPlayers({ location: g.location, maxDistance: radio })
    .filter((p) => atacable(p, g))
    .sort((a, b) => distancia(a.location, g.location) - distancia(b.location, g.location))[0];
}

function memoria(g: Entity): Memoria {
  let m = memorias.get(g.id);
  if (!m) {
    m = { estado: { dormida: estaDormida(g), espera: 0, sinObjetivo: 0 }, velocidad: { x: 0, y: 0, z: 0 } };
    memorias.set(g.id, m);
  }
  return m;
}

function despertar(g: Entity, m: Memoria, quien: Player | undefined): void {
  m.estado = { dormida: false, espera: 0, sinObjetivo: 0 };
  m.presa = quien;
  g.setProperty(DORMIDA, false);
  g.dimension.playSound("ancestralcraft.gargola.despertar", g.location, { volume: 1.4 });
}

function volar(g: Entity, m: Memoria, destino: Vector3, max: number): void {
  m.velocidad = velocidad(m.velocidad, g.location, destino, max);
  g.clearVelocity();
  g.applyImpulse(m.velocidad);
  const dx = destino.x - g.location.x;
  const dz = destino.z - g.location.z;
  if (Math.hypot(dx, dz) > 0.05) g.setRotation({ x: 0, y: (Math.atan2(dz, dx) * 180) / Math.PI - 90 });
}

function pensar(g: Entity): void {
  const m = memoria(g);
  const casa = posadero(g);
  if (m.estado.dormida && system.currentTick % 10 !== 0) return;

  if (!atacable(m.presa, g)) m.presa = undefined;
  const presa = m.presa;
  const cerca = presa ? undefined : masCercano(g, m.estado.dormida ? DISTANCIA_DESPERTAR : RANGO_BUSCAR);
  const r = siguiente(m.estado, {
    distObjetivo: presa ? distancia(presa.location, g.location) : undefined,
    hayCerca: cerca !== undefined,
    distPosadero: distancia(casa, g.location),
  });
  m.estado = r.estado;

  switch (r.orden) {
    case "seguir_dormida":
      g.clearVelocity();
      break;
    case "despertar":
      despertar(g, m, cerca);
      break;
    case "buscar":
      m.presa = cerca;
      break;
    case "dormir":
      m.velocidad = { x: 0, y: 0, z: 0 };
      g.clearVelocity();
      g.teleport(casa);
      g.setProperty(DORMIDA, true);
      break;
    case "volver":
      m.presa = undefined;
      volar(g, m, casa, 0.3);
      break;
    default: {
      if (!presa) break;
      const ojos = presa.getHeadLocation();
      // Tras golpear se eleva 3 bloques y vuelve a picar.
      volar(g, m, { x: ojos.x, y: ojos.y + (r.orden === "elevarse" ? 2.6 : -0.4), z: ojos.z }, 0.42);
      if (r.orden === "golpear") {
        g.playAnimation("animation.ancestralcraft.gargola.ataque");
        presa.applyDamage(DANO, { cause: EntityDamageCause.entityAttack, damagingEntity: g });
      }
    }
  }
}

registrar("gargola", () => {
  const dimensiones = ["minecraft:overworld", "minecraft:nether", "minecraft:the_end"].map((d) => world.getDimension(d));
  system.runInterval(() => {
    for (const d of dimensiones) for (const g of d.getEntities({ type: ID })) pensar(g);
  }, 1);

  // Si alguien la golpea dormida, despierta y va a por él.
  world.afterEvents.entityHurt.subscribe((ev) => {
    const g = ev.hurtEntity;
    if (!g.isValid || g.typeId !== ID || !estaDormida(g)) return;
    const quien = ev.damageSource.damagingEntity;
    if (quien) despertar(g, memoria(g), quien instanceof Player ? quien : undefined);
  });

  world.afterEvents.entityRemove.subscribe((ev) => {
    memorias.delete(ev.removedEntityId);
  });
});
