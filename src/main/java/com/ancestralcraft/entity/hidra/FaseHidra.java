package com.ancestralcraft.entity.hidra;

/** Fase de la pelea según la vida del cuerpo: 1 (> 60 %), 2 (25–60 %), 3 (≤ 25 %). */
public final class FaseHidra {

    private FaseHidra() {
    }

    public static int de(float vida, float vidaMax) {
        float f = vida / vidaMax;
        if (f > 0.60f) return 1;
        if (f > 0.25f) return 2;
        return 3;
    }
}
