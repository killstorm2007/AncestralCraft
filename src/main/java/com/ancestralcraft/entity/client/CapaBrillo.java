package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.function.Predicate;

/** Partes del mob que brillan en la oscuridad (ojos, runas, brasas): textures/entity/brillo/&lt;nombre&gt;.png. */
public class CapaBrillo<S extends EntityRenderState, M extends EntityModel<S>> extends EyesLayer<S, M> {

    private final RenderType tipo;
    private final Predicate<S> encendida;

    public CapaBrillo(RenderLayerParent<S, M> padre, String nombre) {
        this(padre, nombre, estado -> true);
    }

    public CapaBrillo(RenderLayerParent<S, M> padre, String nombre, Predicate<S> encendida) {
        super(padre);
        this.tipo = RenderTypes.eyes(AncestralCraft.id("textures/entity/brillo/" + nombre + ".png"));
        this.encendida = encendida;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int luz, S estado, float yaw, float pitch) {
        if (encendida.test(estado)) {
            super.submit(pose, collector, luz, estado, yaw, pitch);
        }
    }

    @Override
    public RenderType renderType() {
        return tipo;
    }
}
