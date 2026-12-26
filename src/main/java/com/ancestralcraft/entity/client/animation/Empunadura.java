package com.ancestralcraft.entity.client.animation;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * Armas de asta empuñadas: primero se decide dónde está el arma (un recorrido que no cruza el cuerpo)
 * y después los brazos van a buscarla. Así nunca se separan ni hay que cuadrarlos a mano.
 * Todo está en el espacio del cuerpo, en píxeles: -y arriba, -z al frente.
 */
public final class Empunadura {

    /**
     * Postura del arma en un instante.
     *
     * @param t      segundo de la animación
     * @param centro punto donde se agarra el asta (o, con brazos rígidos, dirección del brazo)
     * @param punta  dirección del asta hacia la hoja
     * @param hoja   hacia dónde mira el filo
     * @param agarre por dónde del asta se agarra: cuanto mayor, más se adelanta el arma
     * @param apoyo  brazos rígidos: cuánto ayuda la otra mano (0 a 1); con codo: separación de cada mano al centro
     */
    public record Postura(float t, Vector3f centro, Vector3f punta, Vector3f hoja, float agarre, float apoyo) {
    }

    private Empunadura() {
    }

    public static Postura postura(double t, double cx, double cy, double cz, double px, double py, double pz,
                                  double hx, double hy, double hz, double agarre, double apoyo) {
        return new Postura((float) t, new Vector3f((float) cx, (float) cy, (float) cz),
                new Vector3f((float) px, (float) py, (float) pz).normalize(),
                new Vector3f((float) hx, (float) hy, (float) hz).normalize(), (float) agarre, (float) apoyo);
    }

    /** Interpola entre posturas con entrada y salida suaves; fuera del recorrido devuelve el extremo. */
    public static Postura en(Postura[] camino, float t) {
        if (t <= camino[0].t) return camino[0];
        for (int i = 1; i < camino.length; i++) {
            Postura b = camino[i];
            if (t > b.t) continue;
            Postura a = camino[i - 1];
            float k = (t - a.t) / (b.t - a.t);
            k = k * k * (3 - 2 * k);
            return new Postura(t, new Vector3f(a.centro).lerp(b.centro, k),
                    new Vector3f(a.punta).lerp(b.punta, k).normalize(),
                    new Vector3f(a.hoja).lerp(b.hoja, k).normalize(),
                    Mth.lerp(k, a.agarre, b.agarre), Mth.lerp(k, a.apoyo, b.apoyo));
        }
        return camino[camino.length - 1];
    }

    /** Orientación con el eje Y local opuesto a {@code punta} y el eje X local hacia {@code hoja}. */
    public static Matrix3f orientacion(Vector3f punta, Vector3f hoja) {
        Vector3f y = new Vector3f(punta).negate().normalize();
        Vector3f x = new Vector3f(hoja).sub(new Vector3f(y).mul(hoja.dot(y))).normalize();
        return new Matrix3f(x, y, new Vector3f(x).cross(y));
    }

    /** Aplica a una pieza una rotación dada como matriz (las piezas giran en orden ZYX). */
    public static void girar(ModelPart pieza, Matrix3f m) {
        Vector3f e = m.getEulerAnglesZYX(new Vector3f());
        pieza.setRotation(e.x, e.y, e.z);
    }

    /** Brazo de dos huesos: lleva la mano a {@code mano} con el codo hacia {@code codo}. */
    public static void brazo(ModelPart brazo, ModelPart antebrazo, float largoBrazo, float largoAntebrazo,
                             Vector3f mano, Vector3f codo) {
        Vector3f hacia = new Vector3f(mano).sub(brazo.x, brazo.y, brazo.z);
        float d = Math.clamp(hacia.length(), Math.abs(largoBrazo - largoAntebrazo) + 0.1F, largoBrazo + largoAntebrazo - 0.05F);
        hacia.normalize();
        Vector3f fuera = new Vector3f(codo).sub(new Vector3f(hacia).mul(codo.dot(hacia))).normalize();
        float a = (largoBrazo * largoBrazo - largoAntebrazo * largoAntebrazo + d * d) / (2 * d);
        float h = Mth.sqrt(Math.max(0F, largoBrazo * largoBrazo - a * a));
        Vector3f dirBrazo = new Vector3f(hacia).mul(a).add(new Vector3f(fuera).mul(h));
        Vector3f dirAntebrazo = new Vector3f(hacia).mul(d).sub(dirBrazo);
        Vector3f lado = new Vector3f(hacia).cross(fuera).normalize();
        if (lado.x < 0) lado.negate();
        Matrix3f rBrazo = orientacion(dirBrazo.negate(), lado);
        Matrix3f rAntebrazo = orientacion(dirAntebrazo.negate(), lado);
        girar(brazo, rBrazo);
        girar(antebrazo, rBrazo.transpose(new Matrix3f()).mul(rAntebrazo));
    }
}
