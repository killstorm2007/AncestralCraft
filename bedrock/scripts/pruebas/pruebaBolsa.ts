import { CommandPermissionLevel, EnchantmentTypes, ItemStack, Player, system } from "@minecraft/server";
import { borrarAlmacen } from "../objetos/almacenBolsa";
import { contenido, guardar, sacar } from "../objetos/bolsa";
import { registrar } from "../registro";

/**
 * Comprueba el almacén de la Bolsa dentro del juego: /scriptevent ancestralcraft:prueba_bolsa
 * Guarda una espada encantada con nombre y un saco con una piedra en una bolsa inventada, y mira si vuelven igual.
 */
const ID = "pruebaautomatica";

function ficha(i: ItemStack | undefined): string {
  if (!i) return "nada";
  const enc = i.getComponent("minecraft:enchantable")?.getEnchantments().map((e) => `${e.type.id}${e.level}`) ?? [];
  const c = i.getComponent("minecraft:inventory")?.container;
  const dentro = c ? Array.from({ length: c.size }, (_, n) => c.getItem(n)?.typeId).filter(Boolean) : [];
  const gasto = i.getComponent("minecraft:durability")?.damage;
  return JSON.stringify([i.typeId, i.amount, i.nameTag, i.getLore(), enc, gasto, dentro]);
}

async function probar(p: Player): Promise<void> {
  let fallos = 0;
  const ver = (que: string, bien: boolean, detalle = "") => {
    if (!bien) fallos++;
    p.sendMessage(`${bien ? "§aBIEN" : "§cMAL"} ${que}${bien ? "" : " " + detalle}`);
    console.warn(`[AncestralCraft] prueba_bolsa ${bien ? "BIEN" : "MAL"} ${que} ${detalle}`);
  };
  const inv = p.getComponent("minecraft:inventory")?.container;
  if (!inv || inv.emptySlotsCount < 2) {
    p.sendMessage("§cDeja 2 casillas libres en el inventario.");
    return;
  }
  p.sendMessage("Probando la Bolsa, no toques el inventario...");
  borrarAlmacen(ID);
  const puestas: number[] = [];
  try {
    const espada = new ItemStack("minecraft:diamond_sword", 1);
    espada.nameTag = "Prueba";
    espada.setLore(["linea"]);
    const filo = EnchantmentTypes.get("sharpness");
    if (filo) espada.getComponent("minecraft:enchantable")?.addEnchantment({ type: filo, level: 5 });
    const dur = espada.getComponent("minecraft:durability");
    if (dur) dur.damage = 7;
    const saco = new ItemStack("minecraft:bundle", 1);
    saco.getComponent("minecraft:inventory")?.container.addItem(new ItemStack("minecraft:stone", 1));

    for (const i of [espada, saco]) {
      const n = inv.firstEmptySlot();
      if (n === undefined) throw new Error("sin hueco");
      inv.setItem(n, i);
      puestas.push(n);
    }
    const antes = puestas.map((n) => ficha(inv.getItem(n)));
    ver("preparada la espada encantada", antes[0].includes("sharpness5"), antes[0]);
    ver("preparado el saco con una piedra", antes[1].includes("minecraft:stone"), antes[1]);

    ver("guardar 2 pilas", guardar(p, ID, puestas) === 2);
    ver("salen del inventario", puestas.every((n) => !inv.getItem(n)));
    await system.waitTicks(20);
    const { dentro, total } = contenido(p, ID);
    ver("27 casillas, 2 ocupadas", total === 27 && dentro.length === 2, `${total}, ${dentro.length}`);

    for (const v of dentro) ver(`sacar ${v.typeId}`, sacar(p, ID, v) === "ok");
    const despues = puestas.map((n) => ficha(inv.getItem(n)));
    antes.forEach((a, n) => ver(`vuelve igual (${n + 1})`, a === despues[n], `${a} -> ${despues[n]}`));
    ver("la bolsa queda vacia", contenido(p, ID).dentro.length === 0);

    await system.waitTicks(5);
    const { x, z } = p.location;
    const sueltos = p.dimension.getEntities({ type: "minecraft:item" })
      .filter((e) => Math.floor(e.location.x) === Math.floor(x) && Math.floor(e.location.z) === Math.floor(z));
    ver("no cae nada al suelo", sueltos.length === 0, `${sueltos.length} objetos`);
  } catch (e) {
    ver("sin errores", false, String(e));
  } finally {
    for (const n of puestas) inv.setItem(n, undefined);
    borrarAlmacen(ID);
  }
  p.sendMessage(fallos ? `§cComprobaciones que han fallado: ${fallos}` : "§aLa Bolsa funciona.");
  console.warn(`[AncestralCraft] prueba_bolsa FIN fallos=${fallos}`);
  // Bedrock escribe el registro por bloques: este relleno fuerza a que lo anterior llegue al disco.
  for (let i = 0; i < 80; i++) console.warn(`[AncestralCraft] relleno ${i} ${"-".repeat(100)}`);
}

registrar("prueba_bolsa", () => {
  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:prueba_bolsa") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    probar(p).catch((e) => console.error(`[AncestralCraft] prueba_bolsa ERROR ${e}`));
  });
});
