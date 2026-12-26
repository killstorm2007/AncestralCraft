package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mapa a pie de las cavernas que rodean el santuario y la fortaleza. Se lee una vez, poco a poco, al
 * arrancar (en el Limbo nadie pica ni construye) y sobre él se calculan rutas en un hilo aparte: a la
 * salida y a las tumbas. Las rutas evitan el agua, el fuego y las caídas que hacen daño.
 */
public final class LimboMapa {

    private static final int X0 = -176;
    private static final int X1 = 175;
    private static final int Z0 = -64;
    private static final int Z1 = 447;
    private static final int Y0 = 14;
    private static final int ALTO = 144;
    private static final int LARGO_X = X1 - X0 + 1;
    private static final int LARGO_Z = Z1 - Z0 + 1;
    private static final int PALABRAS = 3;                             // 3 long por columna
    private static final int CAIDA_SIN_DANO = 3;
    private static final int CAIDA_MAXIMA = 10;
    private static final int COSTE_CAIDA = 12;
    private static final int COSTE_MAXIMO = 260;
    static final int SIN_RUTA = Integer.MAX_VALUE;

    private static @Nullable ServerLevel nivel;
    private static @Nullable LimboObra obra;
    private static boolean leido;
    private static long[] paso = new long[0];
    private static long[] firme = new long[0];
    private static volatile @Nullable Red red;
    private static volatile int @Nullable [] rutaSalida;
    private static final Map<BlockPos, CompletableFuture<int[]>> OTRAS_RUTAS = new ConcurrentHashMap<>();

    private LimboMapa() {
    }

    /** Dónde se puede estar de pie. No cambia una vez creada, así que se puede leer desde otro hilo. */
    record Red(long[] paso, int[] inicio, short[] altura) {

        boolean libre(int c, int h) {
            return h >= 0 && h < ALTO && (paso[c * PALABRAS + (h >> 6)] >>> (h & 63) & 1) != 0;
        }

        /** Coste de ir andando de (c, h) a la columna vecina (nc, h2), o -1 si no se puede. */
        int coste(int c, int h, int nc, int h2) {
            if (h2 == h + 1) return libre(c, h + 2) ? 2 : -1;
            int caida = h - h2;
            if (caida < 0 || caida > CAIDA_MAXIMA) return -1;
            for (int y = h2; y <= h + 1; y++) {
                if (!libre(nc, y)) return -1;
            }
            return 1 + Math.max(0, caida - CAIDA_SIN_DANO) * COSTE_CAIDA;
        }

        int columnaDe(int nodo) {
            int i = Arrays.binarySearch(inicio, nodo);
            if (i < 0) return -i - 2;
            while (i + 1 < inicio.length && inicio[i + 1] == nodo) i++;   // columnas sin nodos
            return i;
        }

        int nodos() {
            return altura.length;
        }

        BlockPos posicion(int nodo) {
            int c = columnaDe(nodo);
            return new BlockPos(X0 + c / LARGO_Z, Y0 + altura[nodo], Z0 + c % LARGO_Z);
        }

        /** Nodo más cercano a esa posición (hasta 3 bloques de lado y 4 hacia abajo), o -1. */
        int nodoEn(BlockPos pies) {
            for (int r = 0; r <= 3; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        int c = columna(pies.getX() + dx, pies.getZ() + dz);
                        if (c < 0) continue;
                        for (int n = inicio[c + 1] - 1; n >= inicio[c]; n--) {
                            int dy = pies.getY() - Y0 - altura[n];
                            if (dy >= -1 && dy <= 4) return n;
                        }
                    }
                }
            }
            return -1;
        }
    }

    private static int columna(int x, int z) {
        return x < X0 || x > X1 || z < Z0 || z > Z1 ? -1 : (x - X0) * LARGO_Z + z - Z0;
    }

    private static int vecina(int c, int lado) {
        int x = c / LARGO_Z;
        int z = c % LARGO_Z;
        return switch (lado) {
            case 0 -> x + 1 < LARGO_X ? c + LARGO_Z : -1;
            case 1 -> x > 0 ? c - LARGO_Z : -1;
            case 2 -> z + 1 < LARGO_Z ? c + 1 : -1;
            default -> z > 0 ? c - 1 : -1;
        };
    }

    // =========================================================
    // LECTURA
    // =========================================================

    /** Avanza un poco la lectura; true cuando ya no queda nada que leer. */
    static boolean preparar(ServerLevel level) {
        if (level != nivel) {
            nivel = level;
            leido = false;
            red = null;
            rutaSalida = null;
            OTRAS_RUTAS.clear();
            paso = new long[LARGO_X * LARGO_Z * PALABRAS];
            firme = new long[paso.length];
            obra = new LimboObra(level).zona(X0 + 16, Z0 + 16, X1 - 16, Z1 - 16);
            obra.tarea(() -> LimboSalida.abrirSiNecesario(level));
            for (int cx = X0 >> 4; cx <= X1 >> 4; cx++) {
                for (int cz = Z0 >> 4; cz <= Z1 >> 4; cz++) {
                    int fx = cx;
                    int fz = cz;
                    obra.tarea(() -> leerChunk(level, fx, fz));
                }
            }
            obra.tarea(LimboMapa::recalcular);
        }
        if (!leido && obra != null && obra.avanzar()) {
            leido = true;
            obra = null;
        }
        return leido;
    }

    private static void leerChunk(ServerLevel level, int cx, int cz) {
        LevelChunk chunk = level.getChunk(cx, cz);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                leerColumna(level, chunk, pos, (cx << 4) + x, (cz << 4) + z);
            }
        }
    }

    private static void leerColumna(ServerLevel level, LevelChunk chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int c = columna(x, z);
        if (c < 0) return;
        for (int w = 0; w < PALABRAS; w++) {
            paso[c * PALABRAS + w] = 0;
            firme[c * PALABRAS + w] = 0;
        }
        for (int h = 0; h < ALTO; h++) {
            BlockState estado = chunk.getBlockState(pos.set(x, Y0 + h, z));
            long bit = 1L << (h & 63);
            int i = c * PALABRAS + (h >> 6);
            if (estado.isAir()) {
                paso[i] |= bit;
                continue;
            }
            if (!estado.getFluidState().isEmpty() || estado.getBlock() instanceof BaseFireBlock
                    || estado.getBlock() instanceof CampfireBlock) {
                continue;                                             // ni se pisa ni se atraviesa
            }
            VoxelShape forma = estado.getCollisionShape(level, pos);
            if (forma.isEmpty()) {
                paso[i] |= bit;
            } else if (forma.max(Direction.Axis.Y) <= 1.0) {          // vallas y muretes no se pueden subir
                firme[i] |= bit;
            }
        }
    }

    /** Tras tallar una rampa o abrir el pasadizo: relee esas columnas y rehace las rutas. */
    static void actualizar(ServerLevel level, Collection<BlockPos> tocados) {
        if (level != nivel) return;
        if (!leido) {                                                 // aún se está leyendo: al terminar
            if (obra != null) obra.tarea(() -> releer(level, tocados));
            return;
        }
        releer(level, tocados);
    }

    private static void releer(ServerLevel level, Collection<BlockPos> tocados) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (BlockPos p : tocados) {
            leerColumna(level, level.getChunkAt(p), pos, p.getX(), p.getZ());
        }
        recalcular();
    }

    private static void recalcular() {
        ServerLevel level = nivel;
        long[] copiaPaso = paso.clone();
        long[] copiaFirme = firme.clone();
        CompletableFuture.runAsync(() -> {
            Red nueva = enlazar(copiaPaso, copiaFirme);
            List<Integer> metas = new ArrayList<>();
            int r = LimboSantuarioGenerator.RADIO_ABISMO + 4;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    int c = columna(LimboSantuarioGenerator.ABISMO_X + dx, LimboSantuarioGenerator.ABISMO_Z + dz);
                    for (int n = nueva.inicio[c]; n < nueva.inicio[c + 1]; n++) {
                        if (Math.abs(nueva.altura[n] + Y0 - LimboSantuarioGenerator.SUELO_Y - 1) <= 1) metas.add(n);
                    }
                }
            }
            int[] ruta = distancias(nueva, metas);
            if (level == nivel) {                                     // puede haberse cerrado el mundo
                red = nueva;
                rutaSalida = ruta;
                OTRAS_RUTAS.clear();
                AncestralCraft.LOGGER.info("Mapa del Limbo listo: {} sitios, {} con camino a la salida.",
                        nueva.nodos(), Arrays.stream(ruta).filter(d -> d != SIN_RUTA).count());
            }
        }, Util.backgroundExecutor()).exceptionally(e -> {
            AncestralCraft.LOGGER.error("No se pudo calcular el mapa del Limbo.", e);
            return null;
        });
    }

    private static Red enlazar(long[] paso, long[] firme) {
        int columnas = LARGO_X * LARGO_Z;
        int[] inicio = new int[columnas + 1];
        short[] altura = new short[columnas * 2];
        int n = 0;
        for (int c = 0; c < columnas; c++) {
            inicio[c] = n;
            for (int h = 1; h < ALTO - 2; h++) {
                if (bit(firme, c, h - 1) && bit(paso, c, h) && bit(paso, c, h + 1)) {
                    if (n == altura.length) altura = Arrays.copyOf(altura, n * 2);
                    altura[n++] = (short) h;
                }
            }
        }
        inicio[columnas] = n;
        return new Red(paso, inicio, Arrays.copyOf(altura, n));
    }

    private static boolean bit(long[] bits, int c, int h) {
        return (bits[c * PALABRAS + (h >> 6)] >>> (h & 63) & 1) != 0;
    }

    /** Coste de ir desde cada nodo hasta la meta más cercana (Dijkstra hacia atrás). */
    private static int[] distancias(Red red, List<Integer> metas) {
        int[] dist = new int[red.nodos()];
        Arrays.fill(dist, SIN_RUTA);
        LongHeapPriorityQueue cola = new LongHeapPriorityQueue();
        for (int m : metas) {
            dist[m] = 0;
            cola.enqueue(m);
        }
        while (!cola.isEmpty()) {
            long e = cola.dequeueLong();
            int v = (int) e;
            int d = (int) (e >>> 32);
            if (d > dist[v]) continue;
            int cv = red.columnaDe(v);
            for (int lado = 0; lado < 4; lado++) {
                int cu = vecina(cv, lado);
                if (cu < 0) continue;
                for (int u = red.inicio[cu]; u < red.inicio[cu + 1]; u++) {
                    int coste = red.coste(cu, red.altura[u], cv, red.altura[v]);
                    if (coste >= 0 && d + coste < dist[u]) {
                        dist[u] = d + coste;
                        cola.enqueue((long) dist[u] << 32 | u);
                    }
                }
            }
        }
        return dist;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    static boolean listo() {
        return rutaSalida != null;
    }

    static int @Nullable [] rutaSalida() {
        return rutaSalida;
    }

    /** Coste a pie desde ahí hasta la salida, o {@link #SIN_RUTA}. */
    public static int costeSalida(BlockPos pies) {
        Red r = red;
        int[] ruta = rutaSalida;
        if (r == null || ruta == null || ruta.length != r.nodos()) return SIN_RUTA;
        int n = r.nodoEn(pies);
        return n < 0 ? SIN_RUTA : ruta[n];
    }

    /** Ruta hacia otra meta (una tumba), calculada en segundo plano y recordada. Vacía si está fuera del mapa. */
    static CompletableFuture<int[]> rutaHacia(BlockPos meta) {
        Red r = red;
        if (r == null) return CompletableFuture.completedFuture(new int[0]);
        return OTRAS_RUTAS.computeIfAbsent(meta, m -> {
            int n = r.nodoEn(m);
            return n < 0 ? CompletableFuture.completedFuture(new int[0])
                    : CompletableFuture.supplyAsync(() -> distancias(r, List.of(n)), Util.backgroundExecutor());
        });
    }

    /** Adónde guiar para llegar a un sitio: si queda pasado el mapa (el lago, la atalaya), al túnel que lleva allí. */
    static BlockPos metaHacia(BlockPos sitio) {
        return sitio.getZ() > Z1 - 4 && Math.abs(sitio.getX()) < 200
                ? new BlockPos(LimboSantuarioGenerator.POZO_X, LimboSantuarioGenerator.TUNEL_Y, Z1 - 5) : sitio;
    }

    static void olvidarRuta(BlockPos meta) {
        OTRAS_RUTAS.remove(meta);
    }

    /** Los siguientes pasos desde ahí por esa ruta. Lista vacía si no hay camino. */
    static List<BlockPos> camino(int @Nullable [] ruta, BlockPos desde, int pasos) {
        Red r = red;
        if (r == null || ruta == null || ruta.length != r.nodos()) return List.of();
        int n = r.nodoEn(desde);
        if (n < 0 || ruta[n] == SIN_RUTA) return List.of();
        List<BlockPos> camino = new ArrayList<>();
        camino.add(r.posicion(n));
        while (camino.size() < pasos && ruta[n] > 0) {
            int c = r.columnaDe(n);
            int mejor = -1;
            for (int lado = 0; lado < 4; lado++) {
                int nc = vecina(c, lado);
                if (nc < 0) continue;
                for (int v = r.inicio[nc]; v < r.inicio[nc + 1]; v++) {
                    int coste = r.coste(c, r.altura[n], nc, r.altura[v]);
                    if (coste >= 0 && ruta[v] != SIN_RUTA && ruta[v] + coste == ruta[n]) mejor = v;
                }
            }
            if (mejor < 0) break;
            n = mejor;
            camino.add(r.posicion(n));
        }
        return camino;
    }

    /** Un sitio al azar con camino por esa ruta, a esa distancia (en planta) de un punto y fuera de las obras. */
    static @Nullable BlockPos sitioAlAzar(RandomSource random, int @Nullable [] ruta, int cx, int cz, int min, int max) {
        Red r = red;
        if (r == null || ruta == null || ruta.length != r.nodos()) return null;
        for (int intento = 0; intento < 4000; intento++) {
            int n = random.nextInt(r.nodos());
            if (ruta[n] > COSTE_MAXIMO) continue;                     // ni sin camino ni con un rodeo enorme
            BlockPos p = r.posicion(n);
            long dx = p.getX() - cx;
            long dz = p.getZ() - cz;
            long d = dx * dx + dz * dz;
            if (d < (long) min * min || d > (long) max * max || p.getY() < 31
                    || LimboRescate.enEstructura(p.getX(), p.getZ()) || !r.libre(r.columnaDe(n), r.altura[n] + 2)) continue;
            return p;
        }
        return null;
    }
}
