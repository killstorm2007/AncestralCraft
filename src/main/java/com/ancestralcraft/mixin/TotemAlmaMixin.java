
package com.ancestralcraft.mixin;

import com.ancestralcraft.item.ModItems;
import com.ancestralcraft.limbo.LimboHealthData;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathProtection.class)
public abstract class TotemAlmaMixin {

    @Inject(method = "applyEffects", at = @At("TAIL"))
    private void ancestralcraft$activarTotemAlma(
            ItemStack stack,
            LivingEntity entity,
            CallbackInfo ci
    ) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }

        if (!stack.is(ModItems.TOTEM_ALMA)) {
            return;
        }

        // Aplicar la penalización permanente.
        LimboHealthData.perderCorazon(player);

        // Entregar la Esencia del Alma.
        ItemStack recompensa = new ItemStack(ModItems.ESENCIA_ALMA, 2);

        if (!player.getInventory().add(recompensa)) {
            player.drop(recompensa, false, Prediction.PREDICTED);
        }

    }
}
