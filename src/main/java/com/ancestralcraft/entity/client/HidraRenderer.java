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
        addLayer(new CapaBrillo<>(this, "hidra", estado -> !estado.muerta));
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
        mirarAlJugador(entity, state, partialTick);
    }

    /** Cada cabeza busca al jugador desde su propia posición; si está lejos, vuelve al frente. */
    private static void mirarAlJugador(HidraEntity hidra, HidraRenderState state, float partialTick) {
        net.minecraft.client.player.LocalPlayer jugador = net.minecraft.client.Minecraft.getInstance().player;
        boolean cerca = jugador != null && !state.muerta && jugador.isAlive() && !jugador.isSpectator()
                && jugador.distanceToSqr(hidra) < 48 * 48;
        net.minecraft.world.phys.Vec3 ojos = cerca ? jugador.getEyePosition(partialTick) : null;
        float cuerpo = state.bodyRot;
        for (int i = 0; i < 8; i++) {
            float yaw = 0F;
            float pitch = 0F;
            if (cerca) {
                net.minecraft.world.phys.Vec3 cabeza = com.ancestralcraft.entity.hidra.GeometriaHidra.posicion(
                        hidra, i, com.ancestralcraft.entity.hidra.EstadoCabezas.Estado.VIVA);
                double dx = ojos.x - cabeza.x;
                double dy = ojos.y - cabeza.y;
                double dz = ojos.z - cabeza.z;
                float yawMundo = (float) (net.minecraft.util.Mth.atan2(dz, dx) * net.minecraft.util.Mth.RAD_TO_DEG) - 90F;
                yaw = Math.clamp(net.minecraft.util.Mth.wrapDegrees(yawMundo - cuerpo), -75F, 75F);
                pitch = Math.clamp((float) -(net.minecraft.util.Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz))
                        * net.minecraft.util.Mth.RAD_TO_DEG), -45F, 60F);
            }
            // Suavizado: cada cabeza gira a su ritmo (unas más rápidas que otras).
            float rapidez = 0.08F + (i % 3) * 0.03F;
            hidra.miradaYaw[i] += net.minecraft.util.Mth.wrapDegrees(yaw - hidra.miradaYaw[i]) * rapidez;
            hidra.miradaPitch[i] += (pitch - hidra.miradaPitch[i]) * rapidez;
            state.miradaYaw[i] = hidra.miradaYaw[i];
            state.miradaPitch[i] = hidra.miradaPitch[i];
        }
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
