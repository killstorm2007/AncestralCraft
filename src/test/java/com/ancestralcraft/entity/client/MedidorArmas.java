package com.ancestralcraft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/** Mide, sobre el modelo ya posado, cuánto se mete un arma dentro de las demás piezas (en píxeles de modelo). */
final class MedidorArmas {

    /** Cubo posado: matriz de píxeles locales a píxeles de modelo. */
    record Cubo(String ruta, int indice, Matrix4f matriz, ModelPart.Cube caja) {
    }

    private static final float PASO = 0.5F;

    private MedidorArmas() {
    }

    static List<Cubo> cubos(ModelPart raiz) {
        List<Cubo> lista = new ArrayList<>();
        raiz.visit(new PoseStack(), (pose, ruta, indice, caja) ->
                lista.add(new Cubo(ruta, indice, new Matrix4f().scale(16F).mul(pose.pose()).scale(1F / 16F), caja)));
        return lista;
    }

    /**
     * Profundidad máxima (distancia a la cara más cercana) a la que un punto del arma entra en cada pieza.
     * Las manos, donde se agarra, se excluyen con {@code ignorar}.
     */
    static Map<String, Float> medir(List<Cubo> cubos, String arma, Predicate<Cubo> ignorar) {
        Map<String, Float> peor = new TreeMap<>();
        List<Cubo> manos = cubos.stream().filter(ignorar).toList();
        for (Cubo a : cubos) {
            if (!a.ruta.contains(arma)) continue;
            for (Cubo b : cubos) {
                if (b.ruta.contains(arma) || ignorar.test(b)) continue;
                float p = profundidad(a, b, manos);
                if (p > 0.05F) peor.merge(b.ruta + "#" + b.indice, p, Math::max);
            }
        }
        return peor;
    }

    private static float dentro(Vector3f p, ModelPart.Cube d) {
        return Math.min(Math.min(Math.min(p.x - d.minX, d.maxX - p.x), Math.min(p.y - d.minY, d.maxY - p.y)),
                Math.min(p.z - d.minZ, d.maxZ - p.z));
    }

    private static float profundidad(Cubo a, Cubo b, List<Cubo> manos) {
        Matrix4f m = new Matrix4f(b.matriz).invert().mul(a.matriz);
        List<Matrix4f> aMano = manos.stream().map(q -> new Matrix4f(q.matriz).invert().mul(a.matriz)).toList();
        Vector3f q = new Vector3f();
        ModelPart.Cube c = a.caja;
        ModelPart.Cube d = b.caja;
        Vector3f p = new Vector3f();
        float max = 0;
        int nx = pasos(c.maxX - c.minX), ny = pasos(c.maxY - c.minY), nz = pasos(c.maxZ - c.minZ);
        for (int i = 0; i <= nx; i++) {
            for (int j = 0; j <= ny; j++) {
                for (int k = 0; k <= nz; k++) {
                    p.set(c.minX + (c.maxX - c.minX) * i / nx, c.minY + (c.maxY - c.minY) * j / ny,
                            c.minZ + (c.maxZ - c.minZ) * k / nz);
                    float dentro = dentro(m.transformPosition(p, q), d);
                    if (dentro <= max) continue;
                    boolean oculto = false;
                    for (int h = 0; h < aMano.size() && !oculto; h++) {
                        oculto = dentro(aMano.get(h).transformPosition(p, q), manos.get(h).caja) > -0.5F;
                    }
                    if (!oculto) max = dentro;
                }
            }
        }
        return max;
    }

    private static int pasos(float largo) {
        return Math.max(1, (int) Math.ceil(largo / PASO));
    }

    /** Punto más bajo del arma (y crece hacia abajo; el suelo está en 24). */
    static float masBajo(List<Cubo> cubos, String arma) {
        float y = -100;
        Vector3f p = new Vector3f();
        for (Cubo a : cubos) {
            if (!a.ruta.contains(arma)) continue;
            for (int i = 0; i < 8; i++) {
                p.set((i & 1) == 0 ? a.caja.minX : a.caja.maxX, (i & 2) == 0 ? a.caja.minY : a.caja.maxY,
                        (i & 4) == 0 ? a.caja.minZ : a.caja.maxZ);
                y = Math.max(y, a.matriz.transformPosition(p).y);
            }
        }
        return y;
    }
}
