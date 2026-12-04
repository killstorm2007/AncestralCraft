/** La Parca destierra al Limbo. */
import { Player } from "@minecraft/server";
import llegadas from "../../datos/limbo/llegadas.json";
import { almacenJugador, CLAVES_JUGADOR } from "../estado/estado";
import { alDesterrar } from "../mobs/parca";
import { registrar } from "../registro";
import { msg } from "../textos";
import { limboListo, llevarAlLimbo, progresoLimbo } from "./colocacion";
import { elegirLlegada } from "./reglasDestierro";

function desterrar(p: Player): void {
  if (!limboListo()) {
    p.sendMessage(`§7El Limbo aún se está formando: ${progresoLimbo()} %. La Parca se marcha... por ahora.`);
    return;
  }
  const l = p.location;
  almacenJugador(p).set(CLAVES_JUGADOR.puntoRegreso, JSON.stringify({ dim: p.dimension.id, x: l.x, y: l.y, z: l.z }));
  p.sendMessage(msg("desterrado"));
  llevarAlLimbo(p, elegirLlegada(llegadas, Math.random))
    .catch((e) => console.warn(`[AncestralCraft] Destierro fallido: ${e}`));
}

registrar("limbo_destierro", () => alDesterrar(desterrar));
