package com.ancestralcraft.limbo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.ancestralcraft.limbo.LimboAtalayaGenerator.BASE_ATALAYA_Y;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.ISLA_X;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.ISLA_Z;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.RADIO_ATALAYA;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.RADIO_MESETA;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.RADIO_NUCLEO;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.SUBIDA_POR_VUELTA;
import static com.ancestralcraft.limbo.LimboAtalayaGenerator.VENTANA_LLEGADA;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.cofre;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.linterna;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.poner;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.vela;

/** Plaza, vestíbulo y pisos de la atalaya. Todo en coordenadas polares: ángulo 0 = norte (la puerta). */
final class LimboAtalayaDecoracion {

    private static final BlockState AIRE = Blocks.AIR.defaultBlockState();
    private static final BlockState LADRILLO = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState CINCELADO = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    private static final BlockState PULIDO = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState MURETE = Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
    private static final BlockState CADENA = Blocks.IRON_CHAIN.defaultBlockState();
    private static final BlockState HOGUERA = Blocks.SOUL_CAMPFIRE.defaultBlockState();
    private static final BlockState OBSIDIANA = Blocks.CRYING_OBSIDIAN.defaultBlockState();
    private static final BlockState CALAVERA = Blocks.SKELETON_SKULL.defaultBlockState();
    private static final BlockState LIBROS = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState TABLA = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState BARRIL = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
    /** Radio de las columnas, justo por dentro de la escalera. */
    private static final double RADIO_COLUMNAS = 14.2;

    private LimboAtalayaDecoracion() {
    }

    private static int px(double ang, double r) {
        return (int) Math.round(Math.sin(ang) * r);
    }

    private static int pz(double ang, double r) {
        return -(int) Math.round(Math.cos(ang) * r);
    }

    private static void en(ServerLevel level, int dx, int y, int dz, BlockState b) {
        poner(level, ISLA_X + dx, y, ISLA_Z + dz, b);
    }

    private static void enSiAire(ServerLevel level, int dx, int y, int dz, BlockState b) {
        if (level.getBlockState(new BlockPos(ISLA_X + dx, y, ISLA_Z + dz)).isAir()) en(level, dx, y, dz, b);
    }

    // =========================================================
    // PLAZA E ISLA
    // =========================================================

    static void plaza(ServerLevel level, RandomSource random) {
        int y = BASE_ATALAYA_Y;
        // Avenida desde la escalinata hasta la puerta.
        for (int dz = -RADIO_MESETA + 1; dz <= -RADIO_ATALAYA - 1; dz++) {
            for (int dx = -4; dx <= 4; dx++) {
                en(level, dx, y - 1, dz, Math.abs(dx) == 4 ? CINCELADO : Math.abs(dx) <= 1 ? Blocks.CONCRETE.purple().defaultBlockState()
                        : Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }
        // Caballeros de piedra a los dos lados, mirando a la avenida.
        for (int dz : new int[]{-RADIO_ATALAYA - 4, -RADIO_ATALAYA - 11}) {
            for (int lado : new int[]{-1, 1}) estatua(level, lado * 8, y, dz, -lado);
        }
        // Grandes braseros y obeliscos alternados alrededor de la torre.
        for (int q = 1; q < 16; q++) {
            double ang = q * Math.PI / 8;
            int dx = px(ang, RADIO_ATALAYA + 8.5);
            int dz = pz(ang, RADIO_ATALAYA + 8.5);
            if (Math.abs(dx) < 12 && dz < 0) continue;                              // ahí están las estatuas
            if (q % 2 == 1) {
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        en(level, dx + a, y, dz + b, CINCELADO);
                        if (a == 0 || b == 0) en(level, dx + a, y + 1, dz + b, HOGUERA);
                    }
                }
            } else {
                for (int h = 0; h < 8; h++) en(level, dx, y + h, dz, h == 7 ? OBSIDIANA : h % 3 == 0 ? CINCELADO : PULIDO);
                for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) en(level, dx + e[0], y, dz + e[1], MURETE);
            }
        }
        // Restos de quienes lo intentaron antes: huesos, armas clavadas y velas.
        for (int i = 0; i < 70; i++) {
            double ang = random.nextDouble() * 2 * Math.PI;
            double r = RADIO_ATALAYA + 5 + random.nextDouble() * (RADIO_MESETA - RADIO_ATALAYA - 7);
            int dx = px(ang, r);
            int dz = pz(ang, r);
            if (Math.abs(dx) <= 5 && dz < 0) continue;
            int n = random.nextInt(6);
            if (n <= 1) enSiAire(level, dx, y, dz, CALAVERA);
            else if (n <= 3) enSiAire(level, dx, y, dz, vela(random));
            else if (n == 4) enSiAire(level, dx, y, dz, Blocks.BONE_BLOCK.defaultBlockState());
            else if (level.getBlockState(new BlockPos(ISLA_X + dx, y, ISLA_Z + dz)).isAir()) {
                en(level, dx, y, dz, Blocks.IRON_BARS.defaultBlockState());
                enSiAire(level, dx, y + 1, dz, Blocks.DEEPSLATE_TILE_WALL.defaultBlockState());
            }
        }
    }

    /** Árboles secos y rocas en la ladera de la isla. */
    static void ladera(ServerLevel level, RandomSource random) {
        for (int i = 0; i < 60; i++) {
            double ang = random.nextDouble() * 2 * Math.PI;
            double r = RADIO_MESETA + 4 + random.nextDouble() * 18;
            int dx = px(ang, r);
            int dz = pz(ang, r);
            if (Math.abs(dx) <= 10 && dz < 0) continue;                             // la escalinata
            int y = BASE_ATALAYA_Y + 2;
            while (y > LimboSantuarioGenerator.NIVEL_LAGO + 1 && level.getBlockState(new BlockPos(ISLA_X + dx, y - 1, ISLA_Z + dz)).isAir()) y--;
            if (y <= LimboSantuarioGenerator.NIVEL_LAGO + 1) continue;
            if (i % 3 != 0) {
                int alto = 4 + random.nextInt(4);
                BlockState madera = Blocks.PALE_OAK_WOOD.defaultBlockState();
                for (int h = 0; h < alto; h++) en(level, dx, y + h, dz, madera);
                for (int rama = 0; rama < 3; rama++) {
                    Direction d = Direction.from2DDataValue(random.nextInt(4));
                    int h = 2 + random.nextInt(alto - 2);
                    en(level, dx + d.getStepX(), y + h, dz + d.getStepZ(), madera);
                    if (random.nextBoolean()) en(level, dx + d.getStepX() * 2, y + h + 1, dz + d.getStepZ() * 2, madera);
                    else enSiAire(level, dx + d.getStepX(), y + h - 1, dz + d.getStepZ(), linterna());
                }
            } else {
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        int h = random.nextInt(3);
                        for (int k = -2; k < h; k++) en(level, dx + a, y + k, dz + b, LimboSantuarioGenerator.roca(random));
                    }
                }
            }
        }
    }

    /** Caballero de piedra de 9 de alto sobre un pedestal; {@code mira} es hacia dónde da la cara en X. */
    private static void estatua(ServerLevel level, int dx, int y, int dz, int mira) {
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                en(level, dx + a, y, dz + b, Math.abs(a) == 2 || Math.abs(b) == 2 ? LADRILLO : CINCELADO);
                if (Math.abs(a) <= 1 && Math.abs(b) <= 1) en(level, dx + a, y + 1, dz + b, PULIDO);
            }
        }
        for (int b : new int[]{-1, 1}) {
            for (int h = 2; h <= 3; h++) en(level, dx, y + h, dz + b, LADRILLO);                // piernas
            for (int h = 4; h <= 6; h++) en(level, dx, y + h, dz + b, Blocks.DEEPSLATE_TILES.defaultBlockState());
            en(level, dx, y + 6, dz + 2 * b, PULIDO);                                           // hombreras
            en(level, dx, y + 5, dz + 2 * b, MURETE);
        }
        for (int h = 3; h <= 6; h++) en(level, dx, y + h, dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
        en(level, dx, y + 7, dz, OBSIDIANA);                                                    // yelmo
        en(level, dx, y + 8, dz, MURETE);
        for (int h = 2; h <= 10; h++) en(level, dx + mira, y + h, dz + 2, MURETE);              // alabarda
        en(level, dx + mira, y + 11, dz + 2, Blocks.IRON_BARS.defaultBlockState());
        en(level, dx + mira, y + 10, dz + 1, Blocks.IRON_BARS.defaultBlockState());
        for (int b : new int[]{-2, 2}) en(level, dx - 2 * mira, y + 1, dz + b, vela(RandomSource.create(b)));
    }

    // =========================================================
    // INTERIOR
    // =========================================================

    /** Columnas del anillo interior y lámparas colgantes; {@code n} = 0 es la planta baja. */
    private static void columnas(ServerLevel level, RandomSource random, int n) {
        int y = BASE_ATALAYA_Y + n * SUBIDA_POR_VUELTA;
        int techo = y + SUBIDA_POR_VUELTA - 2;                                       // primer bloque del piso de arriba
        boolean ultimo = n == LimboAtalayaGenerator.VUELTAS - 1;
        for (int q = 0; q < 8; q++) {
            double ang = q * Math.PI / 4 + Math.PI / 8;
            int dx = px(ang, RADIO_COLUMNAS);
            int dz = pz(ang, RADIO_COLUMNAS);
            for (int yy = y; yy < techo; yy++) {
                int h = yy - y;
                en(level, dx, yy, dz, h == 0 || yy == techo - 1 ? CINCELADO : h == 6 || h == 13 ? PULIDO : Blocks.POLISHED_BASALT.defaultBlockState());
            }
            // Lámpara entre cada dos columnas, hacia el centro.
            if (q % 2 == 0) {
                int lx = px(ang + Math.PI / 8, 10);
                int lz = pz(ang + Math.PI / 8, 10);
                int largo = ultimo ? 5 : 7;
                for (int k = 1; k <= largo; k++) en(level, lx, techo - k, lz, CADENA);
                int yl = techo - largo - 1;
                en(level, lx, yl, lz, CINCELADO);
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    en(level, lx + d[0], yl, lz + d[1], TABLA);
                    en(level, lx + d[0], yl + 1, lz + d[1], vela(random));
                    en(level, lx + d[0], yl - 1, lz + d[1], linterna());
                }
            }
        }
    }

    /** Planta baja: alfombra hasta el núcleo, altar de la hidra, puesto de guardia y trofeos. */
    static void vestibulo(ServerLevel level, RandomSource random) {
        int y = BASE_ATALAYA_Y;
        int interior = RADIO_ATALAYA - 2;
        for (int dx = -interior; dx <= interior; dx++) {
            for (int dz = -interior; dz <= interior; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > interior || d <= RADIO_NUCLEO) continue;
                int anillo = (int) Math.round(d);
                BlockState b = Math.abs(dx) <= 2 && dz < 0 || anillo == 8 || anillo == 9 ? Blocks.CONCRETE.purple().defaultBlockState()
                        : Math.abs(dx) == 3 && dz < 0 || anillo == 7 || anillo == 10 ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                        : ((dx + dz) & 1) == 0 ? PULIDO : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                en(level, dx, y - 1, dz, b);
            }
        }
        columnas(level, random, 0);

        // Cara norte del núcleo: relieve de la hidra, lo primero que se ve al entrar.
        int zn = -(int) Math.floor(RADIO_NUCLEO);
        for (int dx = -2; dx <= 2; dx++) {
            for (int h = 0; h <= 8; h++) {
                boolean ojo = h == 5 && Math.abs(dx) == 1;
                en(level, dx, y + h, zn, ojo ? Blocks.SHROOMLIGHT.defaultBlockState()
                        : h == 3 && dx % 2 == 0 ? Blocks.BONE_BLOCK.defaultBlockState()
                        : h >= 2 && h <= 6 ? Blocks.DARK_PRISMARINE.defaultBlockState() : CINCELADO);
            }
            en(level, dx, y, zn - 1, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            en(level, dx, y + 1, zn - 1, Math.abs(dx) == 2 ? HOGUERA : Math.abs(dx) == 1 ? vela(random) : Blocks.WITHER_SKELETON_SKULL.defaultBlockState());
        }

        // Guardianes de piedra a los lados de la alfombra.
        for (int lado : new int[]{-1, 1}) estatuaPequena(level, lado * 6, y, -11, lado);

        // Oeste: puesto de guardia. Este: trofeos. Sur: capilla con el aviso. El hueco bajo la escalera se aprovecha.
        arco(level, random, y, 1.45, 4.55, 0);
        grupo(level, random, y, Math.PI / 2, 0);
        grupo(level, random, y, Math.PI, 2);
        grupo(level, random, y, Math.PI * 1.5, 5);
        LimboAtriles.colocar(level, LimboAtriles.ATALAYA);
        cofreEn(level, random, px(2.0, RADIO_ATALAYA - 3), y, pz(2.0, RADIO_ATALAYA - 3));
        cofreEn(level, random, px(4.2, RADIO_ATALAYA - 3), y, pz(4.2, RADIO_ATALAYA - 3));
    }

    private static void cofreEn(ServerLevel level, RandomSource random, int dx, int y, int dz) {
        for (int h = 1; h <= 2; h++) en(level, dx, y + h, dz, AIRE);
        cofre(level, random, ISLA_X + dx, y, ISLA_Z + dz);
    }

    private static void estatuaPequena(ServerLevel level, int dx, int y, int dz, int lado) {
        en(level, dx, y, dz, CINCELADO);
        en(level, dx, y + 1, dz, MURETE);
        en(level, dx, y + 2, dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
        en(level, dx, y + 3, dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
        en(level, dx, y + 4, dz, CALAVERA);
        for (int h = 0; h <= 5; h++) en(level, dx - lado, y + h, dz - 1, h == 5 ? Blocks.IRON_BARS.defaultBlockState() : MURETE);
    }

    /** Pisos superiores: columnas, muebles contra el muro (bajo la escalera) y una pieza central por lado. */
    static void piso(ServerLevel level, RandomSource random, int n) {
        int y = BASE_ATALAYA_Y + n * SUBIDA_POR_VUELTA;
        columnas(level, random, n);
        arco(level, random, y, 1.25, 2 * Math.PI - VENTANA_LLEGADA - 0.35, n);
        for (int k = 0; k < 3; k++) grupo(level, random, y, Math.PI / 2 * (k + 1), (n + k) % 6);
    }

    /** Muebles pegados al muro exterior, dejando libres los cofres y braseros de cada piso. */
    private static void arco(ServerLevel level, RandomSource random, int y, double desde, double hasta, int tema) {
        double r = RADIO_ATALAYA - 2.8;
        int i = 0;
        for (double ang = desde; ang < hasta; ang += 1.15 / r, i++) {
            boolean reservado = false;
            for (double a : new double[]{Math.PI / 2, Math.PI * 0.75, Math.PI, Math.PI * 1.25, Math.PI * 1.5}) {
                reservado |= Math.abs(ang - a) < 2.6 / r;
            }
            if (reservado || i % 9 >= 6) continue;
            mueble(level, random, px(ang, r), y, pz(ang, r), tema % 6, i);
        }
    }

    private static void mueble(ServerLevel level, RandomSource random, int dx, int y, int dz, int tema, int i) {
        if (!level.getBlockState(new BlockPos(ISLA_X + dx, y, ISLA_Z + dz)).isAir()) return;
        int n = random.nextInt(4);
        switch (tema) {
            case 0 -> {                                                              // cuartel y provisiones
                en(level, dx, y, dz, n < 2 ? BARRIL : n == 2 ? Blocks.HAY_BLOCK.defaultBlockState() : TABLA);
                if (i % 2 == 0) enSiAire(level, dx, y + 1, dz, n == 0 ? Blocks.LANTERN.defaultBlockState() : n == 1 ? BARRIL : vela(random));
            }
            case 1 -> {                                                              // armería
                Block[] b = {Blocks.CHISELED_DEEPSLATE, Blocks.SMITHING_TABLE, Blocks.CHISELED_DEEPSLATE, Blocks.GRINDSTONE, Blocks.RAW_IRON_BLOCK, Blocks.CHISELED_DEEPSLATE};
                Block base = b[i % b.length];
                en(level, dx, y, dz, base.defaultBlockState());
                if (base == Blocks.CHISELED_DEEPSLATE) {
                    for (int h = 1; h <= 2; h++) enSiAire(level, dx, y + h, dz, Blocks.IRON_BARS.defaultBlockState());
                }
            }
            case 2 -> {                                                              // biblioteca
                int alto = 2 + random.nextInt(2);
                for (int h = 0; h < alto; h++) enSiAire(level, dx, y + h, dz, random.nextInt(5) == 0 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState() : LIBROS);
            }
            case 3 -> {                                                              // capilla
                en(level, dx, y, dz, i % 2 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                enSiAire(level, dx, y + 1, dz, vela(random));
            }
            case 4 -> {                                                              // mazmorra
                if (i % 3 == 1) {
                    en(level, dx, y, dz, n < 2 ? Blocks.BONE_BLOCK.defaultBlockState() : CALAVERA);
                } else {
                    for (int h = 0; h <= 2; h++) enSiAire(level, dx, y + h, dz, Blocks.IRON_BARS.defaultBlockState());
                }
            }
            default -> {                                                             // antesala de la hidra
                en(level, dx, y, dz, (i % 2 == 0 ? Blocks.DARK_PRISMARINE : Blocks.BONE_BLOCK).defaultBlockState());
                enSiAire(level, dx, y + 1, dz, n == 0 ? OBSIDIANA : n == 1 ? CALAVERA : vela(random));
            }
        }
    }

    /** Pieza central de 3×3 en el anillo libre, entre el núcleo y las columnas. */
    private static void grupo(ServerLevel level, RandomSource random, int y, double ang, int tema) {
        int cx = px(ang, 11.5);
        int cz = pz(ang, 11.5);
        switch (tema) {
            case 0 -> {                                                              // mesa de guardia
                for (int a = -1; a <= 1; a++) en(level, cx + a, y, cz, TABLA);
                en(level, cx, y + 1, cz, vela(random));
                en(level, cx + 1, y + 1, cz, CALAVERA);
                for (int[] d : new int[][]{{-1, 1}, {1, 1}, {0, -1}}) en(level, cx + d[0], y, cz + d[1], Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
            }
            case 1 -> {                                                              // yunque y armas
                en(level, cx, y, cz, Blocks.ANVIL.defaultBlockState());
                en(level, cx + 1, y, cz + 1, Blocks.BLAST_FURNACE.defaultBlockState());
                en(level, cx - 1, y, cz - 1, Blocks.IRON_BLOCK.defaultBlockState());
                en(level, cx - 1, y + 1, cz - 1, Blocks.LANTERN.defaultBlockState());
            }
            case 2 -> {                                                              // lectura
                en(level, cx, y, cz, Blocks.ENCHANTING_TABLE.defaultBlockState());
                for (int[] d : new int[][]{{2, 2}, {-2, 2}, {2, -2}, {-2, -2}}) {
                    if (Math.hypot(cx + d[0], cz + d[1]) > 14 || Math.hypot(cx + d[0], cz + d[1]) < RADIO_NUCLEO + 1.5) continue;
                    en(level, cx + d[0], y, cz + d[1], LIBROS);
                    en(level, cx + d[0], y + 1, cz + d[1], vela(random));
                }
            }
            case 3 -> {                                                              // ara
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) en(level, cx + a, y - 1, cz + b, Blocks.GILDED_BLACKSTONE.defaultBlockState());
                }
                en(level, cx, y, cz, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
                en(level, cx, y + 1, cz, OBSIDIANA);
                for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) en(level, cx + d[0], y, cz + d[1], vela(random));
            }
            case 4 -> {                                                              // jaula
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        for (int h = 0; h <= 3; h++) {
                            en(level, cx + a, y + h, cz + b, h == 3 ? CINCELADO : a == 0 && b == 0 ? h == 0 ? CALAVERA : AIRE : Blocks.IRON_BARS.defaultBlockState());
                        }
                    }
                }
            }
            default -> {                                                             // colmillos de la hidra
                en(level, cx, y, cz, Blocks.DARK_PRISMARINE.defaultBlockState());
                en(level, cx, y + 1, cz, Blocks.DARK_PRISMARINE.defaultBlockState());
                en(level, cx, y + 2, cz, Blocks.SOUL_LANTERN.defaultBlockState());
                for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
                    en(level, cx + d[0], y, cz + d[1], Blocks.BONE_BLOCK.defaultBlockState());
                    en(level, cx + d[0], y + 1, cz + d[1], Blocks.BONE_BLOCK.defaultBlockState());
                    en(level, cx + d[0], y + 2, cz + d[1], Blocks.END_ROD.defaultBlockState());
                }
            }
        }
    }
}
