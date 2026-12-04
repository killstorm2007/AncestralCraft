import { CommandPermissionLevel, EntityDamageCause, Player, system } from "@minecraft/server";
import datos from "../../datos/mobs.json";
import { ARMADURA, danoTrasArmadura } from "../mobs/reglasGolpe";
import { registrar } from "../registro";

/**
 * Comprueba los mobs dentro del juego: /scriptevent ancestralcraft:prueba_mobs
 * Invoca cada uno delante del jugador, mira su vida y cuánto daño recibe de un golpe de 10, y lo quita.
 */
async function probar(p: Player): Promise<void> {
  let fallos = 0;
  const ver = (que: string, bien: boolean, detalle = "") => {
    if (!bien) fallos++;
    p.sendMessage(`${bien ? "§aBIEN" : "§cMAL"} ${que}${bien ? "" : " " + detalle}`);
    console.warn(`[AncestralCraft] prueba_mobs ${bien ? "BIEN" : "MAL"} ${que} ${detalle}`);
  };
  const d = p.getViewDirection();
  const largo = Math.hypot(d.x, d.z) || 1;
  for (const m of datos.mobs) {
    const id = "ancestralcraft:" + m.id;
    try {
      const pos = { x: p.location.x + (d.x / largo) * 4, y: p.location.y + 0.1, z: p.location.z + (d.z / largo) * 4 };
      const e = p.dimension.spawnEntity(id, pos);
      await system.waitTicks(20); // se ve un segundo
      if (!e.isValid) {
        ver(`${m.id}: sigue vivo`, false, "ha desaparecido (¿dificultad Pacífica?)");
        continue;
      }
      const salud = e.getComponent("minecraft:health");
      ver(`${m.id}: vida ${m.vida}`, salud?.effectiveMax === m.vida, `${salud?.effectiveMax}`);
      const antes = salud?.currentValue ?? 0;
      const dormida = m.id === "gargola" && e.getProperty("ancestralcraft:dormida") === true;
      if (m.id === "gargola") ver("gargola: aparece dormida", dormida || p.getGameMode() === "Survival", "está despierta");
      e.applyDamage(10, { cause: EntityDamageCause.entityAttack });
      await system.waitTicks(2);
      const a = ARMADURA[id];
      const golpe = dormida ? 5 : 10;
      const esperado = a ? danoTrasArmadura(golpe, a.armadura, a.dureza) : golpe;
      const recibido = antes - (salud?.currentValue ?? 0);
      // Bedrock puede redondear el daño a enteros: se admite 1 de diferencia.
      ver(`${m.id}: recibe ${esperado.toFixed(1)} de 10`, Math.abs(recibido - esperado) <= 1, `${recibido}`);
      e.remove();
    } catch (err) {
      ver(`${m.id}: carga`, false, String(err));
    }
  }
  p.sendMessage(fallos ? `§cComprobaciones que han fallado: ${fallos}` : "§aLos mobs funcionan.");
  console.warn(`[AncestralCraft] prueba_mobs FIN fallos=${fallos}`);
  // Bedrock escribe el registro por bloques: este relleno fuerza a que lo anterior llegue al disco.
  for (let i = 0; i < 80; i++) console.warn(`[AncestralCraft] relleno ${i} ${"-".repeat(100)}`);
}

registrar("prueba_mobs", () => {
  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:prueba_mobs") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    probar(p).catch((e) => console.error(`[AncestralCraft] prueba_mobs ERROR ${e}`));
  });
});
