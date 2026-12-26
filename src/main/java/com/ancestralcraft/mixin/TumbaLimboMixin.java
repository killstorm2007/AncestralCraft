package com.ancestralcraft.mixin;

import com.ancestralcraft.limbo.LimboTumbas;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Al morir en el Limbo, el inventario va a una tumba en vez de al suelo (y respeta la regla de conservarlo). */
@Mixin(Player.class)
public abstract class TumbaLimboMixin {

    @Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
    private void ancestralcraft$tumba(ServerLevel level, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer jugador) {
            LimboTumbas.guardar(jugador);
        }
    }
}
