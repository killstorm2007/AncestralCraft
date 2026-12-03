package com.ancestralcraft.entity.hidra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EscaladoHidraTest {

    @Test
    void enSolitarioNoCambia() {
        assertEquals(1f, EscaladoHidra.cuerpo(1), 1e-6);
        assertEquals(1f, EscaladoHidra.cabeza(1), 1e-6);
        assertEquals(1f, EscaladoHidra.cuerpo(0), 1e-6);
    }

    @Test
    void creceConLosJugadoresHastaElTope() {
        assertEquals(1.6f, EscaladoHidra.cuerpo(2), 1e-6);
        assertEquals(2.8f, EscaladoHidra.cuerpo(4), 1e-6);
        assertEquals(1.9f, EscaladoHidra.cabeza(4), 1e-6);
        assertEquals(4f, EscaladoHidra.cuerpo(6), 1e-6);
        assertEquals(4f, EscaladoHidra.cuerpo(20), 1e-6);
    }
}
