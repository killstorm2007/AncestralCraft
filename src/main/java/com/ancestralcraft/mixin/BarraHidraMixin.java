package com.ancestralcraft.mixin;

import com.ancestralcraft.client.BarraHidra;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La Hidra tiene su propia barra de vida; las de los demás jefes no cambian. */
@Mixin(BossHealthOverlay.class)
public abstract class BarraHidraMixin {

    @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
            at = @At("HEAD"), cancellable = true)
    private void ancestralcraft$barraHidra(GuiGraphicsExtractor g, int x, int y, BossEvent barra, CallbackInfo ci) {
        if (BarraHidra.es(barra)) {
            BarraHidra.dibujar(g, x, y, barra);
            ci.cancel();
        }
    }
}
