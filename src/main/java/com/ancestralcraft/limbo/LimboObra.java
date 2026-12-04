package com.ancestralcraft.limbo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Una obra grande que avanza sin parar el servidor: primero carga (o genera) sus chunks en los hilos
 * de trabajo y solo después coloca bloques, unos milisegundos por tick.
 *
 * <p>Pedir un chunk sin generar desde el hilo principal lo bloquea hasta que está listo; con cientos de
 * ellos el servidor dedicado superaba los 60 s de un tick y Minecraft lo cerraba.</p>
 */
final class LimboObra {

    /** Mantiene cargados los chunks de la obra. No se guarda en disco ni caduca: se retira al acabar. */
    private static final TicketType TICKET = new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING);
    /** Chunks que se generan a la vez: deja sitio a los que necesiten los jugadores. */
    private static final int MAX_PENDIENTES = 24;
    private static final long NANOS_POR_TICK = 20_000_000L;

    private final ServerLevel level;
    private final ArrayDeque<ChunkPos> porPedir = new ArrayDeque<>();
    private final List<ChunkPos> pendientes = new ArrayList<>();
    private final List<ChunkPos> retenidos = new ArrayList<>();
    private final ArrayDeque<Runnable> tareas = new ArrayDeque<>();

    LimboObra(ServerLevel level) {
        this.level = level;
    }

    ServerLevel nivel() {
        return level;
    }

    /** Añade a la carga previa los chunks de un rectángulo de bloques, con uno más de margen. */
    LimboObra zona(int minX, int minZ, int maxX, int maxZ) {
        for (int cx = (minX >> 4) - 1; cx <= (maxX >> 4) + 1; cx++) {
            for (int cz = (minZ >> 4) - 1; cz <= (maxZ >> 4) + 1; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                if (!porPedir.contains(pos)) porPedir.add(pos);
            }
        }
        return this;
    }

    void tarea(Runnable trabajo) {
        tareas.add(trabajo);
    }

    /** Coloca bloques: ya están los chunks. */
    boolean construyendo() {
        return porPedir.isEmpty() && pendientes.isEmpty();
    }

    /** Avanza un poco. Devuelve true cuando la obra ha terminado. */
    boolean avanzar() {
        if (!construyendo()) {
            cargarChunks();
            return false;
        }
        long limite = System.nanoTime() + NANOS_POR_TICK;
        while (!tareas.isEmpty() && System.nanoTime() < limite) {
            tareas.poll().run();
        }
        if (!tareas.isEmpty()) return false;
        for (ChunkPos pos : retenidos) {
            level.getChunkSource().removeTicketWithRadius(TICKET, pos, 0);
        }
        retenidos.clear();
        return true;
    }

    private void cargarChunks() {
        for (Iterator<ChunkPos> it = pendientes.iterator(); it.hasNext(); ) {
            ChunkPos pos = it.next();
            if (level.getChunkSource().getChunkNow(pos.x(), pos.z()) != null) it.remove();
        }
        while (pendientes.size() < MAX_PENDIENTES && !porPedir.isEmpty()) {
            ChunkPos pos = porPedir.poll();
            level.getChunkSource().addTicketWithRadius(TICKET, pos, 0);
            pendientes.add(pos);
            retenidos.add(pos);
        }
    }
}
