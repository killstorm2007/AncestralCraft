package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import static com.ancestralcraft.limbo.LimboSantuarioGenerator.FORTALEZA_X;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.FORTALEZA_Z;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.SUELO_Y;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.linterna;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.poner;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.vela;

/**
 * Interiores de la fortaleza: piso alto de las dos alas del palacio y todos los pisos de las torres.
 * Como {@link LimboDecoracion}, también se aplica a los Limbos ya construidos y respeta sus cofres.
 * No hay camas: en esta dimensión explotarían.
 */
final class LimboInteriores {

    private static final BlockPos MARCADOR = new BlockPos(3, SUELO_Y - 6, 0);
    /** Nivel del suelo del piso alto del palacio. */
    private static final int PISO = SUELO_Y + 11;
    private static final int ALTURA_PISO_TORRE = 8;

    private static final BlockState TABLA = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState LOSA = Blocks.DARK_OAK_SLAB.defaultBlockState();
    private static final BlockState VALLA = Blocks.DARK_OAK_FENCE.defaultBlockState();
    private static final BlockState LIBROS = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState CADENA = Blocks.IRON_CHAIN.defaultBlockState();
    private static final BlockState CALAVERA = Blocks.SKELETON_SKULL.defaultBlockState();
    private static final BlockState BARRIL = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);

    private LimboInteriores() {
    }

    static void decorarSiNecesario(ServerLevel level) {
        if (level.getBlockState(MARCADOR).is(Blocks.REINFORCED_DEEPSLATE)) return;
        RandomSource random = RandomSource.create(level.getSeed() ^ 0x494E_5445L);
        for (int lado : new int[]{-1, 1}) {
            dormitorio(level, random, lado);
            salaCentral(level, random, lado);
            galeria(level, random, lado);
        }
        int n = 0;
        for (int[] t : LimboSantuarioGenerator.torres()) {
            torre(level, random, t[0], t[1], t[2], t[3], n++);
        }
        level.setBlock(MARCADOR, Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
        AncestralCraft.LOGGER.info("Interiores de la fortaleza decorados (piso alto y {} torres).", n);
    }

    // =========================================================
    // PISO ALTO DEL PALACIO: adx va de 16 (salón) a 26 (fachada)
    // =========================================================

    private static void alto(ServerLevel level, int lado, int adx, int h, int dz, BlockState b) {
        BlockPos pos = new BlockPos(FORTALEZA_X + lado * adx, PISO + h, FORTALEZA_Z + dz);
        if (level.getBlockState(pos).is(Blocks.CHEST)) return;
        poner(level, pos.getX(), pos.getY(), pos.getZ(), b);
    }

    private static Direction hacia(int lado, boolean fachada) {
        return lado > 0 == fachada ? Direction.EAST : Direction.WEST;
    }

    private static void lampara(ServerLevel level, RandomSource random, int lado, int adx, int dz) {
        for (int h = 10; h >= 8; h--) alto(level, lado, adx, h, dz, CADENA);
        alto(level, lado, adx, 7, dz, TABLA);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            alto(level, lado, adx + d[0], 7, dz + d[1], TABLA);
            alto(level, lado, adx + d[0], 8, dz + d[1], vela(random));
        }
        alto(level, lado, adx, 6, dz, linterna());
    }

    /** Alcoba con cama de dosel (de lana), armario, escritorio y chimenea de almas. */
    private static void dormitorio(ServerLevel level, RandomSource random, int lado) {
        BlockState tela = (lado < 0 ? Blocks.WOOL.purple() : Blocks.WOOL.red()).defaultBlockState();
        BlockState alfombra = (lado < 0 ? Blocks.CONCRETE.purple() : Blocks.CONCRETE.red()).defaultBlockState();
        for (int adx = 16; adx <= 26; adx++) {
            for (int dz = -9; dz <= 2; dz++) {
                boolean tapiz = adx >= 18 && adx <= 24 && dz >= -5 && dz <= -1;
                boolean orilla = tapiz && (adx == 18 || adx == 24 || dz == -5 || dz == -1);
                alto(level, lado, adx, 0, dz, orilla ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : tapiz ? alfombra : TABLA);
            }
        }
        // Cama de 3×3 contra el muro norte, con cabecero y dosel.
        for (int adx = 20; adx <= 22; adx++) {
            for (int dz = -9; dz <= -7; dz++) {
                alto(level, lado, adx, 1, dz, dz == -9 ? Blocks.WOOL.white().defaultBlockState() : tela);
                alto(level, lado, adx, 5, dz, tela);
            }
            alto(level, lado, adx, 2, -9, adx == 21 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : TABLA);
        }
        for (int adx : new int[]{19, 23}) {
            for (int h = 1; h <= 4; h++) {
                alto(level, lado, adx, h, -9, VALLA);
                alto(level, lado, adx, h, -7, VALLA);
            }
            for (int dz = -9; dz <= -7; dz++) alto(level, lado, adx, 5, dz, tela);
        }
        // Armario y librería junto al muro del salón.
        for (int dz : new int[]{-6, -5, -4}) {
            for (int h = 1; h <= 3; h++) alto(level, lado, 16, h, dz, h == 3 ? LOSA : dz == -5 ? LIBROS : TABLA);
        }
        // Escritorio con vela.
        alto(level, lado, 16, 1, -1, TABLA);
        alto(level, lado, 16, 1, 0, TABLA);
        alto(level, lado, 16, 2, -1, vela(random));
        alto(level, lado, 16, 2, 0, CALAVERA);
        alto(level, lado, 17, 1, 0, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, hacia(lado, true)));
        // Chimenea en la esquina de la fachada.
        for (int dz = 0; dz <= 2; dz++) {
            for (int h = 1; h <= 9; h++) {
                boolean hogar = dz == 1 && h <= 2;
                alto(level, lado, 26, h, dz, hogar ? h == 1 ? Blocks.SOUL_CAMPFIRE.defaultBlockState() : Blocks.AIR.defaultBlockState()
                        : (h == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
            }
        }
        alto(level, lado, 25, 1, 2, Blocks.POTTED_DEAD_BUSH.defaultBlockState());
        lampara(level, random, lado, 21, -3);
    }

    /** Al oeste, biblioteca con mesa de lectura; al este, sala de guerra con trofeos. */
    private static void salaCentral(ServerLevel level, RandomSource random, int lado) {
        for (int adx = 16; adx <= 26; adx++) {
            for (int dz = 4; dz <= 16; dz++) {
                alto(level, lado, adx, 0, dz, ((adx + dz) & 1) == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                        : lado < 0 ? TABLA : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        // Mesa larga en el centro con asientos a los dos lados.
        for (int dz = 8; dz <= 12; dz++) {
            alto(level, lado, 21, 1, dz, dz == 8 || dz == 12 ? TABLA
                    : Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                    net.minecraft.world.level.block.state.properties.SlabType.TOP));
            if (dz % 2 == 1) {
                alto(level, lado, 20, 1, dz, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, hacia(lado, false)));
                alto(level, lado, 22, 1, dz, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, hacia(lado, true)));
            }
        }
        alto(level, lado, 21, 2, 8, vela(random));
        alto(level, lado, 21, 2, 12, vela(random));
        alto(level, lado, 21, 2, 10, lado < 0 ? Blocks.AMETHYST_CLUSTER.defaultBlockState() : Blocks.WITHER_SKELETON_SKULL.defaultBlockState());

        for (int dz = 8; dz <= 12; dz++) {                                  // muro del salón
            for (int h = 1; h <= 5; h++) {
                if (lado < 0) {
                    alto(level, lado, 16, h, dz, dz % 2 == 0 || h % 2 == 1 ? LIBROS : Blocks.CHISELED_BOOKSHELF.defaultBlockState());
                } else if (dz % 2 == 0) {                                   // panoplias
                    alto(level, lado, 16, h, dz, h == 1 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                            : h == 2 ? (dz == 10 ? Blocks.ANVIL.defaultBlockState() : CALAVERA)
                            : h == 5 ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
        for (int dz : new int[]{4, 16}) {                                   // rincones a los lados de las puertas
            for (int adx : new int[]{17, 23, 24}) {
                if (lado < 0) {
                    for (int h = 1; h <= 4; h++) alto(level, lado, adx, h, dz, LIBROS);
                    alto(level, lado, adx, 5, dz, vela(random));
                } else {
                    alto(level, lado, adx, 1, dz, adx == 24 ? Blocks.SMITHING_TABLE.defaultBlockState() : BARRIL);
                    alto(level, lado, adx, 2, dz, adx == 17 ? CALAVERA : vela(random));
                }
            }
        }
        if (lado < 0) alto(level, lado, 25, 1, 10, Blocks.ENCHANTING_TABLE.defaultBlockState());
        else alto(level, lado, 25, 1, 10, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        lampara(level, random, lado, 21, 10);
    }

    /** Galería de bustos con un mirador, sin tocar la escalera (filas 26 a 29) ni su salida. */
    private static void galeria(ServerLevel level, RandomSource random, int lado) {
        for (int adx = 16; adx <= 26; adx++) {
            for (int dz = 18; dz <= 25; dz++) {
                boolean senda = adx >= 20 && adx <= 22;
                alto(level, lado, adx, 0, dz, (senda ? Blocks.CONCRETE.purple() : (adx + dz) % 4 == 0 ? Blocks.GILDED_BLACKSTONE
                        : Blocks.POLISHED_DEEPSLATE).defaultBlockState());
            }
        }
        Block[] bustos = {Blocks.SKELETON_SKULL, Blocks.WITHER_SKELETON_SKULL, Blocks.AMETHYST_CLUSTER, Blocks.SOUL_LANTERN};
        int k = 0;
        for (int dz : new int[]{19, 22}) {
            for (int adx : new int[]{18, 24}) {
                alto(level, lado, adx, 1, dz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                alto(level, lado, adx, 2, dz, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
                alto(level, lado, adx, 3, dz, bustos[(k++ + (lado > 0 ? 2 : 0)) % 4].defaultBlockState());
            }
        }
        for (int dz = 23; dz <= 25; dz++) {                                  // banco junto al ventanal
            alto(level, lado, 26, 1, dz, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, hacia(lado, true)));
        }
        alto(level, lado, 26, 1, 18, TABLA);
        alto(level, lado, 26, 2, 18, vela(random));
        alto(level, lado, 16, 1, 18, TABLA);
        alto(level, lado, 16, 2, 18, Blocks.POTTED_DEAD_BUSH.defaultBlockState());
        lampara(level, random, lado, 21, 21);
    }

    // =========================================================
    // TORRES
    // =========================================================

    /**
     * Piso de una torre visto desde su lado libre. Los pisos pares y los impares son iguales girados
     * media vuelta: {@code u} apunta siempre al lado sin escaleras y {@code w} al del tramo que sube.
     */
    private record Piso(ServerLevel level, int cx, int cz, int radio, int y, int giro) {

        void poner(int u, int w, int h, BlockState b) {
            if (Math.hypot(u, w) > radio - 1.5) return;
            BlockPos pos = new BlockPos(cx + giro * u, y + h, cz + giro * w);
            BlockState actual = level.getBlockState(pos);
            if (actual.is(Blocks.CHEST) || actual.is(Blocks.DEEPSLATE_BRICK_STAIRS) || actual.is(Blocks.DEEPSLATE_BRICK_WALL)) return;
            LimboSantuarioGenerator.poner(level, pos.getX(), pos.getY(), pos.getZ(), b);
        }

        /** Dirección en el mundo de {@code u} creciente (hacia el muro). */
        Direction fuera() {
            return giro > 0 ? Direction.EAST : Direction.WEST;
        }
    }

    /** Sitios libres junto al muro: nunca estorban a las escaleras, al hueco ni a los cofres. */
    private static final int[][] RINCON = {{4, 4}, {5, 3}, {3, 5}, {5, -3}, {6, -2}, {6, 2}, {5, 4}, {4, 5}};
    /** Sitios frente a la ventana; en la planta baja son la puerta y quedan vacíos. */
    private static final int[][] FONDO = {{6, -1}, {6, 0}, {6, 1}};

    private static void torre(ServerLevel level, RandomSource random, int cx, int cz, int radio, int alto, int numero) {
        for (int piso = 0; piso * ALTURA_PISO_TORRE < alto; piso++) {
            Piso p = new Piso(level, cx, cz, radio, SUELO_Y + piso * ALTURA_PISO_TORRE, piso % 2 == 0 ? 1 : -1);
            limpiar(p);
            amueblar(p, random, (piso + numero * 3) % 8, piso > 0);
        }
        // Terraza: puesto de vigía con hoguera.
        Piso p = new Piso(level, cx, cz, radio, SUELO_Y + alto, (alto / ALTURA_PISO_TORRE) % 2 == 0 ? 1 : -1);
        p.poner(5, 0, 1, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        p.poner(5, -2, 1, BARRIL);
        p.poner(4, 2, 1, Blocks.STRIPPED_PALE_OAK_LOG.defaultBlockState());
    }

    private static void limpiar(Piso p) {
        for (int[][] zona : new int[][][]{RINCON, FONDO}) {
            for (int[] c : zona) {
                for (int h = 1; h < ALTURA_PISO_TORRE; h++) p.poner(c[0], c[1], h, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void suelo(Piso p, Block a, Block b) {
        for (int u = -p.radio; u <= p.radio; u++) {
            for (int w = -p.radio; w <= p.radio; w++) {
                if (Math.hypot(u, w) > p.radio - 1.5) continue;
                BlockState actual = p.level.getBlockState(new BlockPos(p.cx + p.giro * u, p.y, p.cz + p.giro * w));
                if (actual.is(Blocks.DEEPSLATE_TILES) || actual.is(Blocks.POLISHED_DEEPSLATE)) {
                    p.poner(u, w, 0, ((u + w) & 1) == 0 ? a.defaultBlockState() : b.defaultBlockState());
                }
            }
        }
    }

    private static void amueblar(Piso p, RandomSource random, int tema, boolean fondo) {
        switch (tema) {
            case 0 -> {                                                     // cuartel: jergones y provisiones
                suelo(p, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS);
                for (int[] c : new int[][]{{4, 4}, {3, 5}, {5, -3}, {6, -2}}) p.poner(c[0], c[1], 1, Blocks.HAY_BLOCK.defaultBlockState());
                p.poner(5, 3, 1, Blocks.WOOL.red().defaultBlockState());
                p.poner(6, 2, 1, Blocks.WOOL.white().defaultBlockState());
                p.poner(4, 5, 1, BARRIL);
                if (fondo) {
                    p.poner(6, 0, 1, TABLA);
                    p.poner(6, 0, 2, vela(random));
                    p.poner(6, 1, 1, Blocks.WOOL.gray().defaultBlockState());
                }
            }
            case 1 -> {                                                     // armería
                suelo(p, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_DEEPSLATE);
                p.poner(4, 4, 1, Blocks.ANVIL.defaultBlockState());
                p.poner(5, 3, 1, Blocks.SMITHING_TABLE.defaultBlockState());
                p.poner(3, 5, 1, Blocks.BLAST_FURNACE.defaultBlockState());
                for (int[] c : new int[][]{{5, -3}, {6, 2}}) {
                    p.poner(c[0], c[1], 1, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                    for (int h = 2; h <= 3; h++) p.poner(c[0], c[1], h, Blocks.IRON_BARS.defaultBlockState());
                }
                p.poner(6, -2, 1, Blocks.RAW_IRON_BLOCK.defaultBlockState());
                if (fondo) {
                    p.poner(6, 0, 1, Blocks.IRON_BLOCK.defaultBlockState());
                    p.poner(6, 0, 2, CALAVERA);
                    for (int w : new int[]{-1, 1}) p.poner(6, w, 1, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                }
            }
            case 2 -> {                                                     // biblioteca
                suelo(p, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_PLANKS);
                for (int[] c : RINCON) {
                    int alto = 3 + random.nextInt(3);
                    for (int h = 1; h <= alto; h++) {
                        p.poner(c[0], c[1], h, random.nextInt(4) == 0 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState() : LIBROS);
                    }
                }
                if (fondo) {
                    p.poner(6, 0, 1, TABLA);
                    p.poner(6, 0, 2, vela(random));
                    p.poner(6, 1, 1, LIBROS);
                    p.poner(6, -1, 1, LIBROS);
                    p.poner(5, 0, 1, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, p.fuera().getOpposite()));
                }
            }
            case 3 -> {                                                     // laboratorio de alquimia
                suelo(p, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.SMOOTH_BASALT);
                p.poner(4, 4, 1, Blocks.CAULDRON.defaultBlockState());
                p.poner(5, 3, 1, TABLA);
                p.poner(5, 3, 2, Blocks.BREWING_STAND.defaultBlockState());
                p.poner(3, 5, 1, Blocks.SOUL_SOIL.defaultBlockState());
                p.poner(3, 5, 2, Blocks.SOUL_LANTERN.defaultBlockState());
                p.poner(6, 2, 1, LIBROS);
                p.poner(5, -3, 1, Blocks.AMETHYST_BLOCK.defaultBlockState());
                p.poner(5, -3, 2, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                p.poner(6, -2, 1, BARRIL);
                if (fondo) {
                    for (int w = -1; w <= 1; w++) p.poner(6, w, 1, TABLA);
                    p.poner(6, 0, 2, CALAVERA);
                    p.poner(6, 1, 2, vela(random));
                    p.poner(6, -1, 2, Blocks.POTTED_WITHER_ROSE.defaultBlockState());
                }
            }
            case 4 -> {                                                     // capilla
                suelo(p, Blocks.POLISHED_DEEPSLATE, Blocks.GILDED_BLACKSTONE);
                for (int[] c : new int[][]{{4, 4}, {5, -3}, {6, 2}, {6, -2}}) {
                    p.poner(c[0], c[1], 1, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                    p.poner(c[0], c[1], 2, vela(random));
                }
                if (fondo) {
                    for (int w = -1; w <= 1; w++) p.poner(6, w, 1, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
                    p.poner(6, 0, 2, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                    p.poner(6, 1, 2, vela(random));
                    p.poner(6, -1, 2, vela(random));
                }
            }
            case 5 -> {                                                     // almacén
                suelo(p, Blocks.SPRUCE_PLANKS, Blocks.COBBLED_DEEPSLATE);
                for (int[] c : RINCON) {
                    int alto = 1 + random.nextInt(3);
                    for (int h = 1; h <= alto; h++) {
                        int n = random.nextInt(4);
                        p.poner(c[0], c[1], h, n < 2 ? BARRIL : n == 2 ? Blocks.HAY_BLOCK.defaultBlockState() : TABLA);
                    }
                }
                if (fondo) {
                    p.poner(6, -1, 1, BARRIL);
                    p.poner(6, 1, 1, Blocks.CRAFTING_TABLE.defaultBlockState());
                    p.poner(6, 1, 2, Blocks.LANTERN.defaultBlockState());
                }
            }
            case 6 -> {                                                     // mazmorra
                suelo(p, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.COBBLED_DEEPSLATE);
                for (int[] c : new int[][]{{4, 4}, {3, 5}, {5, 3}}) {
                    for (int h = 1; h <= 3; h++) p.poner(c[0], c[1], h, Blocks.IRON_BARS.defaultBlockState());
                }
                p.poner(4, 5, 1, Blocks.BONE_BLOCK.defaultBlockState());
                p.poner(5, 4, 1, CALAVERA);
                for (int[] c : new int[][]{{5, -3}, {6, -2}}) {
                    for (int h = 7; h >= 4; h--) p.poner(c[0], c[1], h, CADENA);
                }
                p.poner(5, -3, 3, linterna());
                p.poner(6, -2, 1, CALAVERA);
                if (fondo) {
                    p.poner(6, 0, 1, Blocks.HAY_BLOCK.defaultBlockState());
                    p.poner(6, 1, 1, Blocks.BONE_BLOCK.defaultBlockState());
                    p.poner(6, 0, 7, Blocks.COBWEB.defaultBlockState());
                }
            }
            default -> {                                                    // observatorio
                suelo(p, Blocks.POLISHED_BLACKSTONE, Blocks.AMETHYST_BLOCK);
                for (int[] c : new int[][]{{4, 4}, {5, -3}}) {
                    p.poner(c[0], c[1], 1, Blocks.SMOOTH_BASALT.defaultBlockState());
                    p.poner(c[0], c[1], 2, Blocks.AMETHYST_BLOCK.defaultBlockState());
                    p.poner(c[0], c[1], 3, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                }
                p.poner(5, 3, 1, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                p.poner(6, 2, 1, LIBROS);
                p.poner(3, 5, 1, LIBROS);
                p.poner(6, -2, 1, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
                if (fondo) {
                    p.poner(6, 0, 1, Blocks.LODESTONE.defaultBlockState());
                    p.poner(6, 0, 2, Blocks.END_ROD.defaultBlockState());
                }
            }
        }
        if (fondo) {                                                        // lámpara sobre la zona amueblada
            p.poner(4, 0, 7, CADENA);
            p.poner(4, 0, 6, linterna());
        }
    }
}
