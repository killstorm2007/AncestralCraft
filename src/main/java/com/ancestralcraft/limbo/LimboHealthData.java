package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class LimboHealthData {

    public static final int SALUD_BASE = 20;
    public static final int SALUD_MINIMA = 2;
    public static final int SALUD_POR_CORAZON = 2;
    public static final int SALUD_MAXIMA = 100;

    private static final int MAX_CORAZONES_GANADOS =
            (SALUD_MAXIMA - SALUD_BASE) / SALUD_POR_CORAZON;

    public static final AttachmentType<Integer> CORAZONES_PERDIDOS =
            AttachmentRegistry.create(
                    AncestralCraft.id("corazones_perdidos"),
                    builder -> builder
                            .initializer(() -> 0)
                            .persistent(Codec.INT)
                            .copyOnDeath()
            );

    public static final AttachmentType<Integer> CORAZONES_GANADOS =
            AttachmentRegistry.create(
                    AncestralCraft.id("corazones_ganados"),
                    builder -> builder
                            .initializer(() -> 0)
                            .persistent(Codec.INT)
                            .copyOnDeath()
            );

    public static final AttachmentType<Integer> ESPERA_AGUA =
            AttachmentRegistry.create(
                    AncestralCraft.id("espera_agua_limbo"),
                    builder -> builder.initializer(() -> 0)
            );

    private LimboHealthData() {
    }

    public static void register() {
        AncestralCraft.LOGGER.info(
                "Sistema de salud del Limbo registrado."
        );
    }

    public static int getCorazonesPerdidos(Player player) {
        return player.getAttachedOrElse(CORAZONES_PERDIDOS, 0);
    }

    public static int getCorazonesGanados(Player player) {
        return player.getAttachedOrElse(CORAZONES_GANADOS, 0);
    }

    /*
     * Reconoce la salud adicional que ya tenía el jugador
     * antes de introducir el registro separado de corazones.
     */
    private static void sincronizarCorazonesGanados(Player player) {
        AttributeInstance atributo =
                player.getAttribute(Attributes.MAX_HEALTH);

        if (atributo == null) {
            return;
        }

        int perdidos = getCorazonesPerdidos(player);

        int ganadosEstimados = (int) Math.round(
                (atributo.getBaseValue() - SALUD_BASE)
                        / SALUD_POR_CORAZON
        ) + perdidos;

        ganadosEstimados = Math.max(
                0,
                Math.min(MAX_CORAZONES_GANADOS, ganadosEstimados)
        );

        player.setAttached(CORAZONES_GANADOS, ganadosEstimados);
    }

    public static float getSaludMaximaObjetivo(Player player) {
        int ganados = getCorazonesGanados(player);
        int perdidos = getCorazonesPerdidos(player);

        return Math.max(
                SALUD_MINIMA,
                Math.min(
                        SALUD_MAXIMA,
                        SALUD_BASE
                                + ganados * SALUD_POR_CORAZON
                                - perdidos * SALUD_POR_CORAZON
                )
        );
    }

    public static void actualizarSaludMaxima(Player player) {
        AttributeInstance atributo =
                player.getAttribute(Attributes.MAX_HEALTH);

        if (atributo == null) {
            return;
        }

        float saludObjetivo = getSaludMaximaObjetivo(player);

        if (atributo.getBaseValue() != saludObjetivo) {
            atributo.setBaseValue(saludObjetivo);
        }

        float saludMaximaReal = (float) atributo.getValue();

        if (player.getHealth() > saludMaximaReal) {
            player.setHealth(saludMaximaReal);
        }
    }

    /*
     * Se llama cuando el jugador consume un Corazón Ancestral.
     */
    public static boolean ganarCorazon(Player player) {
        sincronizarCorazonesGanados(player);

        int ganados = getCorazonesGanados(player);

        if (ganados >= MAX_CORAZONES_GANADOS) {
            return false;
        }

        player.setAttached(CORAZONES_GANADOS, ganados + 1);

        actualizarSaludMaxima(player);

        AttributeInstance atributo =
                player.getAttribute(Attributes.MAX_HEALTH);

        if (atributo != null) {
            player.setHealth((float) atributo.getValue());
        }
        avisar(player, "msg.ancestralcraft.corazon_ganado", com.ancestralcraft.sound.ModSounds.CORAZON_GANADO,
                net.minecraft.core.particles.ParticleTypes.HEART);

        return true;
    }

    /** Dice en pantalla cuántos corazones quedan: antes la salud máxima cambiaba sin explicación. */
    private static void avisar(Player player, String clave, net.minecraft.sounds.SoundEvent sonido,
                               net.minecraft.core.particles.SimpleParticleType particula) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer jugador)) {
            return;
        }
        int corazones = Math.round(getSaludMaximaObjetivo(player) / SALUD_POR_CORAZON);
        jugador.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(clave, corazones));
        jugador.level().playSound(null, jugador.blockPosition(), sonido, net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1.0F);
        jugador.level().sendParticles(particula, jugador.getX(), jugador.getY() + 1.2, jugador.getZ(), 8, 0.4, 0.5, 0.4, 0.1);
    }

    /*
     * Cada penalización elimina exactamente un corazón.
     */
    public static void perderCorazon(Player player) {
        sincronizarCorazonesGanados(player);

        if (getSaludMaximaObjetivo(player) <= SALUD_MINIMA) {
            return;
        }

        player.setAttached(
                CORAZONES_PERDIDOS,
                getCorazonesPerdidos(player) + 1
        );

        actualizarSaludMaxima(player);
        avisar(player, "msg.ancestralcraft.corazon_perdido", com.ancestralcraft.sound.ModSounds.CORAZON_PERDIDO,
                net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR);
    }

    /*
     * El Corazón del Limbo devuelve la salud máxima a 10 corazones:
     * elimina las penalizaciones y también los corazones ganados.
     */
    public static void restaurarCorazones(Player player) {
        // Eliminar corazones perdidos y corazones extra.
        player.setAttached(CORAZONES_PERDIDOS, 0);
        player.setAttached(CORAZONES_GANADOS, 0);

        AttributeInstance atributo = player.getAttribute(Attributes.MAX_HEALTH);
        if (atributo == null) return;

        // Restaurar la salud máxima base: 20 puntos (10 corazones).
        atributo.setBaseValue(SALUD_BASE);

        // Restaurar la salud actual al máximo base.
        player.setHealth((float) SALUD_BASE);
    }
}