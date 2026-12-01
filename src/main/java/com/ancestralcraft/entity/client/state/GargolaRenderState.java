package com.ancestralcraft.entity.client.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public class GargolaRenderState extends LivingEntityRenderState {
    public boolean dormida;
    public final AnimationState volar = new AnimationState();
    public final AnimationState ataque = new AnimationState();
}
