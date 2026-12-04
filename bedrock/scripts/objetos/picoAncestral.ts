import {
  Block, EntityComponentTypes, EquipmentSlot, ItemComponentTypes, ItemStack, Player, world,
} from "@minecraft/server";
import { enCaja } from "../limbo/constantes";
import { registrar } from "../registro";
import { debeRomper, ejeDeMirada, vecinos3x3 } from "./area3x3";

const PICO = "ancestralcraft:pico_ancestral";

/** Gasta 1 de durabilidad respetando Irrompibilidad. Devuelve el pico, o undefined si se ha roto. */
function gastar(pico: ItemStack): ItemStack | undefined {
  const dur = pico.getComponent(ItemComponentTypes.Durability);
  if (!dur) return pico;
  const irrompible = pico.getComponent(ItemComponentTypes.Enchantable)?.getEnchantment("unbreaking")?.level ?? 0;
  if (Math.random() * 100 >= dur.getDamageChance(irrompible)) return pico;
  if (dur.damage + 1 >= dur.maxDurability) return undefined;
  dur.damage += 1;
  return pico;
}

function romper(p: Player, b: Block): void {
  const { x, y, z } = b.location;
  // El botín de "mine" con la herramienta de la mano respeta Fortuna y Toque de seda.
  p.runCommand(`loot spawn ${x} ${y} ${z} mine ${x} ${y} ${z} mainhand`);
  b.setType("minecraft:air");
}

registrar("pico_ancestral", () => {
  world.afterEvents.playerBreakBlock.subscribe((ev) => {
    const p = ev.player;
    if (ev.itemStackAfterBreak?.typeId !== PICO || p.isSneaking) return;
    const eq = p.getComponent(EntityComponentTypes.Equippable);
    if (!eq) return;

    const idCentro = ev.brokenBlockPermutation.type.id;
    const eje = ejeDeMirada(p.getViewDirection());
    for (const pos of vecinos3x3(ev.block.location, eje)) {
      let b: Block | undefined;
      try {
        b = p.dimension.getBlock(pos);
      } catch {
        continue; // fuera del mundo o chunk sin cargar
      }
      if (!b || enCaja(p.dimension.id, pos)) continue;
      const etiquetas = {
        pico: b.hasTag("minecraft:is_pickaxe_item_destructible"),
        contenedor: b.getComponent("minecraft:inventory") !== undefined,
      };
      if (!debeRomper(idCentro, b.typeId, etiquetas)) continue;

      const pico = eq.getEquipment(EquipmentSlot.Mainhand);
      if (pico?.typeId !== PICO) return;
      romper(p, b);
      const tras = gastar(pico);
      eq.setEquipment(EquipmentSlot.Mainhand, tras);
      if (!tras) {
        p.dimension.playSound("random.break", p.location);
        return;
      }
    }
  });
});
