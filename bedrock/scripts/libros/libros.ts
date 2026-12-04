/** El Códice Ancestral (índice, capítulos y «Tu camino») y los atriles de la fortaleza. */
import {
  CommandPermissionLevel, CustomCommandStatus, EntityComponentTypes, EquipmentSlot, ItemStack, Player, RawMessage,
  system, world,
} from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
import datos from "../../datos/textos.json";
import { aJava, enCaja } from "../limbo/constantes";
import { registrar } from "../registro";
import { msg, t } from "../textos";
import { atrilEn, avanzar, estados } from "./reglasLibros";

const CODICE = "ancestralcraft:codice";
// _v2: el primer Códice era un libro escrito sin índice; todos reciben el nuevo una vez.
const RECIBIDO = "ancestralcraft:codice_recibido_v2";
const CAMINO = "ancestralcraft:camino";
const PREFIJO = "codice.ancestralcraft.";
const ARMADURA = [EquipmentSlot.Head, EquipmentSlot.Chest, EquipmentSlot.Legs, EquipmentSlot.Feet, EquipmentSlot.Offhand];

const unir = (partes: RawMessage[], separador: string): RawMessage => ({
  rawtext: partes.flatMap((p, i) => (i ? [{ text: separador }, p] : [p])),
});

function darCodice(p: Player): void {
  const libro = new ItemStack(CODICE);
  const sobra = p.getComponent(EntityComponentTypes.Inventory)?.container?.addItem(libro);
  if (sobra) p.dimension.spawnItem(sobra, p.location);
}

function hechos(p: Player): string[] {
  return JSON.parse((p.getDynamicProperty(CAMINO) as string | undefined) ?? "[]") as string[];
}

/** Anota en silencio los pasos cumplidos: sin logros ni avisos, solo para «Tu camino». */
function anotar(p: Player): void {
  const objetos = new Set<string>();
  const mirar = (i: ItemStack | undefined) => {
    if (i?.typeId.startsWith("ancestralcraft:")) objetos.add(i.typeId.slice("ancestralcraft:".length));
  };
  const inv = p.getComponent(EntityComponentTypes.Inventory)?.container;
  if (inv) for (let i = 0; i < inv.size; i++) mirar(inv.getItem(i));
  const eq = p.getComponent(EntityComponentTypes.Equippable);
  if (eq) for (const r of ARMADURA) mirar(eq.getEquipment(r));
  const limbo = enCaja(p.dimension.id, p.location) ? aJava(p.location) : undefined;
  const antes = hechos(p);
  const ahora = avanzar(antes, datos.camino, { objetos, limbo });
  if (ahora.length !== antes.length) p.setDynamicProperty(CAMINO, JSON.stringify(ahora));
}

async function indice(p: Player): Promise<void> {
  const form = new ActionFormData().title(t(PREFIJO + "titulo")).body(t(PREFIJO + "intro")).button(t(PREFIJO + "camino"));
  for (const c of datos.capitulos) form.button(t(PREFIJO + c.id));
  const r = await form.show(p);
  if (r.canceled || r.selection === undefined) return;
  if (r.selection === 0) await camino(p);
  else await capitulo(p, datos.capitulos[r.selection - 1]);
}

async function capitulo(p: Player, c: { id: string; paginas: number }): Promise<void> {
  const paginas = Array.from({ length: c.paginas }, (_, n) => t(`${PREFIJO}${c.id}.${n + 1}`));
  const r = await new ActionFormData().title(t(PREFIJO + c.id)).body(unir(paginas, "\n\n"))
    .button(t(PREFIJO + "volver")).show(p);
  if (r.selection === 0) await indice(p);
}

/** Cada paso es un botón: al pulsarlo se lee su pista. */
async function camino(p: Player, pista?: string): Promise<void> {
  anotar(p);
  const marca = { hecho: "§2✔ ", toca: "§4➤ ", pendiente: "§8○ " };
  const clave = (paso: string) => "advancement.ancestralcraft." + paso.replace("/", ".");
  const form = new ActionFormData().title(t(PREFIJO + "camino"))
    .body(pista ? unir([t(clave(pista)), t(clave(pista) + ".desc")], "\n") : t(PREFIJO + "camino_toca"))
    .button(t(PREFIJO + "volver"));
  estados(hechos(p), datos.camino).forEach((e, i) => {
    form.button({ rawtext: [{ text: marca[e] }, t(clave(datos.camino[i]))] });
  });
  const r = await form.show(p);
  if (r.canceled || r.selection === undefined) return;
  if (r.selection === 0) await indice(p);
  else await camino(p, datos.camino[r.selection - 1]);
}

/** El libro no sale del atril: se lee en una ventana, así nadie deja sin pista a los demás. */
async function leer(p: Player, i: number): Promise<void> {
  const a = datos.atriles[i];
  const clave = "libro.ancestralcraft." + a.id;
  const paginas = Array.from({ length: a.paginas }, (_, n) => t(`${clave}.${n + 1}`));
  await new ActionFormData().title(t(clave + ".titulo")).body(unir(paginas, "\n\n—\n\n")).button({ translate: "gui.done" })
    .show(p);
}

const avisar = (que: string) => (e: unknown) => console.warn(`[AncestralCraft] ${que}: ${e}`);

// Los comandos propios solo se pueden registrar al arrancar, antes de que exista el mundo.
system.beforeEvents.startup.subscribe((ev) => {
  ev.customCommandRegistry.registerCommand(
    { name: "ancestralcraft:codice", description: "Recibe otro Códice Ancestral",
      permissionLevel: CommandPermissionLevel.Any, cheatsRequired: false },
    (origen) => {
      const p = origen.sourceEntity;
      if (!(p instanceof Player)) return { status: CustomCommandStatus.Failure };
      system.run(() => {
        darCodice(p);
        p.sendMessage(msg("codice_recibido"));
      });
      return { status: CustomCommandStatus.Success };
    },
  );
});

registrar("libros", () => {
  const primera = (p: Player) => {
    if (p.getDynamicProperty(RECIBIDO) === true) return;
    darCodice(p);
    p.setDynamicProperty(RECIBIDO, true);
  };
  for (const p of world.getAllPlayers()) primera(p);
  world.afterEvents.playerSpawn.subscribe((ev) => {
    if (ev.initialSpawn) primera(ev.player);
  });

  system.runInterval(() => {
    for (const p of world.getAllPlayers()) anotar(p);
  }, 40);

  world.afterEvents.itemUse.subscribe((ev) => {
    if (ev.itemStack.typeId === CODICE) indice(ev.source).catch(avisar("Códice"));
  });

  world.beforeEvents.playerInteractWithBlock.subscribe((ev) => {
    if (ev.block.typeId !== "minecraft:lectern" || !enCaja(ev.player.dimension.id, ev.block.location)) return;
    const i = atrilEn(datos.atriles, aJava(ev.block.location));
    if (i < 0) return;
    ev.cancel = true;
    if (!ev.isFirstEvent) return;
    const p = ev.player;
    system.run(() => {
      if (p.isValid) leer(p, i).catch(avisar("Atril"));
    });
  });
});
