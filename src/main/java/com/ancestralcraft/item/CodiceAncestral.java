package com.ancestralcraft.item;

import com.ancestralcraft.AncestralCraft;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;

/**
 * Códice Ancestral: libro escrito con la guía de progresión del mod (pistas, no soluciones).
 * Cada jugador lo recibe una sola vez al entrar al mundo; con /codice puede pedir otro.
 */
public final class CodiceAncestral {

    /** Marca persistente: el jugador ya recibió su primer Códice (se conserva al morir). */
    public static final AttachmentType<Boolean> RECIBIDO = AttachmentRegistry.create(
            AncestralCraft.id("codice_recibido"),
            builder -> builder.initializer(() -> false).persistent(Codec.BOOL).copyOnDeath());

    private CodiceAncestral() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer jugador = handler.getPlayer();
            if (!jugador.getAttachedOrElse(RECIBIDO, false)) {
                dar(jugador);
                jugador.setAttached(RECIBIDO, true);
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, contexto, seleccion) -> dispatcher.register(
                Commands.literal("codice").executes(c -> {
                    ServerPlayer jugador = c.getSource().getPlayerOrException();
                    dar(jugador);
                    c.getSource().sendSuccess(() -> Component.literal("Recibes un Códice Ancestral."), false);
                    return 1;
                })));
    }

    public static void dar(ServerPlayer jugador) {
        ItemStack libro = crear();
        if (!jugador.getInventory().add(libro)) {
            jugador.drop(libro, false, net.minecraft.util.Prediction.PREDICTED);
        }
    }

    public static ItemStack crear() {
        ItemStack libro = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> paginas = new ArrayList<>();
        for (Component p : paginas()) {
            paginas.add(Filterable.passThrough(p));
        }
        libro.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("Códice Ancestral"), "Los Antiguos", 0, paginas, true));
        return libro;
    }

    private static List<Component> paginas() {
        return List.of(
                pagina("Códice Ancestral",
                        "Quien lea esto ha despertado algo antiguo.\n\n"
                                + "Estas páginas no dan respuestas: dan pistas. "
                                + "El resto, viajero, tendrás que descubrirlo."),
                pagina("I. Lo ancestral",
                        "En los cofres de las ruinas más profundas (ciudades antiguas, bastiones, "
                                + "cámaras de prueba) duerme la piedra ancestral.\n\n"
                                + "Fundida en lingotes, forja un pico que parte la roca en 3×3, "
                                + "una armadura y una bolsa sin fondo."),
                pagina("II. Corazones",
                        "Algunos cofres raros guardan Corazones Rojos: cada uno te da un corazón "
                                + "más, para siempre.\n\n"
                                + "Cuida lo que ganes. Hay lugares que se cobran la vida "
                                + "de otra manera."),
                pagina("III. La Parca",
                        "Nunca rompas un lecho de descanso.\n\n"
                                + "Dicen que quien lo hace atrae a la Parca, y que su guadaña no mata: "
                                + "destierra. Al Limbo.\n\n"
                                + "Si quieres ir... ya sabes cómo llamarla."),
                pagina("IV. El Limbo",
                        "Allí no se puede picar ni construir.\n\n"
                                + "Su agua roba corazones: evítala.\n\n"
                                + "Una luz rosa marca el camino al abismo: lánzate a él para volver.\n\n"
                                + "Los fantasmas dejan esencias al caer."),
                pagina("V. Los sellos",
                        "Las esencias de cada color, unidas con ceniza, forman los cuatro sellos.\n\n"
                                + "Tras el trono del palacio de la fortaleza hay cuatro altares "
                                + "que los esperan. Las velas te dirán cuál va en cada uno."),
                pagina("VI. La atalaya",
                        "Más allá del muro, un gran lago y una atalaya vigilada por caballeros, "
                                + "colosos y gárgolas de piedra.\n\n"
                                + "En su cima, un sello en el suelo. Quien lo pise despertará "
                                + "a la Hidra."),
                pagina("VII. La Hidra",
                        "Corta sus cabezas, pero no te detengas: los muñones vuelven a crecer.\n\n"
                                + "El fuego cierra las heridas para siempre: mechero, carga ígnea, "
                                + "flechas en llamas o aspecto ígneo.\n\n"
                                + "Sus escamas templan la armadura del Limbo."),
                pagina("VIII. Las espadas",
                        "El lingote ancestral también afila la netherita: su tajo vuela, "
                                + "y las cabezas de la Hidra lo temen.\n\n"
                                + "Báñala después en escamas y las cabezas pelearán por ti. "
                                + "Agáchate para llamarlas."));
    }

    private static Component pagina(String titulo, String texto) {
        MutableComponent c = Component.literal(titulo + "\n\n").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
        return c.append(Component.literal(texto).withStyle(s -> s.withBold(false).withColor(ChatFormatting.BLACK)));
    }
}
