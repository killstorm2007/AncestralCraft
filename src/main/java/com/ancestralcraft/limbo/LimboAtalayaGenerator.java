package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.limbo.util.LimboNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.entity.custom.CaballeroEspectralEntity;
import com.ancestralcraft.entity.custom.GargolaEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.ancestralcraft.limbo.LimboSantuarioGenerator.*;

/**
 * El gran lago tras el pasadizo secreto, con la isla y la atalaya del jefe.
 *
 * <p>Es demasiado grande para construirlo de golpe, así que se trocea en tareas que se
 * ejecutan unos milisegundos por tick en segundo plano. Al terminar se coloca un marcador;
 * si el servidor se apaga a medias, se vuelve a construir entera (todo es determinista).</p>
 */
public final class LimboAtalayaGenerator {

    // Gran lago
    public static final int LAGO_X = 0;
    public static final int LAGO_Z = FIN_TUNEL_Z + 150;
    private static final int RADIO_LAGO_X = 140;
    private static final int RADIO_LAGO_Z = 155;
    private static final int TECHO_LAGO_Y = 252;
    private static final double LIMITE_AGUA = 0.92;
    // Isla y atalaya
    public static final int ISLA_X = 0;
    public static final int ISLA_Z = LAGO_Z + 68;
    private static final int RADIO_ISLA = 66;
    static final int RADIO_MESETA = 38;
    /** Superficie (donde se pisa) de la meseta y de la planta baja de la atalaya. */
    public static final int BASE_ATALAYA_Y = 101;
    public static final int RADIO_ATALAYA = 24;
    static final double RADIO_NUCLEO = 5.5;
    static final double RADIO_ESCALERA = 21.5;
    /** La escalera ocupa solo la franja exterior; dentro queda un anillo libre en cada piso. */
    static final double RADIO_ESCALERA_INT = 16.0;
    public static final int SUBIDA_POR_VUELTA = 22;
    public static final int VUELTAS = 6;
    /** Superficie de la arena del jefe en la cima. */
    public static final int CIMA_Y = BASE_ATALAYA_Y + SUBIDA_POR_VUELTA * VUELTAS;
    public static final int RADIO_ARENA = 56;
    /** Ancho angular del hueco por donde sube la escalera (1,4 rad = ~2,9 bloques de altura libre). */
    static final double VENTANA_LLEGADA = 1.4;
    // Escalinata y paso roto
    private static final int ESCALINATA_MEDIO_ANCHO = 5;
    private static final int FIN_ESCALINATA_Z = ISLA_Z - RADIO_MESETA;
    private static final int INICIO_MUELLE_Z = FIN_TUNEL_Z + 1;
    private static final int FIN_MUELLE_Z = FIN_TUNEL_Z + 12;

    /** Marcador de obra terminada (bajo la arena, dentro de la roca de la isla). */
    private static final BlockPos MARCADOR = new BlockPos(ISLA_X + 1, 3, ISLA_Z);
    /** Marcador de la primera atalaya, más estrecha: si está, se derriba y se levanta la nueva. */
    private static final BlockPos MARCADOR_ANTIGUO = new BlockPos(ISLA_X, 3, ISLA_Z);
    /** Dónde se deja a quien esté en el lago mientras dura la obra: junto al pozo del cuarto del tesoro. */
    private static final net.minecraft.world.phys.Vec3 REFUGIO = new net.minecraft.world.phys.Vec3(POZO_X + 0.5, SUELO_Y + 1, 337.5);

    /** Obra en marcha, si la hay. */
    private static LimboObra obra;
    private static WeakReference<ServerLevel> nivelRevisado = new WeakReference<>(null);
    private static long semilla;

    private LimboAtalayaGenerator() {
    }

    // =========================================================
    // PLANIFICACIÓN Y AVANCE POR TICKS
    // =========================================================

    /** Avanza la obra unos milisegundos; la primera vez decide si hay que construir. */
    public static void tick(ServerLevel level) {
        if (obra == null || obra.nivel() != level) {           // otro mundo: la obra anterior ya no vale
            obra = null;
            if (level == nivelRevisado.get()) {
                return;
            }
            nivelRevisado = new WeakReference<>(level);
            if (!level.getBlockState(MARCADOR).is(Blocks.REINFORCED_DEEPSLATE)) {
                planificar(level);
            }
            return;
        }
        if (obra.construyendo()) evacuar(level);
        if (obra.avanzar()) obra = null;
    }

    /** Nadie puede estar en el lago mientras se talla y se construye. */
    private static void evacuar(ServerLevel level) {
        for (net.minecraft.server.level.ServerPlayer p : List.copyOf(level.players())) {
            double ex = (p.getX() - LAGO_X) / (RADIO_LAGO_X + 6);
            double ez = (p.getZ() - LAGO_Z) / (RADIO_LAGO_Z + 6);
            if (p.isSpectator() || ex * ex + ez * ez > 1) continue;
            p.teleportTo(REFUGIO.x, REFUGIO.y, REFUGIO.z);
            p.resetFallDistance();
            p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("msg.ancestralcraft.atalaya_obras"), true);
        }
    }

    /** Faroles, velas y calaveras que se soltaron al derribar la obra anterior (no toca objetos de jugadores). */
    private static void limpiarRestos(ServerLevel level) {
        net.minecraft.world.phys.AABB lago = new net.minecraft.world.phys.AABB(LAGO_X - RADIO_LAGO_X, 0, LAGO_Z - RADIO_LAGO_Z,
                LAGO_X + RADIO_LAGO_X, level.getMaxY(), LAGO_Z + RADIO_LAGO_Z);
        for (net.minecraft.world.entity.item.ItemEntity i : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, lago,
                i -> i.getItem().is(net.minecraft.world.item.Items.SOUL_LANTERN) || i.getItem().is(net.minecraft.tags.ItemTags.CANDLES)
                        || i.getItem().is(net.minecraft.world.item.Items.SKELETON_SKULL))) {
            i.discard();
        }
    }

    public static boolean terminada(ServerLevel level) {
        return level.getBlockState(MARCADOR).is(Blocks.REINFORCED_DEEPSLATE);
    }

    private static void tarea(ServerLevel level, long sal, Consumer<RandomSource> trabajo) {
        obra.tarea(() -> trabajo.accept(RandomSource.create(semilla ^ sal)));
    }

    private static void planificar(ServerLevel level) {
        semilla = level.getSeed() ^ 0x41544C41L;
        if (level.getBlockState(MARCADOR_ANTIGUO).is(Blocks.REINFORCED_DEEPSLATE)) {
            AncestralCraft.LOGGER.info("Hay una atalaya antigua: se sustituye por la nueva, más amplia.");
            LimboArenaJefe.cancelar(level);
        }
        LimboNoise ruido = new LimboNoise(semilla);
        obra = new LimboObra(level).zona(LAGO_X - RADIO_LAGO_X - 4, FIN_TUNEL_Z - 40, LAGO_X + RADIO_LAGO_X + 4, LAGO_Z + RADIO_LAGO_Z + 4);
        AncestralCraft.LOGGER.info("Construyendo el gran lago y la atalaya en segundo plano...");

        for (int dx = -RADIO_LAGO_X - 4; dx <= RADIO_LAGO_X + 4; dx++) {
            final int fdx = dx;
            // Cada franja se talla por tramos: entera pasa de 80 000 bloques. El azar es el mismo para toda ella.
            RandomSource r = RandomSource.create(semilla ^ (1000 + dx));
            for (int dz = -RADIO_LAGO_Z - 4; dz <= RADIO_LAGO_Z + 4; dz += 16) {
                final int desde = dz;
                obra.tarea(() -> tallarFranjaLago(level, r, ruido, fdx, desde, Math.min(desde + 15, RADIO_LAGO_Z + 4)));
            }
        }
        // El borde del lago tapa el final del túnel: se vuelve a abrir.
        tarea(level, 4999, r -> construirTunel(level, r));
        for (int dx = -RADIO_ISLA; dx <= RADIO_ISLA; dx++) {
            final int fdx = dx;
            tarea(level, 5000 + dx, r -> franjaIsla(level, r, ruido, fdx));
        }
        tarea(level, 7001, r -> construirMuelle(level, r));
        tarea(level, 7002, r -> construirPasoRoto(level, r));
        tarea(level, 7003, r -> construirEscalinata(level, r));
        for (int y = BASE_ATALAYA_Y - 1; y <= CIMA_Y; y += 6) {
            final int fy = y;
            tarea(level, 8000 + y, r -> murosAtalaya(level, r, fy, Math.min(fy + 5, CIMA_Y - 1)));
        }
        for (int k = 0; k < VUELTAS; k++) {
            final int fk = k;
            tarea(level, 9000 + k, r -> vueltaEscalera(level, fk));
            tarea(level, 9100 + k, r -> descansillo(level, r, fk + 1));
        }
        tarea(level, 9500, r -> construirArena(level, r));
        tarea(level, 9501, r -> exteriorAtalaya(level, r));
        for (int i = 0; i < ISLAS.length; i++) {
            final int[] isla = ISLAS[i];
            tarea(level, 9600 + i, r -> construirIslaAerea(level, r, ruido, isla));
        }
        tarea(level, 9700, r -> LimboAtalayaDecoracion.plaza(level, r));
        tarea(level, 9701, r -> LimboAtalayaDecoracion.ladera(level, r));
        tarea(level, 9710, r -> LimboAtalayaDecoracion.vestibulo(level, r));
        for (int n = 1; n < VUELTAS; n++) {
            final int fn = n;
            tarea(level, 9710 + n, r -> LimboAtalayaDecoracion.piso(level, r, fn));
        }
        tarea(level, 9999, r -> {
            limpiarRestos(level);
            level.setBlock(MARCADOR, Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 2);
            AncestralCraft.LOGGER.info("Gran lago y atalaya terminados (cima en Y={}).", CIMA_Y);
        });
    }

    // =========================================================
    // GUARDIAS
    // =========================================================

    /** Posiciones (donde se para la gárgola) sobre los posaderos de las cornisas exteriores. */
    public static List<BlockPos> posaderos() {
        List<BlockPos> lista = new ArrayList<>();
        for (int n = 1; n < VUELTAS; n++) {
            int y = BASE_ATALAYA_Y + n * SUBIDA_POR_VUELTA + 1;
            for (int q = 0; q < 8; q++) {
                double ang = q * Math.PI / 4 + Math.PI / 8;
                lista.add(new BlockPos(ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_ATALAYA + 1)), y,
                        ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_ATALAYA + 1))));
            }
            // Dentro del piso, donde pasa el jugador (lejos del hueco por donde llega la escalera).
            for (int q = 0; q < 3; q++) {
                double ang = q * Math.PI / 2 + Math.PI / 4;
                lista.add(new BlockPos(ISLA_X + (int) Math.round(Math.sin(ang) * 9), y - 1,
                        ISLA_Z - (int) Math.round(Math.cos(ang) * 9)));
            }
        }
        return lista;
    }

    public static void generarGargola(ServerLevel level, BlockPos pos) {
        GargolaEntity g = ModEntityTypes.GARGOLA.create(level, EntitySpawnReason.STRUCTURE);
        if (g == null) return;
        g.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        double ang = Math.atan2(pos.getX() + 0.5 - ISLA_X, -(pos.getZ() + 0.5 - ISLA_Z));
        g.setYRot((float) Math.toDegrees(ang) + 180.0F);                      // mirando hacia fuera
        g.setPosadero(pos);
        g.setPersistenceRequired();
        // Solo donde quepa, con suelo debajo.
        if (!level.noCollision(g) || level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) return;
        level.addFreshEntity(g);
    }

    public static boolean generarCaballero(ServerLevel level, BlockPos pos) {
        return generarGuardia(level, ModEntityTypes.CABALLERO_ESPECTRAL, pos);
    }

    public static boolean generarColoso(ServerLevel level, BlockPos pos) {
        return generarGuardia(level, ModEntityTypes.COLOSO, pos);
    }

    private static boolean generarGuardia(ServerLevel level, net.minecraft.world.entity.EntityType<? extends CaballeroEspectralEntity> tipo, BlockPos pos) {
        CaballeroEspectralEntity c = tipo.create(level, EntitySpawnReason.STRUCTURE);
        if (c == null) return false;
        c.refreshDimensions();
        c.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        c.setYRot(level.getRandom().nextFloat() * 360.0F);
        if (!level.noCollision(c)) return false;
        level.addFreshEntity(c);
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 16, 0.4, 0.8, 0.4, 0.02);
        return true;
    }

    /** Punto libre al azar sobre un descansillo (n = 0 es la planta baja), lejos de la llegada de la escalera. */
    public static BlockPos puntoEnDescansillo(RandomSource random, int n) {
        double ang = 0.6 + random.nextDouble() * (2 * Math.PI - 0.6 - VENTANA_LLEGADA - 0.2);
        double rr = RADIO_NUCLEO + 2 + random.nextDouble() * 6;
        return new BlockPos(ISLA_X + (int) Math.round(Math.sin(ang) * rr), BASE_ATALAYA_Y + n * SUBIDA_POR_VUELTA,
                ISLA_Z - (int) Math.round(Math.cos(ang) * rr));
    }

    /** Punto en la plaza frente a la puerta de la atalaya. */
    public static BlockPos puntoEnPlaza(RandomSource random) {
        return new BlockPos(ISLA_X + random.nextInt(9) - 4, BASE_ATALAYA_Y, ISLA_Z - RADIO_ATALAYA - 3 - random.nextInt(9));
    }

    // =========================================================
    // GRAN LAGO
    // =========================================================

    private static double elipse(int dx, int dz, LimboNoise ruido) {
        double ex = dx / (double) RADIO_LAGO_X;
        double ez = dz / (double) RADIO_LAGO_Z;
        return ex * ex + ez * ez + ruido.getFractalNoise2D(dx * 0.04 + 700, dz * 0.04, 2, 0.5, 2.0) * 0.1;
    }

    private static void tallarFranjaLago(ServerLevel level, RandomSource random, LimboNoise ruido, int dx, int desde, int hasta) {
        int x = LAGO_X + dx;
        for (int dz = desde; dz <= hasta; dz++) {
            double e = elipse(dx, dz, ruido);
            if (e > 1.0) continue;
            int z = LAGO_Z + dz;
            int alto = (int) Math.round((TECHO_LAGO_Y - SUELO_Y) * Math.sqrt(Math.max(0.0, 1.0 - e * e)))
                    + (int) (ruido.getNoise2D(dx * 0.09 + 300, dz * 0.09) * 5);
            // Cráter abierto: el lago no tiene techo (el Limbo mide 384 de alto).
            int tope = level.getMaxY();
            if (e < LIMITE_AGUA) {
                int fondo = FONDO_LAGO + (int) (ruido.getNoise2D(dx * 0.07 + 40, dz * 0.07) * 3);
                ponerMasivo(level, x, fondo - 1, z, roca(random));
                ponerMasivo(level, x, fondo, z, random.nextInt(4) == 0 ? Blocks.TUFF.defaultBlockState() : roca(random));
                for (int y = fondo + 1; y <= NIVEL_LAGO; y++) ponerMasivo(level, x, y, z, AGUA);
                for (int y = NIVEL_LAGO + 1; y <= tope; y++) ponerMasivo(level, x, y, z, AIRE);
            } else {
                for (int y = FONDO_LAGO - 3; y < SUELO_Y; y++) ponerMasivo(level, x, y, z, roca(random));
                ponerMasivo(level, x, SUELO_Y, z, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                for (int y = SUELO_Y + 1; y <= tope; y++) ponerMasivo(level, x, y, z, AIRE);
            }
        }
    }

    // =========================================================
    // ISLA, MUELLE, PASO ROTO Y ESCALINATA
    // =========================================================

    private static void franjaIsla(ServerLevel level, RandomSource random, LimboNoise ruido, int dx) {
        int x = ISLA_X + dx;
        for (int dz = -RADIO_ISLA; dz <= RADIO_ISLA; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz) + ruido.getNoise2D(dx * 0.15 + 90, dz * 0.15) * 3.0;
            if (d > RADIO_ISLA) continue;
            int z = ISLA_Z + dz;
            int tope;
            if (d <= RADIO_MESETA) {
                tope = BASE_ATALAYA_Y - 1;
            } else {
                double t = (d - RADIO_MESETA) / (RADIO_ISLA - RADIO_MESETA);
                tope = (int) Math.round(BASE_ATALAYA_Y - 1 - t * t * (BASE_ATALAYA_Y - 1 - (NIVEL_LAGO - 3))
                        + ruido.getNoise2D(dx * 0.2 + 15, dz * 0.2) * 3);
            }
            for (int y = FONDO_LAGO - 2; y <= tope; y++) {
                BlockState b = y == tope && d <= RADIO_MESETA
                        ? (d > RADIO_ATALAYA + 1 && ((int) d) % 4 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState())
                        : y == tope ? (random.nextInt(3) == 0 ? Blocks.TUFF.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState())
                        : roca(random);
                poner(level, x, y, z, b);
            }
            if (d <= RADIO_MESETA && d > RADIO_MESETA - 1.0 && ((dx + dz) & 1) == 0
                    && !(dz < 0 && Math.abs(dx) <= ESCALINATA_MEDIO_ANCHO + 1)) {   // libre la llegada de la escalinata
                poner(level, x, tope + 1, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            } else if (d > RADIO_MESETA + 2 && random.nextInt(40) == 0 && tope > NIVEL_LAGO) {
                poner(level, x, tope + 1, z, random.nextBoolean() ? vela(random) : Blocks.SKELETON_SKULL.defaultBlockState());
            }
        }
    }

    /** Muelle a la salida del túnel, con braseros. */
    private static void construirMuelle(ServerLevel level, RandomSource random) {
        for (int x = -6; x <= POZO_X + 4; x++) {
            for (int z = INICIO_MUELLE_Z; z <= FIN_MUELLE_Z; z++) {
                pilarHastaFondo(level, random, x, z, SUELO_Y - 1);
                poner(level, x, SUELO_Y, z, (x + z) % 5 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : suelo(random));
                for (int y = SUELO_Y + 1; y <= SUELO_Y + 6; y++) poner(level, x, y, z, AIRE);
            }
        }
        for (int x : new int[]{-6, POZO_X + 4}) {
            for (int z = INICIO_MUELLE_Z; z <= FIN_MUELLE_Z; z++) {
                if ((z & 1) == 0) poner(level, x, SUELO_Y + 1, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
        }
        for (int x : new int[]{-4, 4}) {
            brasero(level, x, FIN_MUELLE_Z - 1);
        }
    }

    private static void brasero(ServerLevel level, int x, int z) {
        poner(level, x, SUELO_Y + 1, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        poner(level, x, SUELO_Y + 2, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        poner(level, x, SUELO_Y + 3, z, Blocks.SOUL_CAMPFIRE.defaultBlockState());
    }

    private static void pilarHastaFondo(ServerLevel level, RandomSource random, int x, int z, int desdeY) {
        for (int y = desdeY; y >= FONDO_LAGO - 4; y--) {
            BlockState actual = level.getBlockState(new BlockPos(x, y, z));
            if (y < NIVEL_LAGO - 12 && !actual.isAir() && actual.getFluidState().isEmpty()) break;
            poner(level, x, y, z, y > desdeY - 2 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : roca(random));
        }
    }

    /**
     * Calzada en ruinas sobre el lago: tramos de 5 de ancho separados por huecos de 2 o 3 bloques
     * (se cruzan saltando). Cada tramo tiene un contrafuerte con escalera de mano por si se cae al agua.
     */
    private static void construirPasoRoto(ServerLevel level, RandomSource random) {
        int[][] tramos = {{9, 2}, {7, 3}, {10, 2}, {6, 3}, {8, 2}, {11, 3}, {5, 2}, {9, 3}, {7, 2}, {12, 3}, {6, 2}, {10, 0}};
        int z = FIN_MUELLE_Z + 1;
        int fin = FIN_ESCALINATA_Z - (BASE_ATALAYA_Y - SUELO_Y - 1) - 10;   // pie de la escalinata
        int i = 0;
        int huecoAnterior = 0;
        while (z < fin) {
            int[] t = tramos[i % tramos.length];
            int largo = Math.min(t[0], fin - z);
            // Algunos tramos un bloque más altos, sólo tras huecos cortos para que el salto sea posible.
            int alto = (i % 3 == 1 && huecoAnterior == 2) ? 1 : 0;
            if (fin - z - largo < 4) largo = fin - z;                                 // el último tramo llega hasta la escalinata
            for (int dz = 0; dz < largo; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    int y = SUELO_Y + alto;
                    poner(level, dx, y, z + dz, (dx == 0 && dz % 3 == 0) ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                            : random.nextInt(9) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : suelo(random));
                    poner(level, dx, y - 1, z + dz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    if (Math.abs(dx) == 2 && random.nextInt(3) != 0) {
                        poner(level, dx, y + 1, z + dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    }
                }
            }
            // Pilar central bajo el tramo y contrafuerte lateral con escalera de mano.
            int zm = z + largo / 2;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    pilarHastaFondo(level, random, dx, zm + dz, SUELO_Y + alto - 2);
                }
            }
            for (int dx = 3; dx <= 4; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    pilarHastaFondo(level, random, dx, zm + dz, SUELO_Y + alto);
                }
            }
            for (int y = NIVEL_LAGO - 1; y <= SUELO_Y + alto; y++) {
                poner(level, 5, y, zm, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            }
            if (i % 2 == 0) {
                poner(level, 4, SUELO_Y + alto + 1, zm, Blocks.SOUL_LANTERN.defaultBlockState());
            }
            huecoAnterior = largo == fin - z ? 0 : t[1];
            z += largo + huecoAnterior;
            i++;
        }
    }

    /** Escalinata monumental del muelle de la isla a la meseta, con dos descansillos y braseros. */
    private static void construirEscalinata(ServerLevel level, RandomSource random) {
        int subida = BASE_ATALAYA_Y - SUELO_Y - 1;          // de pisar en 65 a pisar en 101
        int descanso = 5;
        // Se recorre desde la meseta hacia el norte, bajando.
        int z = FIN_ESCALINATA_Z;
        int sup = BASE_ATALAYA_Y;
        int peldanos = 0;
        while (sup > SUELO_Y + 1) {
            boolean enDescanso = peldanos > 0 && peldanos % 12 == 0;
            int largo = enDescanso ? descanso : 1;
            for (int n = 0; n < largo; n++) {
                for (int dx = -ESCALINATA_MEDIO_ANCHO - 1; dx <= ESCALINATA_MEDIO_ANCHO + 1; dx++) {
                    boolean borde = Math.abs(dx) == ESCALINATA_MEDIO_ANCHO + 1;
                    pilarHastaFondo(level, random, dx, z, sup - 2);
                    if (borde) {
                        poner(level, dx, sup - 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        poner(level, dx, sup, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    } else if (enDescanso || n > 0) {
                        poner(level, dx, sup - 1, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    } else {
                        poner(level, dx, sup - 1, z, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                                .setValue(StairBlock.FACING, Direction.SOUTH));
                    }
                    for (int y = sup; y <= sup + 4; y++) {
                        if (!borde) poner(level, dx, y, z, AIRE);
                    }
                }
                z--;
            }
            if (enDescanso) {
                for (int lado : new int[]{-1, 1}) {
                    int x = lado * (ESCALINATA_MEDIO_ANCHO + 1);
                    poner(level, x, sup, z + 3, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                    poner(level, x, sup + 1, z + 3, Blocks.SOUL_CAMPFIRE.defaultBlockState());
                }
            }
            sup--;
            peldanos++;
        }
        // Rellano al pie, al nivel del paso roto.
        for (int dz = 0; dz < 10; dz++) {
            for (int dx = -ESCALINATA_MEDIO_ANCHO - 1; dx <= ESCALINATA_MEDIO_ANCHO + 1; dx++) {
                pilarHastaFondo(level, random, dx, z - dz, SUELO_Y - 1);
                poner(level, dx, SUELO_Y, z - dz, suelo(random));
                for (int y = SUELO_Y + 1; y <= SUELO_Y + 5; y++) poner(level, dx, y, z - dz, AIRE);
            }
        }
        for (int lado : new int[]{-1, 1}) {
            brasero(level, lado * (ESCALINATA_MEDIO_ANCHO + 1), z - 2);
        }
    }

    // =========================================================
    // ATALAYA
    // =========================================================

    static double anguloNorte(int dx, int dz) {
        double a = Math.atan2(dx, -dz);
        return a < 0 ? a + 2 * Math.PI : a;
    }

    /** Muro, interior hueco y núcleo de la atalaya entre dos alturas. */
    private static void murosAtalaya(ServerLevel level, RandomSource random, int y0, int y1) {
        for (int dx = -RADIO_ATALAYA; dx <= RADIO_ATALAYA; dx++) {
            for (int dz = -RADIO_ATALAYA; dz <= RADIO_ATALAYA; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > RADIO_ATALAYA + 0.5) continue;
                int x = ISLA_X + dx;
                int z = ISLA_Z + dz;
                double ang = anguloNorte(dx, dz);
                boolean eje8 = Math.abs(Math.sin(ang * 4)) < 0.12;
                for (int y = y0; y <= y1; y++) {
                    int h = y - BASE_ATALAYA_Y;
                    BlockState b;
                    if (y == BASE_ATALAYA_Y - 1) {
                        b = d > RADIO_ATALAYA - 2 ? muro(random) : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                    } else if (d > RADIO_ATALAYA - 2) {
                        int fase = Math.floorMod(h, SUBIDA_POR_VUELTA);
                        boolean ventana = eje8 && fase >= 9 && fase <= 15 && d > RADIO_ATALAYA - 1.5;
                        b = ventana ? Blocks.STAINED_GLASS.purple().defaultBlockState()
                                : fase == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : muro(random);
                    } else if (d <= RADIO_NUCLEO) {
                        b = d > RADIO_NUCLEO - 1.2 && Math.floorMod(h, 11) == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                    } else {
                        b = AIRE;
                    }
                    poner(level, x, y, z, b);
                }
            }
        }
        // Puerta norte en la planta baja (arco apuntado de 5 de ancho).
        if (y0 <= BASE_ATALAYA_Y + 8) {
            for (int dx = -2; dx <= 2; dx++) {
                int alto = 7 - Math.max(0, Math.abs(dx) - 1);
                for (int dz = -RADIO_ATALAYA - 1; dz <= -RADIO_ATALAYA + 2; dz++) {
                    for (int h = 0; h < alto; h++) {
                        poner(level, ISLA_X + dx, BASE_ATALAYA_Y + h, ISLA_Z + dz, AIRE);
                    }
                }
            }
        }
    }

    private static void vueltaEscalera(ServerLevel level, int k) {
        escaleraEspiral(level, ISLA_X, ISLA_Z, RADIO_ESCALERA_INT, RADIO_ESCALERA, BASE_ATALAYA_Y + k * SUBIDA_POR_VUELTA,
                SUBIDA_POR_VUELTA, 1.0, 0.0,
                Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
        // Macizo bajo los primeros peldaños, donde no cabría nadie de pie.
        int base = BASE_ATALAYA_Y + k * SUBIDA_POR_VUELTA;
        int re = (int) Math.ceil(RADIO_ESCALERA);
        for (int dx = -re; dx <= re; dx++) {
            for (int dz = -re; dz <= re; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double ang = anguloNorte(dx, dz);
                if (d < RADIO_ESCALERA_INT || d > RADIO_ESCALERA || ang > 1.2) continue;
                int hasta = (int) Math.floor(Math.round((base + SUBIDA_POR_VUELTA * ang / (2 * Math.PI)) * 2.0) / 2.0) - 2;
                for (int y = base; y < hasta; y++) poner(level, ISLA_X + dx, y, ISLA_Z + dz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
        // Faroles en el núcleo a lo largo de la vuelta.
        for (int q = 0; q < 4; q++) {
            double ang = q * Math.PI / 2;
            int y = BASE_ATALAYA_Y + k * SUBIDA_POR_VUELTA + (int) Math.round(SUBIDA_POR_VUELTA * (ang / (2 * Math.PI))) + 3;
            // Incrustado en la cara del núcleo, para que tenga apoyo.
            int x = ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_NUCLEO - 0.5));
            int z = ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_NUCLEO - 0.5));
            poner(level, x, y, z, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Baranda en el borde interior de la escalera (da al hueco central), menos al arrancar la vuelta,
        // que es por donde se baja al anillo libre del piso.
        int r = (int) Math.ceil(RADIO_ESCALERA_INT + 1);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < RADIO_ESCALERA_INT || d >= RADIO_ESCALERA_INT + 1) continue;
                double ang = anguloNorte(dx, dz);
                if (ang < 0.45) continue;
                double sup = Math.round((BASE_ATALAYA_Y + k * SUBIDA_POR_VUELTA + SUBIDA_POR_VUELTA * ang / (2 * Math.PI)) * 2.0) / 2.0;
                poner(level, ISLA_X + dx, (int) Math.ceil(sup), ISLA_Z + dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
        }
        // Faroles incrustados en el muro exterior, a 3 bloques sobre los peldaños (8 por vuelta).
        for (int q = 0; q < 8; q++) {
            double ang = q * Math.PI / 4 + Math.PI / 8;
            int y = BASE_ATALAYA_Y + k * SUBIDA_POR_VUELTA + (int) Math.round(SUBIDA_POR_VUELTA * (ang / (2 * Math.PI))) + 3;
            int x = ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_ATALAYA - 1.5));
            int z = ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_ATALAYA - 1.5));
            poner(level, x, y, z, Blocks.SOUL_LANTERN.defaultBlockState());
        }
    }

    /** Hueco por donde llega la escalera a un piso: solo la franja de la escalera, al final de la vuelta. */
    static boolean enLlegada(int dx, int dz) {
        double d = Math.sqrt(dx * dx + dz * dz);
        return d > RADIO_ESCALERA_INT - 0.5 && d <= RADIO_ESCALERA && anguloNorte(dx, dz) > 2 * Math.PI - VENTANA_LLEGADA;
    }

    /** Descansillo completo al final de cada vuelta, con cofres, braseros y hueco por donde llega la escalera. */
    private static void descansillo(ServerLevel level, RandomSource random, int n) {
        int sup = BASE_ATALAYA_Y + n * SUBIDA_POR_VUELTA;
        boolean cima = n == VUELTAS;
        if (cima) return;                                                          // la cima es la arena
        int interior = RADIO_ATALAYA - 2;
        for (int dx = -interior; dx <= interior; dx++) {
            for (int dz = -interior; dz <= interior; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= RADIO_NUCLEO || d > RADIO_ATALAYA - 2) continue;
                double ang = anguloNorte(dx, dz);
                boolean llegada = enLlegada(dx, dz);
                int x = ISLA_X + dx;
                int z = ISLA_Z + dz;
                if (llegada) {
                    // Baranda a lo largo del borde del hueco (el lado por donde no se sube).
                    if (ang < 2 * Math.PI - VENTANA_LLEGADA + 0.06) {
                        poner(level, x, sup, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    }
                    continue;
                }
                // Baranda baja en el borde interior del hueco, para no caer por él desde el anillo libre.
                if (ang > 2 * Math.PI - VENTANA_LLEGADA && d <= RADIO_ESCALERA_INT - 0.5 && d > RADIO_ESCALERA_INT - 1.5) {
                    poner(level, x, sup, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                }
                poner(level, x, sup - 1, z, Math.floorMod(Math.round(d), 3) == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                poner(level, x, sup - 2, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
        // Faroles en el muro del piso (4) para que los cofres se vean sin saturar de luz.
        for (int q = 0; q < 4; q++) {
            double ang = q * Math.PI / 2 + Math.PI / 4;
            poner(level, ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_ATALAYA - 1.5)), sup + 2,
                    ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_ATALAYA - 1.5)), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Cofres junto al muro (este, sur y oeste) y braseros entre ellos.
        int rc = RADIO_ATALAYA - 3;
        cofre(level, random, ISLA_X + rc, sup, ISLA_Z);
        cofre(level, random, ISLA_X, sup, ISLA_Z + rc);
        cofre(level, random, ISLA_X - rc, sup, ISLA_Z);
        for (double ang : new double[]{Math.PI * 0.75, Math.PI * 1.25}) {
            int x = ISLA_X + (int) Math.round(Math.sin(ang) * rc);
            int z = ISLA_Z - (int) Math.round(Math.cos(ang) * rc);
            poner(level, x, sup, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            poner(level, x, sup + 1, z, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        }
        for (int i = 0; i < 6; i++) {
            double ang = 1.0 + random.nextDouble() * 4.0;
            double rr = RADIO_NUCLEO + 2 + random.nextDouble() * 6;
            int x = ISLA_X + (int) Math.round(Math.sin(ang) * rr);
            int z = ISLA_Z - (int) Math.round(Math.cos(ang) * rr);
            if (level.getBlockState(new BlockPos(x, sup, z)).isAir()) {
                poner(level, x, sup, z, random.nextInt(3) == 0 ? Blocks.SKELETON_SKULL.defaultBlockState() : vela(random));
            }
        }
    }

    /** Arena del jefe: plataforma voladiza de radio 56 con parapeto alto, braseros y el sello central. */
    private static void construirArena(ServerLevel level, RandomSource random) {
        int y = CIMA_Y - 1;
        for (int dx = -RADIO_ARENA - 1; dx <= RADIO_ARENA + 1; dx++) {
            for (int dz = -RADIO_ARENA - 1; dz <= RADIO_ARENA + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > RADIO_ARENA + 0.5) continue;
                int x = ISLA_X + dx;
                int z = ISLA_Z + dz;
                double ang = anguloNorte(dx, dz);
                boolean llegada = enLlegada(dx, dz);
                // Ménsulas escalonadas bajo el vuelo.
                for (int s = 1; s <= RADIO_ARENA - RADIO_ATALAYA; s++) {
                    if (d > RADIO_ATALAYA - 0.5 && d <= RADIO_ARENA + 0.5 - s) {
                        poner(level, x, y - s, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
                if (llegada) {
                    continue;                                          // ahí llegan los últimos peldaños
                }
                int anillo = (int) Math.round(d);
                BlockState piso = d < 1.5 ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                        : anillo == 6 || anillo == 14 || anillo == 24 || anillo == 34 || anillo == 44 || anillo == 52
                        ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                        : anillo % 2 == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                        : Blocks.DEEPSLATE_TILES.defaultBlockState();
                poner(level, x, y, z, piso);
                poner(level, x, y - 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                for (int h = 1; h <= 12; h++) poner(level, x, y + h, z, AIRE);
                if (d > RADIO_ARENA - 0.5) {
                    // Parapeto macizo de 3 bloques más almenas: los empujones no te tiran por el borde.
                    for (int h = 1; h <= 3; h++) poner(level, x, y + h, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    if (((dx + dz) & 1) == 0) {
                        poner(level, x, y + 4, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                        if (Math.floorMod(dx * 7 + dz * 13, 9) == 0) poner(level, x, y + 5, z, Blocks.SOUL_LANTERN.defaultBlockState());
                    }
                }
            }
        }
        // Baranda alrededor del hueco de llegada.
        int hueco = (int) Math.ceil(RADIO_ESCALERA);
        for (int dx = -hueco; dx <= hueco; dx++) {
            for (int dz = -hueco; dz <= hueco; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= RADIO_ESCALERA_INT - 0.5 || d > RADIO_ESCALERA) continue;
                double ang = anguloNorte(dx, dz);
                if (ang > 2 * Math.PI - VENTANA_LLEGADA - 0.07 && ang <= 2 * Math.PI - VENTANA_LLEGADA) {
                    poner(level, ISLA_X + dx, CIMA_Y, ISLA_Z + dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                }
            }
        }
        // Braseros en dos anillos exteriores, entre los puentes, para que toda la plataforma se vea.
        for (int radio : new int[]{31, 47}) {
            for (int q = 0; q < 8; q++) {
                double ang = q * Math.PI / 4 + Math.PI / 8;
                int bx = ISLA_X + (int) Math.round(Math.sin(ang) * radio);
                int bz = ISLA_Z - (int) Math.round(Math.cos(ang) * radio);
                poner(level, bx, CIMA_Y, bz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                poner(level, bx, CIMA_Y + 1, bz, Blocks.SOUL_CAMPFIRE.defaultBlockState());
            }
        }
        // Cuatro grandes braseros y cuatro obeliscos.
        for (int q = 0; q < 4; q++) {
            double ang = Math.PI / 4 + q * Math.PI / 2;
            int bx = ISLA_X + (int) Math.round(Math.sin(ang) * 26);
            int bz = ISLA_Z - (int) Math.round(Math.cos(ang) * 26);
            for (int ddx = -1; ddx <= 1; ddx++) {
                for (int ddz = -1; ddz <= 1; ddz++) {
                    poner(level, bx + ddx, CIMA_Y, bz + ddz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                    poner(level, bx + ddx, CIMA_Y + 1, bz + ddz, Blocks.SOUL_CAMPFIRE.defaultBlockState());
                }
            }
            double ango = q * Math.PI / 2 + 0.3;
            int ox = ISLA_X + (int) Math.round(Math.sin(ango) * 11);
            int oz = ISLA_Z - (int) Math.round(Math.cos(ango) * 11);
            for (int h = 0; h < 7; h++) {
                poner(level, ox, CIMA_Y + h, oz, h == 6 ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                        : h % 3 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
    }

    /** Cornisas en cada descansillo (posaderos de gárgolas) y contrafuertes exteriores. */
    private static void exteriorAtalaya(ServerLevel level, RandomSource random) {
        for (int n = 1; n < VUELTAS; n++) {
            int y = BASE_ATALAYA_Y + n * SUBIDA_POR_VUELTA - 1;
            for (int dx = -RADIO_ATALAYA - 2; dx <= RADIO_ATALAYA + 2; dx++) {
                for (int dz = -RADIO_ATALAYA - 2; dz <= RADIO_ATALAYA + 2; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= RADIO_ATALAYA + 0.5 || d > RADIO_ATALAYA + 1.5) continue;
                    poner(level, ISLA_X + dx, y, ISLA_Z + dz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    poner(level, ISLA_X + dx, y - 1, ISLA_Z + dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                }
            }
            for (int q = 0; q < 8; q++) {
                double ang = q * Math.PI / 4 + Math.PI / 8;
                int px = ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_ATALAYA + 1));
                int pz = ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_ATALAYA + 1));
                poner(level, px, y + 1, pz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());     // posadero
            }
        }
        // Contrafuertes en 8 direcciones que se estrechan con la altura.
        for (int q = 0; q < 8; q++) {
            double ang = q * Math.PI / 4;
            for (int y = BASE_ATALAYA_Y - 1; y < BASE_ATALAYA_Y + 3 * SUBIDA_POR_VUELTA; y++) {
                int salida = y < BASE_ATALAYA_Y + SUBIDA_POR_VUELTA ? 3 : y < BASE_ATALAYA_Y + 2 * SUBIDA_POR_VUELTA ? 2 : 1;
                if (q == 0 && y < BASE_ATALAYA_Y + 9) continue;                          // libre la puerta norte
                for (int s = 1; s <= salida; s++) {
                    int px = ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_ATALAYA + s));
                    int pz = ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_ATALAYA + s));
                    poner(level, px, y, pz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }
        // Remate del muro bajo el vuelo de la arena: corona de agujas pequeñas.
        for (int q = 0; q < 8; q++) {
            double ang = q * Math.PI / 4 + Math.PI / 8;
            int px = ISLA_X + (int) Math.round(Math.sin(ang) * (RADIO_ARENA - 1));
            int pz = ISLA_Z - (int) Math.round(Math.cos(ang) * (RADIO_ARENA - 1));
            aguja(level, px, pz, 1, CIMA_Y + 4);
        }
    }

    // =========================================================
    // ISLAS AÉREAS DE LA ARENA
    // =========================================================

    /** Islas alrededor de la arena: {ángulo (grados desde el norte), distancia, altura sobre el piso, radio}. */
    private static final int[][] ISLAS = {
            {0, 76, -6, 7}, {45, 78, 4, 8}, {135, 74, -3, 6}, {180, 75, 8, 8}, {225, 75, -5, 7}, {315, 77, 2, 6}};
    // (ángulos en las 8 direcciones de los braseros: lejos de las agujas del parapeto, a 22,5°)
    /** Radio horizontal que abarca la arena con sus islas y puentes. */
    public static final int RADIO_ZONA_JEFE = 92;

    /** Una isla flotante con su brasero, cadenas colgando y el puente que la une al parapeto. */
    private static void construirIslaAerea(ServerLevel level, RandomSource random, LimboNoise ruido, int[] isla) {
        double ang = Math.toRadians(isla[0]);
        double sx = Math.sin(ang);
        double sz = -Math.cos(ang);
        int cx = ISLA_X + (int) Math.round(sx * isla[1]);
        int cz = ISLA_Z + (int) Math.round(sz * isla[1]);
        int arriba = CIMA_Y - 1 + isla[2];
        int r = isla[3];
        for (int dx = -r - 3; dx <= r + 3; dx++) {
            for (int dz = -r - 3; dz <= r + 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + ruido.getNoise2D((cx + dx) * 0.2 + 51, (cz + dz) * 0.2) * 1.5;
                if (d > r) continue;
                int fondo = arriba - 2 - (int) Math.round((r - d) * 1.6 + ruido.getNoise2D((cx + dx) * 0.3, (cz + dz) * 0.3 + 9) * 2);
                for (int y = fondo; y < arriba; y++) poner(level, cx + dx, y, cz + dz, roca(random));
                BlockState piso = d > r - 1.2 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                        : ((int) d) % 3 == 0 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                poner(level, cx + dx, arriba, cz + dz, piso);
                if (d > r - 1.2 && ((dx + dz) & 1) == 0) {
                    poner(level, cx + dx, arriba + 1, cz + dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    if (random.nextInt(5) == 0) {
                        poner(level, cx + dx, arriba + 2, cz + dz, Blocks.SOUL_LANTERN.defaultBlockState());
                    }
                }
                // Cadenas colgando de la panza de roca.
                if (random.nextInt(14) == 0 && d < r - 1) {
                    int largo = 3 + random.nextInt(6);
                    for (int k = 1; k <= largo; k++) poner(level, cx + dx, fondo - k, cz + dz, Blocks.IRON_CHAIN.defaultBlockState());
                }
            }
        }
        // Brasero central.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                poner(level, cx + dx, arriba, cz + dz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            }
        }
        poner(level, cx, arriba + 1, cz, Blocks.SOUL_CAMPFIRE.defaultBlockState());

        // Puente de 5 de ancho (3 de paso y barandas) desde el parapeto hasta el borde de la isla.
        double inicio = RADIO_ARENA - 1.5;
        double fin = isla[1] - r + 0.5;
        int yInicio = CIMA_Y - 1;
        int largo = (int) Math.ceil((fin - inicio) * 2);                  // pasos de medio bloque
        int hueco1 = largo / 3 + random.nextInt(3);
        int hueco2 = random.nextBoolean() ? 2 * largo / 3 + random.nextInt(3) : -100;
        for (int paso = 0; paso <= largo; paso++) {
            double t = inicio + paso * 0.5;
            double f = (t - inicio) / (fin - inicio);
            int y = (int) Math.round(yInicio + (arriba - yInicio) * f);
            boolean roto = Math.abs(paso - hueco1) <= 1 || Math.abs(paso - hueco2) <= 1;     // ~2 bloques de hueco
            for (int lado = -2; lado <= 2; lado++) {
                int x = (int) Math.round(ISLA_X + sx * t + (-sz) * lado);
                int z = (int) Math.round(ISLA_Z + sz * t + sx * lado);
                if (t < RADIO_ARENA + 0.5) {
                    // Abrir el parapeto de la arena donde arranca el puente.
                    for (int h = 0; h <= 4; h++) poner(level, x, CIMA_Y + h, z, AIRE);
                    continue;
                }
                if (roto) {
                    for (int h = -1; h <= 2; h++) poner(level, x, y + h, z, AIRE);
                    continue;
                }
                poner(level, x, y, z, Math.abs(lado) == 2 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                        : Blocks.DEEPSLATE_TILES.defaultBlockState());
                poner(level, x, y - 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                poner(level, x, y + 1, z, Math.abs(lado) == 2 ? Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState() : AIRE);
                // Faroles de alma sobre la baranda cada 3 bloques para que el puente se vea en la oscuridad.
                poner(level, x, y + 2, z, Math.abs(lado) == 2 && paso % 6 == 3
                        ? Blocks.SOUL_LANTERN.defaultBlockState() : AIRE);
            }
        }
    }
}
