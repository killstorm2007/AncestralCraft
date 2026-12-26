package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;

/**
 * Salida garantizada de los pozos del Limbo. Si un jugador está en un sitio del que no puede
 * salir a pie (y en el Limbo no se puede picar ni construir), las almas tallan en la roca una
 * rampa de escalones de 1 bloque hasta la zona libre más cercana.
 */
public final class LimboRescate {

    /** Radio de la caja analizada alrededor del jugador y margen vertical. */
    private static final int RADIO = 48;
    private static final int MARGEN_Y = 40;
    /** La rampa debe acabar en un punto libre a esta distancia del borde de la caja, como mínimo. */
    private static final int MARGEN_BORDE = 12;
    /** Se considera "atascado" quien pasa este tiempo sin alejarse esta distancia. */
    private static final int TICKS_ATASCADO = 400;
    private static final double DISTANCIA_ATASCADO = 14.0;
    /** Coste extra de tallar un bloque y de poner suelo sobre el vacío. */
    private static final int COSTE_TALLAR = 4;
    private static final int COSTE_SUELO = 12;

    /** Por jugador: {x, z, tick} del punto desde el que se mide si está atascado. */
    private static final Map<UUID, double[]> ANCLA = new HashMap<>();

    private LimboRescate() {
    }

    /**
     * Llamado cada pocos segundos por jugador dentro del Limbo. Solo analiza el terreno si el
     * jugador lleva un rato sin poder alejarse (así no cuesta nada mientras explora).
     */
    public static void revisar(ServerLevel level, ServerPlayer player) {
        long ahora = level.getGameTime();
        double[] ancla = ANCLA.get(player.getUUID());
        if (ancla == null || Math.hypot(player.getX() - ancla[0], player.getZ() - ancla[1]) > DISTANCIA_ATASCADO) {
            ANCLA.put(player.getUUID(), new double[]{player.getX(), player.getZ(), ahora});
            return;
        }
        if (ahora - ancla[2] < TICKS_ATASCADO || !player.onGround() || player.isSpectator() || player.isCreative()
                || enEstructura(player.getX(), player.getZ())) {
            return;
        }
        ancla[2] = ahora;                                         // no repetir hasta dentro de otro rato
        if (asegurarSalida(level, player.blockPosition())) {
            player.sendSystemMessage(Component.translatable("msg.ancestralcraft.rescate"));
        }
    }


    /**
     * Si desde {@code pies} no se puede salir a pie, talla una rampa hacia la zona libre más
     * cercana. Devuelve true si talló algo.
     */
    public static boolean asegurarSalida(ServerLevel level, BlockPos pies) {
        MallaTransito m = new MallaTransito(level, pies.getX(), pies.getZ(), RADIO,
                Math.max(level.getMinY() + 2, pies.getY() - MARGEN_Y),
                Math.min(level.getMaxY() - 3, pies.getY() + MARGEN_Y));
        int inicio = m.nodoEn(pies);
        if (inicio < 0 || m.sale[inicio]) {
            return false;
        }
        List<int[]> camino = buscarCamino(m, m.nodos.get(inicio)[0], m.nodos.get(inicio)[1]);
        if (camino == null) {
            AncestralCraft.LOGGER.warn("Pozo sin salida en {} y sin camino posible para tallar.", pies);
            return false;
        }
        tallar(level, m, camino);
        AncestralCraft.LOGGER.info("Rampa de escape tallada desde {} ({} pasos).", pies, camino.size());
        return true;
    }

    /** Fuera de las estructuras construidas (santuario, fortaleza, túnel, lago y atalaya). */
    static boolean enEstructura(double x, double z) {
        if (Math.abs(x) < 70 && z > -45 && z < LimboSantuarioGenerator.ABISMO_Z + 40) return true;
        double fx = x - LimboSantuarioGenerator.FORTALEZA_X;
        double fz = z - LimboSantuarioGenerator.FORTALEZA_Z;
        if (fx * fx + fz * fz < 150.0 * 150.0) return true;
        if (Math.abs(x) < 24 && z > LimboSantuarioGenerator.FORTALEZA_Z && z < LimboAtalayaGenerator.LAGO_Z) return true;
        double lx = (x - LimboAtalayaGenerator.LAGO_X) / 160.0;
        double lz = (z - LimboAtalayaGenerator.LAGO_Z) / 175.0;
        return lx * lx + lz * lz < 1.0;
    }

    /**
     * Dijkstra sobre posiciones de pie (columna, altura), permitiendo tallar roca y poner suelo,
     * con pasos de como mucho 1 bloque hacia arriba. Termina al llegar a un punto que sale.
     */
    private static List<int[]> buscarCamino(MallaTransito m, int c0, int h0) {
        return buscarCamino(m, c0, h0, nodo -> m.sale[nodo]);
    }

    private static List<int[]> buscarCamino(MallaTransito m, int c0, int h0, java.util.function.IntPredicate meta) {
        int total = m.lado * m.lado * m.alto;
        int[] dist = new int[total];
        int[] previo = new int[total];
        Arrays.fill(dist, Integer.MAX_VALUE);
        int origen = c0 * m.alto + h0;
        dist[origen] = 0;
        previo[origen] = -1;
        // Nunca se talla a través de las estructuras construidas.
        boolean[] protegida = new boolean[m.lado * m.lado];
        for (int c = 0; c < protegida.length; c++) protegida[c] = enEstructura(m.x(c), m.z(c));
        PriorityQueue<long[]> cola = new PriorityQueue<>((a, b) -> Long.compare(a[0], b[0]));
        cola.add(new long[]{0, origen});
        while (!cola.isEmpty()) {
            long[] e = cola.poll();
            int s = (int) e[1];
            if (e[0] > dist[s]) continue;
            int c = s / m.alto;
            int h = s % m.alto;
            Integer nodo = m.indice.get(MallaTransito.clave(c, h));
            if (s != origen && nodo != null && meta.test(nodo) && lejosDelBorde(m, c)) {
                List<int[]> camino = new ArrayList<>();
                for (int t = s; t != -1; t = previo[t]) camino.add(0, new int[]{t / m.alto, t % m.alto});
                return camino;
            }
            for (int nc : m.vecinas(c)) {
                if (nc < 0) continue;
                for (int h2 = h - 1; h2 <= h + 1; h2++) {
                    if (h2 < 1 || h2 + 2 >= m.alto) continue;
                    int extra = costeDePie(m, nc, h2);
                    if (h2 > h && !m.libre[c][h + 2]) extra += COSTE_TALLAR;   // cabeza al saltar
                    if (h2 < h && !m.libre[nc][h + 1]) extra += COSTE_TALLAR;  // cabeza al bajar
                    if (extra > 0 && (protegida[c] || protegida[nc])) continue;
                    int coste = 1 + extra;
                    int t = nc * m.alto + h2;
                    long nd = dist[s] + (long) coste;
                    if (nd < dist[t]) {
                        dist[t] = (int) nd;
                        previo[t] = s;
                        cola.add(new long[]{nd, t});
                    }
                }
            }
        }
        return null;
    }

    /**
     * Une la boca de una galería con las cavernas: busca el paso más barato hacia fuera ({@code lado} = -1 u
     * oeste, 1 este) hasta un sitio desde el que se sigue andando, y lo talla de 3 de ancho. Devuelve dónde sale.
     */
    static BlockPos unirConCaverna(ServerLevel level, BlockPos boca, int lado) {
        int centro = boca.getX() + lado * (RADIO - 8);
        MallaTransito m = new MallaTransito(level, centro, boca.getZ(), RADIO, boca.getY() - MARGEN_Y, boca.getY() + MARGEN_Y);
        List<int[]> camino = buscarCamino(m, m.columna(boca.getX(), boca.getZ()), boca.getY() - m.yMin + 1,
                nodo -> (m.x(m.nodos.get(nodo)[0]) - boca.getX()) * lado > 6 && m.sale[nodo] && m.alcanzable[nodo]);
        if (camino == null) {
            AncestralCraft.LOGGER.warn("Galería de {} sin caverna cerca.", boca);
            return boca;
        }
        BlockState suelo = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int[] paso : camino) {                                   // primero el hueco ancho...
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int h = 0; h <= 3; h++) vaciar(level, m.x(paso[0]) + dx, m.y(paso[1]) + h, m.z(paso[0]) + dz);
                }
            }
        }
        for (int[] paso : camino) {                                   // ...y después el piso, que el hueco pudo comerse
            BlockPos piso = new BlockPos(m.x(paso[0]), m.y(paso[1]) - 1, m.z(paso[0]));
            if (level.getBlockState(piso).getCollisionShape(level, piso).isEmpty()) level.setBlock(piso, suelo, 3);
        }
        int[] fin = camino.get(camino.size() - 1);
        AncestralCraft.LOGGER.info("Galería de {} unida a la caverna en {} pasos.", boca, camino.size());
        return new BlockPos(m.x(fin[0]), m.y(fin[1]), m.z(fin[0]));
    }

    private static boolean lejosDelBorde(MallaTransito m, int c) {
        int i = c / m.lado;
        int k = c % m.lado;
        return Math.min(Math.min(i, k), Math.min(m.lado - 1 - i, m.lado - 1 - k)) >= MARGEN_BORDE;
    }

    private static int costeDePie(MallaTransito m, int c, int h) {
        int coste = 0;
        if (!m.libre[c][h]) coste += COSTE_TALLAR;
        if (!m.libre[c][h + 1]) coste += COSTE_TALLAR;
        if (m.libre[c][h - 1]) coste += COSTE_SUELO;
        return coste;
    }

    private static void tallar(ServerLevel level, MallaTransito m, List<int[]> camino) {
        BlockState suelo = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int p = 0; p < camino.size(); p++) {
            int c = camino.get(p)[0];
            int h = camino.get(p)[1];
            int x = m.x(c);
            int z = m.z(c);
            vaciar(level, x, m.y(h), z);
            vaciar(level, x, m.y(h + 1), z);
            if (m.libre[c][h - 1]) {
                level.setBlock(new BlockPos(x, m.y(h - 1), z), suelo, 3);
            }
            if (p + 1 < camino.size()) {
                int nc = camino.get(p + 1)[0];
                int h2 = camino.get(p + 1)[1];
                if (h2 > h) vaciar(level, x, m.y(h + 2), z);
                if (h2 < h) vaciar(level, m.x(nc), m.y(h + 1), m.z(nc));
            }
            if (p % 2 == 0) {
                level.sendParticles(ParticleTypes.SOUL, x + 0.5, m.y(h) + 0.6, z + 0.5, 6, 0.3, 0.4, 0.3, 0.02);
            }
        }
        LimboMapa.actualizar(level, camino.stream().map(p -> new BlockPos(m.x(p[0]), m.y(p[1]), m.z(p[0]))).toList());
        int[] fin = camino.get(0);
        level.playSound(null, new BlockPos(m.x(fin[0]), m.y(fin[1]), m.z(fin[0])),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.AMBIENT, 1.5F, 0.6F);
    }

    private static void vaciar(ServerLevel level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState actual = level.getBlockState(pos);
        if (!actual.getCollisionShape(level, pos).isEmpty() && level.getBlockEntity(pos) == null) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
