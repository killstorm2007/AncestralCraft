package com.ancestralcraft.entity.hidra;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Dónde está cada cabeza respecto al cuerpo. Las posiciones salen de la pose de reposo del modelo
 * (pose de cisne de blockbench/hidra.bbmodel, calculada con blockbench/hidra_offsets.py), ya a escala x3 y en bloques:
 * x hacia la izquierda de la hidra, y hacia arriba, z hacia delante.
 */
public final class GeometriaHidra {

    /** Por cabeza: centro del cráneo (x, y, z) y extremo del cuello cortado (x, y, z). */
    private static final double[][] REPOSO = {
            {-4.77, 4.95, 1.54, -3.87, 5.26, 1.70},
            {-5.31, 4.80, 5.38, -4.45, 5.09, 5.07},
            {-3.97, 4.85, 8.38, -3.37, 5.20, 7.71},
            {-1.61, 4.61, 9.63, -1.37, 5.02, 8.79},
            {1.61, 4.61, 9.63, 1.37, 5.02, 8.79},
            {3.97, 4.85, 8.38, 3.37, 5.20, 7.71},
            {5.31, 4.80, 5.38, 4.45, 5.09, 5.07},
            {4.77, 4.95, 1.54, 3.87, 5.26, 1.70},
    };

    private GeometriaHidra() {
    }

    /** Centro de la cabeza {@code i} (o de su muñón) en coordenadas del mundo. */
    public static Vec3 posicion(HidraEntity hidra, int i, EstadoCabezas.Estado estado) {
        double[] r = REPOSO[i];
        int o = estado == EstadoCabezas.Estado.VIVA ? 0 : 3;
        Vec3 local = new Vec3(r[o], r[o + 1], r[o + 2]);
        return hidra.position().add(local.yRot(-hidra.yBodyRot * Mth.DEG_TO_RAD));
    }
}
