package com.ancestralcraft.entity.client;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.client.state.CaballeroEspectralRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

/** Usa el modelo del caballero (escalado por el atributo SCALE) con textura de piedra. */
public class ColosoRenderer extends CaballeroEspectralRenderer {

    private static final Identifier TEXTURA = AncestralCraft.id("textures/entity/coloso.png");

    public ColosoRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.2F;
    }

    @Override
    protected String brillo() {
        return "coloso";
    }

    @Override
    public Identifier getTextureLocation(CaballeroEspectralRenderState state) {
        return TEXTURA;
    }
}
