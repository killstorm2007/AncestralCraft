package com.ancestralcraft.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.hidra.HidraEntity;
import com.ancestralcraft.sound.ModSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;

/**
 * Música de la pelea con la Hidra: mientras haya una Hidra viva a menos de 100 bloques en el Limbo,
 * el cliente corta la música normal y reproduce el tema de la Hidra, encadenando los bucles.
 */
public final class MusicaHidraCliente {

    private static final double RADIO = 100.0;

    /** Lo consulta el mixin de música para que vanilla no ponga otra canción encima. */
    public static boolean activa;
    private static SoundInstance sonando;

    private MusicaHidraCliente() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(MusicaHidraCliente::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            parar(mc);
            return;
        }
        if (mc.level.getGameTime() % 10 == 0) {
            activa = mc.level.dimension().identifier().equals(AncestralCraft.id("limbo"))
                    && !mc.level.getEntitiesOfClass(HidraEntity.class, mc.player.getBoundingBox().inflate(RADIO),
                    HidraEntity::isAlive).isEmpty();
        }
        if (!activa) {
            parar(mc);
            return;
        }
        if (sonando == null || !mc.getSoundManager().isActive(sonando)) {
            mc.getMusicManager().stopPlaying();
            sonando = SimpleSoundInstance.forMusic(ModSounds.MUSICA_HIDRA.value());
            mc.getSoundManager().play(sonando);
            AncestralCraft.LOGGER.info("Música de la hidra: empieza un bucle.");
        }
    }

    private static void parar(Minecraft mc) {
        activa = false;
        if (sonando != null) {
            mc.getSoundManager().stop(sonando);
            sonando = null;
        }
    }
}
