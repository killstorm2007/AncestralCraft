import { EntityDamageCause, EquipmentSlot, Player, system, world } from "@minecraft/server";
import { enCaja } from "../limbo/constantes";
import { registrar } from "../registro";
import { perderCorazonJugador } from "../salud/salud";
import { estaDormida } from "./gargola";
import {
  ARMADURA, danoEnLimbo, DANO_MAGICO_AMARILLO, DANO_NORMAL_AMARILLO, danoTrasArmadura, efectoDeGolpe, esGolpeMagico, frenaArmadura,
} from "./reglasGolpe";

registrar("golpes", () => {
  world.beforeEvents.entityHurt.subscribe((ev) => {
    const { hurtEntity: victima, damageSource: fuente } = ev;
    const atacante = fuente.damagingEntity;

    if (esGolpeMagico(atacante?.typeId, fuente.cause)) {
      if (victima instanceof Player) {
        ev.cancel = true;
        system.run(() => {
          if (!victima.isValid) return;
          victima.applyDamage(DANO_MAGICO_AMARILLO, {
            cause: EntityDamageCause.magic,
            damagingEntity: atacante?.isValid ? atacante : undefined,
          });
        });
        return;
      }
      ev.damage = DANO_NORMAL_AMARILLO;
    }

    if (victima instanceof Player && atacante?.isValid) {
      const eq = victima.getComponent("minecraft:equippable");
      const piezas = [EquipmentSlot.Head, EquipmentSlot.Chest, EquipmentSlot.Legs, EquipmentSlot.Feet]
        .map((r) => eq?.getEquipment(r)?.typeId ?? "");
      ev.damage = danoEnLimbo(ev.damage, piezas, enCaja(atacante.dimension.id, atacante.location));
    }

    // De piedra mientras duerme: la mitad de daño, antes de contar la armadura.
    if (victima.typeId === "ancestralcraft:gargola" && estaDormida(victima)) ev.damage /= 2;

    const a = ARMADURA[victima.typeId];
    if (a && frenaArmadura(fuente.cause)) ev.damage = danoTrasArmadura(ev.damage, a.armadura, a.dureza);
  });

  world.afterEvents.entityHurt.subscribe((ev) => {
    const atacante = ev.damageSource.damagingEntity;
    const victima = ev.hurtEntity;
    if (!atacante?.isValid || !victima.isValid || !atacante.typeId.startsWith("ancestralcraft:")) return;

    if (ev.damage > 0 && atacante.typeId.startsWith("ancestralcraft:fantasma_")) {
      victima.dimension.playSound("ancestralcraft.fantasma.golpe", victima.location, { pitch: 0.9 + Math.random() * 0.2 });
    }
    const e = efectoDeGolpe(atacante.typeId, ev.damage, victima instanceof Player, Math.random);
    if (!e) return;
    if (e.tipo === "perder_corazon") {
      if (victima instanceof Player) perderCorazonJugador(victima);
      return;
    }
    victima.addEffect(e.id, e.ticks, { amplifier: e.amplificador });
    if (atacante.typeId === "ancestralcraft:coloso") {
      victima.dimension.playSound("mob.irongolem.throw", victima.location, { volume: 1.2, pitch: 0.6 });
    }
  });
});
