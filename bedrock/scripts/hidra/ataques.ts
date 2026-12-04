/** Movimiento y ataques de la Hidra (port de AtaquesHidra y BolaAlientoHidra). */
import { EntityDamageCause, GameMode, Player, system, Vector3, world } from "@minecraft/server";
import { aEnd } from "../limbo/constantes";
import { registrar } from "../registro";
import { avanzar, enLaArena, hidras, Viva } from "./hidra";
import { Ataque, elegir, ESPERAS } from "./reglasAtaques";
import { CENTRO } from "./reglasArena";
import { fase, posCabeza, vivas } from "./reglasHidra";

const VUELO = 200;
const SUELO = 160;

interface Mente {
  esperas: Record<Ataque, number>;
  fase: number;
  ciclo: number;
  picando: boolean;
  cono: number;
  bocas: number[];
  bola: number;
  rugido: number;
}

const mentes = new Map<string, Mente>();
const mente = (id: string): Mente => {
  let m = mentes.get(id);
  if (!m) {
    m = {
      esperas: { garra: 0, mordida: 0, cono: 60, coletazo: ESPERAS.coletazo }, fase: 1, ciclo: 0, picando: false,
      cono: 0, bocas: [], bola: 0, rugido: 0,
    };
    mentes.set(id, m);
  }
  return m;
};

const resta = (a: Vector3, b: Vector3) => ({ x: a.x - b.x, y: a.y - b.y, z: a.z - b.z });
const largo = (v: Vector3) => Math.hypot(v.x, v.y, v.z);
const suma = (a: Vector3, b: Vector3, k = 1) => ({ x: a.x + b.x * k, y: a.y + b.y * k, z: a.z + b.z * k });
const unidad = (v: Vector3) => suma({ x: 0, y: 0, z: 0 }, v, 1 / (largo(v) || 1));

/** Jugadores a los que puede atacar: dentro de la arena y en supervivencia o aventura. */
function victimas(): Player[] {
  return world.getAllPlayers().filter((p) => {
    const modo = p.getGameMode();
    return modo !== GameMode.Creative && modo !== GameMode.Spectator && enLaArena(p)
      && (p.getComponent("minecraft:health")?.currentValue ?? 0) > 0;
  });
}

function danar(h: Viva, p: Player, dano: number): void {
  p.applyDamage(dano, { cause: EntityDamageCause.entityAttack, damagingEntity: h.cuerpo });
}

const sonar = (h: Viva, nombre: string, volumen = 3, pitch = 1) =>
  h.cuerpo.dimension.playSound("ancestralcraft.hidra." + nombre, h.cuerpo.location, { volume: volumen, pitch });

const animar = (h: Viva, nombre: string) => h.cuerpo.playAnimation("animation.ancestralcraft.hidra." + nombre);

function girar(h: Viva, hacia: Vector3, maximo: number): void {
  const d = resta(hacia, h.cuerpo.location);
  if (Math.hypot(d.x, d.z) < 0.1) return;
  const deseado = (Math.atan2(d.z, d.x) * 180) / Math.PI - 90;
  const falta = ((((deseado - h.giro) % 360) + 540) % 360) - 180;
  h.giro += Math.max(-maximo, Math.min(maximo, falta));
}

function mover(h: Viva, pos: Vector3, volando: boolean): void {
  h.cuerpo.setProperty("ancestralcraft:volando", volando);
  h.cuerpo.teleport(pos, { rotation: { x: 0, y: h.giro } });
}

function haciaPunto(h: Viva, destino: Vector3, velocidad: number): Vector3 {
  const d = resta(destino, h.cuerpo.location);
  return suma(h.cuerpo.location, unidad(d), Math.min(velocidad, largo(d)));
}

/** Nube que deja la bola: 5 s, radio 3, 4,5 de daño por segundo. */
function bola(h: Viva, desde: Vector3, objetivo: Player): void {
  const d = h.cuerpo.dimension;
  const dir = unidad(resta(suma(objetivo.location, { x: 0, y: 1, z: 0 }), desde));
  const visible = d.spawnEntity("ancestralcraft:bola_hidra", desde);
  let pos = desde;
  let vuelo = 0;
  let nube = -1;
  const id = system.runInterval(() => {
    try {
      if (nube < 0) {
        const siguiente = suma(pos, dir, 1);
        const bloque = d.getBlock(siguiente);
        const toca = victimas().some((p) => largo(resta(suma(p.location, { x: 0, y: 1, z: 0 }), siguiente)) < 1.5);
        if (toca || (bloque && !bloque.isAir) || ++vuelo > 120) {
          nube = 100;
          if (visible.isValid) visible.remove();
          d.playSound("mob.ghast.fireball", pos, { volume: 1.5, pitch: 0.6 });
        } else {
          pos = siguiente;
          if (visible.isValid) visible.teleport(pos);
          d.spawnParticle("minecraft:blue_flame_particle", pos);
        }
        return;
      }
      for (let i = 0; i < 6; i++) {
        d.spawnParticle("minecraft:blue_flame_particle",
          suma(pos, { x: Math.random() * 4 - 2, y: Math.random() * 0.6, z: Math.random() * 4 - 2 }));
      }
      if (nube % 20 === 0) {
        for (const p of victimas()) {
          if (largo(resta(p.location, pos)) <= 3.3) p.applyDamage(4.5, { cause: EntityDamageCause.magic });
        }
      }
      if (--nube <= 0) system.clearRun(id);
    } catch {
      system.clearRun(id); // chunk sin cargar
      if (visible.isValid) visible.remove();
    }
  }, 1);
}

function bocaDe(h: Viva, i: number): Vector3 {
  return posCabeza(h.cuerpo.location, h.giro, i, true);
}

function alentar(h: Viva, m: Mente, objetivo: Player | undefined): void {
  if (!objetivo) {
    m.cono = 0;
    return;
  }
  m.cono--;
  const d = h.cuerpo.dimension;
  const heridos = new Set<Player>();
  for (const i of m.bocas) {
    if (h.estado.cabezas[i].estado !== "viva") continue;
    const boca = bocaDe(h, i);
    const dir = unidad(resta(suma(objetivo.location, { x: 0, y: 1, z: 0 }), boca));
    if (m.cono % 2 === 0) {
      for (let k = 1; k <= 4; k++) d.spawnParticle("minecraft:blue_flame_particle", suma(boca, dir, k * 1.8));
    }
    if (m.cono % 10 !== 0) continue;
    for (const p of victimas()) {
      const v = resta(suma(p.location, { x: 0, y: 1, z: 0 }), boca);
      const n = unidad(v);
      if (largo(v) <= 8 && n.x * dir.x + n.y * dir.y + n.z * dir.z >= Math.cos(Math.PI / 6)) heridos.add(p);
    }
  }
  // Un pulso hiere una sola vez, como en Java (la inmunidad corta descarta los demás).
  for (const p of heridos) {
    danar(h, p, 6);
    p.addEffect("slowness", 60, { amplifier: 1 });
  }
}

function enSuelo(h: Viva, m: Mente, f: 1 | 2 | 3, objetivo: Player): void {
  const aqui = h.cuerpo.location;
  const o = objetivo.location;
  const borde = Math.hypot(o.x - aqui.x, o.z - aqui.z) - 2.5;
  girar(h, o, f === 3 ? 8 : 5);
  let pos = { x: aqui.x, y: aEnd(CENTRO).y, z: aqui.z };
  if (borde > 3 && m.cono <= 0) {
    const paso = f === 3 ? 0.2 : 0.15;
    const dist = Math.hypot(o.x - aqui.x, o.z - aqui.z) || 1;
    pos = { x: aqui.x + ((o.x - aqui.x) / dist) * paso, y: pos.y, z: aqui.z + ((o.z - aqui.z) / dist) * paso };
  }
  mover(h, pos, false);
  const cabezaCerca = Math.min(99, ...vivas(h.estado).map((i) => largo(resta(bocaDe(h, i), suma(o, { x: 0, y: 1, z: 0 })))));
  for (const a of elegir({ fase: f, borde, cabezaCerca, esperas: m.esperas })) {
    if (a === "garra") {
      animar(h, "garra");
      h.cuerpo.dimension.playSound("mob.ravager.bite", aqui, { volume: 2, pitch: 0.6 });
      danar(h, objetivo, 27);
      const e = unidad({ x: o.x - aqui.x, y: 0, z: o.z - aqui.z });
      objetivo.applyKnockback({ x: e.x * 0.8, z: e.z * 0.8 }, 0.25);
    } else if (a === "mordida") {
      const puede = vivas(h.estado).some((i) => {
        const c = bocaDe(h, i);
        return Math.hypot(c.x - o.x, c.z - o.z) < 4.5 && Math.abs(c.y - o.y) < 6.5;
      });
      if (!puede) continue;
      animar(h, "mordida");
      h.cuerpo.dimension.playSound("ancestralcraft.hidra.mordida", o, { volume: 1.5, pitch: 0.7 });
      danar(h, objetivo, 15);
    } else if (a === "cono") {
      const orden = vivas(h.estado).sort((x, y) => largo(resta(bocaDe(h, x), o)) - largo(resta(bocaDe(h, y), o)));
      if (!orden.length) continue;
      m.bocas = orden.slice(0, f === 3 ? orden.length : 1 + Math.floor(Math.random() * 3));
      m.cono = 60;
      animar(h, "aliento");
      sonar(h, "aliento", 3, 0.5);
    } else {
      animar(h, "coletazo");
      h.cuerpo.dimension.playSound("mob.enderdragon.flap", aqui, { volume: 3, pitch: 0.5 });
      for (const p of victimas()) {
        const q = p.location;
        if (Math.hypot(q.x - aqui.x, q.z - aqui.z) - 2.5 <= 6 && Math.abs(q.y - aqui.y) <= 5) {
          danar(h, p, 20);
          p.applyKnockback({ x: 0, z: 0 }, 0.5);
        }
      }
    }
    m.esperas[a] = ESPERAS[a];
  }
}

function pensar(h: Viva): void {
  const m = mente(h.cuerpo.id);
  avanzar(h);
  if (!h.cuerpo.isValid) return;
  for (const a of Object.keys(m.esperas) as Ataque[]) m.esperas[a]--;
  const f = fase(h.estado.vida);
  if (f !== m.fase) {
    if (f === 3) sonar(h, "rugido", 4, 0.6);
    if (f === 2) m.ciclo = 0;
    m.picando = false;
    m.fase = f;
  }
  const centro = aEnd(CENTRO);
  const aqui = h.cuerpo.location;
  const objetivo = victimas().sort((a, b) => largo(resta(a.location, aqui)) - largo(resta(b.location, aqui)))[0];

  // Baja de las alturas al aparecer y vuelve si se aleja.
  const lejos = Math.hypot(aqui.x - centro.x, aqui.z - centro.z) > 82 || aqui.y < centro.y - 12;
  const volandoEnFase = f === 2 && m.ciclo < VUELO;
  if (lejos || (!volandoEnFase && !m.picando && aqui.y > centro.y + 1)) {
    const destino = lejos ? suma(centro, { x: 0, y: 4, z: 0 }) : { x: aqui.x, y: centro.y, z: aqui.z };
    mover(h, haciaPunto(h, destino, 0.8), true);
    return;
  }
  if (m.cono > 0) alentar(h, m, objetivo);

  if (volandoEnFase) {
    const t = system.currentTick;
    if (t % 24 === 0) sonar(h, "aleteo", 3, 0.8 + Math.random() * 0.2);
    const a = t * 0.03;
    const punto = { x: centro.x + Math.cos(a) * 64, y: centro.y + 14, z: centro.z + Math.sin(a) * 64 };
    girar(h, objetivo?.location ?? punto, 10);
    mover(h, haciaPunto(h, punto, 0.6), true);
    if (objetivo && --m.bola <= 0) {
      const cabezas = vivas(h.estado);
      if (cabezas.length) {
        animar(h, "aliento");
        sonar(h, "aliento", 2.5, 0.7);
        bola(h, bocaDe(h, cabezas[Math.floor(Math.random() * cabezas.length)]), objetivo);
      }
      m.bola = 30;
    }
    if (++m.ciclo === VUELO && objetivo) m.picando = true;
    return;
  }
  if (m.picando) {
    const destino = objetivo?.location ?? centro;
    girar(h, destino, 15);
    const pos = haciaPunto(h, destino, 1);
    mover(h, { x: pos.x, y: Math.max(pos.y, centro.y), z: pos.z }, true);
    if (largo(resta(destino, pos)) < 2 || pos.y <= centro.y + 0.5) {
      m.picando = false;
      h.cuerpo.dimension.playSound("random.explode", pos, { volume: 2.5, pitch: 0.6 });
      h.cuerpo.dimension.spawnParticle("minecraft:huge_explosion_emitter", pos);
      for (const p of victimas()) if (largo(resta(p.location, pos)) <= 6.5) danar(h, p, 24);
    }
    return;
  }
  if (f === 2 && ++m.ciclo >= VUELO + SUELO) m.ciclo = 0;
  if (!objetivo) {
    mover(h, haciaPunto(h, centro, 0.1), false);
    if (--m.rugido <= 0) {
      sonar(h, "rugido", 4);
      animar(h, "rugido");
      m.rugido = 200;
    }
    return;
  }
  enSuelo(h, m, f, objetivo);
}

registrar("hidra_ataques", () => {
  system.runInterval(() => {
    for (const h of hidras()) {
      try {
        pensar(h);
      } catch (e) {
        if (system.currentTick % 100 === 0) console.warn(`[AncestralCraft] Hidra: ${e}`);
      }
    }
  }, 1);
});
