package com.ancestralcraft.entity.hidra;

/** Fase de la pelea según la vida del cuerpo: 1 (> 60 %), 2 (25–60 %), 3 (≤ 25 %). */
public final class FaseHidra {

    private static final float FIN_FASE1 = 0.60f;
    private static final float FIN_FASE2 = 0.25f;

    private FaseHidra() {
    }

    public static int de(float vida, float vidaMax) {
        float f = vida / vidaMax;
        if (f > FIN_FASE1) return 1;
        if (f > FIN_FASE2) return 2;
        return 3;
    }

    /** Cuánto queda (0 a 1) de la parte de vida que corresponde a una fase, con la vida total de 0 a 1. */
    public static float restante(int fase, float vida) {
        float desde = fase == 1 ? FIN_FASE1 : fase == 2 ? FIN_FASE2 : 0f;
        float hasta = fase == 1 ? 1f : fase == 2 ? FIN_FASE1 : FIN_FASE2;
        return Math.clamp((vida - desde) / (hasta - desde), 0f, 1f);
    }
}
