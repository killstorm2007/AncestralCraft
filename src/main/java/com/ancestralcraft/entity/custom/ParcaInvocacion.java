package com.ancestralcraft.entity.custom;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.ModEntityTypes;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;

/**
 * Romper una cama fuera del Limbo invoca a la Parca cerca del jugador.
 */
public final class ParcaInvocacion {

    private static final ResourceKey<Level> LIMBO =
            ResourceKey.create(Registries.DIMENSION, AncestralCraft.id("limbo"));

    private ParcaInvocacion() {
    }

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (state.is(BlockTags.BEDS)
                    && world instanceof ServerLevel level
                    && player instanceof ServerPlayer jugador
                    && !level.dimension().equals(LIMBO)
                    && level.getDifficulty() != Difficulty.PEACEFUL
                    && !jugador.isSpectator()) {
                invocar(level, jugador, pos);
            }
        });
    }

    private static void invocar(ServerLevel level, ServerPlayer jugador, BlockPos cama) {
        BlockPos lugar = buscarLugar(level, cama, level.getRandom());
        if (lugar == null) {
            return;
        }

        ParcaEntity parca = ModEntityTypes.PARCA.create(level, EntitySpawnReason.EVENT);
        if (parca == null) {
            return;
        }

        double x = lugar.getX() + 0.5;
        double z = lugar.getZ() + 0.5;
        float giro = (float) (Mth.atan2(jugador.getZ() - z, jugador.getX() - x) * Mth.RAD_TO_DEG) - 90.0F;
        parca.snapTo(x, lugar.getY(), z, giro, 0.0F);
        parca.setYHeadRot(giro);
        parca.setTarget(jugador);
        parca.setPersistenceRequired();
        if (!level.noCollision(parca)) {
            return;
        }
        level.addFreshEntity(parca);

        level.sendParticles(ParticleTypes.SOUL, x, lugar.getY() + 1.2, z, 40, 0.4, 1.0, 0.4, 0.03);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, lugar.getY() + 0.5, z, 20, 0.5, 0.6, 0.5, 0.01);
        level.playSound(null, lugar, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 0.6F);
        jugador.sendSystemMessage(Component.literal("Has profanado un lecho de descanso... La Parca viene por ti."));
    }

    /** Busca un sitio con suelo firme y dos bloques libres a 3–6 bloques de la cama. */
    private static BlockPos buscarLugar(ServerLevel level, BlockPos cama, RandomSource random) {
        for (int intento = 0; intento < 24; intento++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double dist = 3 + random.nextDouble() * 3;
            int x = cama.getX() + (int) Math.round(Math.cos(ang) * dist);
            int z = cama.getZ() + (int) Math.round(Math.sin(ang) * dist);
            for (int dy = 3; dy >= -4; dy--) {
                BlockPos pies = new BlockPos(x, cama.getY() + dy, z);
                BlockPos suelo = pies.below();
                if (level.getBlockState(suelo).isFaceSturdy(level, suelo, Direction.UP)
                        && level.getBlockState(pies).getCollisionShape(level, pies).isEmpty()
                        && level.getBlockState(pies.above()).getCollisionShape(level, pies.above()).isEmpty()
                        && level.getBlockState(pies.above(2)).getCollisionShape(level, pies.above(2)).isEmpty()
                        && level.getFluidState(pies).isEmpty()) {
                    return pies;
                }
            }
        }
        return null;
    }
}
