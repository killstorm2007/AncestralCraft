import {
  CommandPermissionLevel, EntityComponentTypes, EquipmentSlot, Player, system, world,
} from "@minecraft/server";
import { registrar } from "../registro";
import { almacenJugador, CLAVES_JUGADOR } from "../estado/estado";
import { leerEntero } from "../estado/esquema";
import {
  debeAplicar, empujeArmadura, ganarCorazon, MotivoCambio, perderCorazon, restaurarCorazones, saludMaximaTotal, textoVida, vidaActualTras,
} from "./calculo";

const CLAVE_APLICADA = "ancestralcraft:salud_aplicada";
const CLAVE_EMPUJE = "ancestralcraft:empuje_aplicado";
const RANURAS = [EquipmentSlot.Head, EquipmentSlot.Chest, EquipmentSlot.Legs, EquipmentSlot.Feet];

function armaduraPuesta(p: Player): string[] {
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  if (!eq) return [];
  return RANURAS.map((r) => eq.getEquipment(r)?.typeId ?? "");
}

function contadores(p: Player): { ganados: number; perdidos: number } {
  const a = almacenJugador(p);
  return {
    ganados: leerEntero(a, CLAVES_JUGADOR.corazonesGanados),
    perdidos: leerEntero(a, CLAVES_JUGADOR.corazonesPerdidos),
  };
}

/**
 * Pone la vida máxima que toca disparando el evento de player.json. La vida actual queda según el motivo
 * (`vidaActualTras`): en un cambio normal, min(vida anterior, nueva máxima).
 */
export function aplicarSalud(p: Player, motivo: MotivoCambio = "cambio", forzar = motivo !== "cambio"): void {
  const { ganados, perdidos } = contadores(p);
  const piezas = armaduraPuesta(p);
  aplicarEmpuje(p, piezas, forzar);
  const maxima = saludMaximaTotal(ganados, perdidos, piezas);
  const anterior = p.getComponent(EntityComponentTypes.Health)?.currentValue ?? maxima;
  if (!debeAplicar({ vida: anterior, aplicada: p.getDynamicProperty(CLAVE_APLICADA), maxima, forzar })) return;

  p.triggerEvent(`ancestralcraft:salud_${maxima}`);
  p.setDynamicProperty(CLAVE_APLICADA, maxima);
  // El grupo nuevo puede rellenar la vida: se corrige un tick después.
  const ajustar = (intentos: number) => {
    if (!p.isValid) return;
    const h = p.getComponent(EntityComponentTypes.Health);
    if (!h) return;
    const nueva = vidaActualTras(motivo, anterior, maxima);
    if (h.effectiveMax < nueva && intentos > 0) system.runTimeout(() => ajustar(intentos - 1), 1);
    else h.setCurrentValue(Math.min(nueva, h.effectiveMax));
  };
  system.run(() => ajustar(10));
}

/** Resistencia al empuje según la armadura (grupos ancestralcraft:empuje_N de player.json). */
function aplicarEmpuje(p: Player, piezas: string[], forzar: boolean): void {
  const centesimas = Math.round(empujeArmadura(piezas) * 100);
  if (!forzar && p.getDynamicProperty(CLAVE_EMPUJE) === centesimas) return;
  p.triggerEvent(`ancestralcraft:empuje_${centesimas}`);
  p.setDynamicProperty(CLAVE_EMPUJE, centesimas);
}

export function ganarCorazonJugador(p: Player): boolean {
  const c = contadores(p);
  const r = ganarCorazon(c.ganados, c.perdidos);
  if (!r.cambiado) return false;
  almacenJugador(p).set(CLAVES_JUGADOR.corazonesGanados, r.ganados);
  aplicarSalud(p, "ganar");
  return true;
}

export function perderCorazonJugador(p: Player): boolean {
  const c = contadores(p);
  const r = perderCorazon(c.ganados, c.perdidos);
  if (!r.cambiado) return false;
  almacenJugador(p).set(CLAVES_JUGADOR.corazonesPerdidos, r.perdidos);
  aplicarSalud(p);
  return true;
}

export function restaurarCorazonesJugador(p: Player): void {
  const r = restaurarCorazones();
  const a = almacenJugador(p);
  a.set(CLAVES_JUGADOR.corazonesGanados, r.ganados);
  a.set(CLAVES_JUGADOR.corazonesPerdidos, r.perdidos);
  aplicarSalud(p, "restaurar");
}

function comandoVida(p: Player, orden: string): void {
  if (orden === "ganar") ganarCorazonJugador(p);
  else if (orden === "perder") perderCorazonJugador(p);
  else if (orden === "restaurar") restaurarCorazonesJugador(p);
  else if (orden !== "ver") {
    p.sendMessage("§cUso: /scriptevent ancestralcraft:vida ganar|perder|restaurar|ver");
    return;
  }
  system.run(() => {
    const c = contadores(p);
    const max = saludMaximaTotal(c.ganados, c.perdidos, armaduraPuesta(p));
    const real = p.getComponent(EntityComponentTypes.Health)?.effectiveMax ?? 0;
    p.sendMessage(textoVida(c.ganados, c.perdidos, max, real));
  });
}

registrar("salud", () => {
  for (const p of world.getAllPlayers()) aplicarSalud(p, "cambio", true);

  // Al entrar y al reaparecer tras morir.
  world.afterEvents.playerSpawn.subscribe((ev) =>
    aplicarSalud(ev.player, ev.initialSpawn ? "cambio" : "reaparicion", true),
  );

  // Cambios de armadura.
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) aplicarSalud(p);
  }, 20);

  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:vida") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    comandoVida(p, ev.message.trim());
  });
});
