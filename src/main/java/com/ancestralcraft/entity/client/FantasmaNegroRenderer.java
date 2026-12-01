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

    @Override
    public Identifier getTextureLocation(
            FantasmaNegroRenderState state
    ) {
        return TEXTURE;
    }
}