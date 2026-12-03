package com.ancestralcraft.entity.client;

import com.ancestralcraft.entity.client.model.CaballeroEspectralModel;
import com.ancestralcraft.entity.client.model.FantasmaAmarilloModel;
import com.ancestralcraft.entity.client.model.FantasmaBlancoModel;
import com.ancestralcraft.entity.client.model.FantasmaNegroModel;
import com.ancestralcraft.entity.client.model.FantasmaRojoModel;
import com.ancestralcraft.entity.client.model.GargolaModel;
import com.ancestralcraft.entity.client.model.ParcaModel;
import com.ancestralcraft.entity.client.state.CaballeroEspectralRenderState;
import com.ancestralcraft.entity.client.state.FantasmaNegroRenderState;
import com.ancestralcraft.entity.client.state.GargolaRenderState;
import com.ancestralcraft.entity.client.state.ParcaRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Recorre reposo, marcha y ataque con distintas miradas y comprueba que las armas no atraviesan el cuerpo. */
class ArmasNoAtraviesanTest {

    private static final float TOLERANCIA = 0.6F;          // roce de medio píxel: no se aprecia
    private static final float SUELO = 24.3F;


    @Test
    void parca() throws IOException {
        ParcaModel modelo = new ParcaModel(ParcaModel.createLayer().bakeRoot());
        ParcaRenderState s = new ParcaRenderState();
        // Se ignoran las manos (último cubo de cada antebrazo), que agarran el mango.
        comprobar("parca", modelo, s, "guadana", c -> c.ruta().contains("antebrazo") && c.indice() == 1,
                s.idle, s.ataque, 20, SUELO);
    }

    @Test
    void caballeroYColoso() throws IOException {
        CaballeroEspectralModel modelo = new CaballeroEspectralModel(CaballeroEspectralModel.createLayer().bakeRoot());
        CaballeroEspectralRenderState s = new CaballeroEspectralRenderState();
        comprobar("caballero", modelo, s, "alabarda", c -> c.ruta().contains("brazo_") && c.indice() == 2,
                s.idle, s.ataque, 19, SUELO);
    }

    /** Los fantasmas y la gárgola pegan con las garras: tampoco deben cruzar el torso ni la cabeza. */
    @Test
    void garrasDeFantasmas() throws IOException {
        Map<String, EntityModel<FantasmaNegroRenderState>> modelos = new TreeMap<>();
        modelos.put("rojo", new FantasmaRojoModel(FantasmaRojoModel.createLayer().bakeRoot()));
        modelos.put("negro", new FantasmaNegroModel(FantasmaNegroModel.createLayer().bakeRoot()));
        modelos.put("blanco", new FantasmaBlancoModel(FantasmaBlancoModel.createLayer().bakeRoot()));
        modelos.put("amarillo", new FantasmaAmarilloModel(FantasmaAmarilloModel.createLayer().bakeRoot()));
        for (Map.Entry<String, EntityModel<FantasmaNegroRenderState>> e : modelos.entrySet()) {
            FantasmaNegroRenderState s = new FantasmaNegroRenderState();
            comprobar("fantasma_" + e.getKey(), e.getValue(), s, "antebrazo",
                    c -> c.ruta().contains("brazo") || c.ruta().contains("jiron"), s.idle, s.ataque, 15, 100);
        }
    }

    @Test
    void garrasDeGargola() throws IOException {
        GargolaModel modelo = new GargolaModel(GargolaModel.createLayer().bakeRoot());
        GargolaRenderState s = new GargolaRenderState();
        comprobar("gargola", modelo, s, "brazo", c -> false, s.volar, s.ataque, 12, 100);
    }

    private static <S extends LivingEntityRenderState> void comprobar(
            String nombre, EntityModel<S> modelo, S s, String arma, Predicate<MedidorArmas.Cubo> mano,
            AnimationState idle, AnimationState ataque, int ticksAtaque, float suelo) throws IOException {
        Map<String, String> donde = new TreeMap<>();
        Map<String, Float> peor = new TreeMap<>();
        StringBuilder volcado = new StringBuilder();
        idle.start(0);
        for (float paso : new float[]{0F, 0.5F, 1F}) {
            for (float yaw : new float[]{0F, -50F, 50F}) {
                for (float pitch : new float[]{0F, -30F, 30F}) {
                    for (int modo = 0; modo < 2; modo++) {
                        boolean atacando = modo == 1;
                        int n = atacando ? ticksAtaque * 4 : 120;
                        for (int i = 0; i <= n; i++) {
                            float t = atacando ? 200 + i / 4F : 100 + i * 2.3F;
                            ataque.stop();
                            if (atacando) ataque.start(200);
                            s.ageInTicks = t;
                            s.walkAnimationSpeed = paso;
                            s.walkAnimationPos = t * paso;
                            s.yRot = yaw;
                            s.xRot = pitch;
                            modelo.setupAnim(s);
                            List<MedidorArmas.Cubo> cubos = MedidorArmas.cubos(modelo.root());
                            Map<String, Float> m = MedidorArmas.medir(cubos, arma, mano);
                            float bajo = MedidorArmas.masBajo(cubos, arma);
                            if (bajo > suelo) m.put("SUELO", bajo - suelo + TOLERANCIA);
                            String caso = (atacando ? "ataque " : "normal ") + (atacando ? i / 4F : t) + " paso " + paso
                                    + " yaw " + yaw + " pitch " + pitch;
                            m.forEach((k, v) -> {
                                if (v > peor.getOrDefault(k, 0F)) {
                                    peor.put(k, v);
                                    donde.put(k, caso);
                                }
                            });
                            if (yaw == 0 && pitch == 0 && paso != 0.5F && (atacando ? i % 8 == 0 : i % 30 == 0)) {
                                volcar(volcado, caso, cubos);
                            }
                        }
                    }
                }
            }
        }
        Files.createDirectories(Path.of("build/armas"));
        Files.writeString(Path.of("build/armas/" + nombre + ".txt"), volcado);
        StringBuilder informe = new StringBuilder(nombre + "\n");
        boolean mal = false;
        for (Map.Entry<String, Float> e : peor.entrySet()) {
            informe.append(String.format("  %-60s %.2f px  (%s)%n", e.getKey(), e.getValue(), donde.get(e.getKey())));
            mal |= e.getValue() > TOLERANCIA;
        }
        Files.writeString(Path.of("build/armas/" + nombre + "_informe.txt"), informe);
        assertTrue(!mal, informe.toString());
    }

    /** Una línea por cubo, para poder dibujar el fotograma fuera del juego. */
    private static void volcar(StringBuilder sb, String caso, List<MedidorArmas.Cubo> cubos) {
        sb.append("# ").append(caso).append('\n');
        for (MedidorArmas.Cubo c : cubos) {
            sb.append(c.ruta()).append(' ').append(c.indice());
            for (int col = 0; col < 4; col++) {
                for (int fila = 0; fila < 3; fila++) {
                    sb.append(' ').append(c.matriz().get(col, fila));
                }
            }
            sb.append('\n');
        }
    }
}
