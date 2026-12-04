import { BlockPermutation, CommandPermissionLevel, Player, system, world } from "@minecraft/server";
import indice from "../../datos/limbo/index.json";
import paleta from "../../datos/limbo/paleta.json";
import { aEnd, LLEGADA, PIEZA } from "../limbo/constantes";
import { Pieza } from "../limbo/reglasColocacion";
import { registrar } from "../registro";

registrar("prueba_paleta", () => {
  system.afterEvents.scriptEventReceive.subscribe((ev) => {
    if (ev.id !== "ancestralcraft:prueba_paleta") return;
    const p = ev.sourceEntity;
    if (!(p instanceof Player) || p.commandPermissionLevel < CommandPermissionLevel.GameDirectors) return;
    let fallos = 0;
    for (const b of paleta as { name: string; states: Record<string, string | number | boolean> }[]) {
      try {
        BlockPermutation.resolve(b.name, b.states);
      } catch (e) {
        fallos++;
        p.sendMessage(`§c${b.name} ${JSON.stringify(b.states)}`);
        console.warn(`[AncestralCraft] Paleta: ${b.name} ${JSON.stringify(b.states)}: ${e}`);
      }
    }
    p.sendMessage(fallos ? `§cBloques que fallan: ${fallos}` : "§aLa paleta es válida.");

    // Enseña la pieza de la llegada delante del jugador.
    const l = aEnd(LLEGADA);
    const pieza = (indice.piezas as Pieza[]).find((q) => {
      const d = aEnd(q);
      return [l.x - d.x, l.y - d.y, l.z - d.z].every((v) => v >= 0 && v < PIEZA);
    });
    if (!pieza?.estructura) return;
    const donde = { x: Math.floor(p.location.x) + 3, y: Math.floor(p.location.y) - 1 + (pieza.abajo?.alto ?? 0), z: Math.floor(p.location.z) + 3 };
    try {
      world.structureManager.place(pieza.estructura, p.dimension, donde);
      p.sendMessage(`§7Pieza ${pieza.estructura} colocada delante, hacia el sureste.`);
    } catch (e) {
      p.sendMessage(`§cNo se pudo colocar ${pieza.estructura}: ${e}`);
    }
  });
});
