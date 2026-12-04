import { EntityComponentTypes, EquipmentSlot, ItemStack, Player, system, world } from "@minecraft/server";
import { registrar } from "../registro";
import { loreDe } from "./lore";

const RANURAS_EQUIPO = [
  EquipmentSlot.Head, EquipmentSlot.Chest, EquipmentSlot.Legs, EquipmentSlot.Feet, EquipmentSlot.Offhand,
];

/** Devuelve el objeto con su descripción si le falta, o undefined si no hay que tocarlo. */
function conLore(item: ItemStack | undefined): ItemStack | undefined {
  if (!item) return undefined;
  const lore = loreDe(item.typeId);
  // Las descripciones antiguas eran texto fijo en español: se cambian por las traducibles.
  if (!lore || JSON.stringify(item.getRawLore()).includes("desc.ancestralcraft")) return undefined;
  item.setLore(lore);
  return item;
}

function revisarJugador(p: Player): void {
  const inv = p.getComponent(EntityComponentTypes.Inventory)?.container;
  if (inv) {
    for (let i = 0; i < inv.size; i++) {
      const nuevo = conLore(inv.getItem(i));
      if (nuevo) inv.setItem(i, nuevo);
    }
  }
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  if (eq) {
    for (const r of RANURAS_EQUIPO) {
      const nuevo = conLore(eq.getEquipment(r));
      if (nuevo) eq.setEquipment(r, nuevo);
    }
  }
}

registrar("lore", () => {
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) revisarJugador(p);
  }, 20);
});
