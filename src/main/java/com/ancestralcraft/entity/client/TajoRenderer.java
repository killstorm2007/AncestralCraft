package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.EspadaRenderState;
import com.ancestralcraft.entity.espada.TajoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;

/** Media luna plana, brillante y algo inclinada, orientada hacia donde avanza. */
public class TajoRenderer extends EntityRenderer<TajoEntity, EspadaRenderState> {

    private static final Identifier ANCESTRAL = AncestralCraft.id("textures/entity/tajo_ancestral.png");
    private static final Identifier LIMBO = AncestralCraft.id("textures/entity/tajo_limbo.png");
    private static final float ANCHO_MODELO = 3.0F;        // 48 píxeles

    private final Model<EspadaRenderState> modelo;

    public TajoRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.modelo = new Model<>(context.bakeLayer(ModEntityModelLayers.TAJO), RenderTypes::entityTranslucentEmissive) { };
    }

    public static LayerDefinition createLayer() {
        MeshDefinition malla = new MeshDefinition();
        malla.getRoot().addOrReplaceChild("luna",
                CubeListBuilder.create().texOffs(0, 0).addBox(-24.0F, 0.0F, -12.0F, 48.0F, 0.0F, 24.0F), PartPose.ZERO);
        return LayerDefinition.create(malla, 144, 32);
    }

    @Override
    public EspadaRenderState createRenderState() {
        return new EspadaRenderState();
    }

    @Override
    public void extractRenderState(TajoEntity entity, EspadaRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.limbo = entity.limbo();
        state.ancho = entity.ancho();
    }

    @Override
    public void submit(EspadaRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camara) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.rotateDegrees(Axis.XP, state.xRot);
        pose.rotateDegrees(Axis.ZP, 12.0F);
        float e = state.ancho / ANCHO_MODELO;
        pose.scale(e, e, e);
        collector.submitModel(modelo, state, pose, state.limbo ? LIMBO : ANCESTRAL, LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camara);
    }

    @Override
    protected AABB getBoundingBoxForCulling(TajoEntity entity, float partialTicks) {
        return super.getBoundingBoxForCulling(entity, partialTicks).inflate(2.0);
    }
}
