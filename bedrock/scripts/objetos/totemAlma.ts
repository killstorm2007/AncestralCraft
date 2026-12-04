import {
  EntityComponentTypes, EquipmentSlot, ItemStack, Player, system, world,
} from "@minecraft/server";
import { registrar } from "../registro";
import { perderCorazonJugador } from "../salud/salud";
import { decidir, Ahora, esEfectoDeTotem } from "./estadoTotem";
import { loreDe } from "./lore";

const ALMA = "ancestralcraft:totem_alma";
const VANILLA = "minecraft:totem_of_undying";
const MARCA = "ancestralcraft:alma";

/** Un tótem vanilla con la marca del alma: funciona como tótem y se reconoce después. */
function totemMarcado(): ItemStack {
  const t = new ItemStack(VANILLA, 1);
  t.nameTag = "Tótem del Alma";
  t.setLore(loreDe(ALMA) ?? []);
  t.setDynamicProperty(MARCA, true);
  return t;
}

const esMarcado = (i: ItemStack | undefined) => i?.typeId === VANILLA && i.getDynamicProperty(MARCA) === true;

/** Recién recibidos los efectos de un tótem: Regeneración II con casi 45 s por delante. */
function tieneEfectosTotem(p: Player): boolean {
  const r = p.getEffect("regeneration");
  return !!r && esEfectoDeTotem(r.amplifier, r.duration);
}

const antes = new Map<string, boolean>();

function revisar(p: Player): void {
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  const inv = p.getComponent(EntityComponentTypes.Inventory)?.container;
  const cursor = p.getComponent(EntityComponentTypes.CursorInventory);
  if (!eq || !inv) return;

  const mano = eq.getEquipment(EquipmentSlot.Offhand);
  const marcadosEnMochila: number[] = [];
  for (let i = 0; i < inv.size; i++) if (esMarcado(inv.getItem(i))) marcadosEnMochila.push(i);
  const enCursor = esMarcado(cursor?.item);

  const ahora: Ahora = {
    manoSecundaria: mano?.typeId === ALMA ? "alma" : esMarcado(mano) ? "marcado" : mano ? "otro" : "vacia",
    marcadosEnInventario: marcadosEnMochila.length + (enCursor ? 1 : 0),
    efectosTotem: tieneEfectosTotem(p),
  };

  for (const accion of decidir({ manoSecundariaMarcada: antes.get(p.id) ?? false }, ahora)) {
    if (accion === "convertir_a_vanilla") {
      eq.setEquipment(EquipmentSlot.Offhand, totemMarcado());
    } else if (accion === "devolver_a_alma") {
      // El del cursor se deja: al soltarlo en una casilla se convierte en la siguiente revisión.
      for (const i of marcadosEnMochila) inv.setItem(i, new ItemStack(ALMA, 1));
    } else if (accion === "salto") {
      perderCorazonJugador(p);
      const sobra = inv.addItem(new ItemStack("ancestralcraft:esencia_alma", 2));
      if (sobra) p.dimension.spawnItem(sobra, p.location);
    }
  }
  antes.set(p.id, esMarcado(eq.getEquipment(EquipmentSlot.Offhand)));
}

registrar("totem_alma", () => {
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) revisar(p);
  }, 2);

  world.afterEvents.playerLeave.subscribe((ev) => antes.delete(ev.playerId));

  // Un tótem marcado que cae al suelo vuelve a ser Tótem del Alma.
  world.afterEvents.entitySpawn.subscribe((ev) => {
    const e = ev.entity;
    if (!e.isValid || e.typeId !== "minecraft:item") return;
    const item = e.getComponent(EntityComponentTypes.Item)?.itemStack;
    if (!esMarcado(item)) return;
    const { dimension, location } = e;
    e.remove();
    dimension.spawnItem(new ItemStack(ALMA, 1), location);
  });
});
