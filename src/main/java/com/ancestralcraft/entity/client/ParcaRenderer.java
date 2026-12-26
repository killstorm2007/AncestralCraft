package com.ancestralcraft.entity.client;

import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.model.ParcaModel;
import com.ancestralcraft.entity.client.state.ParcaRenderState;
import com.ancestralcraft.entity.custom.ParcaEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class ParcaRenderer extends MobRenderer<
        ParcaEntity,
        ParcaRenderState,
        ParcaModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(
                    "ancestralcraft",
                    "textures/entity/parca.png"
            );

    public ParcaRenderer(EntityRendererProvider.Context context) {
        super(
                context,
                new ParcaModel(
                        context.bakeLayer(
                                ModEntityModelLayers.PARCA
                        )
                ),
                0.5F
        );
        addLayer(new CapaBrillo<>(this, "parca"));
    }

    @Override
    public ParcaRenderState createRenderState() {
        return new ParcaRenderState();
    }

    @Override
    public void extractRenderState(ParcaEntity entity, ParcaRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.idle.copyFrom(entity.idle);
        state.ataque.copyFrom(entity.ataque);
    }

    @Override
    public Identifier getTextureLocation(ParcaRenderState state) {
        return TEXTURE;
    }
}