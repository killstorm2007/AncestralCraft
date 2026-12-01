package com.ancestralcraft.entity.client;

import com.ancestralcraft.entity.client.model.FantasmaAmarilloModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.FantasmaNegroRenderState;
import com.ancestralcraft.entity.custom.FantasmaAmarilloEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class FantasmaAmarilloRenderer extends MobRenderer<
        FantasmaAmarilloEntity,
        FantasmaNegroRenderState,
        FantasmaAmarilloModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(
                    "ancestralcraft",
                    "textures/entity/fantasma_amarillo.png"
            );

    public FantasmaAmarilloRenderer(
            EntityRendererProvider.Context context
    ) {
        super(
                context,
                new FantasmaAmarilloModel(
                        context.bakeLayer(
                                ModEntityModelLayers.FANTASMA_AMARILLO
                        )
                ),
                0.5F
        );
    }

    @Override
    public FantasmaNegroRenderState createRenderState() {
        return new FantasmaNegroRenderState();
    }

    @Override
    public void extractRenderState(FantasmaAmarilloEntity entity, FantasmaNegroRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.idle.copyFrom(entity.animIdle());
        state.ataque.copyFrom(entity.animAtaque());
    }

    @Override
    public Identifier getTextureLocation(
            FantasmaNegroRenderState state
    ) {
        return TEXTURE;
    }

}
