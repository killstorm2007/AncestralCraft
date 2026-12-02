package com.ancestralcraft.entity.client.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public class HidraRenderState extends LivingEntityRenderState {
    public int bitsCabezas;
    public boolean volando;
    public int fase;
    public boolean muerta;
    /** Por cabeza: giro e inclinación (grados) para mirar al jugador, relativos al cuerpo. */
    public final float[] miradaYaw = new float[8];
    public final float[] miradaPitch = new float[8];
    public final AnimationState reposo = new AnimationState();
    public final AnimationState volar = new AnimationState();
    public final AnimationState garra = new AnimationState();
    public final AnimationState mordida = new AnimationState();
    public final AnimationState aliento = new AnimationState();
    public final AnimationState coletazo = new AnimationState();
    public final AnimationState rugido = new AnimationState();
    public final AnimationState muerte = new AnimationState();
}
