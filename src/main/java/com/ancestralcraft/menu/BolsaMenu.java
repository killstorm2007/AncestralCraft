package com.ancestralcraft.menu;

import com.ancestralcraft.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Menú de la Bolsa Ancestral (27 espacios guardados en el propio objeto).
 *
 * <p>Protecciones contra duplicados: la bolsa abierta no se puede mover, soltar ni intercambiar
 * con las teclas numéricas mientras está abierta; no se pueden meter bolsas dentro de bolsas; y el
 * contenido se guarda en la bolsa en cuanto cambia, no solo al cerrar.</p>
 */
public class BolsaMenu extends ChestMenu {

    private static final int ESPACIOS = 27;
    /** Botón de la tecla de intercambio que corresponde a la mano izquierda. */
    private static final int BOTON_MANO_IZQUIERDA = 40;

    private final ItemStack bolsa;
    private final Inventory inventario;
    private final ContenedorBolsa bolsaContainer;

    public BolsaMenu(int containerId, Inventory playerInventory, ItemStack bolsa) {
        this(containerId, playerInventory, bolsa, new ContenedorBolsa(bolsa));
    }

    private BolsaMenu(int containerId, Inventory playerInventory, ItemStack bolsa, ContenedorBolsa container) {
        super(MenuType.GENERIC_9x3, containerId, playerInventory, container, 3);
        this.bolsa = bolsa;
        this.inventario = playerInventory;
        this.bolsaContainer = container;
        container.alCambiar = this::guardarContenido;
        // Las casillas normales aceptan cualquier objeto: estas rechazan otras bolsas.
        for (int i = 0; i < ESPACIOS; i++) {
            Slot original = slots.get(i);
            Slot casilla = new Slot(container, i, original.x, original.y, original.getSection()) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return container.canPlaceItem(getContainerSlot(), stack);
                }
            };
            casilla.index = i;
            slots.set(i, casilla);
        }
    }

    /** Contenedor que rechaza otras bolsas (si no, se podría guardar infinito anidándolas). */
    private static final class ContenedorBolsa extends SimpleContainer {

        private Runnable alCambiar = () -> { };

        ContenedorBolsa(ItemStack bolsa) {
            super(ESPACIOS);
            NonNullList<ItemStack> stacks = NonNullList.withSize(ESPACIOS, ItemStack.EMPTY);
            bolsa.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .copyInto(stacks);
            for (int i = 0; i < ESPACIOS; i++) {
                setItem(i, stacks.get(i));
            }
        }

        @Override
        public void setChanged() {
            super.setChanged();
            alCambiar.run();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return !stack.is(ModItems.BOLSA);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // Debe seguir siendo esta misma bolsa la que está en una mano.
        return player.getMainHandItem() == bolsa || player.getOffhandItem() == bolsa;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
        // La casilla donde está la bolsa abierta queda bloqueada (coger, soltar, mover...).
        if (slotId >= 0 && slotId < slots.size() && slots.get(slotId).getItem() == bolsa) {
            return;
        }
        // Las teclas numéricas / F tampoco pueden mover la bolsa abierta a otra casilla.
        if (clickType == ContainerInput.SWAP) {
            ItemStack intercambiado = button == BOTON_MANO_IZQUIERDA
                    ? player.getOffhandItem()
                    : button >= 0 && button < Inventory.getSelectionSize() ? inventario.getItem(button) : ItemStack.EMPTY;
            if (intercambiado == bolsa) {
                return;
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public void removed(Player player) {
        guardarContenido();
        super.removed(player);
    }

    private void guardarContenido() {
        NonNullList<ItemStack> stacks = NonNullList.withSize(ESPACIOS, ItemStack.EMPTY);
        for (int i = 0; i < ESPACIOS; i++) {
            stacks.set(i, bolsaContainer.getItem(i).copy());
        }
        bolsa.set(net.minecraft.core.component.DataComponents.CONTAINER, ItemContainerContents.fromItems(stacks));
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != bolsaContainer && super.canTakeItemForPickAll(stack, slot);
    }
}
