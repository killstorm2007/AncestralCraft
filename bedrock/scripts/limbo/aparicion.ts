/** Fantasmas que aparecen alrededor de los jugadores del Limbo. */
import { Dimension, GameMode, Player, system, world } from "@minecraft/server";
import { alma } from "../particulas";
import { peleaActiva } from "../hidra/arena";
import { enArena } from "../hidra/reglasArena";
import { registrar } from "../registro";
import { limboListo } from "./colocacion";
import { aJava, enCaja, Punto } from "./constantes";
import { elegirTipo, enCavernaFortaleza, MAX_CERCANOS, tamanoGrupo, zonaSegura } from "./reglasAparicion";
import { jugadoresEnLimbo } from "./zona";

const CUENTAN = ["fantasma_negro", "fantasma_blanco", "fantasma_rojo", "fantasma_amarillo", "caballero_espectral",
  "coloso", "gargola"].map((n) => "ancestralcraft:" + n);

const azar = (n: number) => Math.floor(Math.random() * n);

function cercanos(d: Dimension, l: Punto): number {
  return d.getEntities({ location: { x: l.x - 48, y: l.y - 24, z: l.z - 48 }, volume: { x: 96, y: 48, z: 96 } })
    .filter((e) => CUENTAN.includes(e.typeId)).length;
}

/** Busca un hueco con suelo (junto a `cerca` para los grupos) y hace aparecer al fantasma. */
function generar(p: Player, tipo: string, cerca: Punto | undefined): Punto | undefined {
  const d = p.dimension;
  for (let intento = 0; intento < 12; intento++) {
    const lado = () => (14 + azar(23)) * (Math.random() < 0.5 ? -1 : 1);
    const base = cerca ?? p.location;
    const x = Math.floor(base.x) + (cerca ? azar(7) - 3 : lado());
    const z = Math.floor(base.z) + (cerca ? azar(7) - 3 : lado());
    const j = aJava({ x, y: 0, z });
    if (zonaSegura(j.x, j.z) || !enCaja(d.id, { x, y: 0, z })) continue;
    for (let dy = -6; dy <= 6; dy++) {
      const y = Math.floor(base.y) + dy;
      try {
        const [suelo, ...cuerpo] = [-1, 0, 1, 2].map((k) => d.getBlock({ x, y: y + k, z }));
        if (!suelo || suelo.isAir || suelo.isLiquid || !cuerpo.every((b) => b?.isAir)) continue;
        const pos = { x: x + 0.5, y, z: z + 0.5 };
        const f = d.spawnEntity(tipo, pos);
        f.setRotation({ x: 0, y: Math.random() * 360 });
        for (let i = 0; i < 20; i++) {
          const cerca2 = { x: pos.x + (Math.random() - 0.5) * 0.9, y: y + Math.random() * 1.8, z: pos.z + (Math.random() - 0.5) * 0.9 };
          if (i % 2) alma(d, cerca2);
          else d.spawnParticle("minecraft:basic_smoke_particle", cerca2);
        }
        d.playSound("particle.soul_escape", pos, { volume: 1.2, pitch: 0.6 + Math.random() * 0.3 });
        return { x, y, z };
      } catch {
        // Fuera del mundo o sin cargar: siguiente altura.
      }
    }
  }
  return undefined;
}

function intentar(p: Player): void {
  const j = aJava(p.location);
  if (zonaSegura(j.x, j.z) || (peleaActiva() && enArena(j))) return;
  const n = cercanos(p.dimension, p.location);
  if (n >= MAX_CERCANOS || azar(4) !== 0) return;
  const tipo = elegirTipo(azar(100), enCavernaFortaleza(j.x, j.z));
  let centro: Punto | undefined;
  for (let i = 0; i < tamanoGrupo(Math.random(), Math.random(), n); i++) {
    const donde = generar(p, tipo, centro);
    centro ??= donde;
  }
}

registrar("limbo_aparicion", () => {
  system.runInterval(() => {
    if (!limboListo() || world.getDifficulty() === "Peaceful") return;
    for (const p of jugadoresEnLimbo()) if (p.getGameMode() !== GameMode.Spectator) intentar(p);
  }, 30);
});
