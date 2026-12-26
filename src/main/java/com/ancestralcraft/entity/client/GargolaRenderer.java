package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.client.model.GargolaModel;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;
import com.ancestralcraft.entity.client.state.GargolaRenderState;
import com.ancestralcraft.entity.custom.GargolaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class GargolaRenderer extends MobRenderer<GargolaEntity, GargolaRenderState, GargolaModel> {

    private static final Identifier TEXTURA = AncestralCraft.id("textures/entity/gargola.png");

    public GargolaRenderer(EntityRendererProvider.Context context) {
        super(context, new GargolaModel(context.bakeLayer(ModEntityModelLayers.GARGOLA)), 0.5F);
        addLayer(new CapaBrillo<>(this, "gargola", estado -> !estado.dormida));
    }

    @Override
    public GargolaRenderState createRenderState() {
        return new GargolaRenderState();
    }

    @Override
    public void extractRenderState(GargolaEntity entity, GargolaRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.dormida = entity.isDormida();
        state.volar.copyFrom(entity.animIdle());
        state.ataque.copyFrom(entity.animAtaque());
    }

    @Override
    public Identifier getTextureLocation(GargolaRenderState state) {
        return TEXTURA;
    }
}
