package com.ancestralcraft.entity.hidra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaseHidraTest {

    @Test
    void cadaTramoSeVaciaJustoAlCambiarDeFase() {
        for (int i = 0; i <= 1000; i++) {
            float vida = i / 1000f;
            int fase = FaseHidra.de(vida, 1f);
            for (int f = 1; f <= 3; f++) {
                float r = FaseHidra.restante(f, vida);
                if (f < fase) assertEquals(0f, r, "vida " + vida + ", tramo " + f);
                if (f > fase) assertEquals(1f, r, "vida " + vida + ", tramo " + f);
                if (f == fase && vida > 0) assertTrue(r > 0, "vida " + vida + ", tramo " + f);
            }
        }
    }

    @Test
    void mitadDeCadaTramo() {
        assertEquals(0.5f, FaseHidra.restante(1, 0.80f), 1e-4f);
        assertEquals(0.5f, FaseHidra.restante(2, 0.425f), 1e-4f);
        assertEquals(0.5f, FaseHidra.restante(3, 0.125f), 1e-4f);
    }
}
