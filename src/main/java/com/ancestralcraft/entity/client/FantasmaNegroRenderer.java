package com.ancestralcraft.entity.client;

import com.ancestralcraft.entity.client.model.FantasmaNegroModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.FantasmaNegroRenderState;
import com.ancestralcraft.entity.custom.FantasmaNegroEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class FantasmaNegroRenderer extends MobRenderer<
        com.ancestralcraft.entity.custom.FantasmaNegroEntity,
        FantasmaNegroRenderState,
        FantasmaNegroModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(
                    "ancestralcraft",
                    "textures/entity/fantasma_negro.png"
            );

    public FantasmaNegroRenderer(
            EntityRendererProvider.Context context
    ) {
        super(
                context,
                new FantasmaNegroModel(
                        context.bakeLayer(
                                ModEntityModelLayers.FANTASMA_NEGRO                        )
                ),
        0.5F
        );
        addLayer(new CapaBrillo<>(this, "fantasma_negro"));
    }

    @Override
    public FantasmaNegroRenderState createRenderState() {
        return new FantasmaNegroRenderState();
    }

    @Override
    public void extractRenderState(FantasmaNegroEntity entity, FantasmaNegroRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.idle.copyFrom(entity.animIdle());
        state.ataque.copyFrom(entity.animAtaque());
    }

    /** Flota: se dibuja por encima del suelo con un vaivén suave (desfasado por fantasma). */
    @Override
    protected void scale(FantasmaNegroRenderState state, com.mojang.blaze3d.vertex.PoseStack poseStack) {
        float desfase = (state.x != 0 ? (float) (state.x * 0.37 + state.z * 0.61) : 0F);
        poseStack.translate(0.0F, -(0.65F + net.minecraft.util.Mth.sin(state.ageInTicks * 0.09F + desfase) * 0.15F), 0.0F);
    }

    @Override
    public Identifier getTextureLocation(
            FantasmaNegroRenderState state
    ) {
        return TEXTURE;
    }
}