package com.ancestralcraft.entity.custom;

import net.minecraft.world.entity.AnimationState;

/** Fantasmas con animaciones de reposo y ataque sincronizadas al cliente. */
public interface FantasmaAnimable {

    /** Evento de entidad que avisa a los clientes que el fantasma ataca. */
    byte EVENTO_ATAQUE = 4;

    AnimationState animIdle();

    AnimationState animAtaque();
}
