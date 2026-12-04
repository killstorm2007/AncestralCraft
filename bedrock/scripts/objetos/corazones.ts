import { EntityComponentTypes, EquipmentSlot, Player, world } from "@minecraft/server";
import { registrar } from "../registro";
import { ganarCorazonJugador, restaurarCorazonesJugador } from "../salud/salud";
import { ABSORCION, usarCorazonRojo } from "./reglasCorazones";

/** Quita un objeto de la pila de la mano principal (o la vacía si era el último). */
function gastarUnoDeLaMano(p: Player): void {
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  const item = eq?.getEquipment(EquipmentSlot.Mainhand);
  if (!eq || !item) return;
  if (item.amount <= 1) {
    eq.setEquipment(EquipmentSlot.Mainhand, undefined);
  } else {
    item.amount -= 1;
    eq.setEquipment(EquipmentSlot.Mainhand, item);
  }
}

registrar("corazones", () => {
  // Corazón Rojo: se usa (no se come).
  world.afterEvents.itemUse.subscribe((ev) => {
    if (ev.itemStack.typeId !== "ancestralcraft:corazon_rojo") return;
    const p = ev.source;
    const r = usarCorazonRojo(ganarCorazonJugador(p));
    if (!r.gastar) return;
    gastarUnoDeLaMano(p);
    if (r.sonido) p.dimension.playSound(r.sonido.id, p.location, { pitch: r.sonido.tono });
  });

  // Corazones que se comen: el juego ya gasta la pieza.
  world.afterEvents.itemCompleteUse.subscribe((ev) => {
    const p = ev.source;
    if (ev.itemStack.typeId === "ancestralcraft:corazon_amarillo") {
      p.addEffect(ABSORCION.efecto, ABSORCION.ticks, { amplifier: ABSORCION.amplificador });
    } else if (ev.itemStack.typeId === "ancestralcraft:corazon_del_limbo") {
      restaurarCorazonesJugador(p);
    }
  });
});
