package com.ancestralcraft.entity.client;

import com.ancestralcraft.entity.client.model.FantasmaBlancoModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.FantasmaNegroRenderState;
import com.ancestralcraft.entity.custom.FantasmaBlancoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class FantasmaBlancoRenderer extends MobRenderer<
        FantasmaBlancoEntity,
        FantasmaNegroRenderState,
        FantasmaBlancoModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(
                    "ancestralcraft",
                    "textures/entity/fantasma_blanco.png"
            );

    public FantasmaBlancoRenderer(
            EntityRendererProvider.Context context
    ) {
        super(
                context,
                new FantasmaBlancoModel(
                        context.bakeLayer(
                                ModEntityModelLayers.FANTASMA_BLANCO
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
    public void extractRenderState(FantasmaBlancoEntity entity, FantasmaNegroRenderState state, float partialTick) {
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