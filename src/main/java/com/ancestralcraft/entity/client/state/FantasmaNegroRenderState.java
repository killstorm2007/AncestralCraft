package com.ancestralcraft.entity.client.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Estado de render compartido por los 4 fantasmas. */
public class FantasmaNegroRenderState extends LivingEntityRenderState {
    public final AnimationState idle = new AnimationState();
    public final AnimationState ataque = new AnimationState();
}
