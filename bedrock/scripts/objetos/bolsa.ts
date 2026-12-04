import { Container, EquipmentSlot, ItemStack, Player, RawMessage, system, world } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
import { registrar } from "../registro";
import { conAlmacen } from "./almacenBolsa";
import { BARRA_RAPIDA, BOLSA, casillasGuardables, moverPilas, nuevoIdBolsa, Pila, sigueIgual } from "./reglasBolsa";

const PROP_ID = "ancestralcraft:id_bolsa";

interface Vista extends Pila {
  casilla: number;
  texto: RawMessage;
}
type Resultado = "ok" | "sin_hueco" | "cambio";

/** "64 × Piedra", con el nombre puesto en el yunque si lo tiene y un aviso si está encantado. */
function etiqueta(i: ItemStack): RawMessage {
  const propio = i.typeId.startsWith("ancestralcraft:");
  const nombre: RawMessage = i.nameTag
    ? { text: i.nameTag }
    : { translate: propio ? `item.${i.typeId}` : i.localizationKey };
  const encantado = (i.getComponent("minecraft:enchantable")?.getEnchantments().length ?? 0) > 0;
  return { rawtext: [{ text: `${i.amount} × ` }, nombre, { text: encantado ? " §5(encantado)" : "" }] };
}

const pilas = (c: Container) => Array.from({ length: c.size }, (_, i) => c.getItem(i));

function vistas(c: Container): Vista[] {
  const r: Vista[] = [];
  pilas(c).forEach((i, casilla) => {
    if (i) r.push({ casilla, typeId: i.typeId, amount: i.amount, texto: etiqueta(i) });
  });
  return r;
}

const inventario = (p: Player) => p.getComponent("minecraft:inventory")?.container;

/** Id de la bolsa que se lleva en la mano (se le pone uno la primera vez), o undefined si no hay bolsa. */
function idEnMano(p: Player): string | undefined {
  if (!p.isValid) return undefined;
  const eq = p.getComponent("minecraft:equippable");
  const bolsa = eq?.getEquipment(EquipmentSlot.Mainhand);
  if (!eq || bolsa?.typeId !== BOLSA) return undefined;
  const id = bolsa.getDynamicProperty(PROP_ID);
  if (typeof id === "string") return id;
  const nuevo = nuevoIdBolsa(Math.random);
  bolsa.setDynamicProperty(PROP_ID, nuevo);
  eq.setEquipment(EquipmentSlot.Mainhand, bolsa);
  return nuevo;
}

export function guardar(p: Player, id: string, casillas: number[]): number {
  const inv = inventario(p);
  let movidas = 0;
  if (inv && casillas.length) {
    conAlmacen(p, id, (c) => {
      const m = moverPilas(inv, c, casillas);
      movidas = m.movidas;
      return movidas ? m.deshacer : undefined;
    });
  }
  return movidas;
}

export function sacar(p: Player, id: string, visto: Pila & { casilla: number }): Resultado {
  const inv = inventario(p);
  const r: { valor: Resultado } = { valor: "sin_hueco" };
  if (inv) {
    conAlmacen(p, id, (c) => {
      if (!sigueIgual(visto, c.getItem(visto.casilla))) {
        r.valor = "cambio";
        return undefined;
      }
      const m = moverPilas(c, inv, [visto.casilla]);
      if (!m.movidas) return undefined;
      r.valor = "ok";
      return m.deshacer;
    });
  }
  return r.valor;
}

export function contenido(p: Player, id: string): { dentro: Vista[]; total: number } {
  let r: { dentro: Vista[]; total: number } = { dentro: [], total: 0 };
  conAlmacen(p, id, (c) => {
    r = { dentro: vistas(c), total: c.size };
    return undefined;
  });
  return r;
}

async function menuGuardar(p: Player, id: string): Promise<void> {
  const inv = inventario(p);
  if (!inv) return;
  const posibles = new Set(casillasGuardables(pilas(inv), 0));
  const opciones = vistas(inv).filter((v) => posibles.has(v.casilla));
  const form = new ActionFormData().title("Guardar en la bolsa").button("§lTodo menos la barra rápida");
  for (const o of opciones) form.button(o.texto);
  form.button("Volver");
  const s = (await form.show(p)).selection;
  if (s === undefined || idEnMano(p) !== id) return;
  let aviso = "";
  if (s === 0) {
    const n = guardar(p, id, casillasGuardables(pilas(inv), BARRA_RAPIDA));
    aviso = n ? `§2Pilas guardadas: ${n}.` : "§cNo había nada que guardar, o la bolsa está llena.";
  } else if (s <= opciones.length) {
    const o = opciones[s - 1];
    if (!sigueIgual(o, inv.getItem(o.casilla))) aviso = "§cTu inventario ha cambiado. Inténtalo otra vez.";
    else if (!guardar(p, id, [o.casilla])) aviso = "§cLa bolsa está llena.";
  }
  await menu(p, id, aviso);
}

const AVISOS: Record<Resultado, string> = {
  ok: "",
  sin_hueco: "§cNo tienes hueco en el inventario.",
  cambio: "§cLa bolsa ha cambiado. Inténtalo otra vez.",
};

async function menu(p: Player, id: string, aviso = ""): Promise<void> {
  const { dentro, total } = contenido(p, id);
  const form = new ActionFormData()
    .title("Bolsa Ancestral")
    .body(`${dentro.length}/${total} casillas. Pulsa un objeto para sacarlo.${aviso ? "\n" + aviso : ""}`)
    .button("§lGuardar objetos...");
  for (const v of dentro) form.button(v.texto);
  const s = (await form.show(p)).selection;
  if (s === undefined || idEnMano(p) !== id) return;
  if (s === 0) await menuGuardar(p, id);
  else await menu(p, id, AVISOS[sacar(p, id, dentro[s - 1])]);
}

registrar("bolsa", () => {
  world.afterEvents.itemUse.subscribe((ev) => {
    if (ev.itemStack.typeId !== BOLSA) return;
    const p = ev.source;
    const id = idEnMano(p);
    if (!id) return;
    p.dimension.playSound("bundle.insert", p.location);
    system.run(() => {
      menu(p, id).catch((e) => {
        console.error(`[AncestralCraft] Bolsa ${id}: ${e}`);
        if (p.isValid) p.sendMessage("§cNo se pudo usar la bolsa. Tus objetos siguen donde estaban.");
      });
    });
  });
});
