package com.ancestralcraft.sound;

import com.ancestralcraft.AncestralCraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Sonidos propios de los mobs (generados con ElevenLabs; archivos en assets/ancestralcraft/sounds). */
public final class ModSounds {

    public static final SoundEvent FANTASMA_REPOSO = registrar("entity.fantasma.reposo");
    public static final SoundEvent FANTASMA_DANO = registrar("entity.fantasma.dano");
    public static final SoundEvent FANTASMA_MUERTE = registrar("entity.fantasma.muerte");
    public static final SoundEvent FANTASMA_GOLPE = registrar("entity.fantasma.golpe");
    public static final SoundEvent PARCA_REPOSO = registrar("entity.parca.reposo");
    public static final SoundEvent PARCA_DANO = registrar("entity.parca.dano");
    public static final SoundEvent PARCA_MUERTE = registrar("entity.parca.muerte");
    public static final SoundEvent PARCA_TAJO = registrar("entity.parca.tajo");
    public static final SoundEvent CABALLERO_REPOSO = registrar("entity.caballero.reposo");
    public static final SoundEvent CABALLERO_DANO = registrar("entity.caballero.dano");
    public static final SoundEvent CABALLERO_MUERTE = registrar("entity.caballero.muerte");
    public static final SoundEvent CABALLERO_PASOS = registrar("entity.caballero.pasos");
    public static final SoundEvent COLOSO_REPOSO = registrar("entity.coloso.reposo");
    public static final SoundEvent COLOSO_DANO = registrar("entity.coloso.dano");
    public static final SoundEvent COLOSO_MUERTE = registrar("entity.coloso.muerte");
    public static final SoundEvent COLOSO_PASOS = registrar("entity.coloso.pasos");
    public static final SoundEvent GARGOLA_REPOSO = registrar("entity.gargola.reposo");
    public static final SoundEvent GARGOLA_DANO = registrar("entity.gargola.dano");
    public static final SoundEvent GARGOLA_MUERTE = registrar("entity.gargola.muerte");
    public static final SoundEvent GARGOLA_DESPERTAR = registrar("entity.gargola.despertar");
    public static final SoundEvent HIDRA_RUGIDO = registrar("entity.hidra.rugido");
    public static final SoundEvent HIDRA_DANO = registrar("entity.hidra.dano");
    public static final SoundEvent HIDRA_MUERTE = registrar("entity.hidra.muerte");
    public static final SoundEvent HIDRA_ALETEO = registrar("entity.hidra.aleteo");
    public static final SoundEvent HIDRA_ALIENTO = registrar("entity.hidra.aliento");
    public static final SoundEvent HIDRA_MORDIDA = registrar("entity.hidra.mordida");

    /** Música de la pelea con la Hidra (dos bucles de 30 s que se alternan). */
    public static final net.minecraft.core.Holder.Reference<SoundEvent> MUSICA_HIDRA = Registry.registerForHolder(
            BuiltInRegistries.SOUND_EVENT, AncestralCraft.id("music.hidra"),
            SoundEvent.createVariableRangeEvent(AncestralCraft.id("music.hidra")));

    private ModSounds() {
    }

    private static SoundEvent registrar(String nombre) {
        Identifier id = AncestralCraft.id(nombre);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    /** Fuerza la carga de la clase (y el registro de todos los sonidos) al iniciar el mod. */
    public static void registrar() {
        AncestralCraft.LOGGER.info("Sonidos de {} registrados.", AncestralCraft.MOD_ID);
    }
}
