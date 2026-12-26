
package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;

public final class LimboBlockProtection {

    private static final ResourceKey<Level> LIMBO =
            ResourceKey.create(
                    Registries.DIMENSION,
                    AncestralCraft.id("limbo")
            );

    private LimboBlockProtection() {
    }

    public static void register() {

        // Impedir romper bloques dentro del Limbo.
        PlayerBlockBreakEvents.BEFORE.register(
                (world, player, pos, state, blockEntity) ->
                        !world.dimension().equals(LIMBO)
        );

        // Impedir colocar bloques al interactuar con otro bloque.
        UseBlockCallback.EVENT.register(
                (player, world, hand, hitResult) -> {
                    if (world.dimension().equals(LIMBO)
                            && player.getItemInHand(hand).getItem() instanceof BlockItem) {
                        // Un cofre o un atril se abren igual aunque se lleve un bloque en la mano.
                        boolean abre = !player.isSecondaryUseActive() && world.getBlockState(hitResult.getBlockPos())
                                .getMenuProvider(world, hitResult.getBlockPos()) != null;
                        return abre ? InteractionResult.PASS : InteractionResult.FAIL;
                    }

                    return InteractionResult.PASS;
                }
        );

        // Impedir colocar bloques (o vaciar y llenar cubos) usando el objeto en el aire.
        UseItemCallback.EVENT.register(
                (player, world, hand) -> {
                    if (world.dimension().equals(LIMBO)
                            && (player.getItemInHand(hand).getItem() instanceof BlockItem
                            || player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BucketItem)) {
                        return InteractionResult.FAIL;
                    }

                    return InteractionResult.PASS;
                }
        );
    }
}
