package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.EspadaRenderState;
import com.ancestralcraft.entity.espada.CabezaEspectralEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Reutiliza una cabeza del modelo de la Hidra, translúcida y brillante. */
public class CabezaEspectralRenderer extends EntityRenderer<CabezaEspectralEntity, EspadaRenderState> {

    private static final Identifier TEXTURA = AncestralCraft.id("textures/entity/hidra.png");
    private static final int COLOR = 0xB08CF0FF;           // azul espectral, algo transparente

    private final ModeloCabeza modelo;

    public CabezaEspectralRenderer(EntityRendererProvider.Context context) {
        super(context);
        ModelPart cabeza = context.bakeLayer(ModEntityModelLayers.HIDRA).getChild("cuerpo").getChild("cuello_1_a")
                .getChild("cuello_1_b").getChild("cuello_1_c").getChild("cuello_1_d").getChild("cabeza_1");
        this.modelo = new ModeloCabeza(cabeza);
    }

    private static final class ModeloCabeza extends Model<EspadaRenderState> {
        private final ModelPart mandibula;

        ModeloCabeza(ModelPart cabeza) {
            super(cabeza, RenderTypes::entityTranslucentEmissive);
            cabeza.setInitialPose(PartPose.offset(0.0F, 0.0F, 8.0F));   // centrada, no al final del cuello
            this.mandibula = cabeza.getChild("mandibula_1");
        }

        @Override
        public void setupAnim(EspadaRenderState state) {
            super.setupAnim(state);
            mandibula.xRot = state.mordiendo ? 0.45F + Mth.sin(state.ageInTicks * 1.2F) * 0.25F
                    : 0.12F + Mth.sin(state.ageInTicks * 0.12F) * 0.08F;
        }
    }

    @Override
    public EspadaRenderState createRenderState() {
        return new EspadaRenderState();
    }

    @Override
    public void extractRenderState(CabezaEspectralEntity entity, EspadaRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.mordiendo = entity.mordiendo();
    }

    @Override
    public void submit(EspadaRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camara) {
        pose.pushPose();
        pose.translate(0.0F, 0.3F, 0.0F);
        pose.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        pose.scale(-0.8F, -0.8F, 0.8F);
        pose.rotateDegrees(Axis.XP, state.xRot);
        collector.submitModel(modelo, state, pose, modelo.renderType(TEXTURA), LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, COLOR, null, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camara);
    }
}
