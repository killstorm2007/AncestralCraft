package com.ancestralcraft.item.custom;

import com.ancestralcraft.limbo.LimboHealthData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CorazonRojoItem extends Item {

    public CorazonRojoItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(
            Level level,
            Player player,
            InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        boolean ganado = LimboHealthData.ganarCorazon(player);

        if (!ganado) {
            if (player instanceof net.minecraft.server.level.ServerPlayer jugador) {
                jugador.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("msg.ancestralcraft.corazones_maximo"));
            }
            return InteractionResult.FAIL;
        }

        level.playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_BURP,
                SoundSource.PLAYERS,
                1.0F,
                1.2F
        );

        // No es un consumible de Minecraft: hay que avisar a mano para que cuente en los logros.
        if (player instanceof net.minecraft.server.level.ServerPlayer jugador) {
            net.minecraft.advancements.triggers.CriteriaTriggers.CONSUME_ITEM.trigger(jugador, stack);
        }
        stack.shrink(1);

        return InteractionResult.SUCCESS;
    }
}