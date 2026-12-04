package com.ancestralcraft.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.hidra.FaseHidra;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.BossEvent;

import java.util.UUID;

/**
 * Barra de vida de la Hidra: tres tramos iguales, uno por fase (azul, morado y rojo, de derecha a izquierda).
 * Al acabar una fase su tramo estalla y queda agrietado.
 */
public final class BarraHidra {

    private static final Identifier TEXTURA = AncestralCraft.id("textures/gui/barra_hidra.png");
    private static final int TEX_ANCHO = 256;
    private static final int TEX_ALTO = 64;
    private static final int ANCHO = 240;
    private static final int ALTO = 18;
    /** La barra normal mide 182 de ancho y empieza 5 px más abajo que las cabezas de esta. */
    private static final int ANCHO_NORMAL = 182;
    private static final int SUBIR = 5;
    // Tramos dentro del marco, y sus rellenos en la textura (rojo, morado, azul).
    private static final int TRAMO_X = 18;
    private static final int TRAMO_Y = 8;
    private static final int TRAMO_PASO = 70;
    private static final int TRAMO_ANCHO = 64;
    private static final int TRAMO_ALTO = 6;
    private static final int RELLENO_V = 20;
    private static final int GRIETAS_V = 44;

    private static final long DESTELLO_MS = 900;

    private static UUID barraVista;
    private static int faseVista;
    private static int tramoRoto = -1;
    private static long rotoEn;

    private BarraHidra() {
    }

    public static boolean es(BossEvent barra) {
        return barra.getName().getContents() instanceof TranslatableContents t
                && t.getKey().equals("entity.ancestralcraft.hidra");
    }

    /** Dibuja la barra donde iría la normal, cuya esquina es (x, y). */
    public static void dibujar(GuiGraphicsExtractor g, int x, int y, BossEvent barra) {
        float vida = barra.getProgress();
        long ahora = Util.getMillis();
        seguirFase(barra.getId(), FaseHidra.de(vida, 1f), ahora);

        int x0 = x + (ANCHO_NORMAL - ANCHO) / 2;
        int y0 = y - SUBIR;
        trozo(g, x0, y0, 0, ANCHO, ALTO);

        for (int i = 0; i < 3; i++) {
            int tx = x0 + TRAMO_X + i * TRAMO_PASO;
            int ty = y0 + TRAMO_Y;
            float queda = FaseHidra.restante(3 - i, vida);
            int w = (int) Math.ceil(queda * TRAMO_ANCHO);
            if (w > 0) {
                trozo(g, tx, ty, RELLENO_V + i * 8, w, TRAMO_ALTO);
                if (i == 0 && faseVista == 3) {                          // la furia late
                    double latido = 0.5 + 0.5 * Math.sin(ahora / 140.0);
                    g.fill(tx, ty, tx + w, ty + TRAMO_ALTO, color((int) (latido * 110), 0xFFB070));
                }
            } else if (i > 0) {
                trozo(g, tx, ty, GRIETAS_V, TRAMO_ANCHO, TRAMO_ALTO);
            }
            if (i == tramoRoto && ahora - rotoEn < DESTELLO_MS) {
                estallido(g, tx, ty, (ahora - rotoEn) / (float) DESTELLO_MS, i == 2 ? 0x58AEF2 : 0xB465EE);
            }
        }
    }

    private static void seguirFase(UUID id, int fase, long ahora) {
        if (!id.equals(barraVista)) {                                    // otra pelea, o se acaba de unir
            barraVista = id;
            tramoRoto = -1;
        } else if (fase > faseVista) {
            tramoRoto = 4 - fase;                                        // el de la fase que termina
            rotoEn = ahora;
        } else if (fase < faseVista) {
            tramoRoto = -1;                                              // se ha curado: el tramo vuelve
        }
        faseVista = fase;
    }

    /** Destello blanco que se apaga y esquirlas que saltan del tramo y caen. */
    private static void estallido(GuiGraphicsExtractor g, int tx, int ty, float t, int tono) {
        if (t < 0.5f) {
            g.fill(tx, ty, tx + TRAMO_ANCHO, ty + TRAMO_ALTO, color((int) (255 * (1 - t * 2)), 0xFFFFFF));
        }
        int alfa = (int) (255 * (1 - t));
        for (int k = 0; k < 16; k++) {
            float vx = ((k * 37) % 17 - 8) * 1.6f;
            float vy = -6 - (k * 23) % 11;
            int px = Math.round(tx + 2 + k * 4 + vx * t);
            int py = Math.round(ty + 2 + vy * t + 34 * t * t);
            int lado = 1 + k % 2;
            g.fill(px, py, px + lado, py + lado, color(alfa, k % 3 == 0 ? 0xFFFFFF : tono));
        }
    }

    private static int color(int alfa, int rgb) {
        return Math.clamp(alfa, 0, 255) << 24 | rgb;
    }

    private static void trozo(GuiGraphicsExtractor g, int x, int y, int v, int ancho, int alto) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURA, x, y, 0f, v, ancho, alto, TEX_ANCHO, TEX_ALTO);
    }
}
