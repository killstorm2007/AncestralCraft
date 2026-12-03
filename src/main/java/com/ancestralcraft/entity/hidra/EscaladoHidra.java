package com.ancestralcraft.entity.hidra;

/**
 * Resistencia de la hidra según los jugadores de la pelea. En vez de subir la vida máxima (Minecraft
 * la limita a 1024) se divide el daño recibido, así que las fases y la barra no cambian.
 */
public final class EscaladoHidra {

    public static final int MAX_JUGADORES = 6;
    private static final float CUERPO_POR_JUGADOR = 0.6f;
    private static final float CABEZA_POR_JUGADOR = 0.3f;

    private EscaladoHidra() {
    }

    public static int limitar(int jugadores) {
        return Math.max(1, Math.min(MAX_JUGADORES, jugadores));
    }

    /** Cuántas veces más aguanta el cuerpo que contra un solo jugador. */
    public static float cuerpo(int jugadores) {
        return 1f + CUERPO_POR_JUGADOR * (limitar(jugadores) - 1);
    }

    /** Cuántas veces más aguanta cada cabeza que contra un solo jugador. */
    public static float cabeza(int jugadores) {
        return 1f + CABEZA_POR_JUGADOR * (limitar(jugadores) - 1);
    }
}
