/** La arena: pisar el sello invoca a la Hidra; barrotes, retirada, enfriamiento y música. */
import {
  CommandPermissionLevel, Dimension, GameMode, Player, system, world,
} from "@minecraft/server";
import { limboListo } from "../limbo/colocacion";
import { aEnd, aJava, DIMENSION, enCaja, ISLA } from "../limbo/constantes";
import { registrar } from "../registro";
import { msg } from "../textos";
import { alMorir, enLaArena, HIDRA, hidras, invocar, retirar } from "./hidra";
import { APARICION, CENTRO, CIMA, ENFRIAMIENTO, enLlegada, pisaSello, RETIRADA } from "./reglasArena";
import { contar } from "./reglasHidra";

const CLAVE = "ancestralcraft:arena";
const CAMINO = "ancestralcraft:camino";

/** `fin` es el tick absoluto del mundo en que acaba el enfriamiento. */
interface Estado { activa: boolean; fin: number }

const estado = (): Estado =>
  JSON.parse((world.getDynamicProperty(CLAVE) as string | undefined) ?? '{"activa":false,"fin":0}') as Estado;
const guardar = (e: Estado) => world.setDynamicProperty(CLAVE, JSON.stringify(e));
const end = (): Dimension => world.getDimension(DIMENSION);

export const peleaActiva = () => estado().activa;

const cargada = () => {
  try {
    return end().getBlock(aEnd(CENTRO)) !== undefined;
  } catch {
    return false;
  }
};

/** Solo se ponen en aire y solo se quitan barrotes. Devuelve false si la zona no está cargada. */
function barrotes(poner: boolean): boolean {
  if (!cargada()) return false;
  for (let dx = -22; dx <= 22; dx++) {
    for (let dz = -22; dz <= 22; dz++) {
      if (!enLlegada(dx, dz)) continue;
      for (let y = CIMA - 1; y <= CIMA + 1; y++) {
        const b = end().getBlock(aEnd({ x: ISLA.x + dx, y, z: ISLA.z + dz }));
        if (poner && b?.isAir) b.setType("minecraft:iron_bars");
        else if (!poner && b?.typeId === "minecraft:iron_bars") b.setType("minecraft:air");
      }
    }
  }
  return true;
}

/** Barrotes que quedaron por quitar porque la zona no estaba cargada. */
let porQuitar = false;
let sinJugadores = 0;
let desaparecida = 0;
const conMusica = new Set<string>();

function terminar(muerta: boolean): void {
  guardar({ activa: false, fin: muerta ? world.getAbsoluteTime() + ENFRIAMIENTO : 0 });
  porQuitar = !barrotes(false);
  sinJugadores = 0;
  desaparecida = 0;
}

function iniciar(): boolean {
  const e = estado();
  if (e.activa || world.getAbsoluteTime() < e.fin) return false;
  const pos = aEnd({ ...CENTRO, y: APARICION });
  invocar(pos);
  guardar({ activa: true, fin: e.fin });
  sinJugadores = 0;
  desaparecida = 0;
  barrotes(true);
  for (const p of world.getAllPlayers()) {
    if (enLaArena(p)) p.playSound("mob.enderdragon.growl", { volume: 3, pitch: 0.6 });
  }
  console.info("[AncestralCraft] Arena: comienza la pelea contra la Hidra.");
  return true;
}

function reiniciar(): void {
  for (const e of end().getEntities({ type: HIDRA })) retirar(e);
  terminar(false);
}

function musica(): void {
  const activa = estado().activa;
  for (const p of world.getAllPlayers()) {
    const toca = activa && enLaArena(p);
    if (toca === conMusica.has(p.id)) continue;
    if (toca) {
      conMusica.add(p.id);
      p.playMusic("ancestralcraft.musica.hidra", { loop: true, fade: 1 });
    } else {
      conMusica.delete(p.id);
      p.stopMusic();
    }
  }
}

function revisar(): void {
  if (!limboListo()) return;
  const e = estado();
  musica();
  if (!e.activa) {
    // Una Hidra que se quedó descargada cuando la arena se reinició.
    for (const h of hidras()) retirar(h.cuerpo);
    if (porQuitar) porQuitar = !barrotes(false);
    if (world.getAbsoluteTime() < e.fin || world.getDifficulty() === "Peaceful") return;
    const pisa = world.getAllPlayers().some((p: Player) => {
      const modo = p.getGameMode();
      return modo !== GameMode.Creative && modo !== GameMode.Spectator && p.isOnGround
        && enCaja(p.dimension.id, p.location) && pisaSello(aJava(p.location));
    });
    if (pisa && cargada()) iniciar();
    return;
  }
  const [h, ...sobran] = hidras();
  for (const s of sobran) retirar(s.cuerpo);
  if (!h) {
    // Desapareció sin morir (o la dificultad se puso en Pacífico).
    if (cargada() && (desaparecida += 10) > 100) {
      console.info("[AncestralCraft] Arena: la Hidra desapareció; se reinicia.");
      terminar(false);
    }
    return;
  }
  desaparecida = 0;
  const dentro = world.getAllPlayers().filter((p) => p.getGameMode() !== GameMode.Spectator
    && (p.getComponent("minecraft:health")?.currentValue ?? 0) > 0 && enLaArena(p));
  sinJugadores = dentro.length ? 0 : sinJugadores + 10;
  if (sinJugadores >= RETIRADA) {
    h.cuerpo.dimension.playSound("mob.enderdragon.flap", h.cuerpo.location, { volume: 4, pitch: 0.5 });
    retirar(h.cuerpo);
    terminar(false);
    return;
  }
  contar(h.estado, dentro.filter((p) => p.getGameMode() !== GameMode.Creative).length);
}

registrar("hidra_arena", () => {
  alMorir(() => {
    // «Cazador de hidras» para todo el grupo que está en la arena.
    for (const p of world.getAllPlayers()) {
      if (!enLaArena(p)) continue;
      const hechos = JSON.parse((p.getDynamicProperty(CAMINO) as string | undefined) ?? "[]") as string[];
      if (!hechos.includes("limbo/cazador_hidras")) {
        p.setDynamicProperty(CAMINO, JSON.stringify([...hechos, "limbo/cazador_hidras"]));
      }
    }
    terminar(true);
  });
  system.runInterval(revisar, 10);
  // Un cierre a media pelea sin Hidra se resuelve solo en `revisar`; los barrotes sobrantes, al cargar.
  porQuitar = !estado().activa;
  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:hidra") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    if (!cargada()) {
      p.sendMessage("§cAcércate a la cima de la atalaya primero.");
      return;
    }
    if (ev.message.trim() === "reiniciar") {
      reiniciar();
      p.sendMessage(msg("arena_reiniciada"));
      return;
    }
    if (estado().activa) {
      p.sendMessage(msg("pelea_activa"));
      return;
    }
    guardar({ activa: false, fin: 0 });
    p.sendMessage(msg(iniciar() ? "hidra_invocada" : "hidra_error"));
  });
});
