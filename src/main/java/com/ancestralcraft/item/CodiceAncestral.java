package com.ancestralcraft.item;

import com.ancestralcraft.AncestralCraft;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;

/**
 * Códice Ancestral: guía del mod en un libro, con índice, capítulos y una página que sigue el progreso.
 * Cada jugador lo recibe una sola vez al entrar al mundo; con /codice puede pedir otro.
 */
public final class CodiceAncestral {

    /** Marca persistente: el jugador ya recibió su primer Códice (se conserva al morir). */
    public static final AttachmentType<Boolean> RECIBIDO = AttachmentRegistry.create(
            AncestralCraft.id("codice_recibido"),
            builder -> builder.initializer(() -> false).persistent(Codec.BOOL).copyOnDeath());

    private CodiceAncestral() {
    }

    private static final String TITULO = "Códice Ancestral";
    private static final String AUTOR = "Los Antiguos";
    private static final String CLAVE = "codice.ancestralcraft.";

    /** Capítulo de la guía: sus textos están en el idioma, en {@code codice.ancestralcraft.<id>}. */
    private record Capitulo(String id, int paginas) {
    }

    private static final List<Capitulo> CAPITULOS = List.of(
            new Capitulo("ancestral", 2),
            new Capitulo("corazones", 1),
            new Capitulo("parca", 1),
            new Capitulo("limbo", 4),
            new Capitulo("fantasmas", 1),
            new Capitulo("alma", 2),
            new Capitulo("sellos", 1),
            new Capitulo("fortaleza", 2),
            new Capitulo("atalaya", 1),
            new Capitulo("hidra", 2),
            new Capitulo("espadas", 1),
            new Capitulo("templar", 1));

    /** Logros que marca la página «Tu camino», en el orden en que suelen conseguirse. */
    private static final List<String> CAMINO = List.of(
            "lingote_ancestral", "armadura_ancestral", "limbo/desterrado", "limbo/ecos", "limbo/alma", "limbo/cuatro_sellos",
            "limbo/tesoro", "limbo/atalaya", "limbo/cazador_hidras", "limbo/leyenda");

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer jugador = handler.getPlayer();
            if (!jugador.getAttachedOrElse(RECIBIDO, false)) {
                dar(jugador);
                jugador.setAttached(RECIBIDO, true);
            }
        });
        // Al abrirlo se actualiza: marca los pasos hechos y pone al día los códices de versiones anteriores.
        UseItemCallback.EVENT.register((jugador, mundo, mano) -> {
            ItemStack libro = jugador.getItemInHand(mano);
            if (jugador instanceof ServerPlayer sp && esCodice(libro)) {
                escribir(libro, sp);
                sp.containerMenu.broadcastChanges();
            }
            return InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, contexto, seleccion) -> dispatcher.register(
                Commands.literal("codice").executes(c -> {
                    ServerPlayer jugador = c.getSource().getPlayerOrException();
                    dar(jugador);
                    c.getSource().sendSuccess(() -> Component.translatable("msg.ancestralcraft.codice_recibido"), false);
                    return 1;
                })));
    }

    public static void dar(ServerPlayer jugador) {
        ItemStack libro = new ItemStack(Items.WRITTEN_BOOK);
        escribir(libro, jugador);
        if (!jugador.getInventory().add(libro)) {
            jugador.drop(libro, false, net.minecraft.util.Prediction.PREDICTED);
        }
    }

    private static boolean esCodice(ItemStack libro) {
        WrittenBookContent w = libro.get(DataComponents.WRITTEN_BOOK_CONTENT);
        return w != null && w.author().equals(AUTOR) && w.title().raw().equals(TITULO);
    }

    static void escribir(ItemStack libro, ServerPlayer jugador) {
        List<Filterable<Component>> paginas = new ArrayList<>();
        paginas.add(Filterable.passThrough(indice()));
        paginas.add(Filterable.passThrough(camino(jugador)));
        for (Capitulo c : CAPITULOS) {
            for (int n = 1; n <= c.paginas; n++) {
                paginas.add(Filterable.passThrough(cabecera(CLAVE + c.id).append("\n\n")
                        .append(negro(Component.translatable(CLAVE + c.id + "." + n)))));
            }
        }
        libro.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough(TITULO), AUTOR, 0, paginas, true));
        libro.set(DataComponents.CUSTOM_NAME, Component.translatable(CLAVE + "titulo").withStyle(s -> s.withItalic(false)));
    }

    private static MutableComponent negro(MutableComponent c) {
        return c.withStyle(s -> s.withBold(false).withColor(ChatFormatting.BLACK).withUnderlined(false));
    }

    /** Título de página: al pulsarlo se vuelve al índice. */
    private static MutableComponent cabecera(String clave) {
        return Component.empty().append(Component.translatable(clave).withStyle(s -> s.withColor(ChatFormatting.DARK_PURPLE).withBold(true)
                .withClickEvent(new ClickEvent.ChangePage(1))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable(CLAVE + "volver")))));
    }

    private static Component indice() {
        MutableComponent p = Component.empty().append(Component.translatable(CLAVE + "titulo")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        p.append("\n").append(enlace("camino", 2));
        int pagina = 3;
        for (Capitulo c : CAPITULOS) {
            p.append("\n").append(enlace(c.id, pagina));
            pagina += c.paginas;
        }
        return p;
    }

    private static Component enlace(String id, int pagina) {
        return Component.literal("• ").append(Component.translatable(CLAVE + id)).withStyle(s -> s.withColor(ChatFormatting.DARK_BLUE)
                .withClickEvent(new ClickEvent.ChangePage(pagina))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable(CLAVE + "intro"))));
    }

    /** Lista de pasos con los ya conseguidos marcados y el siguiente destacado; al pasar el cursor, la pista. */
    private static Component camino(ServerPlayer jugador) {
        MutableComponent p = cabecera(CLAVE + "camino");
        boolean siguiente = true;
        for (String paso : CAMINO) {
            AdvancementHolder logro = jugador.level().getServer().getAdvancements().get(AncestralCraft.id(paso));
            boolean hecho = logro != null && jugador.getAdvancements().getOrStartProgress(logro).isDone();
            boolean toca = !hecho && siguiente;
            if (toca) siguiente = false;
            String clave = "advancement.ancestralcraft." + paso.replace('/', '.');
            p.append("\n").append(Component.literal(hecho ? "✔ " : toca ? "➤ " : "○ ").append(Component.translatable(clave))
                    .withStyle(s -> s.withBold(false)
                            .withColor(hecho ? ChatFormatting.DARK_GREEN : toca ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GRAY)
                            .withHoverEvent(new HoverEvent.ShowText(Component.translatable(clave + ".desc")))));
        }
        return p.append("\n\n").append(negro(Component.translatable(CLAVE + "camino_intro")));
    }
}
