package com.ancestralcraft.entity.hidra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EstadoCabezasTest {

    @Test
    void nuevaTieneOchoVivas() {
        EstadoCabezas e = new EstadoCabezas();
        assertEquals(8, e.vivas());
        assertEquals(0.2f, e.factorDanoCuerpo(), 1e-6);
    }

    @Test
    void danoLetalDejaMunon() {
        EstadoCabezas e = new EstadoCabezas();
        assertTrue(e.danar(0, 60, 200));
        assertEquals(EstadoCabezas.Estado.MUNON, e.estado(0));
        assertEquals(0.3f, e.factorDanoCuerpo(), 1e-6);
    }

    @Test
    void munonSinQuemarRenace() {
        EstadoCabezas e = new EstadoCabezas();
        e.danar(0, 60, 200);
        float curacion = 0;
        for (int t = 0; t < 200; t++) curacion += e.tick();
        assertEquals(40f, curacion, 1e-6);
        assertEquals(EstadoCabezas.Estado.VIVA, e.estado(0));
        assertEquals(60f, e.vida(0), 1e-6);
    }

    @Test
    void munonQuemadoNoRenace() {
        EstadoCabezas e = new EstadoCabezas();
        e.danar(0, 60, 200);
        assertTrue(e.quemar(0));
        for (int t = 0; t < 300; t++) e.tick();
        assertEquals(EstadoCabezas.Estado.QUEMADA, e.estado(0));
        assertEquals(1, e.quemadas());
    }

    @Test
    void quemarCabezaVivaNoHaceNada() {
        assertFalse(new EstadoCabezas().quemar(1));
    }

    @Test
    void sinCabezasFactorUno() {
        EstadoCabezas e = new EstadoCabezas();
        for (int i = 0; i < 8; i++) {
            e.danar(i, 60, 200);
            e.quemar(i);
        }
        assertEquals(1.0f, e.factorDanoCuerpo(), 1e-6);
    }

    @Test
    void bitsIdaYVuelta() {
        EstadoCabezas e = new EstadoCabezas();
        e.danar(2, 60, 200);
        e.danar(5, 60, 200);
        e.quemar(5);
        EstadoCabezas copia = EstadoCabezas.deBits(e.aBits());
        for (int i = 0; i < 8; i++) assertEquals(e.estado(i), copia.estado(i));
    }

    @Test
    void guardarCargar() {
        EstadoCabezas e = new EstadoCabezas();
        e.danar(1, 25, 200);
        e.danar(3, 60, 200);
        for (int t = 0; t < 50; t++) e.tick();
        EstadoCabezas c = EstadoCabezas.cargar(e.guardar());
        assertEquals(35f, c.vida(1), 1e-6);
        assertEquals(EstadoCabezas.Estado.MUNON, c.estado(3));
        float curacion = 0;
        for (int t = 0; t < 149; t++) curacion += c.tick();
        assertEquals(EstadoCabezas.Estado.MUNON, c.estado(3));
        curacion += c.tick();
        assertEquals(EstadoCabezas.Estado.VIVA, c.estado(3));
        assertEquals(40f, curacion, 1e-6);
    }

    @Test
    void fases() {
        assertEquals(1, FaseHidra.de(500, 500));
        assertEquals(1, FaseHidra.de(301, 500));
        assertEquals(2, FaseHidra.de(300, 500));
        assertEquals(2, FaseHidra.de(126, 500));
        assertEquals(3, FaseHidra.de(125, 500));
        assertEquals(3, FaseHidra.de(1, 500));
    }
}
