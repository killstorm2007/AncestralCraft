package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

import static com.ancestralcraft.limbo.LimboSantuarioGenerator.ALTARES;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.COLORES_ALTAR;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.FORTALEZA_X;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.FORTALEZA_Z;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.SUELO_Y;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.cofre;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.poner;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.vela;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.velaDeColor;

/**
 * Ambiente y pistas de la fortaleza: un santuario por sello, el patio (cementerio, jardín muerto,
 * campamento y ruinas), el monumento de la entrada y el cuarto del tesoro tras el trono.
 *
 * <p>Se aplica también a los Limbos que ya existían. Por eso nunca toca los altares, la puerta falsa,
 * sus velas ni los cofres de antes: un sello ya colocado sigue en su sitio.</p>
 */
public final class LimboDecoracion {

    private static final ResourceKey<LootTable> BOTIN_TESORO = ResourceKey.create(
            Registries.LOOT_TABLE, AncestralCraft.id("chests/limbo_tesoro"));
    /** Marca enterrada bajo la arena de llegada: la decoración ya está puesta. */
    private static final BlockPos MARCADOR = new BlockPos(2, SUELO_Y - 6, 0);
    /** Línea del suelo del salón que lleva cada color hasta la puerta falsa. */
    private static final int[] LINEA_X = {9, 10, 11, 12};

    private static final BlockState AIRE = Blocks.AIR.defaultBlockState();
    private static final BlockState LADRILLO = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState CINCELADO = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    private static final BlockState PULIDO = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState CADENA = Blocks.IRON_CHAIN.defaultBlockState();
    private static final BlockState FAROL = Blocks.SOUL_LANTERN.defaultBlockState();

    private LimboDecoracion() {
    }

    static void decorarSiNecesario(ServerLevel level) {
        if (level.getBlockState(MARCADOR).is(Blocks.REINFORCED_DEEPSLATE)) return;
        RandomSource random = RandomSource.create(level.getSeed() ^ 0x5341_4E54L);
        for (int i = 0; i < ALTARES.length; i++) {
            santuario(level, random, i);
            lineaDeColor(level, i);
        }
        monumento(level);
        cementerio(level, random);
        jardinMuerto(level, random);
        campamento(level, random);
        ruinas(level, random);
        cuartoDelTesoro(level, random);
        for (LimboAtriles.Atril a : LimboAtriles.ATRILES) {
            LimboAtriles.colocar(level, a);
        }
        level.setBlock(MARCADOR, Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
        AncestralCraft.LOGGER.info("Fortaleza del Limbo decorada (santuarios, patio y cuarto del tesoro).");
    }

    // =========================================================
    // SANTUARIOS DE LOS SELLOS
    // =========================================================

    private static BlockState concreto(int i) {
        return switch (i) {
            case 0 -> Blocks.CONCRETE.black().defaultBlockState();
            case 1 -> Blocks.CONCRETE.white().defaultBlockState();
            case 2 -> Blocks.CONCRETE.red().defaultBlockState();
            default -> Blocks.CONCRETE.yellow().defaultBlockState();
        };
    }

    private static BlockState suelo(int i, RandomSource r) {
        int n = r.nextInt(10);
        Block b = switch (i) {
            case 0 -> n < 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : n < 7 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.BLACKSTONE;
            case 1 -> n < 5 ? Blocks.SNOW_BLOCK : n < 8 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE;
            case 2 -> n < 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : n < 8 ? Blocks.NETHER_WART_BLOCK : Blocks.RED_NETHER_BRICKS;
            default -> n < 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : n < 8 ? Blocks.GILDED_BLACKSTONE : Blocks.RAW_GOLD_BLOCK;
        };
        return b.defaultBlockState();
    }

    private static BlockState columna(int i, int h) {
        boolean remate = h == 1 || h == 10;
        Block b = switch (i) {
            case 0 -> remate ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BASALT;
            case 1 -> remate ? Blocks.SNOW_BLOCK : h % 4 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
            case 2 -> remate ? Blocks.CHISELED_POLISHED_BLACKSTONE : h == 5 ? Blocks.SHROOMLIGHT : Blocks.RED_NETHER_BRICKS;
            default -> remate ? Blocks.GOLD_BLOCK : h == 5 ? Blocks.OCHRE_FROGLIGHT : Blocks.GILDED_BLACKSTONE;
        };
        return b.defaultBlockState();
    }

    /**
     * Cuarto de un altar. {@code adx} va de 16 (puerta del salón) a 26 (muro exterior) y {@code f} es la
     * distancia al altar. Se dejan libres las puertas, la escalera al piso alto y el paso alrededor.
     */
    private static void santuario(ServerLevel level, RandomSource random, int i) {
        int lado = Integer.signum(ALTARES[i][0]);
        int zAltar = ALTARES[i][2];
        boolean fondo = zAltar > FORTALEZA_Z;                   // los cuartos del fondo comparten sitio con la escalera
        int f0 = fondo ? -4 : -5;
        int f1 = fondo ? 3 : 6;

        for (int adx = 16; adx <= 26; adx++) {
            for (int f = f0; f <= f1; f++) {
                int x = FORTALEZA_X + lado * adx;
                boolean senda = f == 0 && adx < 20;
                boolean anillo = Math.max(Math.abs(adx - 21), Math.abs(f)) == 2;
                poner(level, x, SUELO_Y, zAltar + f, senda || anillo ? concreto(i) : suelo(i, random));
            }
        }
        for (int adx : new int[]{18, 24}) {
            for (int f : new int[]{-3, 3}) {
                int x = FORTALEZA_X + lado * adx;
                for (int h = 1; h <= 10; h++) {
                    poner(level, x, SUELO_Y + h, zAltar + f, columna(i, h));
                }
            }
        }
        // Lámpara sobre el altar, del color del sello.
        int x = ALTARES[i][0];
        poner(level, x, SUELO_Y + 10, zAltar, CADENA);
        poner(level, x, SUELO_Y + 9, zAltar, switch (i) {
            case 0 -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            case 1 -> Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
            case 2 -> Blocks.SHROOMLIGHT.defaultBlockState();
            default -> Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        });
        for (int[] d : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            poner(level, x + d[0], SUELO_Y + 10, zAltar + d[1], CADENA);
            poner(level, x + d[0], SUELO_Y + 9, zAltar + d[1], LimboSantuarioGenerator.linterna());
        }

        // Objetos junto a las dos paredes, a los lados de las puertas.
        int[] filas = fondo ? new int[]{f0} : new int[]{f0, f1};
        for (int f : filas) {
            int haciaDentro = f < 0 ? 1 : -1;
            for (int adx : new int[]{16, 17, 23, 24, 25, 26}) {
                adorno(level, random, i, FORTALEZA_X + lado * adx, zAltar + f, adx, haciaDentro);
            }
        }
        if (fondo) {
            for (int adx : new int[]{25, 26}) {
                adorno(level, random, i, FORTALEZA_X + lado * adx, zAltar + f1, adx, -1);
            }
        }
    }

    private static void adorno(ServerLevel level, RandomSource random, int i, int x, int z, int adx, int dentro) {
        int y = SUELO_Y + 1;
        BlockState candil = velaDeColor(COLORES_ALTAR[i], 2 + random.nextInt(3), true);
        switch (i) {
            case 0 -> {                                             // cripta: ataúdes, huesos y telarañas
                if (adx == 24 || adx == 16) {
                    ataud(level, x, z, dentro);
                } else if (adx == 26 || adx == 17) {
                    poner(level, x, y, z, Blocks.BONE_BLOCK.defaultBlockState());
                    poner(level, x, y + 1, z, random.nextBoolean() ? Blocks.SKELETON_SKULL.defaultBlockState() : candil);
                } else {
                    poner(level, x, y, z, random.nextBoolean() ? Blocks.WITHER_SKELETON_SKULL.defaultBlockState() : candil);
                }
                poner(level, x, SUELO_Y + 10, z, Blocks.COBWEB.defaultBlockState());
            }
            case 1 -> {                                             // capilla helada: carámbanos y nieve
                int alto = 1 + random.nextInt(adx == 26 || adx == 16 ? 5 : 2);
                for (int h = 0; h < alto; h++) {
                    poner(level, x, y + h, z, (h == alto - 1 ? Blocks.SNOW_BLOCK : Blocks.BLUE_ICE).defaultBlockState());
                }
                poner(level, x, y + alto, z, random.nextBoolean() ? Blocks.SNOW.defaultBlockState() : candil);
                for (int h = 10; h > 10 - 1 - random.nextInt(3); h--) {
                    poner(level, x, SUELO_Y + h, z, Blocks.PACKED_ICE.defaultBlockState());
                }
            }
            case 2 -> {                                             // cámara de sacrificio: brasas y cadenas
                if (adx % 2 == 0) {
                    poner(level, x, y - 1, z, Blocks.MAGMA_BLOCK.defaultBlockState());
                    for (int h = 10; h >= 5; h--) poner(level, x, SUELO_Y + h, z, CADENA);
                    poner(level, x, SUELO_Y + 4, z, Blocks.SKELETON_SKULL.defaultBlockState());
                } else {
                    poner(level, x, y, z, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
                    poner(level, x, y + 1, z, candil);
                }
            }
            default -> {                                            // santuario dorado
                if (adx % 2 == 0) {
                    poner(level, x, y, z, Blocks.GOLD_BLOCK.defaultBlockState());
                    poner(level, x, y + 1, z, random.nextBoolean() ? candil : Blocks.RAW_GOLD_BLOCK.defaultBlockState());
                } else {
                    poner(level, x, y, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                    poner(level, x, y + 1, z, Blocks.LANTERN.defaultBlockState());
                }
            }
        }
    }

    private static void ataud(ServerLevel level, int x, int z, int dentro) {
        poner(level, x, SUELO_Y + 1, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        poner(level, x, SUELO_Y + 2, z, Blocks.SKELETON_SKULL.defaultBlockState());
        poner(level, x, SUELO_Y + 1, z + dentro, Blocks.DARK_OAK_SLAB.defaultBlockState());
    }

    /** Franja de color en el suelo del salón: de la puerta de cada santuario a la puerta falsa. */
    private static void lineaDeColor(ServerLevel level, int i) {
        int lado = Integer.signum(ALTARES[i][0]);
        int zPuerta = ALTARES[i][2];
        // La del santuario blanco rodea el estrado del trono por delante.
        int zCruce = i == 1 ? FORTALEZA_Z + 19 : zPuerta;
        int destino = LINEA_X[i];
        for (int adx = 15; adx >= 12; adx--) tinte(level, i, FORTALEZA_X + lado * adx, zPuerta);
        int x = FORTALEZA_X + lado * 12;
        for (int z = zPuerta; z != zCruce; z += Integer.signum(zCruce - zPuerta)) tinte(level, i, x, z);
        for (; x != destino; x += Integer.signum(destino - x)) tinte(level, i, x, zCruce);
        for (int z = zCruce; z <= FORTALEZA_Z + 28; z++) tinte(level, i, destino, z);
    }

    private static void tinte(ServerLevel level, int i, int x, int z) {
        poner(level, x, SUELO_Y, z, concreto(i));
    }

    // =========================================================
    // PATIO
    // =========================================================

    /** Obelisco en mitad de la calzada, con una vela de cada color: presenta los cuatro sellos. */
    private static void monumento(ServerLevel level) {
        int z = FORTALEZA_Z - 24;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                poner(level, dx, SUELO_Y + 1, z + dz, dx == 0 || dz == 0 ? CINCELADO : PULIDO);
            }
        }
        for (int h = 2; h <= 7; h++) poner(level, 0, SUELO_Y + h, z, h == 4 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : PULIDO);
        poner(level, 0, SUELO_Y + 8, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        poner(level, 0, SUELO_Y + 9, z, FAROL);
        int[][] esquinas = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};       // como los altares: oeste negro y blanco, este rojo y amarillo
        for (int i = 0; i < 4; i++) {
            poner(level, esquinas[i][0], SUELO_Y + 2, z + esquinas[i][1], velaDeColor(COLORES_ALTAR[i], 4, true));
        }
    }

    /** Deja libre una zona del patio (quita escombros sueltos), salvo los pebeteros de la retícula. */
    private static void despejar(ServerLevel level, int dx0, int dx1, int dz0, int dz1) {
        for (int dx = dx0; dx <= dx1; dx++) {
            for (int dz = dz0; dz <= dz1; dz++) {
                if (esPebetero(dx, dz, 0)) continue;
                for (int h = 1; h <= 8; h++) poner(level, FORTALEZA_X + dx, SUELO_Y + h, FORTALEZA_Z + dz, AIRE);
            }
        }
    }

    private static boolean esPebetero(int dx, int dz, int margen) {
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        return (Math.abs(ax - 20) <= margen || Math.abs(ax - 36) <= margen)
                && (Math.abs(az - 20) <= margen || Math.abs(az - 36) <= margen);
    }

    private static void patio(ServerLevel level, int dx, int h, int dz, BlockState b) {
        poner(level, FORTALEZA_X + dx, SUELO_Y + h, FORTALEZA_Z + dz, b);
    }

    private static void cementerio(ServerLevel level, RandomSource random) {
        int x0 = -34, x1 = -10, z0 = -40, z1 = -15;
        despejar(level, x0, x1, z0, z1);
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                boolean borde = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                if (borde) {
                    if (dx == x1 && Math.abs(dz + 28) <= 1) continue;                // entrada desde la calzada
                    boolean poste = (dx == x0 || dx == x1) && (dz == z0 || dz == z1) || (dx + dz) % 6 == 0
                            || dx == x1 && Math.abs(dz + 28) == 2;
                    patio(level, dx, 1, dz, poste ? LADRILLO : Blocks.IRON_BARS.defaultBlockState());
                    if (poste) patio(level, dx, 2, dz, random.nextInt(3) == 0 ? FAROL : Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
                } else if (!esPebetero(dx, dz, 0)) {
                    patio(level, dx, 0, dz, (random.nextInt(4) == 0 ? Blocks.COARSE_DIRT : Blocks.PODZOL).defaultBlockState());
                }
            }
        }
        for (int dz = z0 + 4; dz <= z1 - 4; dz += 5) {
            for (int dx = x0 + 3; dx <= x1 - 3; dx += 4) {
                boolean cripta = Math.abs(dx + 29) <= 5 && Math.abs(dz + 28) <= 5;
                boolean senda = Math.abs(dz + 28) <= 1;
                if (cripta || senda || esPebetero(dx, dz, 2) || random.nextInt(8) == 0) continue;
                tumba(level, random, dx, dz);
            }
        }
        // Sendero hasta la cripta.
        for (int dx = -25; dx <= x1; dx++) {
            for (int g = -1; g <= 1; g++) patio(level, dx, 0, -28 + g, Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState());
        }
        cripta(level, random, -29, -28);
        arbolMuerto(level, random, -14, -18);
        arbolMuerto(level, random, -13, -37);
    }

    private static void tumba(ServerLevel level, RandomSource random, int dx, int dz) {
        switch (random.nextInt(3)) {
            case 0 -> {
                patio(level, dx, 1, dz, PULIDO);
                patio(level, dx, 2, dz, Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState());
            }
            case 1 -> {                                                                // cruz
                patio(level, dx, 1, dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                patio(level, dx, 2, dz, LADRILLO);
                patio(level, dx, 3, dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                patio(level, dx - 1, 2, dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                patio(level, dx + 1, 2, dz, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
            default -> patio(level, dx, 1, dz, CINCELADO);
        }
        patio(level, dx, 0, dz + 1, Blocks.SOUL_SOIL.defaultBlockState());
        patio(level, dx, 0, dz + 2, Blocks.SOUL_SOIL.defaultBlockState());
        int n = random.nextInt(5);
        if (n < 2) patio(level, dx, 1, dz + 1, vela(random));
        else if (n == 2) patio(level, dx, 1, dz + 2, Blocks.SKELETON_SKULL.defaultBlockState());
    }

    private static void cripta(ServerLevel level, RandomSource random, int cx, int cz) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                patio(level, cx + dx, 0, cz + dz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                if (m == 4) continue;
                boolean puerta = dx == 3 && Math.abs(dz) <= 1;
                for (int h = 1; h <= 5; h++) {
                    boolean hueco = m < 3 || puerta && h <= 3;
                    patio(level, cx + dx, h, cz + dz, hueco && h < 5 ? AIRE : LimboSantuarioGenerator.muro(random));
                }
                if (m <= 2) patio(level, cx + dx, 6, cz + dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
                if (m <= 1) patio(level, cx + dx, 7, cz + dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }
        patio(level, cx, 8, cz, Blocks.DEEPSLATE_TILE_WALL.defaultBlockState());
        patio(level, cx, 9, cz, FAROL);
        patio(level, cx, 4, cz, LimboSantuarioGenerator.linterna());
        for (int dz : new int[]{-2, 2}) {
            for (int dx = -2; dx <= 0; dx++) patio(level, cx + dx, 1, cz + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
            patio(level, cx - 2, 2, cz + dz, Blocks.SKELETON_SKULL.defaultBlockState());
            patio(level, cx + 2, 4, cz + dz, Blocks.COBWEB.defaultBlockState());
        }
        cofre(level, random, FORTALEZA_X + cx - 2, SUELO_Y + 1, FORTALEZA_Z + cz);
        girarCofre(level, FORTALEZA_X + cx - 2, SUELO_Y + 1, FORTALEZA_Z + cz, Direction.EAST);
    }

    private static void jardinMuerto(ServerLevel level, RandomSource random) {
        int x0 = 10, x1 = 34, z0 = -40, z1 = -15;
        despejar(level, x0, x1, z0, z1);
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                if (esPebetero(dx, dz, 0)) continue;
                double r = Math.hypot(dx - 22, dz + 28);
                if (r <= 12.5 && random.nextInt(12) != 0) {
                    boolean senda = Math.abs(dz + 28) <= 1 || Math.abs(dx - 22) <= 1;
                    int n = random.nextInt(6);
                    patio(level, dx, 0, dz, (senda ? Blocks.DEEPSLATE_TILES : n < 3 ? Blocks.PALE_MOSS_BLOCK
                            : n < 5 ? Blocks.COARSE_DIRT : Blocks.PODZOL).defaultBlockState());
                    if (!senda && r > 5.5 && !esPebetero(dx, dz, 1)) {
                        int p = random.nextInt(14);
                        if (p == 0) patio(level, dx, 1, dz, Blocks.DEAD_BUSH.defaultBlockState());
                        else if (p <= 2) patio(level, dx, 1, dz, Blocks.PALE_MOSS_CARPET.defaultBlockState());
                    }
                }
            }
        }
        // Fuente de almas: pila redonda con fuego azul, columna y faroles. Sin agua, que aquí roba corazones.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 4.3) continue;
                patio(level, 22 + dx, 0, -28 + dz, d > 3.3 ? PULIDO : Blocks.SOUL_SOIL.defaultBlockState());
                if (d > 3.3) patio(level, 22 + dx, 1, -28 + dz, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
                else if (d > 1.5) patio(level, 22 + dx, 1, -28 + dz, Blocks.SOUL_FIRE.defaultBlockState());
            }
        }
        for (int h = 1; h <= 5; h++) patio(level, 22, h, -28, h == 5 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : CINCELADO);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            patio(level, 22 + d[0], 1, -28 + d[1], PULIDO);
            patio(level, 22 + d[0], 5, -28 + d[1], Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            patio(level, 22 + d[0], 4, -28 + d[1], LimboSantuarioGenerator.linterna());
        }
        for (int[] d : new int[][]{{14, -35}, {15, -22}, {29, -35}, {30, -22}, {26, -18}, {17, -38}}) {
            arbolMuerto(level, random, d[0], d[1]);
        }
        // Bancos de piedra mirando a la fuente.
        for (int g : new int[]{-1, 0, 1}) {
            patio(level, 22 + g, 1, -35, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            patio(level, 22 + g, 1, -21, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        }
    }

    private static void arbolMuerto(ServerLevel level, RandomSource random, int dx, int dz) {
        BlockState madera = Blocks.PALE_OAK_WOOD.defaultBlockState();
        int alto = 5 + random.nextInt(4);
        for (int h = 1; h <= alto; h++) patio(level, dx, h, dz, madera);
        for (int rama = 0; rama < 4; rama++) {
            Direction d = Direction.from2DDataValue(rama);
            int h = 3 + random.nextInt(alto - 3);
            int largo = 1 + random.nextInt(3);
            for (int k = 1; k <= largo; k++) {
                patio(level, dx + d.getStepX() * k, h + k / 2, dz + d.getStepZ() * k, madera);
                if (k % 2 == 0) patio(level, dx + d.getStepX() * k, h + k / 2 - 1, dz + d.getStepZ() * k, madera);
            }
            if (largo == 3) {
                patio(level, dx + d.getStepX() * 3, h, dz + d.getStepZ() * 3, LimboSantuarioGenerator.linterna());
            }
        }
    }

    /** Campamento de exploradores que no salieron: tiendas, hoguera y provisiones (patio oeste). */
    private static void campamento(ServerLevel level, RandomSource random) {
        int cx = -38, cz = 9;
        despejar(level, cx - 6, cx + 6, cz - 3, cz + 8);
        patio(level, cx, 0, cz + 3, Blocks.SOUL_SOIL.defaultBlockState());
        patio(level, cx, 1, cz + 3, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        for (int[] d : new int[][]{{2, 3}, {-2, 3}, {0, 1}}) {
            patio(level, cx + d[0], 1, cz + d[1], Blocks.STRIPPED_PALE_OAK_LOG.defaultBlockState());
        }
        for (int lado : new int[]{-1, 1}) {
            int tz = cz + 3 + lado * 4;
            BlockState lona = (lado < 0 ? Blocks.WOOL.gray() : Blocks.WOOL.brown()).defaultBlockState();
            for (int a = -2; a <= 1; a++) {
                patio(level, cx + a, 1, tz - 1, lona);
                patio(level, cx + a, 1, tz + 1, lona);
                patio(level, cx + a, 2, tz, lona);
                patio(level, cx + a, 1, tz, a == -2 ? lona : Blocks.CARPET.red().defaultBlockState());
            }
            if (lado > 0) patio(level, cx - 1, 2, tz, AIRE);                           // rasgada
        }
        patio(level, cx + 4, 1, cz + 1, Blocks.BARREL.defaultBlockState());
        patio(level, cx + 4, 1, cz + 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        patio(level, cx + 4, 2, cz + 1, Blocks.LANTERN.defaultBlockState());
        patio(level, cx - 4, 1, cz + 2, Blocks.SKELETON_SKULL.defaultBlockState());
        patio(level, cx - 4, 1, cz + 5, Blocks.BONE_BLOCK.defaultBlockState());
        patio(level, cx + 3, 1, cz + 6, Blocks.SKELETON_SKULL.defaultBlockState());
        cofre(level, random, FORTALEZA_X + cx - 4, SUELO_Y + 1, FORTALEZA_Z + cz + 3);
        girarCofre(level, FORTALEZA_X + cx - 4, SUELO_Y + 1, FORTALEZA_Z + cz + 3, Direction.EAST);
    }

    /** Templete circular en ruinas (patio este) y estatuas rotas al fondo. */
    private static void ruinas(ServerLevel level, RandomSource random) {
        int cx = 38, cz = 12;
        despejar(level, cx - 5, cx + 5, cz - 5, cz + 5);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.hypot(dx, dz) <= 5.2 && random.nextInt(7) != 0) {
                    patio(level, cx + dx, 0, cz + dz, (random.nextInt(3) == 0 ? Blocks.PALE_MOSS_BLOCK : Blocks.CRACKED_DEEPSLATE_TILES).defaultBlockState());
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            int dx = (int) Math.round(Math.cos(k * Math.PI / 4) * 4);
            int dz = (int) Math.round(Math.sin(k * Math.PI / 4) * 4);
            int alto = k % 3 == 0 ? 6 : 1 + random.nextInt(4);
            for (int h = 1; h <= alto; h++) {
                patio(level, cx + dx, h, cz + dz, h == 1 || h == 6 ? CINCELADO : h == alto ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : LADRILLO);
            }
        }
        patio(level, cx, 1, cz, CINCELADO);
        patio(level, cx, 2, cz, Blocks.SOUL_CAMPFIRE.defaultBlockState());

        for (int[] e : new int[][]{{38, 28}, {-38, 28}}) {
            despejar(level, e[0] - 2, e[0] + 2, e[1] - 2, e[1] + 4);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) patio(level, e[0] + dx, 1, e[1] + dz, LADRILLO);
            }
            for (int h = 2; h <= 5; h++) patio(level, e[0], h, e[1], h == 5 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : PULIDO);
            patio(level, e[0] - 1, 4, e[1], Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            patio(level, e[0] + 1, 4, e[1], Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            patio(level, e[0] + 1, 1, e[1] + 3, CINCELADO);                          // la cabeza, caída en el suelo
            patio(level, e[0] + 2, 1, e[1] + 3, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        }
    }

    // =========================================================
    // CUARTO DEL TESORO (sala tras la puerta falsa, al oeste del pozo)
    // =========================================================

    private static void cuartoDelTesoro(ServerLevel level, RandomSource random) {
        int z0 = FORTALEZA_Z + 31, z1 = FORTALEZA_Z + 39, zc = FORTALEZA_Z + 35;
        int xOeste = FORTALEZA_X - 14, xEste = FORTALEZA_X + 2;
        for (int x = xOeste; x <= xEste; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean alfombra = Math.abs(z - zc) <= 1;
                boolean cenefa = Math.abs(z - zc) == 2 || z == z0 || z == z1;
                poner(level, x, SUELO_Y, z, alfombra ? Blocks.CONCRETE.purple().defaultBlockState()
                        : cenefa ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                        : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        // Camino de oro desde la puerta falsa hasta la sala.
        for (int x = xEste + 1; x <= FORTALEZA_X + 12; x++) {
            poner(level, x, SUELO_Y, z0, Blocks.GILDED_BLACKSTONE.defaultBlockState());
        }
        for (int x : new int[]{-11, -6, -1}) {
            for (int z : new int[]{z0 + 1, z1 - 1}) {
                for (int h = 1; h <= 13; h++) {
                    poner(level, x, SUELO_Y + h, z, (h == 1 || h == 13 ? Blocks.GOLD_BLOCK
                            : h == 5 || h == 9 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BASALT).defaultBlockState());
                }
                int dentro = z < zc ? 1 : -1;
                poner(level, x, SUELO_Y + 6, z + dentro, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                poner(level, x, SUELO_Y + 5, z + dentro, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            }
        }
        for (int x : new int[]{-8, -3}) {                                              // lámparas de cadena
            for (int h = 13; h >= 9; h--) poner(level, x, SUELO_Y + h, zc, CADENA);
            poner(level, x, SUELO_Y + 8, zc, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                poner(level, x + d.getStepX(), SUELO_Y + 8, zc + d.getStepZ(), Blocks.GOLD_BLOCK.defaultBlockState());
                poner(level, x + d.getStepX(), SUELO_Y + 9, zc + d.getStepZ(), vela(random));
            }
        }
        // Montones de oro en las esquinas del fondo y contra los muros.
        monton(level, random, -13, z0 + 1, 3);
        monton(level, random, -13, z1 - 1, 3);
        monton(level, random, -4, z0, 2);
        monton(level, random, -8, z1, 2);

        // Vitrinas: una gema bajo cristal.
        Block[] gemas = {Blocks.DIAMOND_BLOCK, Blocks.EMERALD_BLOCK, Blocks.AMETHYST_BLOCK};
        int[][] sitios = {{-5, z1 - 2}, {-9, z0 + 2}, {1, z1 - 2}};
        for (int k = 0; k < 3; k++) {
            poner(level, sitios[k][0], SUELO_Y + 1, sitios[k][1], Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
            poner(level, sitios[k][0], SUELO_Y + 2, sitios[k][1], gemas[k].defaultBlockState());
            poner(level, sitios[k][0], SUELO_Y + 3, sitios[k][1], Blocks.GLASS.defaultBlockState());
        }
        // Estrado del fondo con los tres cofres principales, y otros tres junto a los muros.
        for (int z = zc - 1; z <= zc + 1; z++) {
            poner(level, -14, SUELO_Y + 1, z, Blocks.GOLD_BLOCK.defaultBlockState());
            poner(level, -13, SUELO_Y + 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            cofreTesoro(level, random, -14, SUELO_Y + 2, z, Direction.EAST);
        }
        cofreTesoro(level, random, -1, SUELO_Y + 1, z0 + 2, Direction.SOUTH);
        cofreTesoro(level, random, -2, SUELO_Y + 1, z1, Direction.NORTH);
        cofreTesoro(level, random, 1, SUELO_Y + 1, z0, Direction.SOUTH);
        for (int[] p : new int[][]{{-12, zc - 2}, {-12, zc + 2}}) {
            poner(level, p[0], SUELO_Y + 1, p[1], Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
            poner(level, p[0], SUELO_Y + 2, p[1], Blocks.DYED_CANDLE.yellow().defaultBlockState()
                    .setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true));
        }
    }

    private static void monton(ServerLevel level, RandomSource random, int cx, int cz, int radio) {
        for (int dx = -radio; dx <= radio; dx++) {
            for (int dz = -radio; dz <= radio; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (x < -14 || z < FORTALEZA_Z + 31 || z > FORTALEZA_Z + 39 || Math.abs(z - FORTALEZA_Z - 35) <= 1) continue;
                int alto = (int) Math.round(radio - Math.hypot(dx, dz) + random.nextDouble() * 0.6);
                for (int h = 1; h <= alto; h++) {
                    BlockPos pos = new BlockPos(x, SUELO_Y + h, z);
                    if (!level.getBlockState(pos).isAir()) break;
                    poner(level, x, SUELO_Y + h, z, (random.nextInt(3) == 0 ? Blocks.RAW_GOLD_BLOCK : Blocks.GOLD_BLOCK).defaultBlockState());
                }
            }
        }
    }

    private static void cofreTesoro(ServerLevel level, RandomSource random, int x, int y, int z, Direction frente) {
        cofre(level, random, x, y, z, BOTIN_TESORO);
        girarCofre(level, x, y, z, frente);
        poner(level, x, y + 1, z, AIRE);
    }

    private static void girarCofre(ServerLevel level, int x, int y, int z, Direction frente) {
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, level.getBlockState(pos).setValue(net.minecraft.world.level.block.ChestBlock.FACING, frente),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
