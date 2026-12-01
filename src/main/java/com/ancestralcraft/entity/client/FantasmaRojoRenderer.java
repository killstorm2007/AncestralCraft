package com.ancestralcraft.entity.client;

import com.ancestralcraft.entity.client.model.FantasmaRojoModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.FantasmaNegroRenderState;
import com.ancestralcraft.entity.custom.FantasmaRojoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class FantasmaRojoRenderer extends MobRenderer<
        FantasmaRojoEntity,
        FantasmaNegroRenderState,
        FantasmaRojoModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(
                    "ancestralcraft",
                    "textures/entity/fantasma_rojo.png"
            );

    public FantasmaRojoRenderer(
            EntityRendererProvider.Context context
    ) {
        super(
                context,
                new FantasmaRojoModel(
                        context.bakeLayer(
                                ModEntityModelLayers.FANTASMA_ROJO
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
    public void extractRenderState(FantasmaRojoEntity entity, FantasmaNegroRenderState state, float partialTick) {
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