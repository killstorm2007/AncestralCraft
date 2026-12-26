package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Ruina pequeña del Limbo: un enlosado roto, cuatro columnas a distinta altura y un cofre con provisiones.
 * Da un motivo para explorar las cavernas y ayuda a quien llega desterrado sin nada.
 */
public record RuinaLimboFeature() implements Feature {

    public static final MapCodec<RuinaLimboFeature> CODEC = MapCodec.unit(new RuinaLimboFeature());
    public static final ResourceKey<LootTable> BOTIN =
            ResourceKey.create(Registries.LOOT_TABLE, AncestralCraft.id("chests/limbo_ruina"));

    private static final int RADIO = 3;
    /** Desnivel máximo bajo el enlosado: más allá quedaría colgando. */
    private static final int DESNIVEL = 2;

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, AncestralCraft.id("ruina_limbo"), CODEC);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generador, RandomSource random, BlockPos origen) {
        if (LimboRescate.enEstructura(origen.getX(), origen.getZ()) || !cabe(level, origen)) {
            return false;
        }
        for (int dx = -RADIO; dx <= RADIO; dx++) {
            for (int dz = -RADIO; dz <= RADIO; dz++) {
                boolean borde = Math.abs(dx) == RADIO || Math.abs(dz) == RADIO;
                if (borde && random.nextInt(3) == 0) continue;            // el enlosado está roto
                BlockPos losa = origen.offset(dx, -1, dz);
                setBlock(level, losa, ladrillo(random));
                for (int h = 1; h <= DESNIVEL && !level.getBlockState(losa.below(h)).isSolidRender(); h++) {
                    setBlock(level, losa.below(h), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                }
            }
        }
        int entera = random.nextInt(4);                                   // una columna sigue en pie
        for (int i = 0; i < 4; i++) {
            BlockPos pie = origen.offset(i % 2 == 0 ? -2 : 2, 0, i < 2 ? -2 : 2);
            int alto = i == entera ? 4 : random.nextInt(4);
            for (int h = 0; h < alto; h++) {
                setBlock(level, pie.above(h), h == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : ladrillo(random));
            }
            if (i == entera) {
                setBlock(level, pie.above(alto), Blocks.SOUL_LANTERN.defaultBlockState());
            } else if (alto > 0 && random.nextBoolean()) {
                setBlock(level, pie.above(alto), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
            }
        }
        Direction frente = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        setBlock(level, origen, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, frente));
        RandomizableContainer.setBlockEntityLootTable(level, random, origen, BOTIN);
        setBlock(level, origen.relative(frente.getClockWise()), Blocks.CANDLE.defaultBlockState()
                .setValue(CandleBlock.CANDLES, 1 + random.nextInt(4)).setValue(CandleBlock.LIT, true));
        if (random.nextBoolean()) {
            setBlock(level, origen.relative(frente.getCounterClockWise()), Blocks.SKELETON_SKULL.defaultBlockState());
        }
        return true;
    }

    /** Hueco despejado y suelo casi llano bajo toda la ruina. */
    private static boolean cabe(WorldGenLevel level, BlockPos origen) {
        int firmes = 0;
        for (int dx = -RADIO; dx <= RADIO; dx++) {
            for (int dz = -RADIO; dz <= RADIO; dz++) {
                BlockPos p = origen.offset(dx, 0, dz);
                for (int h = 1; h <= 4; h++) {
                    if (!level.isEmptyBlock(p.above(h))) return false;
                }
                for (int h = 1; h <= DESNIVEL + 1; h++) {
                    BlockState suelo = level.getBlockState(p.below(h));
                    if (!suelo.getFluidState().isEmpty()) return false;
                    if (suelo.isFaceSturdy(level, p.below(h), Direction.UP)) {
                        firmes++;
                        break;
                    }
                }
            }
        }
        int casillas = (2 * RADIO + 1) * (2 * RADIO + 1);
        return firmes >= casillas * 9 / 10;
    }

    private static BlockState ladrillo(RandomSource random) {
        Block b = switch (random.nextInt(6)) {
            case 0, 1 -> Blocks.CRACKED_DEEPSLATE_BRICKS;
            case 2 -> Blocks.CRACKED_DEEPSLATE_TILES;
            case 3 -> Blocks.DEEPSLATE_TILES;
            default -> Blocks.DEEPSLATE_BRICKS;
        };
        return b.defaultBlockState();
    }
}
