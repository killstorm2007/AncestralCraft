package com.ancestralcraft.mixin;

import com.ancestralcraft.client.MusicaHidraCliente;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mientras suena la música de la Hidra, vanilla no elige ninguna otra canción. */
@Mixin(Minecraft.class)
public abstract class MusicaHidraMixin {

    @Inject(method = "getSituationalMusic", at = @At("HEAD"), cancellable = true)
    private void ancestralcraft$sinOtraMusica(CallbackInfoReturnable<Music> cir) {
        if (MusicaHidraCliente.activa) {
            cir.setReturnValue(null);
        }
    }
}
