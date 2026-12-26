package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static com.ancestralcraft.limbo.LimboSantuarioGenerator.ABISMO_X;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.ABISMO_Z;
import static com.ancestralcraft.limbo.LimboSantuarioGenerator.SUELO_Y;

/**
 * La salida del Limbo a la vista: dos galerías que llevan de las cavernas a la sala del abismo, a este y
 * oeste, y la luz rosa que la señala. Se añaden también a los Limbos ya construidos.
 */
public final class LimboSalida {

    private static final BlockPos MARCADOR = new BlockPos(0, SUELO_Y - 7, 0);
    private static final int INICIO = 20;                              // dentro de la sala
    /** Hasta dónde llega cada galería: fuera de la zona protegida del santuario. */
    static final int BOCA = 74;
    private static final int RADIO = 3;
    private static final DustParticleOptions POLVO = new DustParticleOptions(0xFF5FC8, 3.0F);

    /** Dónde sale cada galería a las cavernas: ahí se levanta la luz. */
    static final AttachmentType<List<BlockPos>> FUERAS = AttachmentRegistry.create(AncestralCraft.id("bocas_salida"),
            b -> b.initializer(List::of).persistent(BlockPos.CODEC.listOf()));

    private LimboSalida() {
    }

    /** Carga la clase: los datos adjuntos deben existir antes de abrir un mundo. */
    static void register() {
    }

    static BlockPos boca(int lado) {
        return new BlockPos(ABISMO_X + lado * BOCA, SUELO_Y + 1, ABISMO_Z);
    }

    static void abrirSiNecesario(ServerLevel level) {
        if (level.getBlockState(MARCADOR).is(Blocks.REINFORCED_DEEPSLATE)) return;
        RandomSource random = RandomSource.create(level.getSeed() ^ 0x53414C49L);
        List<BlockPos> fueras = new ArrayList<>();
        for (int lado : new int[]{-1, 1}) {
            tallar(level, random, lado);
            BlockPos fuera = LimboRescate.unirConCaverna(level, boca(lado), lado);
            fueras.add(fuera);
            balizar(level, fuera);
        }
        level.setAttached(FUERAS, List.copyOf(fueras));
        level.setBlock(MARCADOR, Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
        AncestralCraft.LOGGER.info("Galerías hacia la salida del Limbo abiertas.");
    }

    private static void tallar(ServerLevel level, RandomSource random, int lado) {
        for (int a = INICIO; a <= BOCA; a++) {
            int x = ABISMO_X + lado * a;
            double radio = RADIO + 0.4 * Math.sin(a * 0.45) + Math.max(0, a - BOCA + 8) * 0.25;   // se abre en la boca
            int ancho = (int) Math.ceil(radio);
            for (int dz = -ancho; dz <= ancho; dz++) {
                int z = ABISMO_Z + dz;
                double hueco = 1 - dz * dz / ((radio + 0.5) * (radio + 0.5));
                if (hueco <= 0) continue;
                int alto = Math.max(3, (int) Math.round((radio + 3) * Math.sqrt(hueco)));
                for (int h = 1; h <= alto; h++) poner(level, x, SUELO_Y + h, z, Blocks.AIR.defaultBlockState());
                boolean luz = dz == 0 && a % 8 == 0;
                poner(level, x, SUELO_Y, z, luz ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()
                        : LimboSantuarioGenerator.suelo(random));
                for (int d = 1; d <= 3; d++) {                        // no queda colgando sobre una caverna
                    BlockPos debajo = new BlockPos(x, SUELO_Y - d, z);
                    if (level.getBlockState(debajo).getCollisionShape(level, debajo).isEmpty()) {
                        poner(level, x, SUELO_Y - d, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
            if (a % 4 == 0) {
                int borde = (a % 8 == 0 ? 1 : -1) * (RADIO - 1);
                poner(level, x, SUELO_Y + 1, ABISMO_Z + borde, Blocks.DYED_CANDLE.pink().defaultBlockState()
                        .setValue(CandleBlock.CANDLES, 1 + random.nextInt(4)).setValue(CandleBlock.LIT, true));
            }
        }
        // Dos pilares de luz a los lados de la boca.
        for (int dz : new int[]{-RADIO - 1, RADIO + 1}) {
            for (int h = 0; h <= 5; h++) {
                poner(level, ABISMO_X + lado * BOCA, SUELO_Y + h, ABISMO_Z + dz,
                        h == 0 || h == 3 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                                : h == 5 ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
    }

    /** Donde la galería sale a la caverna: un pilar de luz a un lado del paso. */
    private static void balizar(ServerLevel level, BlockPos fuera) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos pie = fuera.relative(d, 2);
            if (!level.getBlockState(pie).isAir() || !level.getBlockState(pie.above()).isAir() || !level.getBlockState(pie.above(2)).isAir()
                    || !level.getBlockState(pie.below()).isFaceSturdy(level, pie.below(), Direction.UP)) continue;
            poner(level, pie.getX(), pie.getY(), pie.getZ(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            poner(level, pie.getX(), pie.getY() + 1, pie.getZ(), Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            poner(level, pie.getX(), pie.getY() + 2, pie.getZ(), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
            return;
        }
    }

    private static void poner(ServerLevel level, int x, int y, int z, BlockState estado) {
        if (level.getBlockEntity(new BlockPos(x, y, z)) == null) LimboSantuarioGenerator.poner(level, x, y, z, estado);
    }

    /** Columna rosa sobre el abismo y donde las galerías salen a las cavernas; «force» para que se vea desde lejos. */
    public static void emitirLuz(ServerLevel level) {
        if (level.players().isEmpty()) return;
        level.sendParticles(POLVO, true, true, ABISMO_X + 0.5, SUELO_Y + 12, ABISMO_Z + 0.5, 45, 1.2, 9.0, 1.2, 0.0);
        for (BlockPos f : level.getAttachedOrElse(FUERAS, List.of())) {
            level.sendParticles(POLVO, true, true, f.getX() + 0.5, f.getY() + 9, f.getZ() + 0.5, 24, 0.5, 7.0, 0.5, 0.0);
        }
        for (int lado : new int[]{-1, 1}) {
            level.sendParticles(POLVO, true, true, ABISMO_X + lado * LimboSantuarioGenerator.BOCA_ARENA + 0.5, SUELO_Y + 5, 0.5,
                    10, 0.5, 3.0, 2.0, 0.0);
        }
    }
}
