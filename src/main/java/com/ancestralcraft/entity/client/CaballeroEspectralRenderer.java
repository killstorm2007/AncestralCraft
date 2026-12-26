package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.client.model.CaballeroEspectralModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.CaballeroEspectralRenderState;
import com.ancestralcraft.entity.custom.CaballeroEspectralEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class CaballeroEspectralRenderer extends MobRenderer<CaballeroEspectralEntity, CaballeroEspectralRenderState, CaballeroEspectralModel> {

    private static final Identifier TEXTURA = AncestralCraft.id("textures/entity/caballero_espectral.png");

    public CaballeroEspectralRenderer(EntityRendererProvider.Context context) {
        super(context, new CaballeroEspectralModel(context.bakeLayer(ModEntityModelLayers.CABALLERO_ESPECTRAL)), 0.6F);
        addLayer(new CapaBrillo<>(this, brillo()));
    }

    /** Textura de lo que brilla (el Coloso tiene la suya). */
    protected String brillo() {
        return "caballero_espectral";
    }

    @Override
    public CaballeroEspectralRenderState createRenderState() {
        return new CaballeroEspectralRenderState();
    }

    @Override
    public void extractRenderState(CaballeroEspectralEntity entity, CaballeroEspectralRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.idle.copyFrom(entity.animIdle());
        state.ataque.copyFrom(entity.animAtaque());
    }

    @Override
    public Identifier getTextureLocation(CaballeroEspectralRenderState state) {
        return TEXTURA;
    }
}
