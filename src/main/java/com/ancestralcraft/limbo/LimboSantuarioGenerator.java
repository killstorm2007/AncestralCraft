package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.limbo.util.LimboNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Construye el santuario gótico del Limbo dentro del terreno natural.
 *
 * <p>El terreno (cavernas de deepslate, columnas, estalactitas y velas) lo genera
 * el propio motor por chunks a partir de {@code worldgen/noise_settings/limbo.json}.
 * Esta clase solo talla, una única vez, el recorrido fijo del jugador:</p>
 *
 * <pre>
 *   Arena de llegada (0, 0) ──► Corredor gótico (+Z) ──► Cámara del abismo (salida)
 * </pre>
 */
public final class LimboSantuarioGenerator {

    // =========================================================
    // DISPOSICIÓN (coordenadas absolutas del Limbo)
    // =========================================================

    /** Altura del suelo de todo el santuario. */
    public static final int SUELO_Y = 64;

    // Arena circular de llegada.
    private static final int ARENA_X = 0;
    private static final int ARENA_Z = 0;
    private static final int RADIO_ARENA = 26;
    private static final int GROSOR_MURO_ARENA = 3;
    private static final int ALTURA_MURO_ARENA = 22;
    private static final int ALTURA_BOVEDA_ARENA = 34;

    // Corredor gótico.
    private static final int MEDIO_ANCHO_CORREDOR = 3;
    private static final int ALTURA_CORREDOR = 13;
    private static final int INICIO_CORREDOR_Z = ARENA_Z + RADIO_ARENA;
    private static final int FIN_CORREDOR_Z = INICIO_CORREDOR_Z + 72;

    // Cámara del abismo.
    private static final int RADIO_CAMARA = 24;
    private static final int ALTURA_CAMARA = 30;
    public static final int ABISMO_X = 0;
    public static final int ABISMO_Z = FIN_CORREDOR_Z + RADIO_CAMARA - 2;
    public static final int RADIO_ABISMO = 7;
    private static final int FONDO_ABISMO_Y = 6;

    // Fortaleza gótica al sur de la cámara del abismo.
    private static final int INICIO_CAMINO_SUR_Z = ABISMO_Z + RADIO_CAMARA - 4;
    private static final int FIN_CAMINO_SUR_Z = INICIO_CAMINO_SUR_Z + 38;
    private static final int MEDIO_PATIO = 48;
    private static final int RADIO_CAVERNA_X = 132;
    private static final int RADIO_CAVERNA_Z = 132;
    private static final int ALTURA_CAVERNA = 110;
    public static final int FORTALEZA_X = 0;
    public static final int FORTALEZA_Z = FIN_CAMINO_SUR_Z + RADIO_CAVERNA_Z - 4;
    private static final int ALTURA_MURALLA = 34;
    private static final int ALTURA_TORRE = 48;
    private static final int ALTURA_PISO = 8;
    private static final int RADIO_TORRE = 8;
    // Lago bajo la fortaleza (fracción del radio de la caverna que ocupa el agua).
    private static final double LIMITE_LAGO = 0.82;
    // El agua queda 9 bloques por debajo de los puentes.
    static final int NIVEL_LAGO = SUELO_Y - 9;
    static final int FONDO_LAGO = SUELO_Y - 18;
    // Puentes estilo fortaleza del Nether.
    private static final int MEDIO_ANCHO_PUENTE = 3;
    private static final int DISTANCIA_TORRE_LAGO = 96;
    private static final int RADIO_TORRE_LAGO = 9;
    private static final int ALTURA_TORRE_LAGO = 56;
    private static final int RAMAL_DZ = -MEDIO_PATIO - 34;
    private static final ResourceKey<LootTable> BOTIN_TORRE = ResourceKey.create(
            Registries.LOOT_TABLE, AncestralCraft.id("chests/limbo_fortaleza"));
    // Gran salón (relativo al centro de la fortaleza).
    private static final int SALON_MEDIO_ANCHO = 15;
    private static final int SALON_INICIO_DZ = -10;
    private static final int SALON_FIN_DZ = 30;
    private static final int ALTURA_SALON = 28;

    /** Por debajo de esta altura dentro del abismo el jugador escapa del Limbo. */
    public static final int ALTURA_ESCAPE = SUELO_Y - 28;

    /** Punto de llegada: lado norte de la arena, mirando hacia el corredor. */
    public static final BlockPos PUNTO_LLEGADA = new BlockPos(ARENA_X, SUELO_Y + 1, ARENA_Z - 14);

    /** Bloque marcador: indica que el santuario ya fue construido. */
    private static final BlockPos MARCADOR = new BlockPos(ARENA_X, SUELO_Y - 6, ARENA_Z);

    // Sin actualizaciones de vecinos: evita que velas o linternas se caigan mientras se construye.
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    static final BlockState AIRE = Blocks.AIR.defaultBlockState();
    static final BlockState AGUA = Blocks.WATER.defaultBlockState();
    private static final BlockState VIDRIO_ROSA = Blocks.STAINED_GLASS.pink().defaultBlockState();
    private static final BlockState LUZ_ROSA = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();

    /** Largo de los túneles laterales que salen de la arena hacia las cavernas. */
    private static final int LARGO_TUNEL = 36;
    /** Distancia de la arena a la boca de sus túneles laterales. */
    static final int BOCA_ARENA = RADIO_ARENA + 1 + LARGO_TUNEL;

    // La Parca suelta al jugador en las cavernas, a esta distancia del abismo (la salida).
    private static final int DESTIERRO_MIN = 60;
    private static final int DESTIERRO_MAX = 140;

    private static WeakReference<ServerLevel> ultimoNivelVerificado = new WeakReference<>(null);

    /** Construcción en marcha, si la hay. */
    private static LimboObra obra;

    private LimboSantuarioGenerator() {
    }

    // =========================================================
    // ENTRADA PÚBLICA
    // =========================================================

    /**
     * Construye el santuario poco a poco si falta, y pone al día los Limbos ya construidos.
     * Se llama cada tick; devuelve true cuando el Limbo está listo para recibir jugadores.
     */
    public static boolean prepararSiNecesario(ServerLevel level) {
        if (level == ultimoNivelVerificado.get()) {
            return true;
        }
        if (obra == null || obra.nivel() != level) {           // otro mundo: la obra anterior ya no vale
            obra = new LimboObra(level);
            if (!level.getBlockState(MARCADOR).is(Blocks.REINFORCED_DEEPSLATE)) {
                planificar(level, level.getSeed() ^ 0x4C494D424FL);
            } else {
                obra.zona(FORTALEZA_X - MEDIO_PATIO - 40, FORTALEZA_Z - MEDIO_PATIO - 40,
                        FORTALEZA_X + MEDIO_PATIO + 40, FORTALEZA_Z + MEDIO_PATIO + 40);
            }
            obra.tarea(() -> LimboDecoracion.decorarSiNecesario(level));      // también mejora los Limbos ya construidos
            obra.tarea(() -> LimboInteriores.decorarSiNecesario(level));
        }
        if (!obra.avanzar()) {
            return false;
        }
        obra = null;
        ultimoNivelVerificado = new WeakReference<>(level);
        return true;
    }

    /** El santuario ya está construido y decorado en este mundo. */
    public static boolean listo(ServerLevel level) {
        return level == ultimoNivelVerificado.get();
    }

    /** Reparte la construcción en tareas. Comparten el azar, así que el orden decide el resultado. */
    private static void planificar(ServerLevel level, long semilla) {
        RandomSource random = RandomSource.create(semilla);
        LimboNoise ruido = new LimboNoise(semilla);
        int lado = RADIO_ARENA + GROSOR_MURO_ARENA + LARGO_TUNEL;
        obra.zona(ARENA_X - lado, ARENA_Z - RADIO_ARENA - GROSOR_MURO_ARENA, ARENA_X + lado, INICIO_CORREDOR_Z);
        obra.zona(ABISMO_X - RADIO_CAMARA - 8, INICIO_CORREDOR_Z, ABISMO_X + RADIO_CAMARA + 8, FIN_CAMINO_SUR_Z);
        obra.zona(FORTALEZA_X - RADIO_CAVERNA_X - 6, FORTALEZA_Z - RADIO_CAVERNA_Z - 6,
                FORTALEZA_X + RADIO_CAVERNA_X + 6, FORTALEZA_Z + RADIO_CAVERNA_Z + 6);
        AncestralCraft.LOGGER.info("Construyendo el santuario del Limbo en segundo plano...");

        obra.tarea(() -> construirArena(level, random));
        obra.tarea(() -> construirSalidasLaterales(level, random, ruido));
        obra.tarea(() -> construirCorredor(level, random));
        obra.tarea(() -> construirCamaraAbismo(level, random, ruido));
        planificarFortaleza(level, random, ruido);
        // El corredor sur se construye después: la caverna de la fortaleza lo borraría.
        obra.tarea(() -> construirCorredor(level, random, INICIO_CAMINO_SUR_Z, FIN_CAMINO_SUR_Z, false));
        obra.tarea(() -> {
            marcarEntradasRosas(level);
            level.setBlock(MARCADOR, Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), FLAGS);
            AncestralCraft.LOGGER.info("Santuario del Limbo construido (llegada en {}).", PUNTO_LLEGADA);
        });
    }

    // =========================================================
    // ARENA DE LLEGADA
    // =========================================================

    private static void construirArena(ServerLevel level, RandomSource random) {
        int radioExterior = RADIO_ARENA + GROSOR_MURO_ARENA;

        for (int dx = -radioExterior; dx <= radioExterior; dx++) {
            for (int dz = -radioExterior; dz <= radioExterior; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radioExterior + 0.5) continue;

                int x = ARENA_X + dx;
                int z = ARENA_Z + dz;

                // Bóveda: aire con forma de cúpula para que la arena quede abierta a la caverna.
                double t = Math.min(1.0, d / (radioExterior + 0.5));
                int alturaBoveda = (int) Math.round(ALTURA_BOVEDA_ARENA * Math.sqrt(1.0 - t * t)) + 4;
                for (int h = 1; h <= alturaBoveda; h++) {
                    poner(level, x, SUELO_Y + h, z, AIRE);
                }

                cimentar(level, x, z, random);

                if (d <= RADIO_ARENA) {
                    poner(level, x, SUELO_Y, z, sueloArena(d, dx, dz, random));
                } else {
                    // Muro grueso con almenas.
                    poner(level, x, SUELO_Y, z, muro(random));
                    for (int h = 1; h <= ALTURA_MURO_ARENA; h++) {
                        poner(level, x, SUELO_Y + h, z, muro(random));
                    }
                    if (((dx + dz) & 1) == 0) {
                        poner(level, x, SUELO_Y + ALTURA_MURO_ARENA + 1, z, muro(random));
                    }
                }
            }
        }

        construirGradasArena(level, random);
        construirPilastrasArena(level, random);

        // Accesos: sur (corredor), este y oeste (cavernas).
        abrirPuerta(level, ARENA_X, ARENA_Z + RADIO_ARENA, true, MEDIO_ANCHO_CORREDOR, 11);
        abrirPuerta(level, ARENA_X + RADIO_ARENA, ARENA_Z, false, 2, 8);
        abrirPuerta(level, ARENA_X - RADIO_ARENA, ARENA_Z, false, 2, 8);

        // Sello central.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 2) {
                    poner(level, ARENA_X + dx, SUELO_Y, ARENA_Z + dz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                }
            }
        }
        poner(level, ARENA_X, SUELO_Y, ARENA_Z, Blocks.CRYING_OBSIDIAN.defaultBlockState());

        // Asegura que el punto de llegada esté despejado.
        for (int h = 0; h <= 2; h++) {
            poner(level, PUNTO_LLEGADA.getX(), PUNTO_LLEGADA.getY() + h, PUNTO_LLEGADA.getZ(), AIRE);
        }
    }

    private static BlockState sueloArena(double distancia, int dx, int dz, RandomSource random) {
        int anillo = (int) Math.round(distancia);
        if (anillo == 8 || anillo == 16) {
            return Blocks.DEEPSLATE_TILES.defaultBlockState();
        }
        if (anillo == 17 && ((dx ^ dz) & 3) == 0) {
            return Blocks.CHISELED_DEEPSLATE.defaultBlockState();
        }
        return suelo(random);
    }

    /** Tres niveles de gradas pegados al muro interior. */
    private static void construirGradasArena(ServerLevel level, RandomSource random) {
        for (int dx = -RADIO_ARENA; dx <= RADIO_ARENA; dx++) {
            for (int dz = -RADIO_ARENA; dz <= RADIO_ARENA; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > RADIO_ARENA || d < RADIO_ARENA - 3) continue;

                int nivel = (int) Math.ceil(d - (RADIO_ARENA - 3)); // 1..3
                for (int h = 1; h <= nivel; h++) {
                    poner(level, ARENA_X + dx, SUELO_Y + h, ARENA_Z + dz,
                            h == nivel ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : muro(random));
                }

                // Velas sobre las gradas.
                if (nivel == 1 && random.nextInt(9) == 0) {
                    poner(level, ARENA_X + dx, SUELO_Y + 2, ARENA_Z + dz, vela(random));
                }
            }
        }
    }

    private static void construirPilastrasArena(ServerLevel level, RandomSource random) {
        for (int angulo = 0; angulo < 360; angulo += 20) {
            double rad = Math.toRadians(angulo);
            int px = ARENA_X + (int) Math.round((RADIO_ARENA - 1) * Math.cos(rad));
            int pz = ARENA_Z + (int) Math.round((RADIO_ARENA - 1) * Math.sin(rad));

            for (int h = 1; h <= ALTURA_MURO_ARENA; h++) {
                BlockState bloque = h % 6 == 0
                        ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                        : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                poner(level, px, SUELO_Y + h, pz, bloque);
            }

            // Linterna de almas colgando de cada pilastra, hacia el centro.
            int lx = ARENA_X + (int) Math.round((RADIO_ARENA - 2) * Math.cos(rad));
            int lz = ARENA_Z + (int) Math.round((RADIO_ARENA - 2) * Math.sin(rad));
            poner(level, lx, SUELO_Y + 9, lz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            poner(level, lx, SUELO_Y + 8, lz, linterna());
        }
    }

    // =========================================================
    // TÚNELES HACIA LAS CAVERNAS (ESTE Y OESTE)
    // =========================================================

    private static void construirSalidasLaterales(ServerLevel level, RandomSource random, LimboNoise ruido) {
        for (int lado : new int[]{-1, 1}) {
            for (int paso = 0; paso <= LARGO_TUNEL; paso++) {
                int x = ARENA_X + lado * (RADIO_ARENA + 1 + paso);
                double radio = 3.0 + paso * 0.08 + ruido.getNoise2D(paso * 0.2, lado * 7.0) * 1.2;

                for (int dz = -6; dz <= 6; dz++) {
                    for (int dy = 0; dy <= 9; dy++) {
                        double ex = dz / radio;
                        double ey = (dy - 3.5) / (radio + 1.5);
                        if (ex * ex + ey * ey > 1.0) continue;
                        poner(level, x, SUELO_Y + 1 + dy, ARENA_Z + dz, AIRE);
                    }
                    if (Math.abs(dz) <= radio) {
                        poner(level, x, SUELO_Y, ARENA_Z + dz, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                    }
                }
            }
        }
    }

    // =========================================================
    // CORREDOR GÓTICO
    // =========================================================

    private static void construirCorredor(ServerLevel level, RandomSource random) {
        construirCorredor(level, random, INICIO_CORREDOR_Z, FIN_CORREDOR_Z, true);
    }

    /**
     * Corredor gótico recto a lo largo de +Z.
     *
     * @param caminoRosa si es true, marca el suelo con luz rosa (ruta hacia la salida).
     */
    private static void construirCorredor(ServerLevel level, RandomSource random,
                                          int inicioZ, int finZ, boolean caminoRosa) {
        int paredInterior = MEDIO_ANCHO_CORREDOR + 1;
        int paredExterior = MEDIO_ANCHO_CORREDOR + 2;

        for (int z = inicioZ - 1; z <= finZ; z++) {
            int tramo = z - inicioZ;
            boolean pilastra = Math.floorMod(tramo, 6) == 0;

            for (int dx = -paredExterior - 1; dx <= paredExterior + 1; dx++) {
                int x = ARENA_X + dx;
                int adx = Math.abs(dx);

                cimentar(level, x, z, random);

                if (adx <= MEDIO_ANCHO_CORREDOR) {
                    // Suelo: bordes cincelados, centro de baldosas.
                    BlockState piso = adx == MEDIO_ANCHO_CORREDOR
                            ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                            : (adx == 0 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : suelo(random));
                    if (adx == MEDIO_ANCHO_CORREDOR && pilastra) {
                        piso = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
                    }
                    poner(level, x, SUELO_Y, z, piso);
                    for (int h = 1; h < ALTURA_CORREDOR; h++) {
                        poner(level, x, SUELO_Y + h, z, AIRE);
                    }
                    poner(level, x, SUELO_Y + ALTURA_CORREDOR, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                } else if (adx <= paredExterior) {
                    // Muros dobles altos.
                    poner(level, x, SUELO_Y, z, muro(random));
                    for (int h = 1; h <= ALTURA_CORREDOR + 2; h++) {
                        BlockState bloque = adx == paredInterior && pilastra
                                ? (h % 5 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                              : Blocks.DEEPSLATE_BRICKS.defaultBlockState())
                                : muro(random);
                        poner(level, x, SUELO_Y + h, z, bloque);
                    }
                } else {
                    // Contrafuerte exterior en cada pilastra.
                    if (pilastra) {
                        for (int h = 0; h <= ALTURA_CORREDOR - 3; h++) {
                            poner(level, x, SUELO_Y + h, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        }
                    }
                }
            }

            // Bóveda escalonada sobre el techo plano.
            for (int dx = -MEDIO_ANCHO_CORREDOR + 1; dx <= MEDIO_ANCHO_CORREDOR - 1; dx++) {
                poner(level, ARENA_X + dx, SUELO_Y + ALTURA_CORREDOR + 1, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
            }

            if (pilastra && tramo > 0) {
                // Camino de luz rosa en el suelo que señala hacia la salida.
                if (caminoRosa) {
                    poner(level, ARENA_X, SUELO_Y, z, LUZ_ROSA);
                }
                // Linterna central y hogueras de almas a los lados.
                poner(level, ARENA_X, SUELO_Y + ALTURA_CORREDOR - 1, z, linterna());
                int lado = (tramo / 6) % 2 == 0 ? -1 : 1;
                poner(level, ARENA_X + lado * MEDIO_ANCHO_CORREDOR, SUELO_Y + 1, z,
                        Blocks.SOUL_CAMPFIRE.defaultBlockState());
            } else if (random.nextInt(7) == 0) {
                int dx = random.nextBoolean() ? -MEDIO_ANCHO_CORREDOR : MEDIO_ANCHO_CORREDOR;
                poner(level, ARENA_X + dx, SUELO_Y + 1, z, vela(random));
            }
        }
    }

    // =========================================================
    // CÁMARA DEL ABISMO (SALIDA)
    // =========================================================

    private static void construirCamaraAbismo(ServerLevel level, RandomSource random, LimboNoise ruido) {
        int alcance = RADIO_CAMARA + 6;

        for (int dx = -alcance; dx <= alcance; dx++) {
            for (int dz = -alcance; dz <= alcance; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double borde = RADIO_CAMARA + ruido.getFractalNoise2D(dx * 0.09, dz * 0.09, 2, 0.5, 2.0) * 5.0;
                if (d > borde) continue;

                int x = ABISMO_X + dx;
                int z = ABISMO_Z + dz;

                // Bóveda irregular.
                double t = Math.min(1.0, d / (borde + 0.5));
                int alturaBoveda = (int) Math.round(ALTURA_CAMARA * Math.sqrt(1.0 - t * t))
                        + (int) (ruido.getNoise2D(dx * 0.15 + 50, dz * 0.15) * 3);
                for (int h = 1; h <= Math.max(4, alturaBoveda); h++) {
                    poner(level, x, SUELO_Y + h, z, AIRE);
                }

                double radioHueco = RADIO_ABISMO + ruido.getNoise2D(dx * 0.3 + 100, dz * 0.3) * 1.5;

                if (d <= radioHueco) {
                    // El abismo: un pozo negro que atraviesa el mundo.
                    for (int y = FONDO_ABISMO_Y; y <= SUELO_Y; y++) {
                        poner(level, x, y, z, AIRE);
                    }
                    continue;
                }

                cimentar(level, x, z, random);

                // Borde roto alrededor del pozo.
                if (d <= radioHueco + 2.5 && random.nextInt(4) == 0) {
                    poner(level, x, SUELO_Y, z, AIRE);
                    poner(level, x, SUELO_Y - 1, z, Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState());
                    continue;
                }
                if (d <= radioHueco + 1.5 && random.nextInt(5) == 0) {
                    poner(level, x, SUELO_Y, z, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                    continue;
                }

                // Suelo de baldosas que se desmorona hacia los bordes.
                BlockState piso;
                double desgaste = (d - radioHueco) / Math.max(1.0, borde - radioHueco);
                int tirada = random.nextInt(100);
                if (tirada < 18 + desgaste * 30) {
                    piso = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                } else if (tirada < 40 + desgaste * 20) {
                    piso = Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
                } else if (tirada < 55) {
                    piso = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                } else {
                    piso = Blocks.DEEPSLATE_TILES.defaultBlockState();
                }
                poner(level, x, SUELO_Y, z, piso);

                // Escombros y velas.
                int roll = random.nextInt(140);
                if (roll < 3) {
                    poner(level, x, SUELO_Y + 1, z, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                } else if (roll < 6 && d > radioHueco + 3) {
                    poner(level, x, SUELO_Y + 1, z, vela(random));
                } else if (roll == 6 && d > radioHueco + 3) {
                    poner(level, x, SUELO_Y + 1, z, Blocks.SKELETON_SKULL.defaultBlockState());
                }
            }
        }

        // Fondo del pozo: lecho de roca para que nada caiga al vacío real.
        for (int dx = -RADIO_ABISMO - 3; dx <= RADIO_ABISMO + 3; dx++) {
            for (int dz = -RADIO_ABISMO - 3; dz <= RADIO_ABISMO + 3; dz++) {
                for (int y = 1; y < FONDO_ABISMO_Y; y++) {
                    poner(level, ABISMO_X + dx, y, ABISMO_Z + dz, Blocks.BEDROCK.defaultBlockState());
                }
            }
        }

        // Unión con el corredor.
        for (int z = FIN_CORREDOR_Z; z <= ABISMO_Z - RADIO_CAMARA + 6; z++) {
            for (int dx = -MEDIO_ANCHO_CORREDOR; dx <= MEDIO_ANCHO_CORREDOR; dx++) {
                for (int h = 1; h < ALTURA_CORREDOR; h++) {
                    poner(level, ABISMO_X + dx, SUELO_Y + h, z, AIRE);
                }
                if (level.getBlockState(new BlockPos(ABISMO_X + dx, SUELO_Y, z)).isAir()) {
                    poner(level, ABISMO_X + dx, SUELO_Y, z, suelo(random));
                }
            }
        }
    }

    // =========================================================
    // FORTALEZA GÓTICA
    // =========================================================

    private static void planificarFortaleza(ServerLevel level, RandomSource random, LimboNoise ruido) {
        for (int dx = -RADIO_CAVERNA_X - 6; dx <= RADIO_CAVERNA_X + 6; dx++) {
            final int fdx = dx;
            obra.tarea(() -> tallarCavernaFortaleza(level, random, ruido, fdx));
        }
        obra.tarea(() -> construirPatio(level, random));
        obra.tarea(() -> construirMuralla(level, random));
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                obra.tarea(() -> construirTorre(level, random, FORTALEZA_X + sx * MEDIO_PATIO, FORTALEZA_Z + sz * MEDIO_PATIO,
                        RADIO_TORRE, ALTURA_TORRE));
            }
        }
        obra.tarea(() -> construirPuentesYTorresDelLago(level, random));
        obra.tarea(() -> construirPuertaFortaleza(level, random));
        obra.tarea(() -> construirGranSalon(level, random));
        obra.tarea(() -> construirPalacio(level, random));
        obra.tarea(() -> construirBastiones(level, random));
        obra.tarea(() -> construirMatacanes(level));
        obra.tarea(() -> reforzarPuerta(level, random));
        obra.tarea(() -> construirTorreHomenaje(level, random));
        obra.tarea(() -> construirEstatuas(level, random));
        obra.tarea(() -> decorarPatio(level, random));
        obra.tarea(() -> decorarLagoYPatio(level, random));
        obra.tarea(() -> colgarCandelabros(level));

        obra.tarea(() -> AncestralCraft.LOGGER.info("Fortaleza del Limbo construida en ({}, {}, {}).",
                FORTALEZA_X, SUELO_Y, FORTALEZA_Z));
    }

    /** Una franja de la caverna gigante y abovedada donde se asienta la fortaleza. */
    private static void tallarCavernaFortaleza(ServerLevel level, RandomSource random, LimboNoise ruido, int dx) {
        for (int dz = -RADIO_CAVERNA_Z - 6; dz <= RADIO_CAVERNA_Z + 6; dz++) {
            double ex = dx / (double) RADIO_CAVERNA_X;
            double ez = dz / (double) RADIO_CAVERNA_Z;
            double e = ex * ex + ez * ez
                    + ruido.getFractalNoise2D(dx * 0.05 + 300, dz * 0.05, 2, 0.5, 2.0) * 0.12;
            if (e > 1.0) continue;

            int x = FORTALEZA_X + dx;
            int z = FORTALEZA_Z + dz;
            int altura = (int) Math.round(ALTURA_CAVERNA * Math.sqrt(Math.max(0.0, 1.0 - e * e)))
                    + (int) (ruido.getNoise2D(dx * 0.1 + 500, dz * 0.1) * 4);

            for (int h = 1; h <= Math.max(3, altura); h++) {
                poner(level, x, SUELO_Y + h, z, AIRE);
            }
            if (e < LIMITE_LAGO) {
                // Lecho sellado de dos bloques para que el agua no se escape a cuevas inferiores.
                int fondo = FONDO_LAGO + (int) (ruido.getNoise2D(dx * 0.08 + 900, dz * 0.08) * 2);
                poner(level, x, fondo - 1, z, roca(random));
                poner(level, x, fondo, z, random.nextInt(3) == 0
                        ? Blocks.TUFF.defaultBlockState() : roca(random));
                for (int y = fondo + 1; y <= NIVEL_LAGO; y++) {
                    poner(level, x, y, z, AGUA);
                }
                for (int y = NIVEL_LAGO + 1; y <= SUELO_Y; y++) {
                    poner(level, x, y, z, AIRE);
                }
            } else {
                // Orilla maciza: contiene el lago por los lados.
                for (int y = FONDO_LAGO - 3; y < SUELO_Y; y++) {
                    poner(level, x, y, z, roca(random));
                }
                poner(level, x, SUELO_Y, z, random.nextInt(5) == 0
                        ? Blocks.DEEPSLATE.defaultBlockState()
                        : Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                if (random.nextInt(200) == 0) {
                    poner(level, x, SUELO_Y + 1, z, vela(random));
                }
            }
        }
    }

    private static void construirPatio(ServerLevel level, RandomSource random) {
        for (int dx = -MEDIO_PATIO; dx <= MEDIO_PATIO; dx++) {
            for (int dz = -MEDIO_PATIO; dz <= MEDIO_PATIO; dz++) {
                BlockState piso;
                if (Math.abs(dx) <= 2) {
                    piso = Blocks.DEEPSLATE_TILES.defaultBlockState();          // calzada central
                } else if (Math.floorMod(dx, 8) == 0 || Math.floorMod(dz, 8) == 0) {
                    piso = Blocks.CHISELED_DEEPSLATE.defaultBlockState();      // retícula
                } else {
                    piso = suelo(random);
                }
                cimentar(level, FORTALEZA_X + dx, FORTALEZA_Z + dz, random);
                poner(level, FORTALEZA_X + dx, SUELO_Y, FORTALEZA_Z + dz, piso);
            }
        }
    }

    /** Muralla cuadrada de 3 bloques de grosor, almenada, con saeteras y paseo de ronda. */
    private static void construirMuralla(ServerLevel level, RandomSource random) {
        for (int dx = -MEDIO_PATIO; dx <= MEDIO_PATIO; dx++) {
            for (int dz = -MEDIO_PATIO; dz <= MEDIO_PATIO; dz++) {
                int borde = Math.max(Math.abs(dx), Math.abs(dz));
                if (borde < MEDIO_PATIO - 2) continue;

                int x = FORTALEZA_X + dx;
                int z = FORTALEZA_Z + dz;
                int a = Math.abs(dx) > Math.abs(dz) ? dz : dx; // posición a lo largo del muro
                boolean saetera = Math.floorMod(a, 8) == 4;

                poner(level, x, SUELO_Y, z, muro(random));
                for (int h = 1; h <= ALTURA_MURALLA; h++) {
                    boolean hueco = saetera && h >= 10 && h <= 14;
                    poner(level, x, SUELO_Y + h, z, hueco ? AIRE : muro(random));
                }
                // Almenas en el borde exterior.
                if (borde == MEDIO_PATIO && Math.floorMod(a, 2) == 0) {
                    poner(level, x, SUELO_Y + ALTURA_MURALLA + 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                // Linternas sobre el paseo de ronda.
                if (borde == MEDIO_PATIO - 2 && Math.floorMod(a, 8) == 0) {
                    poner(level, x, SUELO_Y + ALTURA_MURALLA + 1, z, Blocks.SOUL_LANTERN.defaultBlockState());
                }
            }
        }
        // Contrafuertes exteriores.
        for (int a = -MEDIO_PATIO + 8; a <= MEDIO_PATIO - 8; a += 8) {
            for (int[] lado : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                if (Math.abs(a) <= 12) continue; // deja libres las puertas de cada lado
                for (int salida = 1; salida <= 2; salida++) {
                    int x = FORTALEZA_X + (lado[0] != 0 ? lado[0] * (MEDIO_PATIO + salida) : a);
                    int z = FORTALEZA_Z + (lado[1] != 0 ? lado[1] * (MEDIO_PATIO + salida) : a);
                    cimentar(level, x, z, random);
                    for (int h = 0; h <= ALTURA_MURALLA - 4 - salida * 4; h++) {
                        poner(level, x, SUELO_Y + h, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
        }
    }

    /**
     * Torre circular hueca de varios pisos (uno cada {@link #ALTURA_PISO} bloques), unidos por
     * tramos de escalera en zigzag, con cofres en cada piso, puertas a los cuatro lados y corona almenada.
     * {@code alto} debe ser múltiplo de {@link #ALTURA_PISO}.
     */
    private static void construirTorre(ServerLevel level, RandomSource random, int cx, int cz, int radio, int alto) {
        BlockState pisoTorre = Blocks.DEEPSLATE_TILES.defaultBlockState();
        for (int dx = -radio; dx <= radio; dx++) {
            for (int dz = -radio; dz <= radio; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radio + 0.5) continue;
                int x = cx + dx;
                int z = cz + dz;
                cimentar(level, x, z, random);
                boolean pared = d > radio - 1.5;
                poner(level, x, SUELO_Y, z, pared ? muro(random) : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                for (int h = 1; h < alto; h++) {
                    boolean ventana = pared && h % ALTURA_PISO >= 3 && h % ALTURA_PISO <= 5
                            && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz));
                    BlockState b;
                    if (!pared) {
                        b = h % ALTURA_PISO == 0 ? pisoTorre : AIRE;
                    } else if (ventana) {
                        b = Blocks.STAINED_GLASS.purple().defaultBlockState();
                    } else {
                        b = h % ALTURA_PISO == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : muro(random);
                    }
                    poner(level, x, SUELO_Y + h, z, b);
                }
                // Corona: piso superior y almenas.
                poner(level, x, SUELO_Y + alto, z, pared ? muro(random) : pisoTorre);
                if (pared && ((dx + dz) & 1) == 0) {
                    poner(level, x, SUELO_Y + alto + 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }

        // Puertas en los cuatro lados.
        for (int prof = 0; prof <= radio + 3; prof++) {
            for (int g = -1; g <= 1; g++) {
                for (int h = 1; h <= 4; h++) {
                    poner(level, cx + prof, SUELO_Y + h, cz + g, AIRE);
                    poner(level, cx - prof, SUELO_Y + h, cz + g, AIRE);
                    poner(level, cx + g, SUELO_Y + h, cz + prof, AIRE);
                    poner(level, cx + g, SUELO_Y + h, cz - prof, AIRE);
                }
            }
        }

        // Columna central con una linterna colgando bajo cada piso.
        for (int h = 1; h < alto; h++) {
            if (h % ALTURA_PISO != 0) {
                poner(level, cx, SUELO_Y + h, cz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
            if (h % ALTURA_PISO == ALTURA_PISO - 1) {
                poner(level, cx + 1, SUELO_Y + h, cz, linterna());
            }
        }

        // Tramos de escalera de 3 de ancho: en los pisos pares suben hacia +X por las filas dz=+3..+5,
        // en los impares hacia -X por dz=-5..-3. Macizos por debajo, con pasamanos inclinado del lado
        // interior y baranda alrededor del hueco del piso de arriba.
        BlockState ladrillo = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState baranda = Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
        for (int piso = 0; piso * ALTURA_PISO < alto; piso++) {
            int base = SUELO_Y + piso * ALTURA_PISO;
            boolean par = piso % 2 == 0;
            int dir = par ? 1 : -1;
            int x0 = cx - dir * 4;
            int filaInicio = cz + (par ? 3 : -5);
            int filaBaranda = cz + (par ? 2 : -2);
            BlockState peldano = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, par ? Direction.EAST : Direction.WEST);
            for (int s = 0; s < ALTURA_PISO - 1; s++) {
                int x = x0 + dir * s;
                // En la planta baja no se rellena bajo el pasillo de las puertas.
                boolean pasillo = piso == 0 && Math.abs(x - cx) <= 1;
                for (int fz = filaInicio; fz < filaInicio + 3; fz++) {
                    if (!pasillo) {
                        for (int bajo = 1; bajo <= s; bajo++) {
                            poner(level, x, base + bajo, fz, ladrillo);
                        }
                    }
                    poner(level, x, base + 1 + s, fz, peldano);
                    poner(level, x, base + ALTURA_PISO, fz, AIRE);                    // hueco en el piso de arriba
                    poner(level, x, base + ALTURA_PISO + 1, fz, AIRE);
                }
                if (s < ALTURA_PISO - 2) {                                            // deja libre el sitio del cofre
                    if (!pasillo) {
                        for (int h = 1; h <= s + 1; h++) {
                            poner(level, x, base + h, filaBaranda, ladrillo);
                        }
                    }
                    poner(level, x, base + 2 + s, filaBaranda, baranda);
                    poner(level, x, base + ALTURA_PISO + 1, filaBaranda, baranda);   // baranda del hueco arriba
                }
            }
        }

        // Cofres y decoración de cada piso (la corona incluida).
        for (int piso = 0; piso * ALTURA_PISO <= alto; piso++) {
            int y = SUELO_Y + piso * ALTURA_PISO + 1;
            int signo = piso % 2 == 0 ? 1 : -1;
            cofre(level, random, cx + 2 * signo, y, cz + 2 * signo);
            if (random.nextBoolean()) {
                cofre(level, random, cx + 2 * signo, y, cz - 2 * signo);
            }
            if (piso * ALTURA_PISO < alto) {
                decorarPisoTorre(level, random, cx, cz, radio, y);
            }
        }
        agujaDeTorre(level, cx, cz, radio, alto);
    }

    /** Velas, telarañas, calaveras y estanterías en un piso de torre. */
    private static void decorarPisoTorre(ServerLevel level, RandomSource random, int cx, int cz, int radio, int y) {
        for (int i = 0; i < 14; i++) {
            int dx = random.nextInt(radio * 2 - 1) - (radio - 1);
            int dz = random.nextInt(radio * 2 - 1) - (radio - 1);
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > radio - 2 || Math.abs(dz) >= 3 && Math.abs(dz) <= 5 || Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                continue;                                                    // escaleras, puertas y columna libres
            }
            int x = cx + dx;
            int z = cz + dz;
            if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) continue;
            int tipo = random.nextInt(6);
            if (tipo <= 1) {
                poner(level, x, y, z, vela(random));
            } else if (tipo == 2) {
                poner(level, x, y, z, Blocks.SKELETON_SKULL.defaultBlockState());
            } else if (tipo == 3 && d > radio - 3) {
                poner(level, x, y, z, Blocks.BOOKSHELF.defaultBlockState());
                poner(level, x, y + 1, z, Blocks.BOOKSHELF.defaultBlockState());
            } else {
                poner(level, x, y + ALTURA_PISO - 2, z, Blocks.COBWEB.defaultBlockState());
            }
        }
    }

    /** Cofre con el botín de la fortaleza, dejando siempre entre 8 y 12 huecos libres. */
    static void cofre(ServerLevel level, RandomSource random, int x, int y, int z) {
        cofre(level, random, x, y, z, BOTIN_TORRE);
    }

    static void cofre(ServerLevel level, RandomSource random, int x, int y, int z, ResourceKey<LootTable> botin) {
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), FLAGS);
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity cofre)) return;

        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .create(LootContextParamSets.CHEST);
        List<ItemStack> objetos = new ArrayList<>(level.getServer().reloadableRegistries()
                .getLootTable(botin).getRandomItems(params, random.nextLong()));

        int casillas = cofre.getContainerSize();
        int maxOcupadas = casillas - (8 + random.nextInt(5));
        while (objetos.size() > maxOcupadas) {
            objetos.remove(objetos.size() - 1);
        }
        // Reparte algunos montones en varias casillas, sin pasar del límite.
        int divisiones = random.nextInt(maxOcupadas - objetos.size() + 1);
        for (int i = 0; i < divisiones; i++) {
            List<ItemStack> divisibles = objetos.stream().filter(s -> s.getCount() > 1).toList();
            if (divisibles.isEmpty()) break;
            ItemStack monton = divisibles.get(random.nextInt(divisibles.size()));
            objetos.add(monton.split(1 + random.nextInt(monton.getCount() / 2)));
        }

        List<Integer> libres = new ArrayList<>();
        for (int i = 0; i < casillas; i++) libres.add(i);
        for (ItemStack objeto : objetos) {
            cofre.setItem(libres.remove(random.nextInt(libres.size())), objeto);
        }
    }

    // =========================================================
    // PUENTES ESTILO FORTALEZA DEL NETHER Y TORRES DEL LAGO
    // =========================================================

    /** Torres del lago, relativas al centro de la fortaleza. */
    private static final int[][] TORRES_LAGO = {{DISTANCIA_TORRE_LAGO, 0}, {-DISTANCIA_TORRE_LAGO, 0}, {0, DISTANCIA_TORRE_LAGO},
            {DISTANCIA_TORRE_LAGO, MEDIO_PATIO}, {-DISTANCIA_TORRE_LAGO, MEDIO_PATIO},
            {DISTANCIA_TORRE_LAGO, -MEDIO_PATIO}, {-DISTANCIA_TORRE_LAGO, -MEDIO_PATIO},
            {MEDIO_PATIO, DISTANCIA_TORRE_LAGO}, {-MEDIO_PATIO, DISTANCIA_TORRE_LAGO},
            {MEDIO_PATIO, RAMAL_DZ}, {-MEDIO_PATIO, RAMAL_DZ}};

    /** Todas las torres con pisos: {x, z, radio, altura}. */
    static List<int[]> torres() {
        List<int[]> lista = new ArrayList<>();
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                lista.add(new int[]{FORTALEZA_X + sx * MEDIO_PATIO, FORTALEZA_Z + sz * MEDIO_PATIO, RADIO_TORRE, ALTURA_TORRE});
            }
        }
        for (int[] t : TORRES_LAGO) {
            lista.add(new int[]{FORTALEZA_X + t[0], FORTALEZA_Z + t[1], RADIO_TORRE_LAGO, ALTURA_TORRE_LAGO});
        }
        return lista;
    }

    private static void construirPuentesYTorresDelLago(ServerLevel level, RandomSource random) {
        int zMuro = FORTALEZA_Z - MEDIO_PATIO;
        int d = DISTANCIA_TORRE_LAGO;
        int m = MEDIO_PATIO;
        int r = RADIO_TORRE_LAGO;
        // Puente principal: desde la orilla norte (fin del corredor sur) hasta la puerta.
        construirPuente(level, random, true, FORTALEZA_X, FIN_CAMINO_SUR_Z, zMuro - 1);

        for (int[] t : TORRES_LAGO) {
            construirTorre(level, random, FORTALEZA_X + t[0], FORTALEZA_Z + t[1], r, ALTURA_TORRE_LAGO);
        }

        for (int s : new int[]{-1, 1}) {
            // Puertas de la muralla este/oeste (y sur, una sola vez) hacia las torres cardinales.
            unir(level, random, s * m, 0, 0, s * d, 0, r);
            // Desde las torres de esquina hacia afuera.
            unir(level, random, s * m, m, RADIO_TORRE, s * d, m, r);
            unir(level, random, s * m, -m, RADIO_TORRE, s * d, -m, r);
            unir(level, random, s * m, m, RADIO_TORRE, s * m, d, r);
            unir(level, random, s * m, -m, RADIO_TORRE, s * m, RAMAL_DZ, r);
            // Anillo exterior entre torres del lago.
            unir(level, random, s * d, m, r, s * d, 0, r);
            unir(level, random, s * d, -m, r, s * d, 0, r);
            unir(level, random, s * m, d, r, 0, d, r);
            // Ramal desde el puente principal hacia las torres del norte.
            unir(level, random, 0, RAMAL_DZ, MEDIO_ANCHO_PUENTE, s * m, RAMAL_DZ, r);
            for (int dz = -2; dz <= 2; dz++) {
                for (int h = 1; h <= 5; h++) {
                    poner(level, FORTALEZA_X + s * MEDIO_ANCHO_PUENTE, SUELO_Y + h, FORTALEZA_Z + RAMAL_DZ + dz, AIRE);
                }
            }
        }
        unir(level, random, 0, m, 0, 0, d, r);

        // Puertas en la muralla hacia los puentes este, oeste y sur.
        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}}) {
            for (int prof = -3; prof <= 1; prof++) {
                for (int g = -2; g <= 2; g++) {
                    for (int h = 1; h <= 6; h++) {
                        int x = dir[0] != 0 ? FORTALEZA_X + dir[0] * (m + prof) : FORTALEZA_X + g;
                        int z = dir[0] != 0 ? FORTALEZA_Z + g : FORTALEZA_Z + dir[1] * (m + prof);
                        poner(level, x, SUELO_Y + h, z, AIRE);
                    }
                }
            }
        }
    }

    /**
     * Puente recto entre dos puntos alineados (relativos al centro de la fortaleza),
     * empezando y terminando fuera del radio de cada torre.
     */
    private static void unir(ServerLevel level, RandomSource random,
                             int ax, int az, int radioA, int bx, int bz, int radioB) {
        if (az == bz) {
            int s = Integer.signum(bx - ax);
            int a = FORTALEZA_X + ax + s * (radioA + 1);
            int b = FORTALEZA_X + bx - s * (radioB + 1);
            construirPuente(level, random, false, FORTALEZA_Z + az, Math.min(a, b), Math.max(a, b));
        } else {
            int s = Integer.signum(bz - az);
            int a = FORTALEZA_Z + az + s * (radioA + 1);
            int b = FORTALEZA_Z + bz - s * (radioB + 1);
            construirPuente(level, random, true, FORTALEZA_X + ax, Math.min(a, b), Math.max(a, b));
        }
    }

    /**
     * Puente de 7 de ancho a la altura del suelo, sobre pilares con arcos que bajan al lago.
     * Alterna tramos abiertos con barandas y tramos techados como los pasillos del Nether.
     *
     * @param ejeZ   true si el puente avanza en Z (fijo = X), false si avanza en X (fijo = Z).
     */
    private static void construirPuente(ServerLevel level, RandomSource random, boolean ejeZ,
                                        int fijo, int desde, int hasta) {
        BlockState ladrillo = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState baranda = Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
        for (int t = desde; t <= hasta; t++) {
            int tramo = t - desde;
            int k = Math.floorMod(tramo, 12);
            boolean techado = Math.floorMod(tramo, 36) >= 20 && hasta - t > 4 && tramo > 4;
            for (int a = -MEDIO_ANCHO_PUENTE; a <= MEDIO_ANCHO_PUENTE; a++) {
                int x = ejeZ ? fijo + a : t;
                int z = ejeZ ? t : fijo + a;
                boolean borde = Math.abs(a) == MEDIO_ANCHO_PUENTE;

                // Pilar (cada 12 bloques) o arco bajo el tablero.
                if (k <= 1) {
                    cimentar(level, x, z, random);
                } else {
                    int distPilar = Math.min(k - 1, 12 - k);
                    for (int d = 1; d <= Math.max(1, 4 - distPilar); d++) {
                        poner(level, x, SUELO_Y - d, z, ladrillo);
                    }
                }
                poner(level, x, SUELO_Y, z, borde || Math.floorMod(tramo, 6) == 0
                        ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : suelo(random));

                for (int h = 1; h <= 6; h++) {
                    BlockState b = AIRE;
                    if (techado) {
                        if (h == 6) {
                            b = ladrillo;                                            // techo
                        } else if (borde) {
                            boolean ventana = (h == 2 || h == 3) && Math.floorMod(tramo, 3) != 0;
                            b = ventana ? baranda : muro(random);                    // pared con ventanas
                        } else if (h == 5 && Math.abs(a) == MEDIO_ANCHO_PUENTE - 1 && random.nextInt(7) == 0) {
                            b = Blocks.COBWEB.defaultBlockState();                   // telarañas en las esquinas
                        }
                    } else if (borde) {
                        if (h == 1) b = baranda;
                        else if (k <= 1 && h <= 3) b = ladrillo;                      // poste sobre el pilar
                        else if (h == 2 && random.nextInt(6) == 0) b = vela(random);  // velas sobre la baranda
                    }
                    poner(level, x, SUELO_Y + h, z, b);
                }
                // Restos en el suelo de los tramos techados.
                if (techado && Math.abs(a) == MEDIO_ANCHO_PUENTE - 1 && random.nextInt(25) == 0) {
                    poner(level, x, SUELO_Y + 1, z, random.nextBoolean()
                            ? Blocks.SKELETON_SKULL.defaultBlockState() : vela(random));
                }
            }
            int cx = ejeZ ? fijo : t;
            int cz = ejeZ ? t : fijo;
            // Iluminación: linterna colgante en los tramos techados y en los postes.
            if (techado && Math.floorMod(tramo, 6) == 3) {
                poner(level, cx, SUELO_Y + 5, cz, linterna());
            } else if (!techado && k == 0) {
                for (int lado : new int[]{-1, 1}) {
                    int ex = ejeZ ? fijo + lado * MEDIO_ANCHO_PUENTE : t;
                    int ez = ejeZ ? t : fijo + lado * MEDIO_ANCHO_PUENTE;
                    poner(level, ex, SUELO_Y + 4, ez, Blocks.SOUL_LANTERN.defaultBlockState());
                }
            }
            // Cadena con farol colgando bajo el centro de cada arco.
            if (k == 6) {
                poner(level, cx, SUELO_Y - 2, cz, Blocks.IRON_CHAIN.defaultBlockState());
                poner(level, cx, SUELO_Y - 3, cz, Blocks.IRON_CHAIN.defaultBlockState());
                poner(level, cx, SUELO_Y - 4, cz, linterna());
            }
        }
    }

    /** Columnas en ruinas que asoman del lago y pebeteros de almas en el patio. */
    private static void decorarLagoYPatio(ServerLevel level, RandomSource random) {
        double radioLago = RADIO_CAVERNA_X * LIMITE_LAGO - 4;
        for (int i = 0; i < 160; i++) {
            int x = FORTALEZA_X + random.nextInt((int) radioLago * 2) - (int) radioLago;
            int z = FORTALEZA_Z + random.nextInt((int) radioLago * 2) - (int) radioLago;
            if (!level.getBlockState(new BlockPos(x, NIVEL_LAGO, z)).is(Blocks.WATER)
                    || !level.getBlockState(new BlockPos(x, SUELO_Y - 1, z)).isAir()
                    || !level.getBlockState(new BlockPos(x, SUELO_Y, z)).isAir()) {
                continue;                                                        // solo agua abierta
            }
            int y = NIVEL_LAGO;
            while (y > FONDO_LAGO - 4 && level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.WATER)) y--;
            int tope = NIVEL_LAGO + 1 + random.nextInt(5);
            for (; y <= tope; y++) {
                poner(level, x, y, z, y == tope && random.nextBoolean()
                        ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
                        : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
            if (random.nextInt(3) == 0) {
                poner(level, x, tope + 1, z, random.nextBoolean() ? vela(random) : Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }

        // Pebeteros: columna cincelada con hoguera de almas, en la retícula del patio.
        int[] reticula = {-36, -20, 20, 36};
        for (int dx : reticula) {
            for (int dz : reticula) {
                if (Math.abs(dx) <= PALACIO_MEDIO_ANCHO + 3 && dz >= SALON_INICIO_DZ - 3 && dz <= FIN_TRASERA_DZ + 3) continue;
                int x = FORTALEZA_X + dx;
                int z = FORTALEZA_Z + dz;
                for (int h = 1; h <= 3; h++) {
                    poner(level, x, SUELO_Y + h, z, h == 3 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                            : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                }
                poner(level, x, SUELO_Y + 4, z, Blocks.SOUL_CAMPFIRE.defaultBlockState());
            }
        }
    }

    /** Torreón de entrada en el muro norte, alineado con el corredor que viene del abismo. */
    private static void construirPuertaFortaleza(ServerLevel level, RandomSource random) {
        int zMuro = FORTALEZA_Z - MEDIO_PATIO;
        // Torres cuadradas a los lados de la puerta.
        for (int lado : new int[]{-1, 1}) {
            int tx = FORTALEZA_X + lado * 8;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -4; dz <= 3; dz++) {
                    int x = tx + dx;
                    int z = zMuro + dz;
                    boolean pared = Math.abs(dx) == 3 || dz == -4 || dz == 3;
                    cimentar(level, x, z, random);
                    for (int h = 0; h <= ALTURA_MURALLA + 8; h++) {
                        BlockState b;
                        if (pared || h == 0 || h == ALTURA_MURALLA + 8) {
                            b = h % 7 == 0 && pared ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : muro(random);
                        } else {
                            b = AIRE;
                        }
                        poner(level, x, SUELO_Y + h, z, b);
                    }
                    if (pared && ((dx + dz) & 1) == 0) {
                        poner(level, x, SUELO_Y + ALTURA_MURALLA + 9, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
            poner(level, tx, SUELO_Y + ALTURA_MURALLA + 7, zMuro, linterna());
        }
        // Arco apuntado de la puerta (7 de ancho, 13 de alto en el centro).
        for (int dx = -4; dx <= 4; dx++) {
            int alto = 13 - Math.max(0, Math.abs(dx) - 1) * 2;
            if (Math.abs(dx) <= 3) {
                for (int dz = -5; dz <= 4; dz++) {
                    int x = FORTALEZA_X + dx;
                    int z = zMuro + dz;
                    for (int h = 1; h <= alto; h++) {
                        poner(level, x, SUELO_Y + h, z, AIRE);
                    }
                    poner(level, x, SUELO_Y, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
            // Orla de obsidiana llorosa y vitral morado sobre el arco.
            for (int h = Math.max(1, alto + 1); h <= 17; h++) {
                poner(level, FORTALEZA_X + dx, SUELO_Y + h, zMuro - 3,
                        h == alto + 1 ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                                      : Blocks.STAINED_GLASS.purple().defaultBlockState());
            }
        }
        // Hogueras de almas custodiando la entrada.
        for (int lado : new int[]{-1, 1}) {
            poner(level, FORTALEZA_X + lado * MEDIO_ANCHO_PUENTE, SUELO_Y + 1, zMuro - 7,
                    Blocks.SOUL_CAMPFIRE.defaultBlockState());
        }
    }

    /** Gran salón gótico con naves, vitrales morados y trono. */
    private static void construirGranSalon(ServerLevel level, RandomSource random) {
        int z0 = FORTALEZA_Z + SALON_INICIO_DZ;
        int z1 = FORTALEZA_Z + SALON_FIN_DZ;
        int ancho = SALON_MEDIO_ANCHO;

        for (int dx = -ancho - 2; dx <= ancho + 2; dx++) {
            for (int z = z0; z <= z1; z++) {
                int x = FORTALEZA_X + dx;
                int adx = Math.abs(dx);
                boolean dentro = adx <= ancho - 2 && z >= z0 + 2 && z <= z1 - 2;
                boolean muroSalon = !dentro && adx <= ancho;
                int tramo = Math.floorMod(z - z0, 6);

                if (dentro) {
                    BlockState piso = adx <= 2 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                            : adx == 3 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : suelo(random);
                    poner(level, x, SUELO_Y, z, piso);
                    for (int h = 1; h < ALTURA_SALON; h++) {
                        poner(level, x, SUELO_Y + h, z, AIRE);
                    }
                    poner(level, x, SUELO_Y + ALTURA_SALON, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                } else if (muroSalon) {
                    boolean ladoLargo = adx >= ancho - 1 && z > z0 + 1 && z < z1 - 1;
                    for (int h = 0; h <= ALTURA_SALON; h++) {
                        boolean vitral = ladoLargo && tramo == 3 && h >= 7 && h <= 21;
                        BlockState b;
                        if (vitral && adx == ancho) {
                            b = h == 21 ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                                        : Blocks.STAINED_GLASS.purple().defaultBlockState();
                        } else if (vitral) {
                            b = AIRE;
                        } else if (tramo == 0 && ladoLargo) {
                            b = h % 7 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                           : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        } else {
                            b = muro(random);
                        }
                        poner(level, x, SUELO_Y + h, z, b);
                    }
                } else if (tramo == 0 && z > z0 + 1 && z < z1 - 1) {
                    // Arbotantes escalonados en los lados largos.
                    int alto = adx == ancho + 1 ? 22 : 14;
                    cimentar(level, x, z, random);
                    for (int h = 0; h <= alto; h++) {
                        poner(level, x, SUELO_Y + h, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
        }

        // Tejado a dos aguas escalonado, con hastiales en los extremos.
        for (int nivel = 1; nivel <= 7; nivel++) {
            int medio = ancho - nivel * 2 + 1;
            if (medio < 1) break;
            for (int z = z0; z <= z1; z++) {
                for (int dx = -medio; dx <= medio; dx++) {
                    boolean extremo = z == z0 || z == z1;
                    boolean borde = Math.abs(dx) >= medio - 1;
                    BlockState b = extremo ? muro(random)
                            : borde ? Blocks.DEEPSLATE_TILES.defaultBlockState() : AIRE;
                    poner(level, FORTALEZA_X + dx, SUELO_Y + ALTURA_SALON + nivel, z, b);
                }
            }
        }

        // Columnas de las naves con linternas colgantes.
        for (int z = z0 + 5; z <= z1 - 9; z += 6) {
            for (int lado : new int[]{-1, 1}) {
                int x = FORTALEZA_X + lado * 8;
                for (int h = 1; h < ALTURA_SALON; h++) {
                    poner(level, x, SUELO_Y + h, z, h % 7 == 0
                            ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                            : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                poner(level, x - lado, SUELO_Y + 12, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                poner(level, x - lado, SUELO_Y + 11, z, linterna());
            }
            if (random.nextBoolean()) {
                poner(level, FORTALEZA_X + 5, SUELO_Y + 1, z, vela(random));
            }
            if (random.nextBoolean()) {
                poner(level, FORTALEZA_X - 5, SUELO_Y + 1, z, vela(random));
            }
        }

        // Puerta principal en el muro norte del salón.
        for (int dx = -3; dx <= 3; dx++) {
            int alto = 11 - Math.max(0, Math.abs(dx) - 1) * 2;
            for (int z = z0 - 1; z <= z0 + 2; z++) {
                for (int h = 1; h <= alto; h++) {
                    poner(level, FORTALEZA_X + dx, SUELO_Y + h, z, AIRE);
                }
                poner(level, FORTALEZA_X + dx, SUELO_Y, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
            for (int h = alto + 1; h <= 15; h++) {
                poner(level, FORTALEZA_X + dx, SUELO_Y + h, z0, Blocks.STAINED_GLASS.purple().defaultBlockState());
            }
        }
        for (int lado : new int[]{-1, 1}) {
            poner(level, FORTALEZA_X + lado * 5, SUELO_Y + 1, z0 - 2, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        }

        // Estrado del trono al fondo.
        for (int escalon = 0; escalon < 3; escalon++) {
            for (int dx = -7 + escalon; dx <= 7 - escalon; dx++) {
                for (int z = z1 - 8 + escalon * 2; z <= z1 - 2; z++) {
                    poner(level, FORTALEZA_X + dx, SUELO_Y + 1 + escalon, z,
                            escalon == 2 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                                         : Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
        }
        int zTrono = z1 - 3;
        poner(level, FORTALEZA_X, SUELO_Y + 4, zTrono, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        for (int h = 4; h <= 10; h++) {
            poner(level, FORTALEZA_X, SUELO_Y + h, zTrono + 1, h >= 8
                    ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        for (int lado : new int[]{-1, 1}) {
            for (int h = 4; h <= 6; h++) {
                poner(level, FORTALEZA_X + lado, SUELO_Y + h, zTrono + 1, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
            poner(level, FORTALEZA_X + lado, SUELO_Y + 4, zTrono, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            poner(level, FORTALEZA_X + lado * 4, SUELO_Y + 4, zTrono - 1, vela(random));
            poner(level, FORTALEZA_X + lado * 6, SUELO_Y + 3, zTrono - 2, Blocks.SKELETON_SKULL.defaultBlockState());
        }
    }

    /** Hogueras a lo largo de la calzada, ruinas, escombros y velas en el patio. */
    private static void decorarPatio(ServerLevel level, RandomSource random) {
        int zSalon = FORTALEZA_Z + SALON_INICIO_DZ - 3;
        for (int z = FORTALEZA_Z - MEDIO_PATIO + 6; z < zSalon; z += 5) {
            for (int lado : new int[]{-1, 1}) {
                poner(level, FORTALEZA_X + lado * 4, SUELO_Y + 1, z, Blocks.SOUL_CAMPFIRE.defaultBlockState());
            }
        }

        for (int i = 0; i < 260; i++) {
            int dx = random.nextInt(MEDIO_PATIO * 2 - 6) - (MEDIO_PATIO - 3);
            int dz = random.nextInt(MEDIO_PATIO * 2 - 6) - (MEDIO_PATIO - 3);
            if (Math.abs(dx) <= 5 || Math.abs(dz) <= 4) continue;                   // calzadas libres
            if (Math.abs(dx) <= PALACIO_MEDIO_ANCHO + 3
                    && dz >= SALON_INICIO_DZ - 3 && dz <= FIN_TRASERA_DZ + 3) continue; // salón
            if (Math.abs(Math.abs(dx) - MEDIO_PATIO) <= RADIO_TORRE + 2
                    && Math.abs(Math.abs(dz) - MEDIO_PATIO) <= RADIO_TORRE + 2) continue; // torres

            int x = FORTALEZA_X + dx;
            int z = FORTALEZA_Z + dz;
            if (!level.getBlockState(new BlockPos(x, SUELO_Y + 1, z)).isAir()) continue;

            int tipo = random.nextInt(20);
            if (tipo < 9) {
                poner(level, x, SUELO_Y + 1, z, vela(random));
            } else if (tipo < 14) {
                poner(level, x, SUELO_Y + 1, z, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
            } else if (tipo < 16) {
                poner(level, x, SUELO_Y + 1, z, Blocks.SKELETON_SKULL.defaultBlockState());
            } else if (tipo == 16) {
                // Columna rota.
                int alto = 2 + random.nextInt(6);
                for (int h = 1; h <= alto; h++) {
                    poner(level, x, SUELO_Y + h, z, h == alto && random.nextBoolean()
                            ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
                            : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            } else {
                poner(level, x, SUELO_Y, z, Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState());
            }
        }
    }

    // =========================================================
    // PALACIO CENTRAL: ALAS CON CUARTOS, ALTARES Y PASADIZO SECRETO
    // =========================================================

    private static final int ALA_INICIO = SALON_MEDIO_ANCHO + 1;      // 16
    static final int PALACIO_MEDIO_ANCHO = 27;
    private static final int ALTURA_ALA = 22;
    private static final int PISO_ALTO = 11;
    private static final int[] TABIQUES_DZ = {3, 17};
    private static final int FIN_TRASERA_DZ = 40;
    /** Nivel del suelo del túnel secreto (se pisa en Y = TUNEL_Y). */
    static final int TUNEL_Y = SUELO_Y - 28;
    static final int POZO_X = 10;
    static final int POZO_Z = FORTALEZA_Z + 36;
    /** Fin del túnel: orilla norte del gran lago. */
    static final int FIN_TUNEL_Z = FORTALEZA_Z + RADIO_CAVERNA_Z + 34;

    /** Altares del rompecabezas: {x, y del hueco, z} y el color que espera cada uno. */
    public static final int[][] ALTARES = {
            {-21, SUELO_Y + 3, FORTALEZA_Z - 4},    // negro
            {-21, SUELO_Y + 3, FORTALEZA_Z + 22},   // blanco
            {21, SUELO_Y + 3, FORTALEZA_Z - 4},     // rojo
            {21, SUELO_Y + 3, FORTALEZA_Z + 22}};   // amarillo
    public static final String[] COLORES_ALTAR = {"negro", "blanco", "rojo", "amarillo"};

    /** Puerta falsa detrás del trono (x 9..11, alto 1..5) en el muro trasero del gran salón. */
    public static final int PUERTA_SECRETA_X0 = 9;
    public static final int PUERTA_SECRETA_X1 = 11;
    public static final int PUERTA_SECRETA_Z0 = FORTALEZA_Z + SALON_FIN_DZ - 1;
    public static final int PUERTA_SECRETA_Z1 = FORTALEZA_Z + SALON_FIN_DZ;
    public static final int PUERTA_SECRETA_ALTO = 5;
    /** Velas sobre la puerta falsa: una por altar, se encienden al colocar cada sello. */
    public static final int[] VELAS_PUERTA_X = {8, 9, 11, 12};
    public static final int VELA_PUERTA_Y = SUELO_Y + 7;
    public static final int VELA_PUERTA_Z = FORTALEZA_Z + SALON_FIN_DZ - 2;

    static BlockState vidrioDeColor(String color) {
        return switch (color) {
            case "negro" -> Blocks.STAINED_GLASS.black().defaultBlockState();
            case "blanco" -> Blocks.STAINED_GLASS.white().defaultBlockState();
            case "rojo" -> Blocks.STAINED_GLASS.red().defaultBlockState();
            default -> Blocks.STAINED_GLASS.yellow().defaultBlockState();
        };
    }

    static BlockState velaDeColor(String color, int cantidad, boolean encendida) {
        Block tipo = switch (color) {
            case "negro" -> Blocks.DYED_CANDLE.black();
            case "blanco" -> Blocks.DYED_CANDLE.white();
            case "rojo" -> Blocks.DYED_CANDLE.red();
            default -> Blocks.DYED_CANDLE.yellow();
        };
        return tipo.defaultBlockState().setValue(CandleBlock.CANDLES, cantidad).setValue(CandleBlock.LIT, encendida);
    }

    private static void construirPalacio(ServerLevel level, RandomSource random) {
        for (int lado : new int[]{-1, 1}) {
            construirAla(level, random, lado);
        }
        construirTrasera(level, random);
        for (int i = 0; i < ALTARES.length; i++) {
            construirAltar(level, ALTARES[i], COLORES_ALTAR[i]);
        }
    }

    private static void construirAla(ServerLevel level, RandomSource random, int lado) {
        int z0 = FORTALEZA_Z + SALON_INICIO_DZ;
        int z1 = FORTALEZA_Z + SALON_FIN_DZ;
        BlockState ladrillo = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        for (int adx = ALA_INICIO; adx <= PALACIO_MEDIO_ANCHO; adx++) {
            int x = FORTALEZA_X + lado * adx;
            for (int z = z0; z <= z1; z++) {
                int dz = z - FORTALEZA_Z;
                boolean exterior = adx == PALACIO_MEDIO_ANCHO || z == z0 || z == z1;
                boolean tabique = dz == TABIQUES_DZ[0] || dz == TABIQUES_DZ[1];
                cimentar(level, x, z, random);
                for (int h = 0; h <= ALTURA_ALA; h++) {
                    BlockState b;
                    if (h == 0) {
                        b = suelo(random);
                    } else if (h == PISO_ALTO || h == ALTURA_ALA) {
                        b = exterior ? muro(random) : Blocks.DEEPSLATE_TILES.defaultBlockState();
                    } else if (exterior || tabique) {
                        b = h % 11 == 1 && exterior ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : muro(random);
                    } else {
                        b = AIRE;
                    }
                    poner(level, x, SUELO_Y + h, z, b);
                }
                // Almenas y paseo sobre el tejado del ala.
                if (exterior && ((adx + z) & 1) == 0) {
                    poner(level, x, SUELO_Y + ALTURA_ALA + 1, z, ladrillo);
                }
                // Ventanas ojivales en la fachada exterior.
                if (adx == PALACIO_MEDIO_ANCHO) {
                    for (int mitad : new int[]{-4, 10, 24}) {
                        if (Math.abs(dz - mitad) <= 1) {
                            for (int h = 14; h <= 19; h++) {
                                poner(level, x, SUELO_Y + h, z, Blocks.STAINED_GLASS.purple().defaultBlockState());
                            }
                            if (mitad != -4) {
                                for (int h = 4; h <= 8; h++) {
                                    poner(level, x, SUELO_Y + h, z, Blocks.STAINED_GLASS.purple().defaultBlockState());
                                }
                            }
                        }
                    }
                }
            }
        }
        // Pináculos en las esquinas exteriores del ala.
        for (int z : new int[]{z0, z1}) {
            aguja(level, FORTALEZA_X + lado * PALACIO_MEDIO_ANCHO, z, 2, SUELO_Y + ALTURA_ALA + 2);
        }

        // Puertas: salón -> cuartos de planta baja, entre cuartos (ambas plantas) y al patio.
        for (int mitad : new int[]{-4, 10, 24}) {
            for (int g = -1; g <= 1; g++) {
                for (int h = 1; h <= 4; h++) {
                    for (int adx = SALON_MEDIO_ANCHO - 1; adx <= ALA_INICIO; adx++) {
                        poner(level, FORTALEZA_X + lado * adx, SUELO_Y + h, FORTALEZA_Z + mitad + g, AIRE);
                    }
                }
            }
        }
        for (int tabique : TABIQUES_DZ) {
            for (int g = -1; g <= 1; g++) {
                for (int base : new int[]{0, PISO_ALTO}) {
                    for (int h = 1; h <= 4; h++) {
                        poner(level, FORTALEZA_X + lado * (21 + g), SUELO_Y + base + h, FORTALEZA_Z + tabique, AIRE);
                    }
                }
            }
        }
        for (int g = -1; g <= 1; g++) {
            for (int h = 1; h <= 5; h++) {
                poner(level, FORTALEZA_X + lado * PALACIO_MEDIO_ANCHO, SUELO_Y + h, FORTALEZA_Z - 4 + g, AIRE);
            }
        }
        poner(level, FORTALEZA_X + lado * (PALACIO_MEDIO_ANCHO + 1), SUELO_Y + 4, FORTALEZA_Z - 6, Blocks.SOUL_LANTERN.defaultBlockState());

        // Escalera al piso alto en el cuarto del fondo (filas dz 27-28), con pasamanos.
        BlockState peldano = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, lado > 0 ? Direction.EAST : Direction.WEST);
        for (int s = 0; s < PISO_ALTO - 1; s++) {
            int x = FORTALEZA_X + lado * (ALA_INICIO + 1 + s);
            for (int dz : new int[]{27, 28}) {
                int z = FORTALEZA_Z + dz;
                for (int h = 1; h <= s; h++) poner(level, x, SUELO_Y + h, z, ladrillo);
                poner(level, x, SUELO_Y + 1 + s, z, peldano);
                poner(level, x, SUELO_Y + PISO_ALTO, z, AIRE);
                poner(level, x, SUELO_Y + PISO_ALTO + 1, z, AIRE);
            }
            int zb = FORTALEZA_Z + 26;
            for (int h = 1; h <= s + 1; h++) poner(level, x, SUELO_Y + h, zb, ladrillo);
            poner(level, x, SUELO_Y + 2 + s, zb, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            poner(level, x, SUELO_Y + PISO_ALTO + 1, zb, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        }

        amueblarAla(level, random, lado);
    }

    /** Biblioteca o armería en planta baja, dormitorios y tesorería con cofres arriba. */
    private static void amueblarAla(ServerLevel level, RandomSource random, int lado) {
        int xMedio = FORTALEZA_X + lado * 21;
        // Cuarto central de la planta baja.
        for (int dz = 5; dz <= 15; dz++) {
            int z = FORTALEZA_Z + dz;
            for (int adx : new int[]{ALA_INICIO, PALACIO_MEDIO_ANCHO - 1}) {
                if (dz >= 9 && dz <= 11) continue;                                  // puerta del salón
                int x = FORTALEZA_X + lado * adx;
                if (lado < 0) {
                    poner(level, x, SUELO_Y + 1, z, Blocks.BOOKSHELF.defaultBlockState());
                    poner(level, x, SUELO_Y + 2, z, Blocks.BOOKSHELF.defaultBlockState());
                    poner(level, x, SUELO_Y + 3, z, random.nextBoolean() ? Blocks.CHISELED_BOOKSHELF.defaultBlockState()
                            : Blocks.BOOKSHELF.defaultBlockState());
                } else if (dz % 3 == 0) {
                    poner(level, x, SUELO_Y + 1, z, random.nextBoolean() ? Blocks.ANVIL.defaultBlockState()
                            : Blocks.GRINDSTONE.defaultBlockState());
                    poner(level, x, SUELO_Y + 3, z, Blocks.IRON_CHAIN.defaultBlockState());
                    poner(level, x, SUELO_Y + 2, z, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
        if (lado < 0) {
            poner(level, xMedio, SUELO_Y + 1, FORTALEZA_Z + 10, Blocks.LECTERN.defaultBlockState());
            poner(level, xMedio - 2, SUELO_Y + 1, FORTALEZA_Z + 7, vela(random));
            poner(level, xMedio + 2, SUELO_Y + 1, FORTALEZA_Z + 13, vela(random));
        } else {
            poner(level, xMedio, SUELO_Y + 1, FORTALEZA_Z + 10, Blocks.SMITHING_TABLE.defaultBlockState());
            poner(level, xMedio, SUELO_Y + 1, FORTALEZA_Z + 7, Blocks.BARREL.defaultBlockState());
        }
        poner(level, xMedio, SUELO_Y + 10, FORTALEZA_Z + 10, linterna());

        // Planta alta: dormitorio (frente), tesorería (centro), galería (fondo).
        int yAlto = SUELO_Y + PISO_ALTO + 1;
        cofre(level, random, FORTALEZA_X + lado * 25, yAlto, FORTALEZA_Z - 8);
        for (int[] d : new int[][]{{18, 6}, {25, 6}, {25, 14}}) {
            cofre(level, random, FORTALEZA_X + lado * d[0], yAlto, FORTALEZA_Z + d[1]);
        }
        poner(level, FORTALEZA_X + lado * 18, yAlto, FORTALEZA_Z + 14, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
        poner(level, FORTALEZA_X + lado * 19, yAlto, FORTALEZA_Z + 14, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
        for (int[] d : new int[][]{{19, -7}, {23, -2}, {20, 20}, {24, 23}, {22, 8}}) {
            int x = FORTALEZA_X + lado * d[0];
            int z = FORTALEZA_Z + d[1];
            if (level.getBlockState(new BlockPos(x, yAlto, z)).isAir()) {
                poner(level, x, yAlto, z, random.nextInt(3) == 0 ? Blocks.SKELETON_SKULL.defaultBlockState() : vela(random));
            }
            poner(level, x, yAlto + 8, z, Blocks.COBWEB.defaultBlockState());
        }
        for (int dz : new int[]{-4, 10, 24}) {
            poner(level, xMedio, SUELO_Y + ALTURA_ALA - 1, FORTALEZA_Z + dz, linterna());
        }
    }

    /** Pedestal con hueco para un sello, velas apagadas y vitral del color que pide. */
    private static void construirAltar(ServerLevel level, int[] a, String color) {
        int x = a[0];
        int y = a[1];
        int z = a[2];
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                poner(level, x + dx, y - 2, z + dz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            }
        }
        poner(level, x, y - 1, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        poner(level, x, y, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());          // hueco del sello
        poner(level, x, y + 1, z, AIRE);
        for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            poner(level, x + d[0], y - 1, z + d[1], velaDeColor(color, 1, false));
        }
        // Pista: vitral del color del sello en el muro exterior, junto al altar.
        int lado = Integer.signum(x - FORTALEZA_X);
        int xMuro = FORTALEZA_X + lado * PALACIO_MEDIO_ANCHO;
        for (int h = 2; h <= 9; h++) {
            for (int g : new int[]{-3, 3}) {
                poner(level, xMuro, SUELO_Y + h, z + g, vidrioDeColor(color));
            }
        }
    }

    /** Sacristía tras el salón (sólo accesible por la puerta falsa), pozo en espiral y túnel al gran lago. */
    private static void construirTrasera(ServerLevel level, RandomSource random) {
        int z0 = FORTALEZA_Z + SALON_FIN_DZ + 1;
        int z1 = FORTALEZA_Z + FIN_TRASERA_DZ;
        int ancho = SALON_MEDIO_ANCHO;
        for (int dx = -ancho; dx <= ancho; dx++) {
            for (int z = z0; z <= z1; z++) {
                int x = FORTALEZA_X + dx;
                boolean pared = Math.abs(dx) == ancho || z == z1;
                cimentar(level, x, z, random);
                for (int h = 0; h <= 14; h++) {
                    BlockState b = h == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                            : h == 14 || pared ? muro(random) : AIRE;
                    poner(level, x, SUELO_Y + h, z, b);
                }
                if (pared && ((dx + z) & 1) == 0) {
                    poner(level, x, SUELO_Y + 15, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }
        // Puerta falsa: muro agrietado con un sello de obsidiana en el centro.
        for (int x = PUERTA_SECRETA_X0; x <= PUERTA_SECRETA_X1; x++) {
            for (int z = PUERTA_SECRETA_Z0; z <= PUERTA_SECRETA_Z1; z++) {
                for (int h = 1; h <= PUERTA_SECRETA_ALTO; h++) {
                    poner(level, x, SUELO_Y + h, z, Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }
        poner(level, 10, SUELO_Y + 3, PUERTA_SECRETA_Z0, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        for (int i = 0; i < VELAS_PUERTA_X.length; i++) {                          // una vela por altar, apagada
            poner(level, VELAS_PUERTA_X[i], VELA_PUERTA_Y - 1, VELA_PUERTA_Z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            poner(level, VELAS_PUERTA_X[i], VELA_PUERTA_Y, VELA_PUERTA_Z, velaDeColor(COLORES_ALTAR[i], 3, false));
        }

        // Pozo con escalera de caracol desde el túnel hasta la sacristía.
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 5.5) continue;
                int x = POZO_X + dx;
                int z = POZO_Z + dz;
                for (int y = TUNEL_Y - 1; y < SUELO_Y; y++) {
                    BlockState b = d > 4.5 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                            : y == TUNEL_Y - 1 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                            : d <= 1.2 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : AIRE;
                    poner(level, x, y, z, b);
                }
                if (d <= 1.2) {
                    for (int y = SUELO_Y; y < SUELO_Y + 14; y++) {
                        poner(level, x, y, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                } else if (d <= 4.5) {
                    poner(level, x, SUELO_Y, z, AIRE);
                } else if (d <= 5.5) {
                    double ang = Math.atan2(dx, -dz);
                    if (Math.abs(ang) > 0.9) {                                           // baranda salvo la llegada (norte)
                        poner(level, x, SUELO_Y + 1, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    }
                }
            }
        }
        // Faroles incrustados en la columna central (fuera del paso de la escalera).
        for (int y = TUNEL_Y + 2; y < SUELO_Y; y += 6) {
            poner(level, POZO_X, y, POZO_Z - 1, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // 3,5 vueltas: arranca al sur (boca del túnel) y llega al norte, al nivel de la sacristía.
        escaleraEspiral(level, POZO_X, POZO_Z, 1.5, 4.5, TUNEL_Y, (SUELO_Y + 1 - TUNEL_Y) / 3.5, 3.5, Math.PI,
                Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());

        construirTunel(level, random);
    }

    /** Túnel bajo el lago de la fortaleza hasta la orilla del gran lago; termina subiendo una escalera. */
    static void construirTunel(ServerLevel level, RandomSource random) {
        int zInicio = POZO_Z + 4;
        int zSubida = FIN_TUNEL_Z - (SUELO_Y + 1 - TUNEL_Y);
        for (int z = zInicio; z <= FIN_TUNEL_Z; z++) {
            int suelo = z < zSubida ? TUNEL_Y : Math.min(SUELO_Y + 1, TUNEL_Y + (z - zSubida));
            int tramo = z - zInicio;
            for (int dx = -3; dx <= 3; dx++) {
                int x = POZO_X + dx;
                boolean pared = Math.abs(dx) == 3;
                // Roca de sello por encima para que el agua del lago nunca entre.
                for (int y = suelo - 2; y <= suelo + 7; y++) {
                    BlockState b;
                    if (y < suelo || y >= suelo + 5 || pared) {
                        b = pared && tramo % 8 == 0 && y >= suelo && y < suelo + 5 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                : y >= suelo + 5 ? roca(random) : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                    } else {
                        b = AIRE;
                    }
                    poner(level, x, y, z, b);
                }
                if (!pared && z > zSubida && suelo <= SUELO_Y + 1) {
                    poner(level, x, suelo - 1, z, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                            .setValue(StairBlock.FACING, Direction.SOUTH));
                    poner(level, x, suelo - 2, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                } else if (!pared) {
                    poner(level, x, suelo - 1, z, dx == 0 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : suelo(random));
                }
            }
            if (tramo % 8 == 4) {
                poner(level, POZO_X, suelo + 4, z, linterna());
            }
            if (random.nextInt(9) == 0) {
                poner(level, POZO_X + (random.nextBoolean() ? 2 : -2), suelo, z,
                        random.nextBoolean() ? Blocks.COBWEB.defaultBlockState() : Blocks.SKELETON_SKULL.defaultBlockState());
            }
        }
    }

    /**
     * Escalera de caracol ascendente hecha de medios escalones, para subir sin saltar.
     * El ángulo se mide desde el norte (-Z) girando hacia el este; {@code anguloInicio} rota el arranque.
     *
     * @param ySuperficie altura donde se pisa al empezar
     */
    static void escaleraEspiral(ServerLevel level, int cx, int cz, double rIn, double rOut, double ySuperficie,
                                double subidaPorVuelta, double vueltas, double anguloInicio,
                                BlockState lleno, BlockState losa) {
        int r = (int) Math.ceil(rOut);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < rIn || d > rOut) continue;
                double ang = Math.atan2(dx, -dz) - anguloInicio;
                ang = ((ang % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
                for (int k = 0; k <= (int) Math.ceil(vueltas); k++) {
                    double t = k + ang / (2 * Math.PI);
                    if (t > vueltas) break;
                    double sup = Math.round((ySuperficie + t * subidaPorVuelta) * 2.0) / 2.0;
                    int base = (int) Math.floor(sup);
                    int x = cx + dx;
                    int z = cz + dz;
                    if (sup == base) {
                        poner(level, x, base - 1, z, lleno);
                    } else {
                        poner(level, x, base, z, losa);
                        poner(level, x, base - 1, z, lleno);
                    }
                    poner(level, x, base - 2, z, lleno);
                }
            }
        }
    }

    // =========================================================
    // FORTALEZA IMPONENTE: AGUJAS, BASTIONES, TORRE DEL HOMENAJE...
    // =========================================================

    /**
     * Aguja cónica escalonada de pizarra (estilo gótico) con remate de obsidiana llorosa y farol.
     * La base es un disco macizo para que se vea sólida desde abajo.
     */
    static void aguja(ServerLevel level, int cx, int cz, int radioBase, int yBase) {
        int techo = 0;
        while (techo < 70 && level.getBlockState(new BlockPos(cx, yBase + techo + 1, cz)).isAir()) {
            techo++;
        }
        int niveles = Math.min((int) Math.round(radioBase * 2.4), techo - 4);
        if (niveles < 2) return;
        for (int k = 0; k <= niveles; k++) {
            double r = radioBase * (1.0 - k / (double) niveles);
            if (r < 0.5) break;
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r + 0.5 || (k > 0 && d <= r - 1.0)) continue;
                    boolean nervio = dx == 0 || dz == 0;
                    BlockState b = k % 5 == 4 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                            : nervio ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                            : Blocks.DEEPSLATE_TILES.defaultBlockState();
                    poner(level, cx + dx, yBase + k, cz + dz, b);
                }
            }
        }
        int tope = yBase + niveles;
        poner(level, cx, tope, cz, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        poner(level, cx, tope + 1, cz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        poner(level, cx, tope + 2, cz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        poner(level, cx, tope + 3, cz, Blocks.SOUL_LANTERN.defaultBlockState());
    }

    /** Aguja sobre la corona de una torre, apoyada en cuatro pilares para dejar libre la terraza. */
    private static void agujaDeTorre(ServerLevel level, int cx, int cz, int radio, int alto) {
        int yTerraza = SUELO_Y + alto;
        int pil = Math.max(2, radio - 3);
        for (int[] e : new int[][]{{pil, pil}, {-pil, pil}, {pil, -pil}, {-pil, -pil}}) {
            for (int h = 1; h <= 3; h++) {
                poner(level, cx + e[0], yTerraza + h, cz + e[1], Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
        }
        aguja(level, cx, cz, radio - 1, yTerraza + 4);
    }

    /** Bastiones macizos y redondos a mitad de cada lienzo de muralla, con aguja propia. */
    private static void construirBastiones(ServerLevel level, RandomSource random) {
        int r = 5;
        int alto = ALTURA_MURALLA + 12;
        int m = MEDIO_PATIO;
        int[][] pos = {{-24, -m}, {24, -m}, {-24, m}, {24, m}, {-m, -24}, {-m, 24}, {m, -24}, {m, 24}};
        for (int[] p : pos) {
            int cx = FORTALEZA_X + p[0];
            int cz = FORTALEZA_Z + p[1];
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r + 0.5) continue;
                    cimentar(level, cx + dx, cz + dz, random);
                    boolean borde = d > r - 1.0;
                    for (int h = 0; h <= alto; h++) {
                        BlockState b = borde && h % 9 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                : borde && h > 6 && h % 9 >= 4 && h % 9 <= 6 && (dx == 0 || dz == 0)
                                ? Blocks.STAINED_GLASS.purple().defaultBlockState()
                                : muro(random);
                        poner(level, cx + dx, SUELO_Y + h, cz + dz, b);
                    }
                    if (borde && ((dx + dz) & 1) == 0) {
                        poner(level, cx + dx, SUELO_Y + alto + 1, cz + dz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
            aguja(level, cx, cz, r - 1, SUELO_Y + alto + 1);
        }
    }

    /** Parapeto volado sobre ménsulas (matacanes) por fuera de toda la muralla. */
    private static void construirMatacanes(ServerLevel level) {
        int m = MEDIO_PATIO + 1;
        for (int a = -m; a <= m; a++) {
            for (int[] lado : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = FORTALEZA_X + (lado[0] != 0 ? lado[0] * m : a);
                int z = FORTALEZA_Z + (lado[1] != 0 ? lado[1] * m : a);
                if (Math.abs(a) >= MEDIO_PATIO - RADIO_TORRE - 1) continue;      // torres de esquina
                if (Math.floorMod(a, 2) == 0) {
                    poner(level, x, SUELO_Y + ALTURA_MURALLA - 2, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                poner(level, x, SUELO_Y + ALTURA_MURALLA - 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                poner(level, x, SUELO_Y + ALTURA_MURALLA, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                poner(level, x, SUELO_Y + ALTURA_MURALLA + 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                if (Math.floorMod(a, 2) == 0) {
                    poner(level, x, SUELO_Y + ALTURA_MURALLA + 2, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                if (Math.floorMod(a, 12) == 6) {
                    poner(level, x, SUELO_Y + ALTURA_MURALLA + 2, z, Blocks.SOUL_CAMPFIRE.defaultBlockState());
                }
            }
        }
    }

    /** Eleva las torres de la puerta, añade agujas y un rastrillo de barrotes en el arco. */
    private static void reforzarPuerta(ServerLevel level, RandomSource random) {
        int zMuro = FORTALEZA_Z - MEDIO_PATIO;
        int base = ALTURA_MURALLA + 9;
        int tope = ALTURA_MURALLA + 24;
        for (int lado : new int[]{-1, 1}) {
            int tx = FORTALEZA_X + lado * 8;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -4; dz <= 3; dz++) {
                    boolean pared = Math.abs(dx) == 3 || dz == -4 || dz == 3;
                    for (int h = base; h <= tope; h++) {
                        boolean ventana = pared && dx == 0 && h % 6 >= 2 && h % 6 <= 4;
                        BlockState b = !pared && h < tope ? AIRE
                                : ventana ? Blocks.STAINED_GLASS.purple().defaultBlockState()
                                : h % 7 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : muro(random);
                        poner(level, tx + dx, SUELO_Y + h, zMuro + dz, b);
                    }
                    if (pared && ((dx + dz) & 1) == 0) {
                        poner(level, tx + dx, SUELO_Y + tope + 1, zMuro + dz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
            poner(level, tx, SUELO_Y + tope - 1, zMuro, linterna());
            aguja(level, tx, zMuro, 3, SUELO_Y + tope + 2);
        }
        // Rastrillo a medio subir: barrotes en la parte alta del arco.
        for (int dx = -3; dx <= 3; dx++) {
            int altoArco = 13 - Math.max(0, Math.abs(dx) - 1) * 2;
            for (int h = 9; h <= altoArco; h++) {
                poner(level, FORTALEZA_X + dx, SUELO_Y + h, zMuro - 1, Blocks.IRON_BARS.defaultBlockState());
            }
        }
    }

    /** Gran torre del homenaje sobre la parte trasera del gran salón, casi hasta el techo de la caverna. */
    private static void construirTorreHomenaje(ServerLevel level, RandomSource random) {
        int medio = 8;
        int z0 = FORTALEZA_Z + SALON_FIN_DZ - 2 * medio;
        int cz = z0 + medio;
        int yBase = SUELO_Y + ALTURA_SALON;
        int alto = 52;
        for (int dx = -medio; dx <= medio; dx++) {
            for (int dz = -medio; dz <= medio; dz++) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                if (adx + adz > 2 * medio - 3) continue;                 // esquinas achaflanadas
                boolean pared = adx >= medio - 1 || adz >= medio - 1 || adx + adz >= 2 * medio - 4;
                int x = FORTALEZA_X + dx;
                int z = cz + dz;
                for (int h = 0; h <= alto; h++) {
                    BlockState b;
                    if (!pared) {
                        b = h == 0 || h == alto ? Blocks.DEEPSLATE_TILES.defaultBlockState() : AIRE;
                    } else {
                        boolean lanceta = (adx == medio || adz == medio) && (dx == 0 || dz == 0 || Math.abs(dx) == 1 || Math.abs(dz) == 1)
                                && h % 13 >= 3 && h % 13 <= 10;
                        boolean punta = (adx == medio || adz == medio) && (dx == 0 || dz == 0) && h % 13 == 11;
                        b = lanceta || punta ? Blocks.STAINED_GLASS.purple().defaultBlockState()
                                : h % 13 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                : h % 13 == 12 ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                                : muro(random);
                    }
                    poner(level, x, yBase + h, z, b);
                }
                if (pared && ((dx + dz) & 1) == 0) {
                    poner(level, x, yBase + alto + 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }
        // Faroles interiores que iluminan los vitrales.
        for (int h = 6; h < alto; h += 13) {
            for (int[] d : new int[][]{{0, medio - 2}, {0, -(medio - 2)}, {medio - 2, 0}, {-(medio - 2), 0}}) {
                poner(level, FORTALEZA_X + d[0], yBase + h - 1, cz + d[1], Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                poner(level, FORTALEZA_X + d[0], yBase + h, cz + d[1], Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
        // Pináculos en los chaflanes y gran aguja central.
        int p = medio - 2;
        for (int[] e : new int[][]{{p, p}, {-p, p}, {p, -p}, {-p, -p}}) {
            aguja(level, FORTALEZA_X + e[0], cz + e[1], 2, yBase + alto + 1);
        }
        aguja(level, FORTALEZA_X, cz, medio - 2, yBase + alto + 2);
    }

    /** Dos colosos con forma de Parca a los lados del puente principal, mirando hacia él. */
    private static void construirEstatuas(ServerLevel level, RandomSource random) {
        int zEst = FORTALEZA_Z - MEDIO_PATIO - 16;
        for (int lado : new int[]{-1, 1}) {
            int cx = FORTALEZA_X + lado * 10;
            // Pedestal sobre el lago.
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    cimentar(level, cx + dx, zEst + dz, random);
                    for (int h = 0; h <= 3; h++) {
                        poner(level, cx + dx, SUELO_Y + h, zEst + dz, h == 3 && (Math.abs(dx) == 3 || Math.abs(dz) == 3)
                                ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
            // Túnica que se estrecha, hombros, capucha.
            for (int h = 4; h <= 19; h++) {
                int r = h <= 9 ? 2 : h <= 13 ? 1 : h <= 15 ? (h == 14 || h == 15 ? 3 : 1) : 1;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -Math.min(r, 2); dz <= Math.min(r, 2); dz++) {
                        BlockState b = h >= 16 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                                : (dx + dz + h) % 5 == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
                                : Blocks.DEEPSLATE_TILES.defaultBlockState();
                        poner(level, cx + dx, SUELO_Y + h, zEst + dz, b);
                    }
                }
            }
            // Ojos de obsidiana llorosa mirando al puente.
            int frente = cx - lado;
            poner(level, frente, SUELO_Y + 17, zEst - 1, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            poner(level, frente, SUELO_Y + 17, zEst + 1, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            poner(level, frente, SUELO_Y + 16, zEst, AIRE);
            // Guadaña: mango alto por fuera y hoja que se arquea sobre el puente.
            int xMango = cx + lado * 3;
            for (int h = 4; h <= 26; h++) {
                poner(level, xMango, SUELO_Y + h, zEst, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
            for (int i = 0; i <= 11; i++) {
                int x = xMango - lado * i;
                int y = SUELO_Y + 26 - (i > 7 ? (i - 7) : 0);
                poner(level, x, y, zEst, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                if (i > 2 && i < 10) {
                    poner(level, x, y - 1, zEst, Blocks.IRON_BARS.defaultBlockState());
                }
            }
            poner(level, cx, SUELO_Y + 20, zEst, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (int dz : new int[]{-2, 2}) {
                poner(level, cx, SUELO_Y + 4, zEst + dz * 2, Blocks.SOUL_CAMPFIRE.defaultBlockState());
            }
        }
    }

    /** Candelabros de cadenas que cuelgan del techo de la caverna sobre el patio y el lago. */
    private static void colgarCandelabros(ServerLevel level) {
        int[][] pos = {{-28, -20, 62}, {28, -20, 62}, {-28, 22, 62}, {28, 22, 62},
                {-72, -62, 48}, {72, -62, 48}, {-72, 62, 48}, {72, 62, 48}, {0, -105, 44}};
        for (int[] p : pos) {
            int x = FORTALEZA_X + p[0];
            int z = FORTALEZA_Z + p[1];
            int yFin = SUELO_Y + p[2];
            int yTecho = yFin;
            while (yTecho < SUELO_Y + ALTURA_CAVERNA + 10 && level.getBlockState(new BlockPos(x, yTecho + 1, z)).isAir()) {
                yTecho++;
            }
            if (yTecho - yFin < 4) continue;
            for (int y = yFin + 1; y <= yTecho; y++) {
                poner(level, x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
            }
            // Corona de hierro forjado con faroles colgando.
            for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                poner(level, x + d[0], yFin, z + d[1], Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
            for (int[] d : new int[][]{{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                poner(level, x + d[0], yFin - 1, z + d[1], linterna());
            }
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                poner(level, x + d[0], yFin + 1, z + d[1], Blocks.CANDLE.defaultBlockState()
                        .setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
            }
        }
    }

    // =========================================================
    // LUZ ROSA: SEÑALA EL CAMINO HACIA LA SALIDA
    // =========================================================

    /** Marcos de vidrio rosa y luces perladas en cada entrada del santuario. */
    private static void marcarEntradasRosas(ServerLevel level) {
        int fin = RADIO_ARENA + 1 + LARGO_TUNEL;
        // Bocas de los túneles (vistas desde las cavernas) y puertas de la arena.
        for (int lado : new int[]{-1, 1}) {
            marcoRosa(level, ARENA_X + lado * fin, ARENA_Z, false, 4);
            marcoRosa(level, ARENA_X + lado * (RADIO_ARENA + GROSOR_MURO_ARENA + 1), ARENA_Z, false, 3);
        }
        // Arco de entrada al corredor (la ruta a la salida).
        marcoRosa(level, ARENA_X, INICIO_CORREDOR_Z + GROSOR_MURO_ARENA + 1, true, MEDIO_ANCHO_CORREDOR + 1);
        // Arco de entrada a la cámara del abismo.
        marcoRosa(level, ABISMO_X, FIN_CORREDOR_Z - 1, true, MEDIO_ANCHO_CORREDOR + 1);
    }

    /** Dos pilares de luz perlada con un dintel de vidrio rosa. */
    private static void marcoRosa(ServerLevel level, int cx, int cz, boolean ejeZ, int medioAncho) {
        for (int lado : new int[]{-medioAncho, medioAncho}) {
            int x = ejeZ ? cx + lado : cx;
            int z = ejeZ ? cz : cz + lado;
            for (int h = 0; h <= 8; h++) {
                poner(level, x, SUELO_Y + h, z, h % 3 == 1 ? LUZ_ROSA : VIDRIO_ROSA);
            }
        }
        for (int a = -medioAncho; a <= medioAncho; a++) {
            int x = ejeZ ? cx + a : cx;
            int z = ejeZ ? cz : cz + a;
            poner(level, x, SUELO_Y + 9, z, Math.abs(a) % 2 == 0 ? LUZ_ROSA : VIDRIO_ROSA);
        }
    }

    // =========================================================
    // DESTIERRO ALEATORIO
    // =========================================================

    /**
     * Busca un punto seguro aleatorio (suelo firme y dos bloques de aire) por toda la dimensión.
     * Si no encuentra ninguno, devuelve la llegada de la arena.
     */
    public static BlockPos buscarPuntoAleatorio(ServerLevel level, RandomSource random) {
        // Con el mapa listo, siempre a un sitio desde el que se llega andando a la salida.
        BlockPos conSalida = LimboMapa.sitioAlAzar(random, LimboMapa.rutaSalida(), ABISMO_X, ABISMO_Z, DESTIERRO_MIN, DESTIERRO_MAX);
        if (conSalida != null) {
            return conSalida;
        }
        for (int intento = 0; intento < 48; intento++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double dist = DESTIERRO_MIN + random.nextDouble() * (DESTIERRO_MAX - DESTIERRO_MIN);
            int x = ABISMO_X + (int) Math.round(Math.cos(ang) * dist);
            int z = ABISMO_Z + (int) Math.round(Math.sin(ang) * dist);
            // Fuera de la arena, el corredor y la caverna de la fortaleza: en roca natural.
            if (Math.abs(x - ARENA_X) < 40 && z > ARENA_Z - 40 && z < ABISMO_Z + RADIO_CAMARA + 10) {
                continue;
            }
            long fx = x - FORTALEZA_X;
            long fz = z - FORTALEZA_Z;
            if (fx * fx + fz * fz < (long) (RADIO_CAVERNA_X + 20) * (RADIO_CAVERNA_X + 20)) {
                continue;
            }

            // Genera el chunk si hace falta.
            level.getChunk(x >> 4, z >> 4);

            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int y = 30; y <= 150; y++) {
                pos.set(x, y, z);
                BlockState suelo = level.getBlockState(pos);
                if (!suelo.isFaceSturdy(level, pos, Direction.UP) || !suelo.getFluidState().isEmpty()) {
                    continue;
                }
                BlockPos pies = pos.above();
                if (level.getBlockState(pies).isAir()
                        && level.getBlockState(pies.above()).isAir()
                        && level.getBlockState(pies.above(2)).isAir()) {
                    // Si cae en un pozo sin salida, las almas le tallan una rampa.
                    LimboRescate.asegurarSalida(level, pies.immutable());
                    return pies.immutable();
                }
            }
        }
        return PUNTO_LLEGADA;
    }

    /**
     * Destino de un desterrado. Si tiene una tumba, cerca de ella; si la tumba está en la fortaleza, el lago
     * o la atalaya, al principio del camino que lleva allí. Si no, a un punto al azar de las cavernas.
     */
    public static BlockPos destinoDestierro(ServerLevel level, java.util.UUID jugador, RandomSource random) {
        BlockPos tumba = LimboTumbas.deJugador(level, jugador);
        if (tumba != null) {
            if (LimboRescate.enEstructura(tumba.getX(), tumba.getZ())) {
                return new BlockPos(ABISMO_X, SUELO_Y + 1, INICIO_CAMINO_SUR_Z + 8);
            }
            // Solo donde haya camino hasta ella: puede estar en una repisa a la que no se sube desde abajo.
            int[] ruta = LimboMapa.rutaHacia(tumba).join();
            BlockPos cerca = LimboMapa.sitioAlAzar(random, ruta, tumba.getX(), tumba.getZ(), 16, 45);
            if (cerca == null) cerca = LimboMapa.sitioAlAzar(random, ruta, tumba.getX(), tumba.getZ(), 3, 60);
            return cerca != null ? cerca : tumba;
        }
        return buscarPuntoAleatorio(level, random);
    }

    // =========================================================
    // UTILIDADES
    // =========================================================

    private static void abrirPuerta(ServerLevel level, int cx, int cz, boolean ejeZ, int medioAncho, int alto) {
        for (int profundidad = -GROSOR_MURO_ARENA - 1; profundidad <= GROSOR_MURO_ARENA + 1; profundidad++) {
            for (int a = -medioAncho; a <= medioAncho; a++) {
                int x = ejeZ ? cx + a : cx + profundidad * Integer.signum(cx - ARENA_X);
                int z = ejeZ ? cz + profundidad : cz + a;
                // Arco apuntado: la abertura se estrecha arriba.
                int altoLocal = alto - Math.max(0, Math.abs(a) - medioAncho + 1) * 2;
                for (int h = 1; h <= altoLocal; h++) {
                    poner(level, x, SUELO_Y + h, z, AIRE);
                }
            }
        }
    }

    /** Rellena bajo el suelo hasta encontrar roca, para que nada quede flotando sobre una caverna. */
    private static void cimentar(ServerLevel level, int x, int z, RandomSource random) {
        for (int d = 1; d <= 60; d++) {
            BlockPos pos = new BlockPos(x, SUELO_Y - d, z);
            BlockState actual = level.getBlockState(pos);
            // El agua no sostiene nada: se rellena hasta el fondo del lago.
            if (d > 3 && !actual.isAir() && actual.getFluidState().isEmpty()) {
                return;
            }
            poner(level, x, SUELO_Y - d, z, d <= 3 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : roca(random));
        }
    }

    static void poner(ServerLevel level, int x, int y, int z, BlockState estado) {
        BlockPos pos = new BlockPos(x, y, z);
        // Saltar bloques ya iguales abarata mucho tallar la caverna (casi todo ya es aire).
        if (level.getBlockState(pos) != estado) {
            level.setBlock(pos, estado, FLAGS);
        }
    }

    /**
     * Como {@link #poner}, pero sin avisar a los vecinos para que recalculen su forma. Para tallar o
     * rellenar volúmenes enormes de aire, roca o agua: esos avisos obligaban a generar al momento los
     * chunks de alrededor y podían bloquear el servidor más de un minuto.
     */
    static void ponerMasivo(ServerLevel level, int x, int y, int z, BlockState estado) {
        BlockPos pos = new BlockPos(x, y, z);
        if (level.getBlockState(pos) != estado) {
            // Sin efectos al quitar cofres: si no, soltarían todo su contenido por el suelo.
            level.setBlock(pos, estado, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
        }
    }

    static BlockState muro(RandomSource random) {
        int r = random.nextInt(100);
        if (r < 55) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        if (r < 70) return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        if (r < 93) return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
    }

    static BlockState suelo(RandomSource random) {
        int r = random.nextInt(100);
        if (r < 65) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if (r < 88) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
    }

    static BlockState roca(RandomSource random) {
        return random.nextInt(4) == 0
                ? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
                : Blocks.DEEPSLATE.defaultBlockState();
    }

    static BlockState vela(RandomSource random) {
        Block tipo = switch (random.nextInt(3)) {
            case 0 -> Blocks.DYED_CANDLE.red();
            case 1 -> Blocks.DYED_CANDLE.orange();
            default -> Blocks.CANDLE;
        };
        return tipo.defaultBlockState()
                .setValue(CandleBlock.CANDLES, 1 + random.nextInt(4))
                .setValue(CandleBlock.LIT, true);
    }

    static BlockState linterna() {
        return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }
}
