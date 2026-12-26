package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.ModItems;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static com.ancestralcraft.limbo.LimboSantuarioGenerator.*;

/**
 * Rompecabezas del palacio: cuatro altares que piden el sello de su color. Con los cuatro
 * colocados, el muro falso tras el trono se derrumba y abre el pasadizo al gran lago.
 * El estado vive en los propios bloques (vitrales sobre los altares), así que sobrevive a reinicios.
 */
public final class LimboAltares {

    private static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, AncestralCraft.id("limbo"));

    private LimboAltares() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.dimension().equals(LIMBO)) {
                return InteractionResult.PASS;
            }
            int i = indiceAltar(hit.getBlockPos());
            if (i < 0) {
                return InteractionResult.PASS;
            }
            if (world.isClientSide() || !(world instanceof ServerLevel level) || !(player instanceof ServerPlayer jugador)) {
                return InteractionResult.SUCCESS;
            }

            ItemStack enMano = player.getItemInHand(hand);
            if (lleno(level, i)) {
                jugador.sendSystemMessage(Component.translatable("msg.ancestralcraft.altar_lleno"), true);
                return InteractionResult.SUCCESS;
            }
            if (!enMano.is(sello(i))) {
                Component aviso = esSello(enMano)
                        ? Component.translatable("msg.ancestralcraft.altar_rechaza", nombreSello(i))
                        : Component.translatable("msg.ancestralcraft.altar_vacio", Component.translatable("color.ancestralcraft." + COLORES_ALTAR[i]));
                jugador.sendSystemMessage(aviso, true);
                return InteractionResult.SUCCESS;
            }

            enMano.consume(1, player);
            colocarSello(level, i);
            if (todosLlenos(level)) {
                abrirPasadizo(level);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static BlockPos hueco(int i) {
        return new BlockPos(ALTARES[i][0], ALTARES[i][1], ALTARES[i][2]);
    }

    private static int indiceAltar(BlockPos pos) {
        for (int i = 0; i < ALTARES.length; i++) {
            BlockPos h = hueco(i);
            if (pos.getX() == h.getX() && pos.getZ() == h.getZ() && Math.abs(pos.getY() - h.getY()) <= 2) {
                return i;
            }
        }
        return -1;
    }

    private static Item sello(int i) {
        return switch (i) {
            case 0 -> ModItems.SELLO_NEGRO;
            case 1 -> ModItems.SELLO_BLANCO;
            case 2 -> ModItems.SELLO_ROJO;
            default -> ModItems.SELLO_AMARILLO;
        };
    }

    private static boolean esSello(ItemStack stack) {
        for (int i = 0; i < 4; i++) {
            if (stack.is(sello(i))) return true;
        }
        return false;
    }

    private static boolean lleno(ServerLevel level, int i) {
        return level.getBlockState(hueco(i).above()).equals(vidrioDeColor(COLORES_ALTAR[i]));
    }

    private static boolean todosLlenos(ServerLevel level) {
        for (int i = 0; i < ALTARES.length; i++) {
            if (!lleno(level, i)) return false;
        }
        return true;
    }

    private static void colocarSello(ServerLevel level, int i) {
        BlockPos h = hueco(i);
        String color = COLORES_ALTAR[i];
        level.setBlock(h.above(), vidrioDeColor(color), 3);
        level.setBlock(h.above(2), velaDeColor(color, 4, true), 3);
        // Enciende las velitas del pedestal y la vela de este color sobre la puerta falsa.
        for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            BlockPos v = h.offset(d[0], -1, d[1]);
            BlockState estado = level.getBlockState(v);
            if (estado.hasProperty(CandleBlock.LIT)) level.setBlock(v, estado.setValue(CandleBlock.LIT, true), 3);
        }
        BlockPos velaPuerta = new BlockPos(VELAS_PUERTA_X[i], VELA_PUERTA_Y, VELA_PUERTA_Z);
        BlockState vp = level.getBlockState(velaPuerta);
        if (vp.hasProperty(CandleBlock.LIT)) level.setBlock(velaPuerta, vp.setValue(CandleBlock.LIT, true), 3);

        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, h.getX() + 0.5, h.getY() + 1.5, h.getZ() + 0.5, 30, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, h, com.ancestralcraft.sound.ModSounds.SELLO_COLOCADO, SoundSource.BLOCKS, 1.5F, 1.0F);
        int colocados = 0;
        for (int k = 0; k < ALTARES.length; k++) if (lleno(level, k)) colocados++;
        avisar(level, h, Component.translatable("msg.ancestralcraft.altar_arde", nombreSello(i), colocados));
    }

    private static void abrirPasadizo(ServerLevel level) {
        for (int x = PUERTA_SECRETA_X0; x <= PUERTA_SECRETA_X1; x++) {
            for (int z = PUERTA_SECRETA_Z0; z <= PUERTA_SECRETA_Z1; z++) {
                for (int h = 1; h <= PUERTA_SECRETA_ALTO; h++) {
                    BlockPos p = new BlockPos(x, SUELO_Y + h, z);
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, x + 0.5, p.getY() + 0.5, z + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
                }
            }
        }
        List<BlockPos> abiertos = new ArrayList<>();
        for (int x = PUERTA_SECRETA_X0; x <= PUERTA_SECRETA_X1; x++) {
            for (int z = PUERTA_SECRETA_Z0; z <= PUERTA_SECRETA_Z1; z++) abiertos.add(new BlockPos(x, SUELO_Y + 1, z));
        }
        LimboMapa.actualizar(level, abiertos);                        // las almas guía ya pueden pasar por aquí
        BlockPos centro = new BlockPos(10, SUELO_Y + 3, PUERTA_SECRETA_Z0);
        level.sendParticles(ParticleTypes.SCULK_SOUL, centro.getX() + 0.5, centro.getY(), centro.getZ() + 0.5, 60, 1.2, 1.5, 0.6, 0.05);
        level.playSound(null, centro, com.ancestralcraft.sound.ModSounds.PASADIZO, SoundSource.BLOCKS, 3.0F, 1.0F);
        level.playSound(null, centro, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2.0F, 0.5F);
        avisar(level, centro, Component.translatable("msg.ancestralcraft.pasadizo"));
    }

    private static Component nombreSello(int i) {
        return Component.translatable("item.ancestralcraft.sello_" + COLORES_ALTAR[i]);
    }

    private static void avisar(ServerLevel level, BlockPos pos, Component texto) {
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(pos) < 96 * 96) {
                p.sendSystemMessage(texto);
            }
        }
    }
}
