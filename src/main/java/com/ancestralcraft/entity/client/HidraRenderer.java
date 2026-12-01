package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.client.model.HidraModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.HidraRenderState;
import com.ancestralcraft.entity.hidra.HidraEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/** Dibuja la hidra a escala x3 (el modelo de Blockbench está a 1/3). */
public class HidraRenderer extends MobRenderer<HidraEntity, HidraRenderState, HidraModel> {

    private static final Identifier TEXTURA = AncestralCraft.id("textures/entity/hidra.png");
    private static final float ESCALA = 3.0F;

    public HidraRenderer(EntityRendererProvider.Context context) {
        super(context, new HidraModel(context.bakeLayer(ModEntityModelLayers.HIDRA)), 3.0F);
    }

    @Override
    public HidraRenderState createRenderState() {
        return new HidraRenderState();
    }

    @Override
    public void extractRenderState(HidraEntity entity, HidraRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.bitsCabezas = entity.bitsCabezas();
        state.volando = entity.volando();
        state.fase = entity.fase();
        state.muerta = entity.isDeadOrDying();
        state.reposo.copyFrom(entity.animReposo);
        state.volar.copyFrom(entity.animVolar);
        state.garra.copyFrom(entity.animGarra);
        state.mordida.copyFrom(entity.animMordida);
        state.aliento.copyFrom(entity.animAliento);
        state.coletazo.copyFrom(entity.animColetazo);
        state.rugido.copyFrom(entity.animRugido);
        state.muerte.copyFrom(entity.animMuerte);
    }

    @Override
    protected void scale(HidraRenderState state, PoseStack poseStack) {
        poseStack.scale(ESCALA, ESCALA, ESCALA);
    }

    @Override
    protected float getFlipDegrees() {
        return 0.0F;                                       // muere con su animación, sin voltearse
    }

    @Override
    protected AABB getBoundingBoxForCulling(HidraEntity entity, float partialTicks) {
        return super.getBoundingBoxForCulling(entity, partialTicks).inflate(15.0, 8.0, 15.0);   // alas y cuellos
    }

    @Override
    public Identifier getTextureLocation(HidraRenderState state) {
        return TEXTURA;
    }
}
