package com.ancestralcraft.entity.hidra;

import java.util.Arrays;

/**
 * Estado de las 8 cabezas de la hidra: vida, muñones con su temporizador y cabezas quemadas.
 * Java puro (sin clases de Minecraft) para poder probarlo con JUnit.
 */
public final class EstadoCabezas {

    public static final int CABEZAS = 8;
    public static final float VIDA_CABEZA = 60f;
    public static final float CURACION_RENACER = 40f;

    public enum Estado { VIVA, MUNON, QUEMADA }

    private final float[] vida = new float[CABEZAS];
    private final int[] temporizador = new int[CABEZAS];
    private final Estado[] estado = new Estado[CABEZAS];

    public EstadoCabezas() {
        Arrays.fill(vida, VIDA_CABEZA);
        Arrays.fill(estado, Estado.VIVA);
    }

    public Estado estado(int i) {
        return estado[i];
    }

    public float vida(int i) {
        return vida[i];
    }

    public int vivas() {
        return contar(Estado.VIVA);
    }

    public int quemadas() {
        return contar(Estado.QUEMADA);
    }

    private int contar(Estado buscado) {
        int n = 0;
        for (Estado e : estado) if (e == buscado) n++;
        return n;
    }

    /** Devuelve true si la cabeza pasó de VIVA a MUNON. El daño sobrante no pasa al cuerpo. */
    public boolean danar(int i, float cantidad, int ticksMunon) {
        if (estado[i] != Estado.VIVA || cantidad <= 0) return false;
        vida[i] -= cantidad;
        if (vida[i] > 0) return false;
        vida[i] = 0;
        estado[i] = Estado.MUNON;
        temporizador[i] = ticksMunon;
        return true;
    }

    /** Solo funciona si la cabeza es MUNON. Devuelve true si la quemó. */
    public boolean quemar(int i) {
        if (estado[i] != Estado.MUNON) return false;
        estado[i] = Estado.QUEMADA;
        temporizador[i] = 0;
        return true;
    }

    /** Avanza un tick. Devuelve la curación del cuerpo por las cabezas que renacen. */
    public float tick() {
        float curacion = 0;
        for (int i = 0; i < CABEZAS; i++) {
            if (estado[i] == Estado.MUNON && --temporizador[i] <= 0) {
                estado[i] = Estado.VIVA;
                vida[i] = VIDA_CABEZA;
                temporizador[i] = 0;
                curacion += CURACION_RENACER;
            }
        }
        return curacion;
    }

    /** Cada cabeza viva quita un 10 % del daño que recibe el cuerpo. */
    public float factorDanoCuerpo() {
        return 1.0f - 0.1f * vivas();
    }

    /** Bits 0-7: muñón. Bits 8-15: quemada. */
    public int aBits() {
        int bits = 0;
        for (int i = 0; i < CABEZAS; i++) {
            if (estado[i] == Estado.MUNON) bits |= 1 << i;
            if (estado[i] == Estado.QUEMADA) bits |= 1 << (i + 8);
        }
        return bits;
    }

    public static EstadoCabezas deBits(int bits) {
        EstadoCabezas e = new EstadoCabezas();
        for (int i = 0; i < CABEZAS; i++) {
            if ((bits & (1 << i)) != 0) e.estado[i] = Estado.MUNON;
            if ((bits & (1 << (i + 8))) != 0) e.estado[i] = Estado.QUEMADA;
        }
        return e;
    }

    /** Por cabeza: vida × 100 (entero), temporizador y estado. */
    public int[] guardar() {
        int[] datos = new int[CABEZAS * 3];
        for (int i = 0; i < CABEZAS; i++) {
            datos[i * 3] = Math.round(vida[i] * 100);
            datos[i * 3 + 1] = temporizador[i];
            datos[i * 3 + 2] = estado[i].ordinal();
        }
        return datos;
    }

    public static EstadoCabezas cargar(int[] datos) {
        EstadoCabezas e = new EstadoCabezas();
        if (datos == null || datos.length != CABEZAS * 3) return e;
        for (int i = 0; i < CABEZAS; i++) {
            e.vida[i] = datos[i * 3] / 100f;
            e.temporizador[i] = datos[i * 3 + 1];
            int o = datos[i * 3 + 2];
            e.estado[i] = o >= 0 && o < Estado.values().length ? Estado.values()[o] : Estado.VIVA;
        }
        return e;
    }
}
